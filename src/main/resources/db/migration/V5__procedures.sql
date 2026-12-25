-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 05_procedures.sql : PL/pgSQL Stored Procedure Tanımları
-- ============================================================================

-- 1. sp_kurye_ata: Gönderiye otomatik (en az yüklü uygun kurye) veya manuel kurye atar.
-- Eş zamanlı işlemlerde FOR UPDATE SKIP LOCKED ile kapasite aşımını ve yarış durumunu önler.
CREATE OR REPLACE PROCEDURE sp_kurye_ata(
    IN  p_gonderi_id      BIGINT,
    IN  p_manuel_kurye_id BIGINT,
    OUT p_atanan_kurye_id BIGINT,
    OUT p_aciklama        VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_gonderi        RECORD;
    v_varis_bolge_id BIGINT;
    v_hedef_bolge_id BIGINT;
    v_kurye          RECORD;
BEGIN
    -- Gönderi satırını kilitle
    SELECT g.gonderi_id, g.durum, g.varis_sube_id, g.alici_adres_id, g.dolap_id, g.desi, g.kurye_id
      INTO v_gonderi
      FROM gonderi g
     WHERE g.gonderi_id = p_gonderi_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GONDERI_BULUNAMADI: Belirtilen gönderi kaydı bulunamadı.';
    END IF;

    IF v_gonderi.durum IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') THEN
        RAISE EXCEPTION 'ATAMA_GECERSIZ_DURUM: Tamamlanmış, iptal veya iade edilmiş gönderiye kurye atanamaz.';
    END IF;

    -- Manuel kurye ataması
    IF p_manuel_kurye_id IS NOT NULL THEN
        SELECT k.kurye_id, k.mevcut_yuk, k.gunluk_kapasite, k.aktif,
               u.ad || ' ' || u.soyad AS ad_soyad
          INTO v_kurye
          FROM kurye k
          JOIN kullanici u ON u.kullanici_id = k.kullanici_id
         WHERE k.kurye_id = p_manuel_kurye_id
           FOR UPDATE OF k;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'KURYE_BULUNAMADI: Seçilen kurye bulunamadı.';
        END IF;

        IF NOT v_kurye.aktif THEN
            RAISE EXCEPTION 'KURYE_PASIF: Pasif durumdaki kuryeye gönderi atanamaz.';
        END IF;

        IF v_gonderi.kurye_id IS DISTINCT FROM p_manuel_kurye_id
           AND v_kurye.mevcut_yuk >= v_kurye.gunluk_kapasite THEN
            RAISE EXCEPTION 'KURYE_KAPASITE_DOLU: Seçilen kuryenin günlük teslimat kapasitesi dolu (%/%)',
                v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite;
        END IF;

        p_atanan_kurye_id := v_kurye.kurye_id;
        p_aciklama := FORMAT('Yönetici tarafından %s kuryesine manuel olarak atandı (mevcut yük: %s/%s).',
                             v_kurye.ad_soyad, v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite);

        UPDATE gonderi
           SET kurye_id = p_atanan_kurye_id,
               atama_aciklama = p_aciklama
         WHERE gonderi_id = p_gonderi_id;

        RETURN;
    END IF;

    -- Otomatik kurye ataması: önce teslimat bölgesini belirle
    SELECT s.bolge_id INTO v_varis_bolge_id FROM sube s WHERE s.sube_id = v_gonderi.varis_sube_id;

    IF v_gonderi.dolap_id IS NOT NULL THEN
        SELECT d.bolge_id INTO v_hedef_bolge_id FROM dolap d WHERE d.dolap_id = v_gonderi.dolap_id;
    ELSIF v_gonderi.alici_adres_id IS NOT NULL THEN
        SELECT a.bolge_id INTO v_hedef_bolge_id FROM adres a WHERE a.adres_id = v_gonderi.alici_adres_id;
    ELSE
        v_hedef_bolge_id := v_varis_bolge_id;
    END IF;

    -- Uygun kuryeyi deterministik sıralama + satır kilidi ile seç:
    -- 1) Varış şubesi uyumu ve aktiflik
    -- 2) Kapasite uygunluğu (mevcut_yuk < gunluk_kapasite) ve araç desi uyumu
    -- 3) Bölge tam eşleşmesi öncelikli
    -- 4) En düşük mevcut yük -> En yüksek performans puanı -> En düşük kurye_id (deterministik)
    SELECT k.kurye_id, k.mevcut_yuk, k.gunluk_kapasite, k.performans_puani,
           b.bolge_adi, u.ad || ' ' || u.soyad AS ad_soyad
      INTO v_kurye
      FROM kurye k
      JOIN kullanici u ON u.kullanici_id = k.kullanici_id
      JOIN bolge b ON b.bolge_id = k.bolge_id
      LEFT JOIN arac a ON a.arac_id = k.arac_id
     WHERE k.aktif = TRUE
       AND u.aktif = TRUE
       AND k.sube_id = v_gonderi.varis_sube_id
       AND k.mevcut_yuk < k.gunluk_kapasite
       AND (a.arac_id IS NULL OR (a.aktif = TRUE AND a.kapasite_desi >= v_gonderi.desi))
     ORDER BY
       CASE WHEN k.bolge_id = v_hedef_bolge_id THEN 0 ELSE 1 END ASC,
       k.mevcut_yuk ASC,
       k.performans_puani DESC,
       k.kurye_id ASC
       FOR UPDATE OF k SKIP LOCKED
     LIMIT 1;

    IF NOT FOUND THEN
        p_atanan_kurye_id := NULL;
        p_aciklama := 'Varış şubesinde uygun kapasiteli aktif kurye bulunamadığı için atama bekliyor.';

        UPDATE gonderi
           SET kurye_id = NULL,
               atama_aciklama = p_aciklama
         WHERE gonderi_id = p_gonderi_id;
        RETURN;
    END IF;

    p_atanan_kurye_id := v_kurye.kurye_id;
    p_aciklama := FORMAT('%s bölgesinde en düşük iş yüküne sahip (%s/%s, puan: %s) aktif kurye (%s) otomatik atandı.',
                         v_kurye.bolge_adi, v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite,
                         v_kurye.performans_puani, v_kurye.ad_soyad);

    -- trg_kurye_kapasite mevcut_yuk sayacını atomik olarak günceller
    UPDATE gonderi
       SET kurye_id = p_atanan_kurye_id,
           atama_aciklama = p_aciklama
     WHERE gonderi_id = p_gonderi_id;
