-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 08_seed_data.sql : Kurgusal ve Gerçekçi Başlangıç Verileri
-- ============================================================================
-- Tüm kayıtlar kısıtlar ve trigger'lar aktifken iş kurallarına uygun oluşturulur.
-- Demo Hesapları:
--   Yönetici : admin@cargoflow.com   / Admin123!
--   Kurye    : kurye@cargoflow.com   / Kurye123!
--   Müşteri  : musteri@cargoflow.com / Musteri123!
-- Demo Dolap Teslimat PIN (CF-DEMO-DOLAP1): 482915 (veri tabanında BCrypt hash'li)
-- ============================================================================

-- 1. BÖLGELER (8 Bölge)
INSERT INTO bolge (bolge_adi, il, ilce) VALUES
    ('Ankara Çankaya Merkez',   'Ankara',    'Çankaya'),
    ('Ankara Yenimahalle Batı', 'Ankara',    'Yenimahalle'),
    ('İstanbul Kadıköy Sahil',  'İstanbul',  'Kadıköy'),
    ('İstanbul Beşiktaş Hat',   'İstanbul',  'Beşiktaş'),
    ('İzmir Konak Körfez',      'İzmir',     'Konak'),
    ('Bursa Nilüfer Batı',      'Bursa',     'Nilüfer'),
    ('Antalya Muratpaşa Merkez','Antalya',   'Muratpaşa'),
    ('Eskişehir Tepebaşı',      'Eskişehir', 'Tepebaşı');

-- 2. ŞUBELER (5 Şube)
INSERT INTO sube (sube_adi, adres, telefon, bolge_id, performans_puani) VALUES
    ('Ankara Merkez Şube',     'Atatürk Bulvarı No:112 Çankaya/Ankara',      '532-100-0601', 1, 96.50),
    ('İstanbul Anadolu Şube',  'Bağdat Caddesi No:245 Kadıköy/İstanbul',     '532-100-3401', 3, 94.00),
    ('İzmir Konak Şube',       'Cumhuriyet Bulvarı No:88 Konak/İzmir',       '532-100-3501', 5, 95.25),
    ('Bursa Nilüfer Şube',     'Fatih Sultan Mehmet Blv. No:44 Nilüfer/Bursa','532-100-1601', 6, 97.00),
    ('Antalya Merkez Şube',    'Işıklar Caddesi No:62 Muratpaşa/Antalya',    '532-100-0701', 7, 93.75);

-- 3. ŞUBELER ARASI MESAFELER (5 şube arasında tüm 10 çift)
INSERT INTO sube_mesafe (sube_a_id, sube_b_id, mesafe_km) VALUES
    (1, 2, 450.00),
    (1, 3, 580.00),
    (1, 4, 385.00),
    (1, 5, 480.00),
    (2, 3, 480.00),
    (2, 4, 155.00),
    (2, 5, 700.00),
    (3, 4, 330.00),
    (3, 5, 460.00),
    (4, 5, 540.00);

-- 4. FİYAT TARİFELERİ (Çakışmayan, boşluksuz aralıklar)
INSERT INTO tarife (tarife_adi, min_desi, max_desi, birim_fiyat, km_katsayi, aktif) VALUES
    ('Mini Paket (0-5 Desi)',       0.00,   5.00,  55.00, 0.0800, TRUE),
    ('Standart Paket (5-15 Desi)',  5.00,  15.00,  85.00, 0.1100, TRUE),
    ('Orta Koli (15-30 Desi)',     15.00,  30.00, 130.00, 0.1450, TRUE),
    ('Büyük Koli (30-100 Desi)',   30.00, 100.00, 210.00, 0.1900, TRUE),
    ('Ağır Lojistik (100-500 Desi)',100.00,500.00, 420.00, 0.2800, TRUE);

-- 5. ARAÇLAR (10 Araç - geçerli TR plaka formatında)
INSERT INTO arac (plaka, tip, kapasite_desi, sube_id, aktif) VALUES
    ('06 CF 101', 'PANELVAN',   350.00, 1, TRUE),
    ('06 CF 102', 'MOTOSIKLET',  60.00, 1, TRUE),
    ('34 CF 201', 'PANELVAN',   400.00, 2, TRUE),
    ('34 CF 202', 'KAMYONET',   850.00, 2, TRUE),
    ('35 CF 301', 'PANELVAN',   350.00, 3, TRUE),
    ('35 CF 302', 'MOTOSIKLET',  65.00, 3, TRUE),
    ('16 CF 401', 'PANELVAN',   380.00, 4, TRUE),
    ('16 CF 402', 'KAMYONET',   750.00, 4, TRUE),
    ('07 CF 501', 'PANELVAN',   360.00, 5, TRUE),
    ('07 CF 502', 'KAMYON',    1500.00, 5, TRUE);

-- 6. KULLANICILAR (2 Admin + 10 Kurye + 20 Müşteri = 32 Kullanıcı, BCrypt hash)
INSERT INTO kullanici (ad, soyad, email, sifre_hash, telefon, rol) VALUES
    -- Yöneticiler (ID 1..2)
    ('Murat',   'Demir',     'admin@cargoflow.com',    crypt('Admin123!',   gen_salt('bf', 10)), '532-200-0001', 'ADMIN'),
    ('Selin',   'Aydın',     'yonetici@cargoflow.com', crypt('Admin123!',   gen_salt('bf', 10)), '532-200-0002', 'ADMIN'),
    -- Kuryeler (ID 3..12)
    ('Emre',    'Kaya',      'kurye@cargoflow.com',    crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0001', 'KURYE'),
    ('Burak',   'Şahin',     'kurye2@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0002', 'KURYE'),
    ('Kerem',   'Yıldız',    'kurye3@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0003', 'KURYE'),
    ('Onur',    'Çelik',     'kurye4@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0004', 'KURYE'),
    ('Serkan',  'Öztürk',    'kurye5@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0005', 'KURYE'),
    ('Hakan',   'Doğan',     'kurye6@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0006', 'KURYE'),
    ('Tolga',   'Koç',       'kurye7@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0007', 'KURYE'),
    ('Umut',    'Aslan',     'kurye8@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0008', 'KURYE'),
    ('Cem',     'Kurt',      'kurye9@cargoflow.com',   crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0009', 'KURYE'),
    ('Barış',   'Aksoy',     'kurye10@cargoflow.com',  crypt('Kurye123!',   gen_salt('bf', 10)), '533-300-0010', 'KURYE'),
    -- Müşteriler (ID 13..32)
    ('Ahmet',   'Yılmaz',    'musteri@cargoflow.com',  crypt('Musteri123!', gen_salt('bf', 10)), '532-123-4567', 'MUSTERI'),
    ('Zeynep',  'Arslan',    'zeynep@cargoflow.com',   crypt('Musteri123!', gen_salt('bf', 10)), '535-412-8890', 'MUSTERI'),
    ('Elif',    'Korkmaz',   'elif@cargoflow.com',     crypt('Musteri123!', gen_salt('bf', 10)), '536-214-7712', 'MUSTERI'),
    ('Mehmet',  'Karaca',    'mehmet@cargoflow.com',   crypt('Musteri123!', gen_salt('bf', 10)), '537-881-3421', 'MUSTERI'),
    ('Ayşe',    'Polat',     'ayse@cargoflow.com',     crypt('Musteri123!', gen_salt('bf', 10)), '538-902-1145', 'MUSTERI'),
    ('Can',     'Erdoğan',   'can@cargoflow.com',      crypt('Musteri123!', gen_salt('bf', 10)), '539-550-6789', 'MUSTERI'),
    ('Merve',   'Yalçın',    'merve@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '541-334-9012', 'MUSTERI'),
    ('Deniz',   'Özer',      'deniz@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '542-678-2345', 'MUSTERI'),
    ('Ece',     'Güneş',     'ece@cargoflow.com',      crypt('Musteri123!', gen_salt('bf', 10)), '543-789-4561', 'MUSTERI'),
    ('Kaan',    'Acar',      'kaan@cargoflow.com',     crypt('Musteri123!', gen_salt('bf', 10)), '544-112-3344', 'MUSTERI'),
    ('Seda',    'Bulut',     'seda@cargoflow.com',     crypt('Musteri123!', gen_salt('bf', 10)), '545-223-4455', 'MUSTERI'),
    ('Oğuz',    'Keskin',    'oguz@cargoflow.com',     crypt('Musteri123!', gen_salt('bf', 10)), '546-334-5566', 'MUSTERI'),
    ('Büşra',   'Turan',     'busra@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '551-445-6677', 'MUSTERI'),
    ('Furkan',  'Kaplan',    'furkan@cargoflow.com',   crypt('Musteri123!', gen_salt('bf', 10)), '552-556-7788', 'MUSTERI'),
    ('Gizem',   'Taş',       'gizem@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '553-667-8899', 'MUSTERI'),
    ('İsmail',  'Sarı',      'ismail@cargoflow.com',   crypt('Musteri123!', gen_salt('bf', 10)), '554-778-9900', 'MUSTERI'),
    ('Derya',   'Avcı',      'derya@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '555-889-0011', 'MUSTERI'),
    ('Yusuf',   'Tekin',     'yusuf@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '530-990-1122', 'MUSTERI'),
    ('Ceren',   'Bozkurt',   'ceren@cargoflow.com',    crypt('Musteri123!', gen_salt('bf', 10)), '531-101-2233', 'MUSTERI'),
    ('Volkan',  'Ünal',      'volkan@cargoflow.com',   crypt('Musteri123!', gen_salt('bf', 10)), '534-202-3344', 'MUSTERI');

-- 7. KURYELER (10 Kurye - her şubede 2 kurye)
INSERT INTO kurye (kullanici_id, sube_id, bolge_id, arac_id, gunluk_kapasite, mevcut_yuk, performans_puani, aktif) VALUES
    ( 3, 1, 1,  1, 18, 0, 97.50, TRUE),
    ( 4, 1, 2,  2, 14, 0, 94.00, TRUE),
    ( 5, 2, 3,  3, 20, 0, 96.00, TRUE),
    ( 6, 2, 4,  4, 18, 0, 92.50, TRUE),
    ( 7, 3, 5,  5, 16, 0, 95.00, TRUE),
    ( 8, 3, 5,  6, 12, 0, 93.50, TRUE),
    ( 9, 4, 6,  7, 16, 0, 98.00, TRUE),
    (10, 4, 6,  8, 15, 0, 94.50, TRUE),
    (11, 5, 7,  9, 15, 0, 95.50, TRUE),
    (12, 5, 7, 10, 20, 0, 91.50, TRUE);

-- 8. AKILLI KARGO DOLAPLARI (6 Dolap - tüm şubelerde konuma göre akıllı filtreleme için)
INSERT INTO dolap (dolap_adi, konum_aciklama, bolge_id, sube_id, aktif) VALUES
    ('Ankara Kızılay Metro Dolabı',    'Kızılay Metro Güvenpark Çıkışı B Kapısı',       1, 1, TRUE),
    ('Ankara Armada AVM Dolabı',       'Armada AVM Otopark Girişi Kat -1',              2, 1, TRUE),
    ('İstanbul Kadıköy Rıhtım Dolabı', 'Kadıköy İskele Meydanı Metro Çıkışı',           3, 2, TRUE),
    ('İzmir Alsancak Gar Dolabı',      'Alsancak Tren Garı Ana Giriş Yanı',             5, 3, TRUE),
    ('Bursa Korupark AVM Dolabı',      'Korupark AVM Doğu Kapısı Teslimat Noktası',     6, 4, TRUE),
    ('Antalya MarkAntalya Dolabı',     'MarkAntalya AVM Şarampol Girişi',               7, 5, TRUE);

-- 9. DOLAP GÖZ KAPASİTELERİ VE FİZİKSEL GÖZLER
DO $$
DECLARE
    v_dolap_id BIGINT;
    v_i        INTEGER;
BEGIN
    FOR v_dolap_id IN SELECT dolap_id FROM dolap ORDER BY dolap_id LOOP
        INSERT INTO dolap_goz_kapasite (dolap_id, goz_boyutu, toplam_goz, bos_goz, maks_en_cm, maks_boy_cm, maks_yukseklik_cm) VALUES
            (v_dolap_id, 'KUCUK', 6, 6, 30.00, 35.00, 20.00),
            (v_dolap_id, 'ORTA',  4, 4, 45.00, 50.00, 35.00),
            (v_dolap_id, 'BUYUK', 2, 2, 60.00, 70.00, 55.00);

        FOR v_i IN 1..6 LOOP
            INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum)
            VALUES (v_dolap_id, 'K-' || LPAD(v_i::TEXT, 2, '0'), 'KUCUK', 'BOS');
        END LOOP;
        FOR v_i IN 1..4 LOOP
            INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum)
            VALUES (v_dolap_id, 'O-' || LPAD(v_i::TEXT, 2, '0'), 'ORTA', 'BOS');
        END LOOP;
        FOR v_i IN 1..2 LOOP
            INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum)
            VALUES (v_dolap_id, 'B-' || LPAD(v_i::TEXT, 2, '0'), 'BUYUK', 'BOS');
        END LOOP;
    END LOOP;

    -- Bir gözü bakım amaçlı PASIF olarak işaretle (görsel dolap ekranında gri durum örneği)
    UPDATE dolap_goz SET durum = 'PASIF' WHERE dolap_id = 1 AND goz_kodu = 'K-06';
    UPDATE dolap_goz_kapasite SET bos_goz = bos_goz - 1 WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK';
END $$;

-- 10. ADRESLER
INSERT INTO adres (kullanici_id, baslik, mahalle, acik_adres, posta_kodu, bolge_id) VALUES
    (13, 'Ev Adresi',    'Bahçelievler Mahallesi', '7. Cadde No:15 Daire:4',          '06490', 1),
    (13, 'İş Adresi',    'Caferağa Mahallesi',     'Moda Caddesi No:82 Kat:3',        '34710', 3),
    (14, 'Merkez Ofis',  'Alsancak Mahallesi',     'Kıbrıs Şehitleri Cad. No:40',     '35220', 5),
    (15, 'Ev Adresi',    'İhsaniye Mahallesi',     'Tuna Caddesi No:19 Daire:7',      '16130', 6),
    (16, 'Mağaza',       'Fener Mahallesi',        'Tekelioğlu Cad. No:55',           '07160', 7),
    (17, 'Ev Adresi',    'Demetevler Mahallesi',   '358. Cadde No:22 Daire:9',        '06200', 2),
    (18, 'Stüdyo',       'Sinanpaşa Mahallesi',    'Barbaros Bulvarı No:31 Kat:2',    '34353', 4),
    (19, 'Ev Adresi',    'Kızılay Mahallesi',      'Ziya Gökalp Caddesi No:28',       '06420', 1),
    (20, 'Ofis',         'Fenerbahçe Mahallesi',   'Bağdat Caddesi No:190 Daire:6',   '34726', 3),
    (21, 'Depo',         'Kültür Mahallesi',       'Plevne Bulvarı No:14',            '35220', 5),
    (22, 'Ev Adresi',    'Beşevler Mahallesi',     'Yıldırım Caddesi No:77',          '16110', 6),
    (23, 'Ofis',         'Lara Mahallesi',         'Eski Lara Yolu No:108',           '07230', 7);

-- 11. BAŞLANGIÇ PROMOSYON KUPONLARI (Ahmet Yılmaz ve diğer müşteriler için)
INSERT INTO kupon (kullanici_id, kod, indirim_orani, kullanildi_mi, son_kullanma, olusturma_nedeni) VALUES
    (13, 'KARGO15',     15.00, FALSE, CURRENT_TIMESTAMP + INTERVAL '90 days', 'Sadık müşteri hoş geldiniz %15 indirim kuponunuz bulunmaktadır.'),
    (13, 'BAHAR10',     10.00, FALSE, CURRENT_TIMESTAMP + INTERVAL '45 days', 'Bahar dönemi gönderilerinize özel %10 indirim kuponu.'),
    (14, 'HOSGELDIN10', 10.00, FALSE, CURRENT_TIMESTAMP + INTERVAL '60 days', 'Yeni üyelik %10 indirim kuponu.'),
    (15, 'EXPRES20',    20.00, FALSE, CURRENT_TIMESTAMP + INTERVAL '30 days', 'Kurumsal müşteri avantajı %20 indirim kuponu.'),
    (16, 'ESKIKUPON15', 15.00, FALSE, CURRENT_TIMESTAMP - INTERVAL '10 days', 'Süresi geçmiş kampanya kuponu (test amaçlı).');

-- 12. 54 GERÇEKÇİ GÖNDERİ VE TAM YAŞAM DÖNGÜSÜ (Stored Procedure'ler aracılığıyla)
DO $$
DECLARE
    v_gid       BIGINT;
    v_takip     VARCHAR;
    v_tutar     NUMERIC;
    v_pin       VARCHAR;
    v_kurye_id  BIGINT;
    v_i         INTEGER;
    v_gonderen  BIGINT;
    v_cikis     BIGINT;
    v_varis     BIGINT;
    v_adres     BIGINT;
    v_en        NUMERIC;
    v_boy       NUMERIC;
    v_yuk       NUMERIC;
    v_kg        NUMERIC;
    v_sigorta   BOOLEAN;
    v_deger     NUMERIC;
    v_oncelik   VARCHAR;
    v_gun_geri  INTEGER;
    v_alici_list TEXT[] := ARRAY[
        'Mehmet Demir', 'Selin Kaya', 'Burcu Şahin', 'Kerem Öztürk', 'Ayşegül Çelik',
        'Hasan Yıldırım', 'Dilan Arslan', 'Emrah Polat', 'Melis Koç', 'Serdar Aydın'
    ];
    v_icerik_list TEXT[] := ARRAY[
        'Kitap ve kırtasiye seti', 'Tekstil ürünü ve giyim', 'Elektronik aksesuar kutusu',
        'Ev dekorasyon malzemesi', 'Küçük ev aleti', 'Ofis ekipmanı ve doküman',
        'Spor ayakkabı ve ekipman', 'Kozmetik bakım seti', 'Mutfak gereçleri', 'Hediyelik eşya paketi'
    ];
BEGIN
    PERFORM set_config('app.current_user', 'sistem_kurulum', TRUE);

    -- ------------------------------------------------------------------------
    -- A) 18 TESLİM EDİLMİŞ GÖNDERİ (Zamanında + Gecikmeli + Değerlendirmeli)
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..18 LOOP
        v_gonderen := 13 + ((v_i - 1) % 16);
        v_cikis    := 1 + ((v_i - 1) % 5);
        v_varis    := 1 + (v_i % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;
        v_en       := 20 + ((v_i * 7) % 35);
        v_boy      := 25 + ((v_i * 9) % 35);
        v_yuk      := 15 + ((v_i * 5) % 25);
        v_kg       := 1.5 + ((v_i * 2) % 14);
        v_sigorta  := (v_i % 3 = 0);
        v_deger    := CASE WHEN v_sigorta THEN 1500 + (v_i * 250) ELSE 0 END;
        v_oncelik  := CASE WHEN v_i % 4 = 0 THEN 'HIZLI' ELSE 'STANDART' END;
        v_gun_geri := 6 + (v_i * 7); -- Son 4-5 aya yayılan gerçekçi trend

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[1 + (v_i % 10)], '532-' || LPAD((200 + v_i)::TEXT, 3, '0') || '-' || LPAD((1000 + v_i * 37)::TEXT, 4, '0'),
            'alici' || v_i || '@example.com', v_adres, v_cikis, v_varis,
            v_en, v_boy, v_yuk, v_kg, v_icerik_list[1 + (v_i % 10)],
            'Teslimat öncesi arama yapılabilir.', v_oncelik, 'ADRES', NULL,
            v_sigorta, v_deger, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );

        -- Geçmiş tarihli trend oluştur (gönderi + fatura + ilk hareket)
        UPDATE gonderi
           SET olusturma_tarihi = CURRENT_TIMESTAMP - make_interval(days => v_gun_geri),
               tahmini_teslim_tarihi = CASE
                   -- Her 4 gönderiden biri gecikmeli teslim edilecek şekilde ayarla
                   WHEN v_i IN (3, 7, 11, 15) THEN CURRENT_TIMESTAMP - make_interval(days => v_gun_geri - 1)
                   ELSE CURRENT_TIMESTAMP + INTERVAL '5 days'
               END
         WHERE gonderi_id = v_gid;

        UPDATE fatura SET kesim_tarihi = CURRENT_TIMESTAMP - make_interval(days => v_gun_geri) WHERE gonderi_id = v_gid;
        UPDATE gonderi_hareket SET islem_zamani = CURRENT_TIMESTAMP - make_interval(days => v_gun_geri) WHERE gonderi_id = v_gid;

        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Çıkış şubesinde tartım ve etiketleme tamamlandı.');
        CALL sp_durum_guncelle(v_gid, 'YOLDA', v_cikis, 'Şehirlerarası transfer aracına yüklendi.');
        CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', v_varis, 'Varış şubesinden kurye dağıtımına çıktı.');
        CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', v_varis, 'Alıcıya kimlik kontrolü ile teslim edildi.');

        -- Teslim tarihi tarihçesini hizala (gecikmeli olanlarda tahmini tarihten 14 saat sonra)
        UPDATE gonderi
           SET teslim_tarihi = CASE
                   WHEN v_i IN (3, 7, 11, 15) THEN tahmini_teslim_tarihi + INTERVAL '14 hours'
                   ELSE olusturma_tarihi + INTERVAL '28 hours'
               END
         WHERE gonderi_id = v_gid;

        -- Değerlendirmeler (ilk 14 teslim edilmiş gönderiyi değerlendir, kalanlar değerlendirmeye açık)
        IF v_i <= 14 AND v_kurye_id IS NOT NULL THEN
            INSERT INTO degerlendirme (gonderi_id, kurye_id, musteri_id, puan, hiz_puani, paket_durum_puani, iletisim_puani, yorum)
            VALUES (
                v_gid, v_kurye_id, v_gonderen,
                CASE WHEN v_i IN (3, 7, 11) THEN 3 ELSE CASE WHEN v_i % 2 = 0 THEN 5 ELSE 4 END END,
                CASE WHEN v_i IN (3, 7, 11) THEN 2 ELSE 5 END,
                5,
                CASE WHEN v_i % 3 = 0 THEN 4 ELSE 5 END,
                CASE
                    WHEN v_i IN (3, 7, 11) THEN 'Teslimat biraz gecikti ancak paket sağlam ulaştı.'
                    WHEN v_i % 2 = 0 THEN 'Çok hızlı ve özenli teslimat, kurye son derece nazikti.'
                    ELSE 'Zamanında ve sorunsuz teslim aldım, teşekkür ederim.'
                END
            );
        END IF;
    END LOOP;

    -- Demo müşteri (Ahmet Yılmaz, ID=13) için 2 adet değerlendirilmemiş TESLIM_EDILDI gönderi
    -- (Biri zamanında, biri gecikmeli -> Ahmet'in hesabında gecikme kuponu da oluşsun!)
    CALL sp_gonderi_olustur(
        13, 'Selin Akın', '532-455-8899', 'selin.akin@example.com', 1, 2, 1,
        30, 40, 20, 2.5, 'Teknik kitap seti', 'Kapıda teslim ediniz.', 'STANDART', 'ADRES', NULL,
        TRUE, 1800.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    UPDATE gonderi SET takip_no = 'CF-DEMO-TSLM01', olusturma_tarihi = CURRENT_TIMESTAMP - INTERVAL '4 days',
           tahmini_teslim_tarihi = CURRENT_TIMESTAMP + INTERVAL '1 day' WHERE gonderi_id = v_gid;
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'İstanbul Anadolu şubesine kabul edildi.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Ankara aktarma hattına sevk edildi.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Ankara Çankaya dağıtımına çıkarıldı.');
    CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', 1, 'Alıcıya zamanında teslim edildi.');

    CALL sp_gonderi_olustur(
        13, 'Orhan Yılmaz', '535-777-2211', 'orhan@example.com', 2, 1, 2,
        50, 40, 30, 1.0, 'Hafif ama hacimli ambalaj kolisi (20 Desi örneği)', 'Güvenliğe bırakılabilir.', 'STANDART', 'ADRES', NULL,
        FALSE, 0, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    UPDATE gonderi SET takip_no = 'CF-DEMO-GCK001', olusturma_tarihi = CURRENT_TIMESTAMP - INTERVAL '6 days',
           tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '18 hours' WHERE gonderi_id = v_gid;
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 1, 'Ankara Merkez şubesine alındı.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 1, 'İstanbul hattında transferde.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 2, 'Kadıköy dağıtım bölgesinde.');
    CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', 2, 'Yoğun trafik nedeniyle gecikmeli teslim edildi.');

    -- ------------------------------------------------------------------------
    -- B) 6 HAZIRLANDI GÖNDERİ (Demo müşteri iptal + şubeye alma akışı için)
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..6 LOOP
        v_gonderen := CASE WHEN v_i <= 2 THEN 13 ELSE 14 + v_i END;
        v_cikis    := 1 + ((v_i - 1) % 5);
        v_varis    := 1 + (v_i % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[v_i], '534-500-110' || v_i, 'alici.h' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            25, 30, 18, 2.2, v_icerik_list[v_i], 'Kırılacak etiketli paket.',
            CASE WHEN v_i = 1 THEN 'HIZLI' ELSE 'STANDART' END, 'ADRES', NULL,
            (v_i = 1), CASE WHEN v_i = 1 THEN 2400.00 ELSE 0 END, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        IF v_i = 1 THEN
            UPDATE gonderi SET takip_no = 'CF-DEMO-HZR001' WHERE gonderi_id = v_gid;
        END IF;
    END LOOP;

    -- ------------------------------------------------------------------------
    -- C) 6 SUBEDE GÖNDERİ
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..6 LOOP
        v_gonderen := CASE WHEN v_i = 1 THEN 13 ELSE 15 + v_i END;
        v_cikis    := 1 + (v_i % 5);
        v_varis    := 1 + ((v_i + 1) % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[1 + (v_i % 10)], '536-600-220' || v_i, 'alici.s' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            32, 38, 22, 4.5, v_icerik_list[1 + (v_i % 10)], 'Şube çıkışı bekleniyor.',
            'STANDART', 'ADRES', NULL, (v_i <= 2), CASE WHEN v_i <= 2 THEN 3200.00 ELSE 0 END, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Gönderi çıkış şubesinde ayrıştırmaya alındı.');
        IF v_i = 1 THEN
            UPDATE gonderi SET takip_no = 'CF-DEMO-SBE001' WHERE gonderi_id = v_gid;
        END IF;
    END LOOP;

    -- ------------------------------------------------------------------------
    -- D) 7 YOLDA GÖNDERİ (Biri demo animasyonlu dağıtıma çıkarma + biri sigortalı hasar demosu)
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..7 LOOP
        v_gonderen := CASE WHEN v_i <= 2 THEN 13 ELSE 16 + v_i END;
        v_cikis    := CASE WHEN v_i <= 2 THEN 2 ELSE 1 + (v_i % 5) END;
        v_varis    := CASE WHEN v_i <= 2 THEN 1 ELSE 1 + ((v_i + 2) % 5) END;
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[1 + ((v_i + 2) % 10)], '537-700-330' || v_i, 'alici.y' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            35, 45, 25, 3.8, v_icerik_list[1 + ((v_i + 2) % 10)], 'Varış şubesine transfer ediliyor.',
            CASE WHEN v_i = 1 THEN 'HIZLI' ELSE 'STANDART' END, 'ADRES', NULL,
            (v_i <= 3), CASE WHEN v_i <= 3 THEN 4500.00 ELSE 0 END, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Şube kabulü tamamlandı.');
        CALL sp_durum_guncelle(v_gid, 'YOLDA', v_cikis, 'Ana hat transfer aracı ile yola çıktı.');

        IF v_i = 1 THEN
            -- Demo: kurye@cargoflow.com (kurye_id=1) üzerine ata, canlı Dağıtıma Çıkar animasyonu için hazır!
            UPDATE gonderi SET takip_no = 'CF-DEMO-YLD001' WHERE gonderi_id = v_gid;
            CALL sp_kurye_ata(v_gid, 1, v_kurye_id, v_takip);
        ELSIF v_i = 2 THEN
            -- Demo: Sigortalı YOLDA gönderi (Hasarlı bildirilince otomatik tazminat açılır)
            UPDATE gonderi SET takip_no = 'CF-DEMO-SGR001' WHERE gonderi_id = v_gid;
            CALL sp_kurye_ata(v_gid, 1, v_kurye_id, v_takip);
        ELSIF v_i = 7 THEN
            -- Aktif gecikmiş gönderi örneği (v_geciken_gonderiler view'ında görünsün)
            UPDATE gonderi SET olusturma_tarihi = CURRENT_TIMESTAMP - INTERVAL '5 days',
                   tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '20 hours' WHERE gonderi_id = v_gid;
        END IF;
    END LOOP;

    -- ------------------------------------------------------------------------
    -- E) 8 DAGITIMDA GÖNDERİ (İçinde 2 Gecikmiş Demo + 3 Akıllı Dolap Teslimatı)
    -- ------------------------------------------------------------------------
    -- E.1: Canlı SLA Gecikme Demosu (sistem tarihini değiştirmeden teslim edilince %15 kupon üretir!)
    CALL sp_gonderi_olustur(
        13, 'Canan Yıldız', '532-888-1122', 'canan@example.com', 1, 3, 1,
        28, 36, 20, 3.0, 'Elektronik tablet kılıfı ve aksesuar', 'Teslimatta imza alınacaktır.',
        'STANDART', 'ADRES', NULL, TRUE, 2800.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    UPDATE gonderi
       SET takip_no = 'CF-DEMO-SLA001',
           olusturma_tarihi = CURRENT_TIMESTAMP - INTERVAL '4 days',
           tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '12 hours'
     WHERE gonderi_id = v_gid;
    CALL sp_kurye_ata(v_gid, 1, v_kurye_id, v_takip);
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 3, 'İzmir Konak şubesinde işleme alındı.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 3, 'Ankara aktarma merkezine sevk edildi.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Kurye dağıtımında (tahmini teslim süresi aşıldı).');

    -- E.2: Canlı Akıllı Kargo Dolabı Demosu (Bilinen PIN: 482915 -> BCrypt hash olarak güncellenir)
    CALL sp_gonderi_olustur(
        13, 'Ahmet Yılmaz', '532-123-4567', 'musteri@cargoflow.com', NULL, 2, 1,
        25, 30, 15, 1.8, 'Kablosuz kulaklık ve şarj cihazı', '7/24 Kızılay Metro dolabından teslim alınacak.',
        'HIZLI', 'DOLAP', 1, TRUE, 3500.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    UPDATE gonderi SET takip_no = 'CF-DEMO-DLP001' WHERE gonderi_id = v_gid;
    CALL sp_kurye_ata(v_gid, 1, v_kurye_id, v_takip);
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'İstanbul Anadolu şubesine kabul edildi.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Ankara ekspres hattında yola çıktı.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Kurye paketi akıllı kargo dolabına yönlendirdi.');
    CALL sp_dolaba_yerlestir(v_gid);
    -- Demo sunumu için bilinen 6 haneli PIN'i (482915) BCrypt hash olarak kaydet (asla düz metin değil!)
    UPDATE dolap_teslim
       SET pin_kodu = crypt('482915', gen_salt('bf', 8)),
           pin_son_kullanma = CURRENT_TIMESTAMP + INTERVAL '72 hours'
     WHERE gonderi_id = v_gid;

    -- E.3: İkinci Akıllı Dolap Gönderisi (İstanbul Kadıköy Rıhtım Dolabı - YERLESTIRILDI)
    CALL sp_gonderi_olustur(
        14, 'Zeynep Arslan', '535-412-8890', 'zeynep@cargoflow.com', NULL, 1, 2,
        35, 42, 24, 3.2, 'Spor giyim paketi', 'Kadıköy Rıhtım dolabına bırakınız.',
        'STANDART', 'DOLAP', 3, FALSE, 0, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 1, 'Ankara Merkez şubeye alındı.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 1, 'İstanbul hattına sevk edildi.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 2, 'Kadıköy kurye dağıtımında.');
    CALL sp_dolaba_yerlestir(v_gid);

    -- E.4: Üçüncü Akıllı Dolap Gönderisi (Ankara Armada AVM Dolabı - REZERVE / YOLDA)
    CALL sp_gonderi_olustur(
        15, 'Elif Korkmaz', '536-214-7712', 'elif@cargoflow.com', NULL, 4, 1,
        40, 45, 30, 5.0, 'Küçük mutfak robotu', 'Armada AVM dolabına teslim.',
        'STANDART', 'DOLAP', 2, TRUE, 2200.00, NULL,
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 4, 'Bursa Nilüfer şubesine alındı.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 4, 'Ankara yönüne transferde.');

    -- E.5..E.8: 4 Adet Standart Dağıtımda Gönderi (biri aktif gecikmiş)
    FOR v_i IN 1..4 LOOP
        v_gonderen := 17 + v_i;
        v_cikis    := 1 + (v_i % 5);
        v_varis    := 1 + ((v_i + 1) % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[v_i + 3], '538-800-440' || v_i, 'alici.d' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            24, 32, 16, 2.0, v_icerik_list[v_i + 3], 'Teslimat öncesi zil çalınız.',
            'STANDART', 'ADRES', NULL, FALSE, 0, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Şube kabulü yapıldı.');
        CALL sp_durum_guncelle(v_gid, 'YOLDA', v_cikis, 'Transfer aracında.');
        CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', v_varis, 'Kurye dağıtıma çıktı.');

        IF v_i = 2 THEN
            UPDATE gonderi SET olusturma_tarihi = CURRENT_TIMESTAMP - INTERVAL '5 days',
                   tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '26 hours' WHERE gonderi_id = v_gid;
        END IF;
    END LOOP;

    -- ------------------------------------------------------------------------
    -- F) 3 HASARLI GÖNDERİ (Sigortalı -> Otomatik Tazminat Talebi: BEKLEMEDE, ONAYLANDI, REDDEDILDI)
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..3 LOOP
        v_gonderen := CASE WHEN v_i = 1 THEN 13 ELSE 22 + v_i END;
        v_cikis    := v_i;
        v_varis    := v_i + 1;
        v_adres    := v_varis;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[v_i + 5], '539-900-550' || v_i, 'alici.hs' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            40, 50, 30, 6.0, 'Hassas cam ve elektronik donanım', 'Dikkat kırılabilir.',
            'HIZLI', 'ADRES', NULL, TRUE, (2500 + v_i * 1500)::NUMERIC, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Şubeye kabul edildi.');
        CALL sp_durum_guncelle(v_gid, 'YOLDA', v_cikis, 'Transfer sırasında sevkiyatta.');
        -- trg_hasar_tazminat otomatik tazminat_talebi oluşturur
        CALL sp_durum_guncelle(v_gid, 'HASARLI', v_varis, 'Aktarma sırasında ambalaj hasarı tespit edildi.');

        IF v_i = 2 THEN
            UPDATE tazminat_talebi
               SET durum = 'ONAYLANDI',
                   karar_zamani = CURRENT_TIMESTAMP - INTERVAL '1 day',
                   aciklama = 'Hasar tutanağı doğrulandı, tazminat ödemesi onaylandı.'
             WHERE gonderi_id = v_gid;
        ELSIF v_i = 3 THEN
            UPDATE tazminat_talebi
               SET durum = 'REDDEDILDI',
                   karar_zamani = CURRENT_TIMESTAMP - INTERVAL '2 days',
                   aciklama = 'Yetersiz iç ambalajlama nedeniyle sigorta kapsamı dışında değerlendirildi.'
             WHERE gonderi_id = v_gid;
        END IF;
    END LOOP;

    -- ------------------------------------------------------------------------
    -- G) 3 İADE GÖNDERİ
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..3 LOOP
        v_gonderen := 25 + v_i;
        v_cikis    := 1 + (v_i % 5);
        v_varis    := 1 + ((v_i + 2) % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[v_i], '541-100-660' || v_i, 'alici.id' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            22, 28, 15, 1.5, 'Giyim ve aksesuar paketi', 'Alıcı adreste bulunamazsa arayınız.',
            'STANDART', 'ADRES', NULL, FALSE, 0, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_durum_guncelle(v_gid, 'SUBEDE', v_cikis, 'Çıkış şubesinde işleme alındı.');
        CALL sp_durum_guncelle(v_gid, 'YOLDA', v_cikis, 'Transfer aracında.');
        CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', v_varis, 'Dağıtıma çıkarıldı.');
        CALL sp_durum_guncelle(v_gid, 'IADE', v_varis, 'Alıcı adreste bulunamadığı için göndericiye iade edildi.');
    END LOOP;

    -- ------------------------------------------------------------------------
    -- H) 3 İPTAL GÖNDERİ (Kuponlu gönderi dahil + iptal testi)
    -- ------------------------------------------------------------------------
    FOR v_i IN 1..3 LOOP
        v_gonderen := 28 + v_i;
        v_cikis    := 1 + ((v_i + 1) % 5);
        v_varis    := 1 + ((v_i + 3) % 5);
        v_adres    := CASE v_varis WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 3 WHEN 4 THEN 4 ELSE 5 END;

        CALL sp_gonderi_olustur(
            v_gonderen, v_alici_list[v_i + 2], '542-200-770' || v_i, 'alici.ip' || v_i || '@example.com',
            v_adres, v_cikis, v_varis,
            20, 25, 12, 1.2, 'Belgeler ve klasör', 'Acil değildir.',
            'STANDART', 'ADRES', NULL, FALSE, 0, NULL,
            v_gid, v_takip, v_tutar, v_pin, v_kurye_id
        );
        CALL sp_gonderi_iptal(v_gid, 'Gönderici plan değişikliği nedeniyle gönderiyi iptal etti.');
    END LOOP;

    -- Bir adet kupon kullanılmış tamamlanmış gönderi (kupon kullanım oranı raporu için)
    CALL sp_gonderi_olustur(
        14, 'Selçuk Kaya', '543-444-5566', 'selcuk@example.com', 1, 2, 1,
        30, 35, 20, 3.0, 'Kuponlu kitap siparişi', 'Hafta içi teslim.',
        'STANDART', 'ADRES', NULL, FALSE, 0, 'HOSGELDIN10',
        v_gid, v_takip, v_tutar, v_pin, v_kurye_id
    );
    CALL sp_durum_guncelle(v_gid, 'SUBEDE', 2, 'Şubeye alındı.');
    CALL sp_durum_guncelle(v_gid, 'YOLDA', 2, 'Ankara hattında.');
    CALL sp_durum_guncelle(v_gid, 'DAGITIMDA', 1, 'Dağıtımda.');
    CALL sp_durum_guncelle(v_gid, 'TESLIM_EDILDI', 1, 'Başarıyla teslim edildi.');

    PERFORM set_config('app.current_user', '', TRUE);
END $$;
