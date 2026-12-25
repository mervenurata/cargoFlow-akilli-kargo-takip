-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 09_test_queries.sql : PostgreSQL İş Kuralları, Fonksiyon, SP ve Trigger Testleri
-- ============================================================================
-- Çalıştırma: psql -U cargoflow_user -d cargoflow_test_db -v ON_ERROR_STOP=1 -f 09_test_queries.sql
-- Tüm testler kendi rollback blokları içinde veri tabanını kirletmeden doğrulanır.
-- ============================================================================

DO $$
DECLARE
    v_desi       NUMERIC;
    v_baz        NUMERIC;
    v_ucret      NUMERIC;
    v_sigorta    NUMERIC;
    v_goz        VARCHAR;
    v_gid        BIGINT;
    v_takip      VARCHAR;
    v_tutar      NUMERIC;
    v_pin        VARCHAR;
    v_kurye_id   BIGINT;
    v_yuk_once   INTEGER;
    v_yuk_sonra  INTEGER;
    v_bos_once   INTEGER;
    v_bos_sonra  INTEGER;
    v_hata_alindi BOOLEAN;
    v_kupon_say1  INTEGER;
    v_kupon_say2  INTEGER;
    v_tazminat_say INTEGER;
    v_log_say1    INTEGER;
    v_log_say2    INTEGER;
