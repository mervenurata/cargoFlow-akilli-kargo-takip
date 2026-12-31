-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 07_views.sql : Raporlama ve Operasyonel View Tanımları (5 Temel View)
-- ============================================================================

-- 1. v_geciken_gonderiler: Henüz teslim edilmemiş, iptal veya iade ile kapanmamış
--    ancak tahmini teslim süresi geçmiş aktif gönderileri canlı hesaplar.
CREATE OR REPLACE VIEW v_geciken_gonderiler AS
SELECT
    g.gonderi_id,
    g.takip_no,
    g.durum,
    g.teslim_tipi,
    g.olusturma_tarihi,
    g.tahmini_teslim_tarihi,
    ROUND(EXTRACT(EPOCH FROM (CURRENT_TIMESTAMP - g.tahmini_teslim_tarihi)) / 3600.0, 2) AS gecikme_saat,
    g.alici_ad,
    g.alici_telefon,
    u_g.kullanici_id AS gonderen_id,
    u_g.ad || ' ' || u_g.soyad AS gonderen_ad_soyad,
    cs.sube_adi AS cikis_sube_adi,
    vs.sube_id AS varis_sube_id,
    vs.sube_adi AS varis_sube_adi,
    b.il AS varis_il,
    b.ilce AS varis_ilce,
    b.bolge_adi AS varis_bolge_adi,
    g.kurye_id,
    COALESCE(u_k.ad || ' ' || u_k.soyad, 'Atama Bekliyor') AS kurye_ad_soyad
FROM gonderi g
JOIN kullanici u_g ON u_g.kullanici_id = g.gonderen_id
JOIN sube cs ON cs.sube_id = g.cikis_sube_id
JOIN sube vs ON vs.sube_id = g.varis_sube_id
JOIN bolge b ON b.bolge_id = vs.bolge_id
LEFT JOIN kurye k ON k.kurye_id = g.kurye_id
LEFT JOIN kullanici u_k ON u_k.kullanici_id = k.kullanici_id
WHERE g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE')
  AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP;

-- 2. v_gonderi_takip: Müşteri takip ekranı için gönderi, hareket ve şube bilgisi birleşimi.
CREATE OR REPLACE VIEW v_gonderi_takip AS
SELECT
    g.gonderi_id,
    g.takip_no,
    g.durum AS guncel_durum,
    g.teslim_tipi,
    g.oncelik,
    g.alici_ad,
    g.en_cm,
    g.boy_cm,
    g.yukseklik_cm,
    g.gercek_agirlik_kg,
    g.desi,
    g.ucret,
    g.mesafe_km,
    g.olusturma_tarihi,
    g.tahmini_teslim_tarihi,
    g.teslim_tarihi,
    (g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP) AS gecikmis_mi,
    cs.sube_adi AS cikis_sube_adi,
    cs_b.il AS cikis_il,
    vs.sube_adi AS varis_sube_adi,
    vs_b.il AS varis_il,
    COALESCE(u_k.ad || ' ' || u_k.soyad, 'Atama Bekliyor') AS kurye_ad_soyad,
    h.hareket_id,
    h.eski_durum,
    h.yeni_durum,
    h.aciklama AS hareket_aciklama,
    h.islem_zamani,
    hs.sube_adi AS hareket_sube_adi
FROM gonderi g
JOIN sube cs ON cs.sube_id = g.cikis_sube_id
JOIN bolge cs_b ON cs_b.bolge_id = cs.bolge_id
JOIN sube vs ON vs.sube_id = g.varis_sube_id
JOIN bolge vs_b ON vs_b.bolge_id = vs.bolge_id
LEFT JOIN kurye k ON k.kurye_id = g.kurye_id
LEFT JOIN kullanici u_k ON u_k.kullanici_id = k.kullanici_id
LEFT JOIN gonderi_hareket h ON h.gonderi_id = g.gonderi_id
LEFT JOIN sube hs ON hs.sube_id = h.sube_id;

