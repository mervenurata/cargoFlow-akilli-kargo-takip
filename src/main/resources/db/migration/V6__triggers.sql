-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 06_triggers.sql : Veri Bütünlüğü ve İş Kuralları Trigger Tanımları (10 Trigger)
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. trg_durum_gecis_kontrol (BEFORE UPDATE ON gonderi)
-- Durum geçiş zincirini veri tabanı seviyesinde zorunlu kılar.
-- İzin verilen geçişler:
--   HAZIRLANDI -> SUBEDE, IPTAL
--   SUBEDE     -> YOLDA
--   YOLDA      -> DAGITIMDA, HASARLI
--   DAGITIMDA  -> TESLIM_EDILDI, HASARLI, IADE
--   HASARLI    -> IADE
-- Terminal durumlar (TESLIM_EDILDI, IPTAL, IADE) değiştirilemez.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_durum_gecis_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_gecerli BOOLEAN := FALSE;
BEGIN
    IF NEW.durum IS NOT DISTINCT FROM OLD.durum THEN
        RETURN NEW;
    END IF;

    IF OLD.durum IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') THEN
        RAISE EXCEPTION 'GECERSIZ_DURUM_GECISI: % durumundaki tamamlanmış bir gönderinin durumu değiştirilemez.', OLD.durum;
    END IF;

    v_gecerli := CASE
        WHEN OLD.durum = 'HAZIRLANDI' AND NEW.durum IN ('SUBEDE', 'IPTAL') THEN TRUE
        WHEN OLD.durum = 'SUBEDE'     AND NEW.durum IN ('YOLDA') THEN TRUE
        WHEN OLD.durum = 'YOLDA'      AND NEW.durum IN ('DAGITIMDA', 'HASARLI') THEN TRUE
        WHEN OLD.durum = 'DAGITIMDA'  AND NEW.durum IN ('TESLIM_EDILDI', 'HASARLI', 'IADE') THEN TRUE
        WHEN OLD.durum = 'HASARLI'    AND NEW.durum IN ('IADE') THEN TRUE
        ELSE FALSE
    END;

    IF NOT v_gecerli THEN
        RAISE EXCEPTION 'GECERSIZ_DURUM_GECISI: % durumundan % durumuna geçiş yapılamaz.', OLD.durum, NEW.durum;
    END IF;

    -- Kurye atanmadan dağıtıma çıkarılamaz
    IF NEW.durum = 'DAGITIMDA' AND NEW.kurye_id IS NULL THEN
        RAISE EXCEPTION 'KURYE_ATANMAMIS: Kurye atanmamış bir gönderi dağıtıma çıkarılamaz.';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_durum_gecis_kontrol
    BEFORE UPDATE OF durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_durum_gecis_kontrol();