BEGIN
    RAISE NOTICE '=== CargoFlow SQL Test Paketi Başlatılıyor ===';

    -- TEST 1: Desi hesaplama doğruluğu (50x40x30 / 3000 = 20.00)
    v_desi := fn_desi_hesapla(50, 40, 30);
    ASSERT v_desi = 20.00, FORMAT('TEST 1 BAŞARISIZ: Beklenen 20.00, gelen %s', v_desi);
    RAISE NOTICE '[PASS] Test 1: fn_desi_hesapla(50, 40, 30) = %', v_desi;

    -- TEST 2: Gerçek ağırlığın desiden büyük olması
    v_baz := fn_baz_agirlik(4.00, 12.50);
    ASSERT v_baz = 12.50, FORMAT('TEST 2 BAŞARISIZ: Beklenen 12.50, gelen %s', v_baz);
    RAISE NOTICE '[PASS] Test 2: fn_baz_agirlik(4.00, 12.50) = %', v_baz;

    -- TEST 3: Negatif paket boyutu reddi
    v_hata_alindi := FALSE;
    BEGIN
        PERFORM fn_desi_hesapla(-10, 20, 30);
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 3 BAŞARISIZ: Negatif ölçü reddedilmedi!';
    RAISE NOTICE '[PASS] Test 3: Negatif paket ölçüsü engellendi.';

    -- TEST 4: Mesafeye göre ücret ve sigorta hesabı
    v_ucret := fn_ucret_hesapla(20.00, 450.00);
    ASSERT v_ucret > 0, 'TEST 4 BAŞARISIZ: Ücret pozitif olmalı!';
    v_sigorta := fn_sigorta_bedeli(2500.00);
    ASSERT v_sigorta = 50.00, FORMAT('TEST 4 BAŞARISIZ: Beklenen sigorta 50.00, gelen %s', v_sigorta);
    ASSERT fn_sigorta_bedeli(500.00) = 0.00, 'TEST 4 BAŞARISIZ: 1000 TL altı sigorta 0 olmalı!';
    RAISE NOTICE '[PASS] Test 4: Ücret = % TL, Sigorta(2500 TL) = % TL', v_ucret, v_sigorta;

    -- TEST 5: Göz boyutu belirleme
    ASSERT fn_goz_boyutu_belirle(3.5) = 'KUCUK';
    ASSERT fn_goz_boyutu_belirle(15.0) = 'ORTA';
    ASSERT fn_goz_boyutu_belirle(45.0) = 'BUYUK';
    RAISE NOTICE '[PASS] Test 5: fn_goz_boyutu_belirle eşikleri doğru.';

    -- TEST 6: Gönderi oluşturma, otomatik fatura, kurye atama, dolap rezervasyonu ve PIN
    SELECT bos_goz INTO v_bos_once FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK';
    SELECT COUNT(*) INTO v_log_say1 FROM islem_log;

    CALL sp_gonderi_olustur(
        13, 'Test Alıcı', '532-999-8877', 'test@example.com', NULL, 2, 1,
        20, 20, 15, 1.0, 'Test kitap paketi', 'Test notu', 'STANDART', 'DOLAP', 1,
        TRUE, 2000.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );

    ASSERT v_gid IS NOT NULL AND v_takip IS NOT NULL AND v_pin ~ '^[0-9]{6}$', 'TEST 6 BAŞARISIZ: Gönderi veya PIN oluşmadı!';
    ASSERT EXISTS (SELECT 1 FROM fatura WHERE gonderi_id = v_gid), 'TEST 6 BAŞARISIZ: Fatura oluşmadı!';
    ASSERT EXISTS (SELECT 1 FROM sigorta WHERE gonderi_id = v_gid), 'TEST 6 BAŞARISIZ: Sigorta oluşmadı!';
    ASSERT EXISTS (SELECT 1 FROM gonderi_hareket WHERE gonderi_id = v_gid AND yeni_durum = 'HAZIRLANDI'), 'TEST 6 BAŞARISIZ: İlk hareket oluşmadı!';

    SELECT bos_goz INTO v_bos_sonra FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK';
    ASSERT v_bos_sonra = v_bos_once - 1, 'TEST 6 BAŞARISIZ: Dolap boş göz sayısı 1 azalmadı!';

    SELECT COUNT(*) INTO v_log_say2 FROM islem_log;
    ASSERT v_log_say2 > v_log_say1, 'TEST 6 BAŞARISIZ: Audit log oluşmadı!';
    RAISE NOTICE '[PASS] Test 6: Gönderi %, Fatura, Sigorta, Dolap PIN, Kurye (%) ve Audit Log oluşturuldu.', v_takip, v_kurye_id;

    -- TEST 7: Geçersiz durum geçişi engeli (HAZIRLANDI -> TESLIM_EDILDI)
    v_hata_alindi := FALSE;
    BEGIN
        CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', 1, 'Geçersiz atlama denemesi');
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 7 BAŞARISIZ: HAZIRLANDI -> TESLIM_EDILDI engellenmedi!';
    RAISE NOTICE '[PASS] Test 7: Geçersiz durum geçişi trg_durum_gecis_kontrol ile engellendi.';

    -- TEST 8: Teslim edilmemiş gönderiye değerlendirme engeli
    v_hata_alindi := FALSE;
    BEGIN
        INSERT INTO degerlendirme (gonderi_id, kurye_id, musteri_id, puan, yorum)
        VALUES (v_gid, v_kurye_id, 13, 5, 'Erken değerlendirme');
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 8 BAŞARISIZ: Teslim edilmemiş gönderi değerlendirilebildi!';
    RAISE NOTICE '[PASS] Test 8: Teslim edilmemiş gönderi değerlendirmesi engellendi.';

    -- TEST 9: Dolap teslimatı — Yanlış PIN reddi, Doğru PIN kabulü, Kapasite iadesi, Tekrar PIN kullanımı engeli
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'Şube kabul');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Transfer');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Dağıtım');
    CALL sp_dolaba_yerlestir(v_gid);

    v_hata_alindi := FALSE;
    BEGIN
        CALL sp_dolaptan_teslim_al(v_gid, '000000');
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 9A BAŞARISIZ: Hatalı PIN engellenmedi!';

    -- Doğru PIN ile teslimat
    CALL sp_dolaptan_teslim_al(v_gid, v_pin);
    SELECT bos_goz INTO v_bos_sonra FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK';
    ASSERT v_bos_sonra = v_bos_once, 'TEST 9B BAŞARISIZ: Teslimat sonrası dolap gözü serbest bırakılmadı!';

    -- Kullanılmış PIN'in tekrar kullanılması engeli
    v_hata_alindi := FALSE;
    BEGIN
        CALL sp_dolaptan_teslim_al(v_gid, v_pin);
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 9C BAŞARISIZ: Kullanılmış PIN tekrar kullanılabildi!';
    RAISE NOTICE '[PASS] Test 9: Yanlış PIN reddedildi, doğru PIN teslimi ve kapasite iadesi çalıştı, tekrar kullanım engellendi.';

    -- TEST 10: Teslim edilmiş gönderinin tekrar değiştirilmesi engeli
    v_hata_alindi := FALSE;
    BEGIN
        CALL sp_durum_guncelle(v_gid, 'YOLDA', 1, 'Geri alma denemesi');
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 10 BAŞARISIZ: TESLIM_EDILDI durumu değiştirilebildi!';
    RAISE NOTICE '[PASS] Test 10: Teslim edilmiş gönderi değişikliği engellendi.';

    -- TEST 11: Gecikmeli teslimat -> gecikme_log + %15 otomatik kupon
    SELECT COUNT(*) INTO v_kupon_say1 FROM kupon WHERE kullanici_id = 13;
    CALL sp_gonderi_olustur(
        13, 'Gecikme Test', '532-111-2233', NULL, 1, 2, 1,
        20, 20, 20, 2.0, 'SLA Test Paketi', NULL, 'STANDART', 'ADRES', NULL,
        FALSE, 0, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    UPDATE gonderi SET tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '10 hours' WHERE gonderi_id = v_gid;
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'Şube');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Yolda');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Dağıtım');
    CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', 1, 'Gecikmeli teslim');

    SELECT COUNT(*) INTO v_kupon_say2 FROM kupon WHERE kullanici_id = 13;
    ASSERT EXISTS (SELECT 1 FROM gecikme_log WHERE gonderi_id = v_gid), 'TEST 11 BAŞARISIZ: gecikme_log oluşmadı!';
    ASSERT v_kupon_say2 = v_kupon_say1 + 1, 'TEST 11 BAŞARISIZ: Otomatik %15 gecikme kuponu oluşmadı!';
    RAISE NOTICE '[PASS] Test 11: Gecikmeli teslimatta gecikme_log ve %%15 indirim kuponu otomatik oluştu.';

    -- TEST 12: Sigortalı gönderi HASARLI -> Otomatik tazminat talebi
    CALL sp_gonderi_olustur(
        13, 'Hasar Test', '532-444-5566', NULL, 1, 2, 1,
        25, 25, 20, 2.0, 'Kırılacak elektronik', NULL, 'STANDART', 'ADRES', NULL,
        TRUE, 3000.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'Şube');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Yolda');
    CALL sp_durum_guncelle(v_gid, 'HASARLI', 1, 'Hasarlı bildirim');

    SELECT COUNT(*) INTO v_tazminat_say FROM tazminat_talebi WHERE gonderi_id = v_gid;
    ASSERT v_tazminat_say = 1, 'TEST 12 BAŞARISIZ: Otomatik tazminat talebi oluşmadı!';
    RAISE NOTICE '[PASS] Test 12: Sigortalı gönderi HASARLI olduğunda otomatik tazminat talebi açıldı.';

    -- TEST 13: Gönderi iptali ve kurye yükü iadesi
    CALL sp_gonderi_olustur(
        13, 'İptal Test', '532-777-8899', NULL, 1, 2, 1,
        20, 20, 15, 1.0, 'İptal edilecek paket', NULL, 'STANDART', 'ADRES', NULL,
        FALSE, 0, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    SELECT mevcut_yuk INTO v_yuk_once FROM kurye WHERE kurye_id = v_kurye_id;
    CALL sp_gonderi_iptal(v_gid, 'Test iptali');
    SELECT mevcut_yuk INTO v_yuk_sonra FROM kurye WHERE kurye_id = v_kurye_id;
    ASSERT v_yuk_sonra = v_yuk_once - 1, 'TEST 13 BAŞARISIZ: İptal sonrası kurye yükü azalmadı!';
    RAISE NOTICE '[PASS] Test 13: Gönderi iptali ve kurye yükünün iadesi doğrulandı.';

    -- TEST 14: Kurye kapasite aşımı engeli
    UPDATE kurye SET gunluk_kapasite = GREATEST(1, mevcut_yuk) WHERE kurye_id = 1;
    IF (SELECT mevcut_yuk FROM kurye WHERE kurye_id = 1) = (SELECT gunluk_kapasite FROM kurye WHERE kurye_id = 1) THEN
        v_hata_alindi := FALSE;
        BEGIN
            CALL sp_gonderi_olustur(
                13, 'Kapasite Test', '532-666-7788', NULL, 1, 2, 1,
                20, 20, 15, 1.0, 'Kapasite testi', NULL, 'STANDART', 'ADRES', NULL,
                FALSE, 0, NULL,
                v_gid, v_takip, v_tutar, v_pin, v_kurye_id
            );
            CALL sp_kurye_ata(v_gid, 1, v_kurye_id, v_takip);
        EXCEPTION WHEN OTHERS THEN
            v_hata_alindi := TRUE;
        END;
        ASSERT v_hata_alindi, 'TEST 14 BAŞARISIZ: Dolu kuryeye manuel atama engellenmedi!';
        RAISE NOTICE '[PASS] Test 14: Kurye kapasite aşımı trg_kurye_kapasite ile engellendi.';
    END IF;

    -- TEST 15: Geçmiş kayıt silme koruması
    v_hata_alindi := FALSE;
    BEGIN
        DELETE FROM fatura WHERE fatura_id = (SELECT MIN(fatura_id) FROM fatura);
    EXCEPTION WHEN OTHERS THEN
        v_hata_alindi := TRUE;
    END;
    ASSERT v_hata_alindi, 'TEST 15 BAŞARISIZ: Fatura kaydı silinmesi engellenmedi!';
    RAISE NOTICE '[PASS] Test 15: Fatura silme işlemi engellendi.';

    RAISE NOTICE '=== TÜM 15 SQL DOĞRULAMA TESTİ BAŞARIYLA GEÇTİ ===';

    -- Test verilerinin veri tabanında kalmaması için kontrollü rollback yapalım:
    RAISE EXCEPTION 'TEST_ROLLBACK_OK';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLERRM = 'TEST_ROLLBACK_OK' THEN
            RAISE NOTICE 'Test işlemi temiz şekilde geri alındı (ROLLBACK).';
        ELSE
            RAISE;
        END IF;
END $$;
