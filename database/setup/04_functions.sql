-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 04_functions.sql : PL/pgSQL Hesaplama ve Yardımcı Fonksiyonlar
-- ============================================================================

-- 1. fn_desi_hesapla: Paket ölçülerinden hacimsel ağırlık (desi) hesaplar.
-- Formül: (En * Boy * Yükseklik) / 3000
CREATE OR REPLACE FUNCTION fn_desi_hesapla(
    p_en NUMERIC,
    p_boy NUMERIC,
    p_yukseklik NUMERIC
) RETURNS NUMERIC(10,2)
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    v_desi NUMERIC(10,2);
BEGIN
    IF p_en IS NULL OR p_boy IS NULL OR p_yukseklik IS NULL
       OR p_en <= 0 OR p_boy <= 0 OR p_yukseklik <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_OLCU: Paket eni, boyu ve yüksekliği sıfırdan büyük olmalıdır.';
    END IF;

    v_desi := ROUND((p_en * p_boy * p_yukseklik) / 3000.0, 2);
    RETURN GREATEST(v_desi, 0.01);
END;
$$;

-- 2. fn_baz_agirlik: Ücretlendirmeye esas ağırlığı belirler (Desi ve gerçek ağırlığın büyüğü).
CREATE OR REPLACE FUNCTION fn_baz_agirlik(
    p_desi NUMERIC,
    p_gercek_kg NUMERIC
) RETURNS NUMERIC(10,2)
LANGUAGE plpgsql
IMMUTABLE
AS $$
BEGIN
    IF p_desi IS NULL OR p_gercek_kg IS NULL OR p_desi <= 0 OR p_gercek_kg <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_AGIRLIK: Desi ve gerçek ağırlık sıfırdan büyük olmalıdır.';
    END IF;

    RETURN ROUND(GREATEST(p_desi, p_gercek_kg), 2);
END;
$$;

-- 3. fn_ucret_hesapla: Tarife tablosuna ve mesafeye göre kargo temel ücretini hesaplar.
CREATE OR REPLACE FUNCTION fn_ucret_hesapla(
    p_baz_agirlik NUMERIC,
    p_mesafe_km NUMERIC
) RETURNS NUMERIC(10,2)
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_birim_fiyat NUMERIC(10,2);
    v_km_katsayi  NUMERIC(8,4);
    v_ucret       NUMERIC(10,2);
BEGIN
    IF p_baz_agirlik IS NULL OR p_baz_agirlik <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_AGIRLIK: Ücretlendirme ağırlığı sıfırdan büyük olmalıdır.';
    END IF;

    IF p_mesafe_km IS NULL OR p_mesafe_km <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_MESAFE: Şubeler arası mesafe sıfırdan büyük olmalıdır.';
    END IF;

    SELECT t.birim_fiyat, t.km_katsayi
      INTO v_birim_fiyat, v_km_katsayi
      FROM tarife t
     WHERE t.aktif = TRUE
       AND p_baz_agirlik > t.min_desi
       AND p_baz_agirlik <= t.max_desi
     ORDER BY t.min_desi ASC
     LIMIT 1;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'TARIFE_BULUNAMADI: %.2f desi/kg değeri için tanımlı aktif tarife bulunamadı.', p_baz_agirlik;
    END IF;

    -- Temel ücret = Tarife taban birim fiyatı + (Baz ağırlık * 4.50 TL) + (Mesafe km * km katsayısı)
    v_ucret := ROUND(v_birim_fiyat + (p_baz_agirlik * 4.50) + (p_mesafe_km * v_km_katsayi), 2);
    RETURN v_ucret;
END;
$$;

-- 4. fn_tahmini_teslim: Mesafe ve teslimat önceliğine göre tahmini teslim zamanını hesaplar.
CREATE OR REPLACE FUNCTION fn_tahmini_teslim(
    p_mesafe_km NUMERIC,
    p_oncelik VARCHAR DEFAULT 'STANDART'
) RETURNS TIMESTAMP
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_saat INTEGER;
    v_oncelik VARCHAR(15);
BEGIN
    IF p_mesafe_km IS NULL OR p_mesafe_km <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_MESAFE: Tahmini teslim hesabı için mesafe sıfırdan büyük olmalıdır.';
    END IF;

    v_oncelik := UPPER(COALESCE(p_oncelik, 'STANDART'));

    IF p_mesafe_km <= 150 THEN
        v_saat := 24;
    ELSIF p_mesafe_km <= 500 THEN
        v_saat := 48;
    ELSIF p_mesafe_km <= 1000 THEN
        v_saat := 72;
    ELSE
        v_saat := 96;
    END IF;

    -- Hızlı (Ekspres) teslimatta tahmini süre yarıya iner (en az 12 saat)
    IF v_oncelik = 'HIZLI' THEN
        v_saat := GREATEST(12, v_saat / 2);
    END IF;

    RETURN CURRENT_TIMESTAMP + make_interval(hours => v_saat);
END;
$$;