-- ----------------------------------------------------------------------------
-- 2. trg_hareket_yaz (AFTER INSERT OR UPDATE OF durum ON gonderi)
-- Gönderi oluşturulduğunda ve her durum değişikliğinde gonderi_hareket yazar.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_hareket_yaz()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_aciklama VARCHAR(300);
    v_sube_txt TEXT;
    v_sube_id  BIGINT;
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.durum IS NOT DISTINCT FROM OLD.durum THEN
        RETURN NEW;
    END IF;

    v_aciklama := NULLIF(current_setting('app.hareket_aciklama', TRUE), '');
    v_sube_txt := NULLIF(current_setting('app.hareket_sube_id', TRUE), '');

    IF v_sube_txt IS NOT NULL AND v_sube_txt ~ '^[0-9]+$' THEN
        v_sube_id := v_sube_txt::BIGINT;
    ELSE
        v_sube_id := CASE
            WHEN NEW.durum IN ('HAZIRLANDI', 'SUBEDE', 'IPTAL') THEN NEW.cikis_sube_id
            ELSE NEW.varis_sube_id
        END;
    END IF;

    IF v_aciklama IS NULL THEN
        v_aciklama := CASE NEW.durum
            WHEN 'HAZIRLANDI'    THEN 'Gönderi kaydı oluşturuldu.'
            WHEN 'SUBEDE'        THEN 'Gönderi çıkış şubesine kabul edildi.'
            WHEN 'YOLDA'         THEN 'Gönderi transfer aracına yüklendi ve yola çıktı.'
            WHEN 'DAGITIMDA'     THEN 'Gönderi kurye tarafından dağıtıma çıkarıldı.'
            WHEN 'TESLIM_EDILDI' THEN 'Gönderi alıcıya başarıyla teslim edildi.'
            WHEN 'IPTAL'         THEN 'Gönderi iptal edildi.'
            WHEN 'HASARLI'       THEN 'Gönderi hasarlı olarak bildirildi.'
            WHEN 'IADE'          THEN 'Gönderi iade sürecine alındı.'
            ELSE 'Gönderi durumu güncellendi.'
        END;
    END IF;

    INSERT INTO gonderi_hareket (gonderi_id, eski_durum, yeni_durum, sube_id, aciklama)
    VALUES (
        NEW.gonderi_id,
        CASE WHEN TG_OP = 'INSERT' THEN NULL ELSE OLD.durum END,
        NEW.durum,
        v_sube_id,
        v_aciklama
    );

    -- Bir sonraki ifadeyi etkilememesi için oturum açıklamasını temizle
    PERFORM set_config('app.hareket_aciklama', '', TRUE);
    PERFORM set_config('app.hareket_sube_id', '', TRUE);

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_hareket_yaz
    AFTER INSERT OR UPDATE OF durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_hareket_yaz();

