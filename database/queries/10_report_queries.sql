-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 10_report_queries.sql : 10 Yönetim Raporu SQL Sorguları
-- ============================================================================

-- RAPOR 1: Şube Bazlı Gönderi Sayısı ve Gelir
SELECT
    s.sube_id,
    s.sube_adi,
    b.il,
    b.ilce,
    COUNT(g.gonderi_id) AS toplam_gonderi,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'IPTAL') AS iptal_edilen,
    CASE
        WHEN COUNT(g.gonderi_id) = 0 THEN 0.00
        ELSE ROUND(COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') * 100.0 / COUNT(g.gonderi_id), 2)
    END AS teslim_orani,
    COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_gelir,
    COALESCE(ROUND(AVG(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 2), 0.00) AS ortalama_ucret
FROM sube s
JOIN bolge b ON b.bolge_id = s.bolge_id
LEFT JOIN gonderi g ON g.cikis_sube_id = s.sube_id
LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
GROUP BY s.sube_id, s.sube_adi, b.il, b.ilce
ORDER BY toplam_gelir DESC, toplam_gonderi DESC;

-- RAPOR 2: Kurye Performans Raporu (CTE ile fan-out engellenmiş)
WITH teslim_cte AS (
    SELECT
        kurye_id,
        COUNT(*) FILTER (WHERE durum = 'TESLIM_EDILDI') AS teslim_sayisi,
        COALESCE(ROUND(AVG(EXTRACT(EPOCH FROM (teslim_tarihi - olusturma_tarihi)) / 3600.0)
                 FILTER (WHERE durum = 'TESLIM_EDILDI' AND teslim_tarihi IS NOT NULL), 2), 0.00) AS ort_teslim_saat
    FROM gonderi
    WHERE kurye_id IS NOT NULL
    GROUP BY kurye_id
),
gecikme_cte AS (
    SELECT kurye_id, COUNT(*) AS gecikme_sayisi, COALESCE(ROUND(AVG(gecikme_saat), 2), 0.00) AS ort_gecikme_saat
    FROM gecikme_log
    WHERE kurye_id IS NOT NULL
    GROUP BY kurye_id
),
puan_cte AS (
    SELECT kurye_id, COUNT(*) AS degerlendirme_sayisi, COALESCE(ROUND(AVG(puan)::NUMERIC, 2), 0.00) AS ort_musteri_puani
    FROM degerlendirme
    GROUP BY kurye_id
)
SELECT
    k.kurye_id,
    u.ad || ' ' || u.soyad AS kurye_ad_soyad,
    s.sube_adi,
    b.bolge_adi,
    k.mevcut_yuk,
    k.gunluk_kapasite,
    k.performans_puani,
    COALESCE(t.teslim_sayisi, 0) AS teslim_sayisi,
    COALESCE(t.ort_teslim_saat, 0.00) AS ort_teslim_saat,
    COALESCE(g.gecikme_sayisi, 0) AS gecikme_sayisi,
    COALESCE(p.degerlendirme_sayisi, 0) AS degerlendirme_sayisi,
    COALESCE(p.ort_musteri_puani, 0.00) AS ort_musteri_puani
FROM kurye k
JOIN kullanici u ON u.kullanici_id = k.kullanici_id
JOIN sube s ON s.sube_id = k.sube_id
JOIN bolge b ON b.bolge_id = k.bolge_id
LEFT JOIN teslim_cte t ON t.kurye_id = k.kurye_id
LEFT JOIN gecikme_cte g ON g.kurye_id = k.kurye_id
LEFT JOIN puan_cte p ON p.kurye_id = k.kurye_id
ORDER BY k.performans_puani DESC, teslim_sayisi DESC;

-- RAPOR 3: Bölgelere Göre Gecikme Oranı
WITH bolge_teslim AS (
    SELECT
        s.bolge_id,
        COUNT(g.gonderi_id) AS toplam_gonderi,
        COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
        COUNT(g.gonderi_id) FILTER (WHERE g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP) AS aktif_geciken
    FROM gonderi g
    JOIN sube s ON s.sube_id = g.varis_sube_id
    GROUP BY s.bolge_id
),
bolge_gecikme AS (
    SELECT
        s.bolge_id,
        COUNT(gl.log_id) AS tamamlanan_gecikme,
        COALESCE(ROUND(AVG(gl.gecikme_saat), 2), 0.00) AS ort_gecikme_saat
    FROM gecikme_log gl
    JOIN sube s ON s.sube_id = gl.sube_id
    GROUP BY s.bolge_id
)
SELECT
    b.bolge_id,
    b.il,
    b.ilce,
    b.bolge_adi,
    COALESCE(bt.toplam_gonderi, 0) AS toplam_gonderi,
    COALESCE(bt.teslim_edilen, 0) AS teslim_edilen,
    COALESCE(bg.tamamlanan_gecikme, 0) AS geciken_teslimat,
    COALESCE(bt.aktif_geciken, 0) AS aktif_geciken,
    CASE
        WHEN COALESCE(bt.teslim_edilen, 0) = 0 THEN 0.00
        ELSE ROUND(COALESCE(bg.tamamlanan_gecikme, 0) * 100.0 / bt.teslim_edilen, 2)
    END AS gecikme_orani,
    COALESCE(bg.ort_gecikme_saat, 0.00) AS ort_gecikme_saat
FROM bolge b
LEFT JOIN bolge_teslim bt ON bt.bolge_id = b.bolge_id
LEFT JOIN bolge_gecikme bg ON bg.bolge_id = b.bolge_id
ORDER BY gecikme_orani DESC, geciken_teslimat DESC;

-- RAPOR 4: Müşteri Gönderi Geçmişi
SELECT
    u.kullanici_id,
    u.ad || ' ' || u.soyad AS musteri_ad_soyad,
    u.email,
    u.telefon,
    COUNT(g.gonderi_id) AS toplam_gonderi,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'IPTAL') AS iptal_edilen,
    COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_harcama,
    MAX(g.olusturma_tarihi) AS son_gonderi_tarihi
FROM kullanici u
LEFT JOIN gonderi g ON g.gonderen_id = u.kullanici_id
LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
WHERE u.rol = 'MUSTERI'
GROUP BY u.kullanici_id, u.ad, u.soyad, u.email, u.telefon
HAVING COUNT(g.gonderi_id) > 0
ORDER BY toplam_gonderi DESC, toplam_harcama DESC;

-- RAPOR 5: Aylık Gönderi Trendi
SELECT
    TO_CHAR(DATE_TRUNC('month', g.olusturma_tarihi), 'YYYY-MM') AS ay,
    COUNT(g.gonderi_id) AS toplam_gonderi,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'IPTAL') AS iptal_edilen,
    COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'HASARLI') AS hasarli_gonderi,
    COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS aylik_gelir,
    COALESCE(ROUND(AVG(g.desi), 2), 0.00) AS ortalama_desi