-- 5. fn_takip_no_uret: Tarih ve kriptografik rastgele kısım içeren benzersiz takip numarası üretir.
CREATE OR REPLACE FUNCTION fn_takip_no_uret()
RETURNS VARCHAR(30)
LANGUAGE plpgsql
VOLATILE
AS $$
DECLARE
    v_takip_no VARCHAR(30);
    v_var_mi   BOOLEAN;
BEGIN
    LOOP
        v_takip_no := 'CF-' || TO_CHAR(CURRENT_DATE, 'YYYYMMDD') || '-'
                      || UPPER(SUBSTRING(ENCODE(gen_random_bytes(4), 'hex') FROM 1 FOR 6));

        SELECT EXISTS (SELECT 1 FROM gonderi WHERE takip_no = v_takip_no)
          INTO v_var_mi;

        EXIT WHEN NOT v_var_mi;
    END LOOP;

    RETURN v_takip_no;
END;
$$;

-- 6. fn_goz_boyutu_belirle: Paket desisine göre uygun kargo dolabı göz boyutunu belirler.
-- Eşikler: <= 5 desi -> KUCUK, <= 20 desi -> ORTA, <= 60 desi -> BUYUK, > 60 desi -> Reddedilir.
CREATE OR REPLACE FUNCTION fn_goz_boyutu_belirle(
    p_desi NUMERIC
) RETURNS VARCHAR(10)
LANGUAGE plpgsql
IMMUTABLE
AS $$
BEGIN
    IF p_desi IS NULL OR p_desi <= 0 THEN
        RAISE EXCEPTION 'GECERSIZ_DESI: Göz boyutu belirleme için desi sıfırdan büyük olmalıdır.';
    END IF;

    IF p_desi <= 5.00 THEN
        RETURN 'KUCUK';
    ELSIF p_desi <= 20.00 THEN
        RETURN 'ORTA';
    ELSIF p_desi <= 60.00 THEN
        RETURN 'BUYUK';
    ELSE
        RAISE EXCEPTION 'DOLAP_BOYUT_ASIMI: Paket hacmi (%.2f desi) kargo dolabı üst sınırını (60 desi) aşmaktadır.', p_desi;
    END IF;
END;
$$;

-- 7. fn_sigorta_bedeli: Beyan edilen paket değerine göre kargo sigorta primini hesaplar.
-- Kural: 1.000 TL ve üzerindeki değerli gönderilerde %2 oranında sigorta bedeli hesaplanır.
-- 1.000 TL altındaki gönderilerde sigorta zorunlu değildir ve bedel 0 TL döner.
CREATE OR REPLACE FUNCTION fn_sigorta_bedeli(
    p_beyan_edilen_deger NUMERIC
) RETURNS NUMERIC(10,2)
LANGUAGE plpgsql
IMMUTABLE
AS $$
BEGIN
    IF p_beyan_edilen_deger IS NULL OR p_beyan_edilen_deger < 0 THEN
        RAISE EXCEPTION 'GECERSIZ_DEGER: Beyan edilen paket değeri negatif olamaz.';
    END IF;

    IF p_beyan_edilen_deger < 1000.00 THEN
        RETURN 0.00;
    END IF;

    RETURN ROUND(p_beyan_edilen_deger * 0.02, 2);
END;
$$;

-- 8. Yardımcı Fonksiyon: fn_sube_mesafe_getir (İki şube arasındaki mesafeyi çift yönlü sorgular)
CREATE OR REPLACE FUNCTION fn_sube_mesafe_getir(
    p_cikis_sube_id BIGINT,
    p_varis_sube_id BIGINT
) RETURNS NUMERIC(8,2)
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_mesafe NUMERIC(8,2);
BEGIN
    IF p_cikis_sube_id = p_varis_sube_id THEN
        RAISE EXCEPTION 'AYNI_SUBE_HATASI: Çıkış ve varış şubesi farklı olmalıdır.';
    END IF;

    SELECT mesafe_km
      INTO v_mesafe
      FROM sube_mesafe
     WHERE (sube_a_id = p_cikis_sube_id AND sube_b_id = p_varis_sube_id)
        OR (sube_a_id = p_varis_sube_id AND sube_b_id = p_cikis_sube_id)
     LIMIT 1;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'MESAFE_BULUNAMADI: Seçilen çıkış ve varış şubeleri arasında tanımlı mesafe kaydı bulunamadı.';
    END IF;

    RETURN v_mesafe;
END;
$$;