-- ----------------------------------------------------------------------------
-- 3. trg_kurye_kapasite (BEFORE INSERT OR UPDATE OF kurye_id, durum ON gonderi)
-- Kurye kapasitesini tek merkezden atomik olarak denetler ve mevcut_yuk sayacını yönetir.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_kurye_kapasite()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_eski_aktif BOOLEAN := FALSE;
    v_yeni_aktif BOOLEAN := FALSE;
    v_kurye      RECORD;
    v_k1         BIGINT;
    v_k2         BIGINT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_yeni_aktif := (NEW.kurye_id IS NOT NULL AND NEW.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE'));
        IF v_yeni_aktif THEN
            SELECT kurye_id, gunluk_kapasite, mevcut_yuk, aktif
              INTO v_kurye
              FROM kurye
             WHERE kurye_id = NEW.kurye_id
               FOR UPDATE;

            IF NOT FOUND OR NOT v_kurye.aktif THEN
                RAISE EXCEPTION 'KURYE_PASIF: Pasif veya geçersiz kuryeye gönderi atanamaz.';
            END IF;

            IF v_kurye.mevcut_yuk >= v_kurye.gunluk_kapasite THEN
                RAISE EXCEPTION 'KURYE_KAPASITE_DOLU: Kuryenin günlük teslimat kapasitesi dolu (%/%)',
                    v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite;
            END IF;

            UPDATE kurye SET mevcut_yuk = mevcut_yuk + 1 WHERE kurye_id = NEW.kurye_id;
        END IF;
        RETURN NEW;
    END IF;

    -- UPDATE işlemi
    v_eski_aktif := (OLD.kurye_id IS NOT NULL AND OLD.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE'));
    v_yeni_aktif := (NEW.kurye_id IS NOT NULL AND NEW.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE'));

    -- Durum 1: Aktif gönderinin kuryesi değiştirildi
    IF v_eski_aktif AND v_yeni_aktif AND OLD.kurye_id <> NEW.kurye_id THEN
        -- Deadlock önlemek için iki kuryeyi artan ID sırasıyla kilitle
        v_k1 := LEAST(OLD.kurye_id, NEW.kurye_id);
        v_k2 := GREATEST(OLD.kurye_id, NEW.kurye_id);
        PERFORM 1 FROM kurye WHERE kurye_id IN (v_k1, v_k2) ORDER BY kurye_id FOR UPDATE;

        SELECT kurye_id, gunluk_kapasite, mevcut_yuk, aktif
          INTO v_kurye
          FROM kurye
         WHERE kurye_id = NEW.kurye_id;

        IF NOT FOUND OR NOT v_kurye.aktif THEN
            RAISE EXCEPTION 'KURYE_PASIF: Pasif veya geçersiz kuryeye gönderi atanamaz.';
        END IF;

        IF v_kurye.mevcut_yuk >= v_kurye.gunluk_kapasite THEN
            RAISE EXCEPTION 'KURYE_KAPASITE_DOLU: Hedef kuryenin günlük teslimat kapasitesi dolu (%/%)',
                v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite;
        END IF;

        UPDATE kurye SET mevcut_yuk = GREATEST(0, mevcut_yuk - 1) WHERE kurye_id = OLD.kurye_id;
        UPDATE kurye SET mevcut_yuk = mevcut_yuk + 1 WHERE kurye_id = NEW.kurye_id;

    -- Durum 2: Gönderi yeni olarak bir kuryeye atandı
    ELSIF NOT v_eski_aktif AND v_yeni_aktif THEN
        SELECT kurye_id, gunluk_kapasite, mevcut_yuk, aktif
          INTO v_kurye
          FROM kurye
         WHERE kurye_id = NEW.kurye_id
           FOR UPDATE;

        IF NOT FOUND OR NOT v_kurye.aktif THEN
            RAISE EXCEPTION 'KURYE_PASIF: Pasif veya geçersiz kuryeye gönderi atanamaz.';
        END IF;

        IF v_kurye.mevcut_yuk >= v_kurye.gunluk_kapasite THEN
            RAISE EXCEPTION 'KURYE_KAPASITE_DOLU: Kuryenin günlük teslimat kapasitesi dolu (%/%)',
                v_kurye.mevcut_yuk, v_kurye.gunluk_kapasite;
        END IF;

        UPDATE kurye SET mevcut_yuk = mevcut_yuk + 1 WHERE kurye_id = NEW.kurye_id;

    -- Durum 3: Gönderi teslim edildi, iptal edildi, iade oldu veya kuryesi kaldırıldı
    ELSIF v_eski_aktif AND NOT v_yeni_aktif THEN
        PERFORM 1 FROM kurye WHERE kurye_id = OLD.kurye_id FOR UPDATE;
        UPDATE kurye SET mevcut_yuk = GREATEST(0, mevcut_yuk - 1) WHERE kurye_id = OLD.kurye_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_kurye_kapasite
    BEFORE INSERT OR UPDATE OF kurye_id, durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_kurye_kapasite();

-- ----------------------------------------------------------------------------
-- 4. trg_teslim_tarihi (BEFORE UPDATE OF durum ON gonderi)
-- Durum TESLIM_EDILDI olduğunda teslim_tarihi alanını otomatik doldurur.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_teslim_tarihi()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.durum = 'TESLIM_EDILDI' AND OLD.durum IS DISTINCT FROM 'TESLIM_EDILDI' THEN
        IF NEW.teslim_tarihi IS NULL THEN
            NEW.teslim_tarihi := CURRENT_TIMESTAMP;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_teslim_tarihi
    BEFORE UPDATE OF durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_teslim_tarihi();

-- ----------------------------------------------------------------------------
-- 5. trg_sla_kontrol (AFTER UPDATE OF durum ON gonderi)
-- Teslimat anında tahmini teslim tarihiyle gerçek teslim tarihini karşılaştırır.
-- Gecikme varsa gecikme_log yazar, kurye/şube puanını düşürür ve %15 kupon üretir.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_sla_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_gecikme_saat NUMERIC(8,2);
    v_kupon_kodu   VARCHAR(30);
    v_eklendi      BOOLEAN := FALSE;
BEGIN
    IF NEW.durum = 'TESLIM_EDILDI' AND OLD.durum IS DISTINCT FROM 'TESLIM_EDILDI' THEN
        IF NEW.teslim_tarihi > NEW.tahmini_teslim_tarihi THEN
            v_gecikme_saat := GREATEST(0.01, ROUND(EXTRACT(EPOCH FROM (NEW.teslim_tarihi - NEW.tahmini_teslim_tarihi)) / 3600.0, 2));

            -- Mükerrer gecikme kaydını önle
            INSERT INTO gecikme_log (gonderi_id, kurye_id, sube_id, gecikme_saat)
            VALUES (NEW.gonderi_id, NEW.kurye_id, NEW.varis_sube_id, v_gecikme_saat)
            ON CONFLICT (gonderi_id) DO NOTHING;

            GET DIAGNOSTICS v_eklendi = ROW_COUNT;

            IF v_eklendi THEN
                -- Kurye ve şube performans puanı güncellemesi
                IF NEW.kurye_id IS NOT NULL THEN
                    UPDATE kurye
                       SET performans_puani = GREATEST(0.00, performans_puani - 3.00)
                     WHERE kurye_id = NEW.kurye_id;
                END IF;

                UPDATE sube
                   SET performans_puani = GREATEST(0.00, performans_puani - 2.00)
                 WHERE sube_id = NEW.varis_sube_id;

                -- Müşteriye otomatik %15 indirim kuponu (aynı gönderi için tek kupon garantisi)
                v_kupon_kodu := 'GCK15-' || UPPER(SUBSTRING(ENCODE(gen_random_bytes(3), 'hex') FROM 1 FOR 6));

                INSERT INTO kupon (
                    kullanici_id, kaynak_gonderi_id, kod, indirim_orani,
                    kullanildi_mi, son_kullanma, olusturma_nedeni
                ) VALUES (
                    NEW.gonderen_id,
                    NEW.gonderi_id,
                    v_kupon_kodu,
                    15.00,
                    FALSE,
                    CURRENT_TIMESTAMP + INTERVAL '60 days',
                    FORMAT('Önceki gönderinizde (%s) yaşanan gecikme nedeniyle %%15 indirim kuponunuz bulunmaktadır.', NEW.takip_no)
                )
                ON CONFLICT (kaynak_gonderi_id) DO NOTHING;
            END IF;
        ELSE
            -- Zamanında teslimat ödülü
            IF NEW.kurye_id IS NOT NULL THEN
                UPDATE kurye
                   SET performans_puani = LEAST(100.00, performans_puani + 0.50)
                 WHERE kurye_id = NEW.kurye_id;
            END IF;

            UPDATE sube
               SET performans_puani = LEAST(100.00, performans_puani + 0.25)
             WHERE sube_id = NEW.varis_sube_id;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_sla_kontrol
    AFTER UPDATE OF durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_sla_kontrol();

-- ----------------------------------------------------------------------------
-- 6. trg_dolap_kapasite_kontrol (BEFORE INSERT ON dolap_teslim)
-- Dolap aktiflik, konum uyumu, fiziksel ölçü, boş göz kapasitesini denetler;
-- fiziksel gözü rezerve eder, sayacı düşürür ve 6 haneli PIN üretip hash'ler.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_dolap_kapasite_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_kapasite   RECORD;
    v_dolap      RECORD;
    v_gonderi    RECORD;
    v_goz_id     BIGINT;
    v_pin        VARCHAR(6);
BEGIN
    SELECT d.dolap_id, d.aktif, d.sube_id, d.dolap_adi
      INTO v_dolap
      FROM dolap d
     WHERE d.dolap_id = NEW.dolap_id;

    IF NOT FOUND OR NOT v_dolap.aktif THEN
        RAISE EXCEPTION 'DOLAP_PASIF: Seçilen kargo dolabı şu anda hizmet dışı.';
    END IF;

    SELECT g.en_cm, g.boy_cm, g.yukseklik_cm, g.varis_sube_id
      INTO v_gonderi
      FROM gonderi g
     WHERE g.gonderi_id = NEW.gonderi_id;

    IF v_gonderi.varis_sube_id <> v_dolap.sube_id THEN
        RAISE EXCEPTION 'DOLAP_KONUM_UYUMSUZ: Seçilen kargo dolabı varış şubesinin hizmet bölgesinde değildir.';
    END IF;

    -- Kapasite satırını kilitle (eş zamanlı dolap kapasitesi aşımını önler)
    SELECT dolap_id, goz_boyutu, toplam_goz, bos_goz, maks_en_cm, maks_boy_cm, maks_yukseklik_cm
      INTO v_kapasite
      FROM dolap_goz_kapasite
     WHERE dolap_id = NEW.dolap_id
       AND goz_boyutu = NEW.goz_boyutu
       FOR UPDATE;

    IF NOT FOUND OR v_kapasite.bos_goz <= 0 THEN
        RAISE EXCEPTION 'DOLAP_KAPASITE_DOLU: Seçtiğiniz kargo dolabında % boyutunda yeterli boş göz bulunmamaktadır.', NEW.goz_boyutu;
    END IF;

    -- Fiziksel ölçü sığma kontrolü
    IF v_gonderi.en_cm > v_kapasite.maks_en_cm
       OR v_gonderi.boy_cm > v_kapasite.maks_boy_cm
       OR v_gonderi.yukseklik_cm > v_kapasite.maks_yukseklik_cm THEN
        RAISE EXCEPTION 'DOLAP_OLCU_ASIMI: Paket boyutları seçilen dolap gözünün maksimum ölçülerini (%x%x% cm) aşmaktadır.',
            v_kapasite.maks_en_cm, v_kapasite.maks_boy_cm, v_kapasite.maks_yukseklik_cm;
    END IF;

    -- Boş fiziksel göz tahsisi
    SELECT goz_id
      INTO v_goz_id
      FROM dolap_goz
     WHERE dolap_id = NEW.dolap_id
       AND goz_boyutu = NEW.goz_boyutu
       AND durum = 'BOS'
     ORDER BY goz_id ASC
       FOR UPDATE SKIP LOCKED
     LIMIT 1;

    IF v_goz_id IS NULL THEN
        RAISE EXCEPTION 'DOLAP_KAPASITE_DOLU: Seçtiğiniz kargo dolabında kullanılabilir boş göz bulunmamaktadır.';
    END IF;

    NEW.goz_id := v_goz_id;

    UPDATE dolap_goz
       SET durum = CASE WHEN NEW.durum = 'YERLESTIRILDI' THEN 'DOLU' ELSE 'REZERVE' END
     WHERE goz_id = v_goz_id;

    UPDATE dolap_goz_kapasite
       SET bos_goz = bos_goz - 1
     WHERE dolap_id = NEW.dolap_id
       AND goz_boyutu = NEW.goz_boyutu;

    -- PIN üretimi ve hash'lenmesi (zaten BCrypt hash verilmişse koru)
    IF NEW.pin_kodu IS NULL OR BTRIM(NEW.pin_kodu) = '' THEN
        v_pin := LPAD(((ABS(('x' || SUBSTRING(ENCODE(gen_random_bytes(4), 'hex') FROM 1 FOR 8))::BIT(32)::INT) % 900000) + 100000)::TEXT, 6, '0');
        PERFORM set_config('app.son_dolap_pin', v_pin, TRUE);
        NEW.pin_kodu := crypt(v_pin, gen_salt('bf', 8));
    ELSIF LEFT(NEW.pin_kodu, 3) <> '$2a' AND LEFT(NEW.pin_kodu, 3) <> '$2b' THEN
        -- Düz metin girildiyse dahi veri tabanında düz saklama, hash'le
        NEW.pin_kodu := crypt(NEW.pin_kodu, gen_salt('bf', 8));
    END IF;

    IF NEW.pin_son_kullanma IS NULL THEN
        NEW.pin_son_kullanma := CURRENT_TIMESTAMP + INTERVAL '72 hours';
    END IF;

    NEW.goz_serbest_mi := FALSE;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_dolap_kapasite_kontrol
    BEFORE INSERT ON dolap_teslim
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_dolap_kapasite_kontrol();

-- ----------------------------------------------------------------------------
-- 7. trg_dolap_goz_serbest (AFTER UPDATE ON dolap_teslim)
-- Paket teslim alındığında, rezervasyon iptal edildiğinde veya iade boşaltıldığında
-- boş göz sayısını artırır. Fiziksel paket dolaptayken yalnızca PIN süresi dolduğu
-- için gözü boş olarak işaretlemez.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_dolap_goz_serbest()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_serbest_birak BOOLEAN := FALSE;
BEGIN
    -- Paket dolaba yerleştirildiğinde fiziksel gözü DOLU yap
    IF OLD.durum = 'REZERVE' AND NEW.durum = 'YERLESTIRILDI' AND NEW.goz_id IS NOT NULL THEN
        UPDATE dolap_goz SET durum = 'DOLU' WHERE goz_id = NEW.goz_id;
        RETURN NEW;
    END IF;

    -- Zaten serbest bırakılmışsa mükerrer artışı engelle
    IF OLD.goz_serbest_mi = TRUE THEN
        RETURN NEW;
    END IF;

    -- Serbest bırakma koşulları:
    -- 1) Müşteri paketi teslim aldı (TESLIM_ALINDI / alindi_mi = TRUE)
    -- 2) Rezervasyon iptal edildi (IPTAL)
    -- 3) Kurye paketi iade ederek gözü fiziksel olarak boşalttı (IADE_BOSALTILDI)
    -- 4) Henüz dolaba fiziksel olarak yerleştirilmemiş rezervasyonun süresi doldu
    IF NEW.durum IN ('TESLIM_ALINDI', 'IPTAL', 'IADE_BOSALTILDI')
       OR (NEW.alindi_mi = TRUE AND OLD.alindi_mi = FALSE)
       OR (NEW.durum = 'SURESI_DOLDU' AND OLD.durum = 'REZERVE' AND NEW.yerlestirme_zamani IS NULL) THEN
        v_serbest_birak := TRUE;
    END IF;

    IF v_serbest_birak THEN
        UPDATE dolap_goz_kapasite
           SET bos_goz = LEAST(toplam_goz, bos_goz + 1)
         WHERE dolap_id = NEW.dolap_id
           AND goz_boyutu = NEW.goz_boyutu;

        IF NEW.goz_id IS NOT NULL THEN
            UPDATE dolap_goz SET durum = 'BOS' WHERE goz_id = NEW.goz_id;
        END IF;

        UPDATE dolap_teslim
           SET goz_serbest_mi = TRUE
         WHERE teslim_id = NEW.teslim_id
           AND goz_serbest_mi = FALSE;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_dolap_goz_serbest
    AFTER UPDATE OF durum, alindi_mi ON dolap_teslim
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_dolap_goz_serbest();