-- 3. v_kurye_yuk_durumu: Kurye bazında kapasite, doluluk yüzdesi, teslimat ve gerçek müşteri puanı.
CREATE OR REPLACE VIEW v_kurye_yuk_durumu AS
WITH teslim_ozet AS (
    SELECT
        kurye_id,
        COUNT(*) FILTER (WHERE durum = 'TESLIM_EDILDI') AS tamamlanan_teslimat,
        COUNT(*) FILTER (WHERE durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE')) AS aktif_gonderi_sayisi
    FROM gonderi
    WHERE kurye_id IS NOT NULL
    GROUP BY kurye_id
),
puan_ozet AS (
    SELECT
        kurye_id,
        COUNT(*) AS degerlendirme_sayisi,
        ROUND(AVG(puan)::NUMERIC, 2) AS ortalama_musteri_puani
    FROM degerlendirme
    GROUP BY kurye_id
)
SELECT
    k.kurye_id,
    k.kullanici_id,
    u.ad || ' ' || u.soyad AS kurye_ad_soyad,
    u.email,
    u.telefon,
    s.sube_id,
    s.sube_adi,
    b.bolge_id,
    b.bolge_adi,
    b.il,
    b.ilce,
    a.arac_id,
    COALESCE(a.plaka, 'Atanmamış') AS arac_plaka,
    COALESCE(a.tip, '-') AS arac_tipi,
    k.gunluk_kapasite,
    k.mevcut_yuk,
    (k.gunluk_kapasite - k.mevcut_yuk) AS kalan_kapasite,
    ROUND((k.mevcut_yuk::NUMERIC * 100.0) / k.gunluk_kapasite, 2) AS doluluk_yuzdesi,
    k.performans_puani,
    k.aktif,
    COALESCE(t.tamamlanan_teslimat, 0) AS tamamlanan_teslimat,
    COALESCE(t.aktif_gonderi_sayisi, 0) AS aktif_gonderi_sayisi,
    COALESCE(p.degerlendirme_sayisi, 0) AS degerlendirme_sayisi,
    COALESCE(p.ortalama_musteri_puani, 0.00) AS ortalama_musteri_puani
FROM kurye k
JOIN kullanici u ON u.kullanici_id = k.kullanici_id
JOIN sube s ON s.sube_id = k.sube_id
JOIN bolge b ON b.bolge_id = k.bolge_id
LEFT JOIN arac a ON a.arac_id = k.arac_id
LEFT JOIN teslim_ozet t ON t.kurye_id = k.kurye_id
LEFT JOIN puan_ozet p ON p.kurye_id = k.kurye_id;

-- 4. v_sube_istatistik: Şube bazında gönderi sayısı, teslim oranı ve toplam gelir (fan-out önlenmiş CTE).
CREATE OR REPLACE VIEW v_sube_istatistik AS
WITH cikis_ozet AS (
    SELECT
        g.cikis_sube_id AS sube_id,
        COUNT(g.gonderi_id) AS cikis_gonderi_sayisi,
        COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS cikis_teslim_sayisi,
        COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_gelir
    FROM gonderi g
    LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
    GROUP BY g.cikis_sube_id
),
varis_ozet AS (
    SELECT
        g.varis_sube_id AS sube_id,
        COUNT(g.gonderi_id) AS varis_gonderi_sayisi,
        COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS varis_teslim_sayisi,
        COUNT(g.gonderi_id) FILTER (WHERE g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP) AS aktif_geciken_sayisi
    FROM gonderi g
    GROUP BY g.varis_sube_id
),
kurye_ozet AS (
    SELECT sube_id, COUNT(*) FILTER (WHERE aktif = TRUE) AS aktif_kurye_sayisi
    FROM kurye
    GROUP BY sube_id
)
SELECT
    s.sube_id,
    s.sube_adi,
    b.il,
    b.ilce,
    b.bolge_adi,
    s.performans_puani,
    s.aktif,
    COALESCE(c.cikis_gonderi_sayisi, 0) AS cikis_gonderi_sayisi,
    COALESCE(v.varis_gonderi_sayisi, 0) AS varis_gonderi_sayisi,
    COALESCE(c.cikis_gonderi_sayisi, 0) + COALESCE(v.varis_gonderi_sayisi, 0) AS toplam_islem_hacmi,
    COALESCE(v.varis_teslim_sayisi, 0) AS teslim_edilen_sayisi,
    CASE
        WHEN COALESCE(v.varis_gonderi_sayisi, 0) = 0 THEN 0.00
        ELSE ROUND((v.varis_teslim_sayisi::NUMERIC * 100.0) / v.varis_gonderi_sayisi, 2)
    END AS teslim_orani,
    COALESCE(c.toplam_gelir, 0.00) AS toplam_gelir,
    COALESCE(v.aktif_geciken_sayisi, 0) AS aktif_geciken_sayisi,
    COALESCE(k.aktif_kurye_sayisi, 0) AS aktif_kurye_sayisi
FROM sube s
JOIN bolge b ON b.bolge_id = s.bolge_id
LEFT JOIN cikis_ozet c ON c.sube_id = s.sube_id
LEFT JOIN varis_ozet v ON v.sube_id = s.sube_id
LEFT JOIN kurye_ozet k ON k.sube_id = s.sube_id;

-- 5. v_dolap_doluluk: Akıllı kargo dolabı ve göz boyutu bazında kapasite ve doluluk oranı.
CREATE OR REPLACE VIEW v_dolap_doluluk AS
SELECT
    d.dolap_id,
    d.dolap_adi,
    d.konum_aciklama,
    d.aktif,
    s.sube_id,
    s.sube_adi,
    b.bolge_id,
    b.il,
    b.ilce,
    b.bolge_adi,
    dgk.goz_boyutu,
    dgk.toplam_goz,
    dgk.bos_goz,
    (dgk.toplam_goz - dgk.bos_goz) AS dolu_veya_rezerve_goz,
    CASE
        WHEN dgk.toplam_goz = 0 THEN 0.00
        ELSE ROUND(((dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0) / dgk.toplam_goz, 2)
    END AS doluluk_yuzdesi,
    dgk.maks_en_cm,
    dgk.maks_boy_cm,
    dgk.maks_yukseklik_cm
FROM dolap d
JOIN sube s ON s.sube_id = d.sube_id
JOIN bolge b ON b.bolge_id = d.bolge_id
JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id;