-- 9. Yardımcı Fonksiyon: fn_ucret_onizle (Arayüzdeki canlı fiyat önizlemesi için tam SQL hesabı)
-- Not: Bu fonksiyon kuponu yalnızca okur ve hesaplar; kesinlikle kullanılmış olarak işaretlemez.
CREATE OR REPLACE FUNCTION fn_ucret_onizle(
    p_kullanici_id BIGINT,
    p_cikis_sube_id BIGINT,
    p_varis_sube_id BIGINT,
    p_en_cm NUMERIC,
    p_boy_cm NUMERIC,
    p_yukseklik_cm NUMERIC,
    p_gercek_agirlik_kg NUMERIC,
    p_oncelik VARCHAR DEFAULT 'STANDART',
    p_sigorta_secildi BOOLEAN DEFAULT FALSE,
    p_beyan_edilen_deger NUMERIC DEFAULT 0,
    p_kupon_kodu VARCHAR DEFAULT NULL
) RETURNS TABLE (
    desi NUMERIC(10,2),
    baz_agirlik NUMERIC(10,2),
    kullanilan_agirlik_tipi VARCHAR(15),
    mesafe_km NUMERIC(8,2),
    ara_tutar NUMERIC(10,2),
    indirim_tutari NUMERIC(10,2),
    sigorta_bedeli NUMERIC(10,2),
    toplam_tutar NUMERIC(10,2),
    goz_boyutu VARCHAR(10),
    tahmini_teslim TIMESTAMP,
    kupon_gecerli BOOLEAN,
    kupon_mesaj VARCHAR(200)
)
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_desi          NUMERIC(10,2);
    v_baz           NUMERIC(10,2);
    v_tip           VARCHAR(15);
    v_mesafe        NUMERIC(8,2);
    v_temel_ucret   NUMERIC(10,2);
    v_ara_tutar     NUMERIC(10,2);
    v_indirim_orani NUMERIC(5,2) := 0;
    v_indirim_tutar NUMERIC(10,2) := 0;
    v_sigorta       NUMERIC(10,2) := 0;
    v_toplam        NUMERIC(10,2);
    v_goz           VARCHAR(10);
    v_tahmini       TIMESTAMP;
    v_kupon_ok      BOOLEAN := FALSE;
    v_kupon_msg     VARCHAR(200) := NULL;
BEGIN
    v_desi := fn_desi_hesapla(p_en_cm, p_boy_cm, p_yukseklik_cm);
    v_baz := fn_baz_agirlik(v_desi, p_gercek_agirlik_kg);
    v_tip := CASE WHEN v_desi >= p_gercek_agirlik_kg THEN 'DESI' ELSE 'GERCEK' END;
    v_mesafe := fn_sube_mesafe_getir(p_cikis_sube_id, p_varis_sube_id);
    v_temel_ucret := fn_ucret_hesapla(v_baz, v_mesafe);

    -- Hızlı teslimat seçeneğinde %35 ekspres hizmet farkı uygulanır
    IF UPPER(COALESCE(p_oncelik, 'STANDART')) = 'HIZLI' THEN
        v_ara_tutar := ROUND(v_temel_ucret * 1.35, 2);
    ELSE
        v_ara_tutar := v_temel_ucret;
    END IF;

    -- Sigorta bedeli hesabı
    IF p_sigorta_secildi AND COALESCE(p_beyan_edilen_deger, 0) > 0 THEN
        v_sigorta := fn_sigorta_bedeli(p_beyan_edilen_deger);
    END IF;

    -- Kupon önizleme kontrolü (veriyi değiştirmez)
    IF p_kupon_kodu IS NOT NULL AND BTRIM(p_kupon_kodu) <> '' THEN
        SELECT k.indirim_orani
          INTO v_indirim_orani
          FROM kupon k
         WHERE UPPER(k.kod) = UPPER(BTRIM(p_kupon_kodu))
           AND k.kullanici_id = p_kullanici_id
           AND k.kullanildi_mi = FALSE
           AND k.son_kullanma >= CURRENT_TIMESTAMP
         LIMIT 1;

        IF FOUND THEN
            v_indirim_tutar := ROUND(v_ara_tutar * (v_indirim_orani / 100.0), 2);
            v_kupon_ok := TRUE;
            v_kupon_msg := FORMAT('%%%s indirim kuponu uygulandı.', TRIM(TRAILING '.' FROM TRIM(TRAILING '0' FROM v_indirim_orani::TEXT)));
        ELSE
            v_kupon_ok := FALSE;
            v_kupon_msg := 'Girilen kupon kodu geçersiz, kullanılmış veya süresi dolmuş.';
        END IF;
    END IF;

    v_toplam := GREATEST(0.00, ROUND(v_ara_tutar - v_indirim_tutar + v_sigorta, 2));

    -- Dolap göz boyutu (60 desi üstü ise NULL döner, adres/şube teslimatı yapılabilir)
    IF v_desi <= 60.00 THEN
        v_goz := fn_goz_boyutu_belirle(v_desi);
    ELSE
        v_goz := NULL;
    END IF;

    v_tahmini := fn_tahmini_teslim(v_mesafe, p_oncelik);

    RETURN QUERY SELECT
        v_desi, v_baz, v_tip, v_mesafe, v_ara_tutar,
        v_indirim_tutar, v_sigorta, v_toplam, v_goz,
        v_tahmini, v_kupon_ok, v_kupon_msg;
END;
$$;