-- ----------------------------------------------------------------------------
-- 8. trg_hasar_tazminat (AFTER UPDATE OF durum ON gonderi)
-- Sigortalı gönderi HASARLI durumuna geçtiğinde otomatik tazminat talebi açar.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_hasar_tazminat()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_sigorta RECORD;
BEGIN
    IF NEW.durum = 'HASARLI' AND OLD.durum IS DISTINCT FROM 'HASARLI' THEN
        SELECT sigorta_id, beyan_edilen_deger
          INTO v_sigorta
          FROM sigorta
         WHERE gonderi_id = NEW.gonderi_id;

        IF FOUND THEN
            INSERT INTO tazminat_talebi (
                gonderi_id, sigorta_id, talep_tutari, durum, aciklama
            ) VALUES (
                NEW.gonderi_id,
                v_sigorta.sigorta_id,
                v_sigorta.beyan_edilen_deger,
                'BEKLEMEDE',
                FORMAT('%s takip numaralı sigortalı gönderinin hasarlı bildirilmesi üzerine tazminat talebi otomatik oluşturuldu.', NEW.takip_no)
            )
            ON CONFLICT (gonderi_id) DO NOTHING;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_hasar_tazminat
    AFTER UPDATE OF durum ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_hasar_tazminat();

-- ----------------------------------------------------------------------------
-- 9. trg_degerlendirme_kontrol (BEFORE INSERT ON degerlendirme)
-- Yalnızca teslim edilmiş, kuryesi olan ve müşterinin kendi gönderisini değerlendirmesine izin verir.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_degerlendirme_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_gonderi RECORD;
BEGIN
    SELECT gonderi_id, durum, gonderen_id, kurye_id
      INTO v_gonderi
      FROM gonderi
     WHERE gonderi_id = NEW.gonderi_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GONDERI_BULUNAMADI: Değerlendirilmek istenen gönderi bulunamadı.';
    END IF;

    IF v_gonderi.durum <> 'TESLIM_EDILDI' THEN
        RAISE EXCEPTION 'DEGERLENDIRME_DURUM_HATASI: Yalnızca teslim edilmiş gönderiler için kurye değerlendirmesi yapılabilir.';
    END IF;

    IF v_gonderi.kurye_id IS NULL THEN
        RAISE EXCEPTION 'DEGERLENDIRME_KURYE_YOK: Bu gönderiye atanmış bir kurye kaydı bulunmamaktadır.';
    END IF;

    IF v_gonderi.gonderen_id <> NEW.musteri_id THEN
        RAISE EXCEPTION 'DEGERLENDIRME_YETKISIZ: Yalnızca kendi gönderinizin kuryesini değerlendirebilirsiniz.';
    END IF;

    IF v_gonderi.kurye_id <> NEW.kurye_id THEN
        NEW.kurye_id := v_gonderi.kurye_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_degerlendirme_kontrol
    BEFORE INSERT ON degerlendirme
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_degerlendirme_kontrol();