FROM gonderi g
LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
GROUP BY DATE_TRUNC('month', g.olusturma_tarihi)
ORDER BY ay ASC;

-- RAPOR 6: En Yoğun Şubeler ve En Çok Gönderi Yapan Müşteriler
-- 6A: En yoğun şubeler (alt sorgu ile)
SELECT
    s.sube_adi,
    b.il,
    (SELECT COUNT(*) FROM gonderi g WHERE g.cikis_sube_id = s.sube_id) AS cikis_sayisi,
    (SELECT COUNT(*) FROM gonderi g WHERE g.varis_sube_id = s.sube_id) AS varis_sayisi,
    (SELECT COUNT(*) FROM gonderi g WHERE g.cikis_sube_id = s.sube_id OR g.varis_sube_id = s.sube_id) AS toplam_yogunluk
FROM sube s
JOIN bolge b ON b.bolge_id = s.bolge_id
ORDER BY toplam_yogunluk DESC;

-- 6B: En çok gönderi yapan müşteriler (TOP 10)
SELECT
    u.ad || ' ' || u.soyad AS musteri_ad_soyad,
    u.email,
    COUNT(g.gonderi_id) AS gonderi_sayisi,
    COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_tutar
FROM kullanici u
JOIN gonderi g ON g.gonderen_id = u.kullanici_id
LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
WHERE u.rol = 'MUSTERI'
GROUP BY u.kullanici_id, u.ad, u.soyad, u.email
ORDER BY gonderi_sayisi DESC, toplam_tutar DESC
LIMIT 10;