END;
$$;

-- 2. sp_gonderi_olustur: Gönderi, fatura, kupon, sigorta, dolap rezervasyonu ve kurye atamasını atomik yönetir.
CREATE OR REPLACE PROCEDURE sp_gonderi_olustur(
    IN  p_gonderen_id        BIGINT,
    IN  p_alici_ad           VARCHAR,
    IN  p_alici_telefon      VARCHAR,
    IN  p_alici_email        VARCHAR,
    IN  p_alici_adres_id     BIGINT,
    IN  p_cikis_sube_id      BIGINT,
    IN  p_varis_sube_id      BIGINT,
    IN  p_en_cm              NUMERIC,
    IN  p_boy_cm             NUMERIC,
    IN  p_yukseklik_cm       NUMERIC,
    IN  p_gercek_agirlik_kg  NUMERIC,
    IN  p_icerik_aciklama    VARCHAR,
    IN  p_teslimat_notu      VARCHAR,
    IN  p_oncelik            VARCHAR,
    IN  p_teslim_tipi        VARCHAR,
    IN  p_dolap_id           BIGINT,
    IN  p_sigorta_secildi    BOOLEAN,
    IN  p_beyan_edilen_deger NUMERIC,
    IN  p_kupon_kodu         VARCHAR,
    OUT p_gonderi_id         BIGINT,
    OUT p_takip_no           VARCHAR,
    OUT p_toplam_tutar       NUMERIC,
    OUT p_dolap_pin          VARCHAR,
    OUT p_atanan_kurye_id    BIGINT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_desi           NUMERIC(10,2);
    v_baz_agirlik    NUMERIC(10,2);
    v_agirlik_tipi   VARCHAR(15);
    v_mesafe_km      NUMERIC(8,2);
    v_temel_ucret    NUMERIC(10,2);
    v_ara_tutar      NUMERIC(10,2);
    v_indirim_tutari NUMERIC(10,2) := 0.00;
    v_sigorta_bedeli NUMERIC(10,2) := 0.00;
    v_tahmini_teslim TIMESTAMP;
    v_kupon          RECORD;
    v_kupon_id       BIGINT := NULL;
    v_goz_boyutu     VARCHAR(10);
    v_atama_aciklama VARCHAR(300);
    v_dolap_sube_id  BIGINT;
    v_oncelik        VARCHAR(15);
    v_teslim_tipi    VARCHAR(15);
BEGIN
    v_oncelik := UPPER(COALESCE(p_oncelik, 'STANDART'));
    v_teslim_tipi := UPPER(p_teslim_tipi);
    p_dolap_pin := NULL;

    -- Temel iş kuralı kontrolleri
    IF p_cikis_sube_id = p_varis_sube_id THEN
        RAISE EXCEPTION 'AYNI_SUBE_HATASI: Çıkış ve varış şubesi farklı olmalıdır.';
    END IF;

    IF v_teslim_tipi = 'DOLAP' THEN
        IF p_dolap_id IS NULL THEN
            RAISE EXCEPTION 'DOLAP_SECILMEDI: Dolap teslimatı için akıllı kargo dolabı seçilmelidir.';
        END IF;

        -- Varış şubesi ile dolap konum uyum kontrolü
        SELECT d.sube_id INTO v_dolap_sube_id
          FROM dolap d
         WHERE d.dolap_id = p_dolap_id AND d.aktif = TRUE;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'DOLAP_BULUNAMADI: Seçilen kargo dolabı aktif değil veya bulunamadı.';
        END IF;

        IF v_dolap_sube_id <> p_varis_sube_id THEN
            RAISE EXCEPTION 'DOLAP_KONUM_UYUMSUZ: Seçilen kargo dolabı varış şubesinin hizmet bölgesinde değildir.';
        END IF;
    ELSIF v_teslim_tipi = 'ADRES' AND p_alici_adres_id IS NULL THEN
        RAISE EXCEPTION 'ADRES_GEREKLI: Adrese teslimat için geçerli alıcı adresi girilmelidir.';
    END IF;

    -- Veri tabanı fonksiyonlarıyla hesaplamalar
    v_desi := fn_desi_hesapla(p_en_cm, p_boy_cm, p_yukseklik_cm);
    v_baz_agirlik := fn_baz_agirlik(v_desi, p_gercek_agirlik_kg);
    v_agirlik_tipi := CASE WHEN v_desi >= p_gercek_agirlik_kg THEN 'DESI' ELSE 'GERCEK' END;
    v_mesafe_km := fn_sube_mesafe_getir(p_cikis_sube_id, p_varis_sube_id);
    v_temel_ucret := fn_ucret_hesapla(v_baz_agirlik, v_mesafe_km);

    IF v_oncelik = 'HIZLI' THEN
        v_ara_tutar := ROUND(v_temel_ucret * 1.35, 2);
    ELSE
        v_ara_tutar := v_temel_ucret;
    END IF;

    v_tahmini_teslim := fn_tahmini_teslim(v_mesafe_km, v_oncelik);

    -- Sigorta hesabı
    IF COALESCE(p_sigorta_secildi, FALSE) THEN
        IF COALESCE(p_beyan_edilen_deger, 0) < 1000.00 THEN
            RAISE EXCEPTION 'SIGORTA_ESIK_HATASI: Kargo sigortası 1.000 TL ve üzeri beyan edilen paket değerleri için düzenlenir.';
        END IF;
        v_sigorta_bedeli := fn_sigorta_bedeli(p_beyan_edilen_deger);
    END IF;

    -- Kupon doğrulama ve satır kilidi (eş zamanlı çifte kullanımı engeller)
    IF p_kupon_kodu IS NOT NULL AND BTRIM(p_kupon_kodu) <> '' THEN
        SELECT k.kupon_id, k.kullanici_id, k.indirim_orani, k.kullanildi_mi, k.son_kullanma
          INTO v_kupon
          FROM kupon k
         WHERE UPPER(k.kod) = UPPER(BTRIM(p_kupon_kodu))
           FOR UPDATE;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'KUPON_GECERSIZ: Girilen indirim kuponu bulunamadı.';
        END IF;

        IF v_kupon.kullanici_id <> p_gonderen_id THEN
            RAISE EXCEPTION 'KUPON_YETKISIZ: Bu indirim kuponu hesabınıza tanımlı değildir.';
        END IF;

        IF v_kupon.kullanildi_mi THEN
            RAISE EXCEPTION 'KUPON_KULLANILMIS: Bu indirim kuponu daha önce kullanılmıştır.';
        END IF;

        IF v_kupon.son_kullanma < CURRENT_TIMESTAMP THEN
            RAISE EXCEPTION 'KUPON_SURESI_DOLDU: Bu indirim kuponunun son kullanım tarihi geçmiştir.';
        END IF;

        v_kupon_id := v_kupon.kupon_id;
        v_indirim_tutari := ROUND(v_ara_tutar * (v_kupon.indirim_orani / 100.0), 2);
    END IF;

    p_toplam_tutar := GREATEST(0.00, ROUND(v_ara_tutar - v_indirim_tutari + v_sigorta_bedeli, 2));
    p_takip_no := fn_takip_no_uret();

    -- İlk hareket kaydı için oturum açıklaması (trg_hareket_yaz tarafından kullanılır)
    PERFORM set_config('app.hareket_aciklama', 'Gönderi kaydı oluşturuldu ve işleme alındı.', TRUE);
    PERFORM set_config('app.hareket_sube_id', p_cikis_sube_id::TEXT, TRUE);

    -- Gönderi kaydı (ilk hareket trg_hareket_yaz ile otomatik yazılır)
    INSERT INTO gonderi (
        takip_no, gonderen_id, alici_ad, alici_telefon, alici_email,
        alici_adres_id, cikis_sube_id, varis_sube_id, kurye_id,
        en_cm, boy_cm, yukseklik_cm, gercek_agirlik_kg, desi,
        icerik_aciklama, teslimat_notu, oncelik, ucret, mesafe_km,
        tahmini_teslim_tarihi, durum, teslim_tipi, dolap_id
    ) VALUES (
        p_takip_no, p_gonderen_id, BTRIM(p_alici_ad), BTRIM(p_alici_telefon), NULLIF(BTRIM(COALESCE(p_alici_email, '')), ''),
        p_alici_adres_id, p_cikis_sube_id, p_varis_sube_id, NULL,
        p_en_cm, p_boy_cm, p_yukseklik_cm, p_gercek_agirlik_kg, v_desi,
        BTRIM(p_icerik_aciklama), NULLIF(BTRIM(COALESCE(p_teslimat_notu, '')), ''), v_oncelik,
        p_toplam_tutar, v_mesafe_km, v_tahmini_teslim, 'HAZIRLANDI',
        v_teslim_tipi, CASE WHEN v_teslim_tipi = 'DOLAP' THEN p_dolap_id ELSE NULL END
    )
    RETURNING gonderi_id INTO p_gonderi_id;

    -- Otomatik fatura kaydı
    INSERT INTO fatura (
        gonderi_id, hesaplanan_desi, kullanilan_agirlik_tipi, mesafe_km,
        ara_tutar, indirim_tutari, sigorta_bedeli, toplam_tutar
    ) VALUES (
        p_gonderi_id, v_desi, v_agirlik_tipi, v_mesafe_km,
        v_ara_tutar, v_indirim_tutari, v_sigorta_bedeli, p_toplam_tutar
    );

    -- Kupon kullanıldı olarak işaretle
    IF v_kupon_id IS NOT NULL THEN
        UPDATE kupon
           SET kullanildi_mi = TRUE,
               kullanilan_gonderi_id = p_gonderi_id
         WHERE kupon_id = v_kupon_id;
    END IF;

    -- Sigorta kaydı
    IF COALESCE(p_sigorta_secildi, FALSE) AND v_sigorta_bedeli > 0 THEN
        INSERT INTO sigorta (gonderi_id, beyan_edilen_deger, sigorta_bedeli)
        VALUES (p_gonderi_id, p_beyan_edilen_deger, v_sigorta_bedeli);
    END IF;

    -- Akıllı kargo dolabı rezervasyonu (trg_dolap_kapasite_kontrol kapasite, ölçü ve PIN üretir)
    IF v_teslim_tipi = 'DOLAP' THEN
        v_goz_boyutu := fn_goz_boyutu_belirle(v_desi);

        INSERT INTO dolap_teslim (gonderi_id, dolap_id, goz_boyutu, durum, pin_kodu, pin_son_kullanma)
        VALUES (p_gonderi_id, p_dolap_id, v_goz_boyutu, 'REZERVE', '', CURRENT_TIMESTAMP + INTERVAL '72 hours');

        -- İlk üretim anında geçici oturum değişkeninden tek seferlik düz PIN'i döndür
        p_dolap_pin := NULLIF(current_setting('app.son_dolap_pin', TRUE), '');
        PERFORM set_config('app.son_dolap_pin', '', TRUE);
    END IF;

    -- Otomatik kurye ataması
    CALL sp_kurye_ata(p_gonderi_id, NULL, p_atanan_kurye_id, v_atama_aciklama);
END;
$$;

-- 3. sp_durum_guncelle: Gönderi durumunu kurallı şekilde günceller.
-- Geçiş doğrulaması (trg_durum_gecis_kontrol), hareket yazımı (trg_hareket_yaz),
-- kurye yük güncellemesi (trg_kurye_kapasite), teslim tarihi (trg_teslim_tarihi),
-- SLA kontrolü (trg_sla_kontrol) ve hasar tazminatı (trg_hasar_tazminat) trigger'larla atomik çalışır.
CREATE OR REPLACE PROCEDURE sp_durum_guncelle(
    IN p_gonderi_id BIGINT,
    IN p_yeni_durum VARCHAR,
    IN p_sube_id    BIGINT DEFAULT NULL,
    IN p_aciklama   VARCHAR DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_gonderi RECORD;
    v_durum   VARCHAR(20);
BEGIN
    v_durum := UPPER(BTRIM(p_yeni_durum));

    SELECT g.gonderi_id, g.durum, g.teslim_tipi, g.cikis_sube_id, g.varis_sube_id
      INTO v_gonderi
      FROM gonderi g
     WHERE g.gonderi_id = p_gonderi_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GONDERI_BULUNAMADI: Belirtilen gönderi bulunamadı.';
    END IF;

    -- Hareket açıklaması ve şube bilgisini trg_hareket_yaz için yerel oturumda ayarla
    PERFORM set_config('app.hareket_aciklama', COALESCE(NULLIF(BTRIM(p_aciklama), ''), ''), TRUE);
    IF p_sube_id IS NOT NULL THEN
        PERFORM set_config('app.hareket_sube_id', p_sube_id::TEXT, TRUE);
    ELSE
        PERFORM set_config('app.hareket_sube_id',
            CASE WHEN v_durum IN ('HAZIRLANDI', 'SUBEDE') THEN v_gonderi.cikis_sube_id::TEXT
                 ELSE v_gonderi.varis_sube_id::TEXT END, TRUE);
    END IF;

    UPDATE gonderi
       SET durum = v_durum
     WHERE gonderi_id = p_gonderi_id;

    -- Dolap teslimatında gönderi iade edilirse ve dolap rezervasyonu/yerleşimi varsa boşalt
    IF v_gonderi.teslim_tipi = 'DOLAP' AND v_durum = 'IADE' THEN
        UPDATE dolap_teslim
           SET durum = 'IADE_BOSALTILDI'
         WHERE gonderi_id = p_gonderi_id
           AND durum IN ('REZERVE', 'YERLESTIRILDI', 'SURESI_DOLDU');
    END IF;
END;
$$;

-- 4. sp_gonderi_iptal: Yalnızca HAZIRLANDI durumundaki gönderiyi iptal eder.
-- Kurye yükü trg_kurye_kapasite tarafından, dolap gözü trg_dolap_goz_serbest tarafından serbest bırakılır.
CREATE OR REPLACE PROCEDURE sp_gonderi_iptal(
    IN p_gonderi_id   BIGINT,
    IN p_iptal_nedeni VARCHAR DEFAULT 'Müşteri talebi ile iptal edildi.'
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_durum       VARCHAR(20);
    v_teslim_tipi VARCHAR(15);
    v_cikis_sube  BIGINT;
BEGIN
    SELECT durum, teslim_tipi, cikis_sube_id
      INTO v_durum, v_teslim_tipi, v_cikis_sube
      FROM gonderi
     WHERE gonderi_id = p_gonderi_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GONDERI_BULUNAMADI: İptal edilmek istenen gönderi bulunamadı.';
    END IF;

    IF v_durum <> 'HAZIRLANDI' THEN
        RAISE EXCEPTION 'IPTAL_GECERSIZ: Yalnızca hazırlanma aşamasındaki gönderiler iptal edilebilir. Mevcut durum: %', v_durum;
    END IF;

    PERFORM set_config('app.hareket_aciklama', COALESCE(NULLIF(BTRIM(p_iptal_nedeni), ''), 'Gönderi iptal edildi.'), TRUE);
    PERFORM set_config('app.hareket_sube_id', v_cikis_sube::TEXT, TRUE);

    UPDATE gonderi
       SET durum = 'IPTAL'
     WHERE gonderi_id = p_gonderi_id;

    IF v_teslim_tipi = 'DOLAP' THEN
        UPDATE dolap_teslim
           SET durum = 'IPTAL'
         WHERE gonderi_id = p_gonderi_id
           AND durum IN ('REZERVE', 'SURESI_DOLDU');
    END IF;
END;
$$;

-- Yardımcı Procedure: sp_dolaba_yerlestir (Kurye paketi fiziksel olarak dolaba koyduğunda)
CREATE OR REPLACE PROCEDURE sp_dolaba_yerlestir(
    IN p_gonderi_id BIGINT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_dt RECORD;
    v_g_durum VARCHAR(20);
BEGIN
    SELECT durum INTO v_g_durum FROM gonderi WHERE gonderi_id = p_gonderi_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'GONDERI_BULUNAMADI: Gönderi bulunamadı.';
    END IF;

    IF v_g_durum <> 'DAGITIMDA' THEN
        RAISE EXCEPTION 'DOLAP_YERLESTIRME_HATASI: Paket yalnızca dağıtım aşamasında akıllı kargo dolabına yerleştirilebilir.';
    END IF;

    SELECT teslim_id, durum INTO v_dt
      FROM dolap_teslim
     WHERE gonderi_id = p_gonderi_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'DOLAP_KAYDI_YOK: Bu gönderi için kargo dolabı rezervasyonu bulunmamaktadır.';
    END IF;

    IF v_dt.durum <> 'REZERVE' THEN
        RAISE EXCEPTION 'DOLAP_DURUM_HATASI: Paket zaten dolaba yerleştirilmiş veya işlem tamamlanmıştır.';
    END IF;

    UPDATE dolap_teslim
       SET durum = 'YERLESTIRILDI',
           yerlestirme_zamani = CURRENT_TIMESTAMP,
           pin_son_kullanma = GREATEST(pin_son_kullanma, CURRENT_TIMESTAMP + INTERVAL '72 hours')
     WHERE teslim_id = v_dt.teslim_id;
END;
$$;

-- 5. sp_dolaptan_teslim_al: Hash'li PIN doğrulaması yapar; doğru ve geçerliyse gönderiyi teslim eder.
CREATE OR REPLACE PROCEDURE sp_dolaptan_teslim_al(
    IN p_gonderi_id BIGINT,
    IN p_pin        VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_dt RECORD;
    v_varis_sube BIGINT;
    v_gonderi_durum VARCHAR(20);
BEGIN
    IF p_pin IS NULL OR p_pin !~ '^[0-9]{6}$' THEN
        RAISE EXCEPTION 'PIN_FORMAT_HATASI: Lütfen 6 haneli sayısal teslim alma PIN kodunu giriniz.';
    END IF;

    SELECT dt.teslim_id, dt.dolap_id, dt.goz_boyutu, dt.durum, dt.pin_kodu,
           dt.pin_son_kullanma, dt.alindi_mi, dt.hatali_deneme_sayisi,
           g.varis_sube_id, g.durum AS gonderi_durum
      INTO v_dt
      FROM dolap_teslim dt
      JOIN gonderi g ON g.gonderi_id = dt.gonderi_id
     WHERE dt.gonderi_id = p_gonderi_id
       FOR UPDATE OF dt, g;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'DOLAP_KAYDI_YOK: Bu gönderi için akıllı kargo dolabı teslimat kaydı bulunamadı.';
    END IF;

    IF v_dt.alindi_mi OR v_dt.durum = 'TESLIM_ALINDI' THEN
        RAISE EXCEPTION 'PIN_KULLANILMIS: Bu teslim alma PIN kodu daha önce kullanılmıştır.';
    END IF;

    IF v_dt.durum = 'REZERVE' THEN
        RAISE EXCEPTION 'PAKET_DOLAPTA_DEGIL: Gönderiniz henüz akıllı kargo dolabına yerleştirilmemiştir.';
    END IF;

    IF v_dt.durum IN ('IPTAL', 'IADE_BOSALTILDI') THEN
        RAISE EXCEPTION 'DOLAP_ISLEM_KAPALI: Bu dolap teslimatı iptal veya iade nedeniyle kapatılmıştır.';
    END IF;

    IF v_dt.hatali_deneme_sayisi >= 5 THEN
        RAISE EXCEPTION 'PIN_DENEME_ASIMI: Maksimum hatalı PIN deneme sayısına ulaşıldı. Lütfen yeni PIN oluşturunuz.';
    END IF;

    IF v_dt.durum = 'SURESI_DOLDU' OR v_dt.pin_son_kullanma < CURRENT_TIMESTAMP THEN
        RAISE EXCEPTION 'PIN_SURESI_DOLDU: Teslim alma PIN kodunun geçerlilik süresi dolmuştur. Lütfen yeni PIN oluşturunuz.';
    END IF;

    IF v_dt.pin_kodu <> crypt(p_pin, v_dt.pin_kodu) THEN
        RAISE EXCEPTION 'PIN_HATALI: Girilen teslim alma PIN kodu hatalıdır.';
    END IF;

    IF v_dt.gonderi_durum <> 'DAGITIMDA' THEN
        RAISE EXCEPTION 'DURUM_UYUMSUZ: Gönderi dolaptan teslim alınabilmesi için dağıtımda olmalıdır.';
    END IF;

    -- Dolap teslimini tamamla (trg_dolap_goz_serbest göz kapasitesini serbest bırakır)
    UPDATE dolap_teslim
       SET alindi_mi = TRUE,
           durum = 'TESLIM_ALINDI',
           teslim_alma_zamani = CURRENT_TIMESTAMP
     WHERE teslim_id = v_dt.teslim_id;

    -- Gönderiyi TESLIM_EDILDI durumuna çek
    PERFORM set_config('app.hareket_aciklama', 'Akıllı kargo dolabından PIN doğrulaması ile teslim alındı.', TRUE);
    PERFORM set_config('app.hareket_sube_id', v_dt.varis_sube_id::TEXT, TRUE);

    UPDATE gonderi
       SET durum = 'TESLIM_EDILDI'
     WHERE gonderi_id = p_gonderi_id;
END;
$$;

-- Yardımcı Procedure: sp_dolap_pin_yenile (Eski hash'i okumadan yeni güvenli 6 haneli PIN üretir)
CREATE OR REPLACE PROCEDURE sp_dolap_pin_yenile(
    IN  p_gonderi_id BIGINT,
    OUT p_yeni_pin   VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_dt RECORD;
    v_pin VARCHAR(6);
BEGIN
    SELECT teslim_id, durum, alindi_mi
      INTO v_dt
      FROM dolap_teslim
     WHERE gonderi_id = p_gonderi_id
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'DOLAP_KAYDI_YOK: Bu gönderi için kargo dolabı teslimat kaydı bulunamadı.';
    END IF;

    IF v_dt.alindi_mi OR v_dt.durum IN ('TESLIM_ALINDI', 'IPTAL', 'IADE_BOSALTILDI') THEN
        RAISE EXCEPTION 'PIN_YENILENEMEZ: Tamamlanmış veya kapatılmış dolap teslimatı için yeni PIN üretilemez.';
    END IF;

    -- Kriptografik güvenli 6 haneli rastgele PIN üret (100000 - 999999)
    v_pin := LPAD(((ABS(('x' || SUBSTRING(ENCODE(gen_random_bytes(4), 'hex') FROM 1 FOR 8))::BIT(32)::INT) % 900000) + 100000)::TEXT, 6, '0');

    UPDATE dolap_teslim
       SET pin_kodu = crypt(v_pin, gen_salt('bf', 8)),
           pin_son_kullanma = CURRENT_TIMESTAMP + INTERVAL '72 hours',
           hatali_deneme_sayisi = 0,
           durum = CASE WHEN durum = 'SURESI_DOLDU' AND yerlestirme_zamani IS NOT NULL THEN 'YERLESTIRILDI'
                        WHEN durum = 'SURESI_DOLDU' THEN 'REZERVE'
                        ELSE durum END
     WHERE teslim_id = v_dt.teslim_id;

    p_yeni_pin := v_pin;
END;
$$;

-- Yardımcı Procedure: sp_suresi_dolan_pinleri_isle (Spring Scheduler tarafından periyodik çağrılır)
-- Fiziksel paket dolaptaysa gözü boşaltmaz, yalnızca PIN durumunu SURESI_DOLDU olarak işaretler.
CREATE OR REPLACE PROCEDURE sp_suresi_dolan_pinleri_isle(
    OUT p_islenen_sayi INTEGER
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE dolap_teslim
       SET durum = 'SURESI_DOLDU'
     WHERE alindi_mi = FALSE
       AND durum IN ('REZERVE', 'YERLESTIRILDI')
       AND pin_son_kullanma < CURRENT_TIMESTAMP;

    GET DIAGNOSTICS p_islenen_sayi = ROW_COUNT;
END;
$$;

-- 6. sp_sube_rapor: Şubenin belirtilen tarih aralığındaki gönderi sayısı, teslim oranı ve gelirini döndürür.
CREATE OR REPLACE PROCEDURE sp_sube_rapor(
    IN  p_sube_id        BIGINT,
    IN  p_baslangic      TIMESTAMP,
    IN  p_bitis          TIMESTAMP,
    OUT p_toplam_gonderi BIGINT,
    OUT p_teslim_edilen  BIGINT,
    OUT p_teslim_orani   NUMERIC,
    OUT p_toplam_gelir   NUMERIC
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM sube WHERE sube_id = p_sube_id) THEN
        RAISE EXCEPTION 'SUBE_BULUNAMADI: Belirtilen şube bulunamadı.';
    END IF;

    SELECT
        COUNT(g.gonderi_id),
        COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI'),
        CASE
            WHEN COUNT(g.gonderi_id) = 0 THEN 0.00
            ELSE ROUND((COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI'))::NUMERIC * 100.0 / COUNT(g.gonderi_id), 2)
        END,
        COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00)
      INTO p_toplam_gonderi, p_teslim_edilen, p_teslim_orani, p_toplam_gelir
      FROM gonderi g
      LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
     WHERE (g.cikis_sube_id = p_sube_id OR g.varis_sube_id = p_sube_id)
       AND g.olusturma_tarihi >= COALESCE(p_baslangic, '1970-01-01'::TIMESTAMP)
       AND g.olusturma_tarihi <= COALESCE(p_bitis, CURRENT_TIMESTAMP + INTERVAL '1 day');
END;
$$;

-- 7. sp_kurye_performans: Kuryenin teslim sayısı, ortalama teslim süresi, gecikme ve puan özetini döndürür.
CREATE OR REPLACE PROCEDURE sp_kurye_performans(
    IN  p_kurye_id          BIGINT,
    OUT p_teslim_sayisi     BIGINT,
    OUT p_ort_teslim_saat   NUMERIC,
    OUT p_gecikme_sayisi    BIGINT,
    OUT p_performans_puani  NUMERIC,
    OUT p_ort_musteri_puani NUMERIC
)
LANGUAGE plpgsql
AS $$
BEGIN
    SELECT k.performans_puani
      INTO p_performans_puani
      FROM kurye k
     WHERE k.kurye_id = p_kurye_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'KURYE_BULUNAMADI: Belirtilen kurye bulunamadı.';
    END IF;

    SELECT
        COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI'),
        COALESCE(ROUND(AVG(EXTRACT(EPOCH FROM (g.teslim_tarihi - g.olusturma_tarihi)) / 3600.0)
                 FILTER (WHERE g.durum = 'TESLIM_EDILDI' AND g.teslim_tarihi IS NOT NULL), 2), 0.00)
      INTO p_teslim_sayisi, p_ort_teslim_saat
      FROM gonderi g
     WHERE g.kurye_id = p_kurye_id;

    SELECT COUNT(*)
      INTO p_gecikme_sayisi
      FROM gecikme_log gl
     WHERE gl.kurye_id = p_kurye_id;

    SELECT COALESCE(ROUND(AVG(d.puan)::NUMERIC, 2), 0.00)
      INTO p_ort_musteri_puani
      FROM degerlendirme d
     WHERE d.kurye_id = p_kurye_id;
END;
$$;