-- ----------------------------------------------------------------------------
-- 10. trg_audit_log (AFTER INSERT/UPDATE/DELETE ON gonderi, kurye, sube)
-- Önemli operasyonel kayıt değişikliklerini hassas veri içermeden islem_log tablosuna yazar.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_audit_log()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_kayit_id  BIGINT;
    v_eski      JSONB := NULL;
    v_yeni      JSONB := NULL;
    v_aktor     VARCHAR(120);
    v_ozet      VARCHAR(300);
BEGIN
    v_aktor := COALESCE(NULLIF(current_setting('app.current_user', TRUE), ''), CURRENT_USER);

    IF TG_TABLE_NAME = 'gonderi' THEN
        v_kayit_id := COALESCE(NEW.gonderi_id, OLD.gonderi_id);
        IF TG_OP IN ('UPDATE', 'DELETE') THEN
            v_eski := jsonb_build_object(
                'takip_no', OLD.takip_no, 'durum', OLD.durum,
                'kurye_id', OLD.kurye_id, 'ucret', OLD.ucret, 'teslim_tipi', OLD.teslim_tipi
            );
        END IF;
        IF TG_OP IN ('INSERT', 'UPDATE') THEN
            v_yeni := jsonb_build_object(
                'takip_no', NEW.takip_no, 'durum', NEW.durum,
                'kurye_id', NEW.kurye_id, 'ucret', NEW.ucret, 'teslim_tipi', NEW.teslim_tipi
            );
        END IF;
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('%s numaralı yeni gönderi oluşturuldu.', NEW.takip_no)
            WHEN 'UPDATE' THEN
                CASE
                    WHEN OLD.durum IS DISTINCT FROM NEW.durum THEN
                        FORMAT('%s numaralı gönderinin durumu %s -> %s olarak güncellendi.', NEW.takip_no, OLD.durum, NEW.durum)
                    WHEN OLD.kurye_id IS DISTINCT FROM NEW.kurye_id THEN
                        FORMAT('%s numaralı gönderinin kurye ataması güncellendi.', NEW.takip_no)
                    ELSE FORMAT('%s numaralı gönderi bilgileri güncellendi.', NEW.takip_no)
                END
            ELSE FORMAT('%s numaralı gönderi kaydı silindi.', OLD.takip_no)
        END;

    ELSIF TG_TABLE_NAME = 'kurye' THEN
        v_kayit_id := COALESCE(NEW.kurye_id, OLD.kurye_id);
        IF TG_OP IN ('UPDATE', 'DELETE') THEN
            v_eski := jsonb_build_object(
                'sube_id', OLD.sube_id, 'bolge_id', OLD.bolge_id,
                'gunluk_kapasite', OLD.gunluk_kapasite, 'mevcut_yuk', OLD.mevcut_yuk,
                'performans_puani', OLD.performans_puani, 'aktif', OLD.aktif
            );
        END IF;
        IF TG_OP IN ('INSERT', 'UPDATE') THEN
            v_yeni := jsonb_build_object(
                'sube_id', NEW.sube_id, 'bolge_id', NEW.bolge_id,
                'gunluk_kapasite', NEW.gunluk_kapasite, 'mevcut_yuk', NEW.mevcut_yuk,
                'performans_puani', NEW.performans_puani, 'aktif', NEW.aktif
            );
        END IF;
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('Yeni kurye kaydı eklendi (#%s).', NEW.kurye_id)
            WHEN 'UPDATE' THEN FORMAT('Kurye kaydı güncellendi (#%s, yük: %s/%s, puan: %s).',
                                      NEW.kurye_id, NEW.mevcut_yuk, NEW.gunluk_kapasite, NEW.performans_puani)
            ELSE FORMAT('Kurye kaydı silindi (#%s).', OLD.kurye_id)
        END;

    ELSIF TG_TABLE_NAME = 'sube' THEN
        v_kayit_id := COALESCE(NEW.sube_id, OLD.sube_id);
        IF TG_OP IN ('UPDATE', 'DELETE') THEN
            v_eski := jsonb_build_object(
                'sube_adi', OLD.sube_adi, 'bolge_id', OLD.bolge_id,
                'performans_puani', OLD.performans_puani, 'aktif', OLD.aktif
            );
        END IF;
        IF TG_OP IN ('INSERT', 'UPDATE') THEN
            v_yeni := jsonb_build_object(
                'sube_adi', NEW.sube_adi, 'bolge_id', NEW.bolge_id,
                'performans_puani', NEW.performans_puani, 'aktif', NEW.aktif
            );
        END IF;
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('%s şubesi sisteme eklendi.', NEW.sube_adi)
            WHEN 'UPDATE' THEN FORMAT('%s şube bilgileri güncellendi (puan: %s).', NEW.sube_adi, NEW.performans_puani)
            ELSE FORMAT('%s şubesi silindi.', OLD.sube_adi)
        END;
    END IF;

    INSERT INTO islem_log (tablo_adi, islem_tipi, kayit_id, eski_deger, yeni_deger, ozet_aciklama, kullanici)
    VALUES (TG_TABLE_NAME, TG_OP, v_kayit_id, v_eski, v_yeni, v_ozet, v_aktor);

    RETURN COALESCE(NEW, OLD);