-- RAPOR 7: Fatura ve Desi / Gerçek Ağırlık Karşılaştırma Raporu
SELECT
    g.takip_no,
    u.ad || ' ' || u.soyad AS gonderen,
    cs.sube_adi || ' -> ' || vs.sube_adi AS rota,
    g.gercek_agirlik_kg,
    f.hesaplanan_desi,
    f.kullanilan_agirlik_tipi,
    f.mesafe_km,
    f.ara_tutar,
    f.indirim_tutari,
    f.sigorta_bedeli,
    f.toplam_tutar,
    f.kesim_tarihi
FROM fatura f
JOIN gonderi g ON g.gonderi_id = f.gonderi_id
JOIN kullanici u ON u.kullanici_id = g.gonderen_id
JOIN sube cs ON cs.sube_id = g.cikis_sube_id
JOIN sube vs ON vs.sube_id = g.varis_sube_id
ORDER BY f.kesim_tarihi DESC;

-- RAPOR 8: Kargo Dolabı Doluluk Oranı ve Kullanım Sıklığı
WITH kullanim AS (
    SELECT dolap_id, COUNT(*) AS toplam_kullanim,
           COUNT(*) FILTER (WHERE durum = 'TESLIM_ALINDI') AS tamamlanan_teslim
    FROM dolap_teslim
    GROUP BY dolap_id
)
SELECT
    d.dolap_id,
    d.dolap_adi,
    b.il,
    b.ilce,
    s.sube_adi,
    SUM(dgk.toplam_goz) AS toplam_goz,
    SUM(dgk.bos_goz) AS bos_goz,
    SUM(dgk.toplam_goz - dgk.bos_goz) AS dolu_goz,
    ROUND(SUM(dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0 / NULLIF(SUM(dgk.toplam_goz), 0), 2) AS doluluk_orani,
    COALESCE(k.toplam_kullanim, 0) AS toplam_kullanim,
    COALESCE(k.tamamlanan_teslim, 0) AS tamamlanan_teslim
FROM dolap d
JOIN sube s ON s.sube_id = d.sube_id
JOIN bolge b ON b.bolge_id = d.bolge_id
JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id
LEFT JOIN kullanim k ON k.dolap_id = d.dolap_id
GROUP BY d.dolap_id, d.dolap_adi, b.il, b.ilce, s.sube_adi, k.toplam_kullanim, k.tamamlanan_teslim
ORDER BY doluluk_orani DESC, toplam_kullanim DESC;

-- RAPOR 9: Kupon Kullanım Oranı
SELECT
    COUNT(*) AS toplam_kupon,
    COUNT(*) FILTER (WHERE kullanildi_mi = TRUE) AS kullanilan_kupon,
    COUNT(*) FILTER (WHERE kullanildi_mi = FALSE AND son_kullanma >= CURRENT_TIMESTAMP) AS aktif_kupon,
    COUNT(*) FILTER (WHERE kullanildi_mi = FALSE AND son_kullanma < CURRENT_TIMESTAMP) AS suresi_dolan_kupon,
    COUNT(*) FILTER (WHERE kaynak_gonderi_id IS NOT NULL) AS gecikme_kaynakli_kupon,
    CASE
        WHEN COUNT(*) = 0 THEN 0.00
        ELSE ROUND(COUNT(*) FILTER (WHERE kullanildi_mi = TRUE) * 100.0 / COUNT(*), 2)
    END AS kullanim_orani,
    COALESCE((SELECT SUM(indirim_tutari) FROM fatura), 0.00) AS toplam_indirim_tutari
FROM kupon;

-- RAPOR 10: Tazminat Talepleri ve Toplam Tazminat Tutarı
SELECT
    t.talep_id,
    g.takip_no,
    u.ad || ' ' || u.soyad AS musteri_ad_soyad,
    s.beyan_edilen_deger,
    s.sigorta_bedeli,
    t.talep_tutari,
    t.durum,
    t.olusturma_zamani,
    t.karar_zamani,
    t.aciklama
FROM tazminat_talebi t
JOIN gonderi g ON g.gonderi_id = t.gonderi_id
JOIN sigorta s ON s.sigorta_id = t.sigorta_id
JOIN kullanici u ON u.kullanici_id = g.gonderen_id
ORDER BY t.olusturma_zamani DESC;