END;
$$;

CREATE TRIGGER trg_audit_log_gonderi
    AFTER INSERT OR UPDATE OR DELETE ON gonderi
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_audit_log();

CREATE TRIGGER trg_audit_log_kurye
    AFTER INSERT OR UPDATE OR DELETE ON kurye
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_audit_log();

CREATE TRIGGER trg_audit_log_sube
    AFTER INSERT OR UPDATE OR DELETE ON sube
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_audit_log();

-- ----------------------------------------------------------------------------
-- Ek Koruma Trigger'ı: Geçmiş kayıtların (hareket, fatura, işlem logu) yanlışlıkla silinmesini engeller
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_gecmis_koruma()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'GECMIS_SILINEMEZ: Tarihsel işlem ve fatura kayıtları sistem bütünlüğü gereği silinemez.';
END;
$$;

CREATE TRIGGER trg_gecmis_koruma_hareket
    BEFORE DELETE ON gonderi_hareket
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_gecmis_koruma();

CREATE TRIGGER trg_gecmis_koruma_fatura
    BEFORE DELETE ON fatura
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_gecmis_koruma();

CREATE TRIGGER trg_gecmis_koruma_islem_log
    BEFORE DELETE ON islem_log
    FOR EACH ROW
    EXECUTE FUNCTION fn_trg_gecmis_koruma();
