package com.cargoflow.repository;

import com.cargoflow.dto.DashboardSummaryDto;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.*;

/**
 * Yönetici Dashboard istatistiklerini, grafik serilerini ve 10 ticari raporu
 * doğrudan PostgreSQL verilerinden üreten repository sınıfı.
 */
@Repository
public class ReportRepository {

    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DashboardSummaryDto getDashboardSummary() {
        return jdbc.queryForObject(
                """
                SELECT
                    (SELECT COUNT(*) FROM gonderi) AS toplam_gonderi,
                    (SELECT COUNT(*) FROM gonderi WHERE durum IN ('HAZIRLANDI', 'SUBEDE')) AS hazirlanan_gonderi,
                    (SELECT COUNT(*) FROM gonderi WHERE durum = 'YOLDA') AS yoldaki_gonderi,
                    (SELECT COUNT(*) FROM gonderi WHERE durum = 'DAGITIMDA') AS dagitimdaki_gonderi,
                    (SELECT COUNT(*) FROM gonderi WHERE durum = 'TESLIM_EDILDI') AS teslim_edilen_gonderi,
                    (SELECT COUNT(*) FROM v_geciken_gonderiler) AS geciken_gonderi,
                    (SELECT COUNT(*) FROM kurye WHERE aktif = TRUE) AS aktif_kurye,
                    (SELECT COUNT(*) FROM tazminat_talebi WHERE durum = 'BEKLEMEDE') AS bekleyen_tazminat,
                    COALESCE((SELECT SUM(f.toplam_tutar) FROM fatura f JOIN gonderi g ON g.gonderi_id = f.gonderi_id WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_gelir,
                    COALESCE((SELECT ROUND(SUM(toplam_goz - bos_goz)::NUMERIC * 100.0 / NULLIF(SUM(toplam_goz), 0), 2) FROM dolap_goz_kapasite), 0.00) AS dolap_doluluk_orani
                """,
                (rs, n) -> {
                    DashboardSummaryDto dto = new DashboardSummaryDto();
                    dto.setToplamGonderi(rs.getLong("toplam_gonderi"));
                    dto.setHazirlananGonderi(rs.getLong("hazirlanan_gonderi"));
                    dto.setYoldakiGonderi(rs.getLong("yoldaki_gonderi"));
                    dto.setDagitimdakiGonderi(rs.getLong("dagitimdaki_gonderi"));
                    dto.setTeslimEdilenGonderi(rs.getLong("teslim_edilen_gonderi"));
                    dto.setGecikenGonderi(rs.getLong("geciken_gonderi"));
                    dto.setAktifKurye(rs.getLong("aktif_kurye"));
                    dto.setBekleyenTazminat(rs.getLong("bekleyen_tazminat"));
                    dto.setToplamGelir(rs.getBigDecimal("toplam_gelir"));
                    dto.setDolapDolulukOrani(rs.getBigDecimal("dolap_doluluk_orani"));
                    return dto;
                }
        );
    }

    /**
     * sp_sube_rapor stored procedure çağrısı.
     */
    public Map<String, Object> callBranchReportProcedure(Long subeId, LocalDate baslangic, LocalDate bitis) {
        return jdbc.execute((ConnectionCallback<Map<String, Object>>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_sube_rapor(?, ?, ?, ?, ?, ?, ?)")) {
                cs.setLong(1, subeId);
                if (baslangic != null) cs.setTimestamp(2, Timestamp.valueOf(baslangic.atStartOfDay()));
                else cs.setNull(2, Types.TIMESTAMP);
                if (bitis != null) cs.setTimestamp(3, Timestamp.valueOf(bitis.plusDays(1).atStartOfDay()));
                else cs.setNull(3, Types.TIMESTAMP);
                cs.registerOutParameter(4, Types.BIGINT);
                cs.registerOutParameter(5, Types.BIGINT);
                cs.registerOutParameter(6, Types.NUMERIC);
                cs.registerOutParameter(7, Types.NUMERIC);
                cs.execute();

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("toplamGonderi", cs.getLong(4));
                out.put("teslimEdilen", cs.getLong(5));
                out.put("teslimOrani", cs.getBigDecimal(6) != null ? cs.getBigDecimal(6) : BigDecimal.ZERO);
                out.put("toplamGelir", cs.getBigDecimal(7) != null ? cs.getBigDecimal(7) : BigDecimal.ZERO);
                return out;
            }
        });
    }

    // Dashboard grafik verileri
    public List<Map<String, Object>> getStatusDistribution() {
        return jdbc.queryForList(
                "SELECT durum, COUNT(*) AS adet FROM gonderi GROUP BY durum ORDER BY adet DESC"
        );
    }

    public List<Map<String, Object>> getDelayTrend() {
        return jdbc.queryForList(
                """
                SELECT TO_CHAR(DATE_TRUNC('month', g.olusturma_tarihi), 'YYYY-MM') AS ay,
                       COUNT(g.gonderi_id) AS toplam,
                       COUNT(gl.log_id) AS geciken
                FROM gonderi g
                LEFT JOIN gecikme_log gl ON gl.gonderi_id = g.gonderi_id
                GROUP BY DATE_TRUNC('month', g.olusturma_tarihi)
                ORDER BY ay ASC
                """
        );
    }

    // RAPOR 1: Şube bazlı gönderi sayısı ve gelir (tarih, şube ve durum filtreli)
    public List<Map<String, Object>> reportBranchRevenue(LocalDate baslangic, LocalDate bitis, Long subeId, String durum) {
        StringBuilder sql = new StringBuilder("""
                SELECT
                    s.sube_id,
                    s.sube_adi,
                    b.il,
                    b.ilce,
                    s.performans_puani,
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
                """);
        List<Object> params = new ArrayList<>();
        if (baslangic != null) {
            sql.append(" AND g.olusturma_tarihi >= ?");
            params.add(Timestamp.valueOf(baslangic.atStartOfDay()));
        }
        if (bitis != null) {
            sql.append(" AND g.olusturma_tarihi < ?");
            params.add(Timestamp.valueOf(bitis.plusDays(1).atStartOfDay()));
        }
        if (durum != null && !durum.isBlank()) {
            sql.append(" AND g.durum = ?");
            params.add(durum);
        }
        sql.append(" LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id WHERE 1=1");
        if (subeId != null) {
            sql.append(" AND s.sube_id = ?");
            params.add(subeId);
        }
        sql.append(" GROUP BY s.sube_id, s.sube_adi, b.il, b.ilce, s.performans_puani ORDER BY toplam_gelir DESC, toplam_gonderi DESC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // RAPOR 2: Kurye performans raporu
    public List<Map<String, Object>> reportCourierPerformance(Long subeId, Long kuryeId) {
        StringBuilder sql = new StringBuilder("""
                WITH teslim_cte AS (
                    SELECT kurye_id,
                           COUNT(*) FILTER (WHERE durum = 'TESLIM_EDILDI') AS teslim_sayisi,
                           COALESCE(ROUND(AVG(EXTRACT(EPOCH FROM (teslim_tarihi - olusturma_tarihi)) / 3600.0)
                                    FILTER (WHERE durum = 'TESLIM_EDILDI' AND teslim_tarihi IS NOT NULL), 2), 0.00) AS ort_teslim_saat
                    FROM gonderi WHERE kurye_id IS NOT NULL GROUP BY kurye_id
                ),
                gecikme_cte AS (
                    SELECT kurye_id, COUNT(*) AS gecikme_sayisi, COALESCE(ROUND(AVG(gecikme_saat), 2), 0.00) AS ort_gecikme_saat
                    FROM gecikme_log WHERE kurye_id IS NOT NULL GROUP BY kurye_id
                ),
                puan_cte AS (
                    SELECT kurye_id, COUNT(*) AS degerlendirme_sayisi, COALESCE(ROUND(AVG(puan)::NUMERIC, 2), 0.00) AS ort_musteri_puani
                    FROM degerlendirme GROUP BY kurye_id
                )
                SELECT k.kurye_id, u.ad || ' ' || u.soyad AS kurye_ad_soyad,
                       s.sube_adi, b.bolge_adi, k.mevcut_yuk, k.gunluk_kapasite,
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
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (subeId != null) {
            sql.append(" AND k.sube_id = ?");
            params.add(subeId);
        }
        if (kuryeId != null) {
            sql.append(" AND k.kurye_id = ?");
            params.add(kuryeId);
        }
        sql.append(" ORDER BY k.performans_puani DESC, teslim_sayisi DESC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // RAPOR 3: Bölgelere göre gecikme oranı
    public List<Map<String, Object>> reportRegionDelays() {
        return jdbc.queryForList("""
                WITH bolge_teslim AS (
                    SELECT s.bolge_id,
                           COUNT(g.gonderi_id) AS toplam_gonderi,
                           COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
                           COUNT(g.gonderi_id) FILTER (WHERE g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP) AS aktif_geciken
                    FROM gonderi g
                    JOIN sube s ON s.sube_id = g.varis_sube_id
                    GROUP BY s.bolge_id
                ),
                bolge_gecikme AS (
                    SELECT s.bolge_id, COUNT(gl.log_id) AS geciken_teslimat,
                           COALESCE(ROUND(AVG(gl.gecikme_saat), 2), 0.00) AS ort_gecikme_saat
                    FROM gecikme_log gl
                    JOIN sube s ON s.sube_id = gl.sube_id
                    GROUP BY s.bolge_id
                )
                SELECT b.bolge_id, b.il, b.ilce, b.bolge_adi,
                       COALESCE(bt.toplam_gonderi, 0) AS toplam_gonderi,
                       COALESCE(bt.teslim_edilen, 0) AS teslim_edilen,
                       COALESCE(bg.geciken_teslimat, 0) AS geciken_teslimat,
                       COALESCE(bt.aktif_geciken, 0) AS aktif_geciken,
                       CASE WHEN COALESCE(bt.teslim_edilen, 0) = 0 THEN 0.00
                            ELSE ROUND(COALESCE(bg.geciken_teslimat, 0) * 100.0 / bt.teslim_edilen, 2) END AS gecikme_orani,
                       COALESCE(bg.ort_gecikme_saat, 0.00) AS ort_gecikme_saat
                FROM bolge b
                LEFT JOIN bolge_teslim bt ON bt.bolge_id = b.bolge_id
                LEFT JOIN bolge_gecikme bg ON bg.bolge_id = b.bolge_id
                ORDER BY gecikme_orani DESC, geciken_teslimat DESC
                """);
    }

    // RAPOR 4: Müşteri gönderi geçmişi
    public List<Map<String, Object>> reportCustomerHistory(String arama) {
        StringBuilder sql = new StringBuilder("""
                SELECT u.kullanici_id, u.ad || ' ' || u.soyad AS musteri_ad_soyad,
                       u.email, u.telefon,
                       COUNT(g.gonderi_id) AS toplam_gonderi,
                       COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
                       COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'IPTAL') AS iptal_edilen,
                       COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_harcama,
                       MAX(g.olusturma_tarihi) AS son_gonderi_tarihi
                FROM kullanici u
                LEFT JOIN gonderi g ON g.gonderen_id = u.kullanici_id
                LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
                WHERE u.rol = 'MUSTERI'
                """);
        List<Object> params = new ArrayList<>();
        if (arama != null && !arama.isBlank()) {
            sql.append(" AND (LOWER(u.ad || ' ' || u.soyad) LIKE LOWER(?) OR LOWER(u.email) LIKE LOWER(?))");
            String p = "%" + arama.trim() + "%";
            params.add(p);
            params.add(p);
        }
        sql.append(" GROUP BY u.kullanici_id, u.ad, u.soyad, u.email, u.telefon HAVING COUNT(g.gonderi_id) > 0 ORDER BY toplam_gonderi DESC, toplam_harcama DESC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // RAPOR 5: Aylık gönderi trendi
    public List<Map<String, Object>> reportMonthlyTrend(LocalDate baslangic, LocalDate bitis, Long subeId) {
        StringBuilder sql = new StringBuilder("""
                SELECT TO_CHAR(DATE_TRUNC('month', g.olusturma_tarihi), 'YYYY-MM') AS ay,
                       COUNT(g.gonderi_id) AS toplam_gonderi,
                       COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'TESLIM_EDILDI') AS teslim_edilen,
                       COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'IPTAL') AS iptal_edilen,
                       COUNT(g.gonderi_id) FILTER (WHERE g.durum = 'HASARLI') AS hasarli_gonderi,
                       COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS aylik_gelir,
                       COALESCE(ROUND(AVG(g.desi), 2), 0.00) AS ortalama_desi
                FROM gonderi g
                LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (baslangic != null) {
            sql.append(" AND g.olusturma_tarihi >= ?");
            params.add(Timestamp.valueOf(baslangic.atStartOfDay()));
        }
        if (bitis != null) {
            sql.append(" AND g.olusturma_tarihi < ?");
            params.add(Timestamp.valueOf(bitis.plusDays(1).atStartOfDay()));
        }
        if (subeId != null) {
            sql.append(" AND (g.cikis_sube_id = ? OR g.varis_sube_id = ?)");
            params.add(subeId);
            params.add(subeId);
        }
        sql.append(" GROUP BY DATE_TRUNC('month', g.olusturma_tarihi) ORDER BY ay ASC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // RAPOR 6: En yoğun şubeler ve en çok gönderi yapan müşteriler
    public List<Map<String, Object>> reportBusiestBranches() {
        return jdbc.queryForList("SELECT * FROM v_sube_istatistik ORDER BY toplam_islem_hacmi DESC");
    }

    public List<Map<String, Object>> reportTopCustomers() {
        return jdbc.queryForList("""
                SELECT u.ad || ' ' || u.soyad AS musteri_ad_soyad, u.email,
                       COUNT(g.gonderi_id) AS gonderi_sayisi,
                       COALESCE(SUM(f.toplam_tutar) FILTER (WHERE g.durum <> 'IPTAL'), 0.00) AS toplam_tutar
                FROM kullanici u
                JOIN gonderi g ON g.gonderen_id = u.kullanici_id
                LEFT JOIN fatura f ON f.gonderi_id = g.gonderi_id
                WHERE u.rol = 'MUSTERI'
                GROUP BY u.kullanici_id, u.ad, u.soyad, u.email
                ORDER BY gonderi_sayisi DESC, toplam_tutar DESC
                LIMIT 10
                """);
    }

    // RAPOR 7: Fatura ve desi/gerçek ağırlık karşılaştırma raporu
    public List<Map<String, Object>> reportInvoiceDesiComparison(LocalDate baslangic, LocalDate bitis, Long subeId) {
        StringBuilder sql = new StringBuilder("""
                SELECT g.takip_no, u.ad || ' ' || u.soyad AS gonderen,
                       cs.sube_adi || ' → ' || vs.sube_adi AS rota,
                       g.gercek_agirlik_kg, f.hesaplanan_desi, f.kullanilan_agirlik_tipi,
                       f.mesafe_km, f.ara_tutar, f.indirim_tutari, f.sigorta_bedeli,
                       f.toplam_tutar, f.kesim_tarihi
                FROM fatura f
                JOIN gonderi g ON g.gonderi_id = f.gonderi_id
                JOIN kullanici u ON u.kullanici_id = g.gonderen_id
                JOIN sube cs ON cs.sube_id = g.cikis_sube_id
                JOIN sube vs ON vs.sube_id = g.varis_sube_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (baslangic != null) {
            sql.append(" AND f.kesim_tarihi >= ?");
            params.add(Timestamp.valueOf(baslangic.atStartOfDay()));
        }
        if (bitis != null) {
            sql.append(" AND f.kesim_tarihi < ?");
            params.add(Timestamp.valueOf(bitis.plusDays(1).atStartOfDay()));
        }
        if (subeId != null) {
            sql.append(" AND (g.cikis_sube_id = ? OR g.varis_sube_id = ?)");
            params.add(subeId);
            params.add(subeId);
        }
        sql.append(" ORDER BY f.kesim_tarihi DESC LIMIT 100");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // RAPOR 8: Kargo dolabı doluluk oranı
    public List<Map<String, Object>> reportLockerOccupancy() {
        return jdbc.queryForList("""
                WITH kullanim AS (
                    SELECT dolap_id, COUNT(*) AS toplam_kullanim,
                           COUNT(*) FILTER (WHERE durum = 'TESLIM_ALINDI') AS tamamlanan_teslim
                    FROM dolap_teslim GROUP BY dolap_id
                )
                SELECT d.dolap_id, d.dolap_adi, b.il, b.ilce, s.sube_adi,
                       SUM(dgk.toplam_goz) AS toplam_goz,
                       SUM(dgk.bos_goz) AS bos_goz,
                       SUM(dgk.toplam_goz - dgk.bos_goz) AS dolu_goz,
                       COALESCE(ROUND(SUM(dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0 / NULLIF(SUM(dgk.toplam_goz), 0), 2), 0.00) AS doluluk_orani,
                       COALESCE(k.toplam_kullanim, 0) AS toplam_kullanim,
                       COALESCE(k.tamamlanan_teslim, 0) AS tamamlanan_teslim
                FROM dolap d
                JOIN sube s ON s.sube_id = d.sube_id
                JOIN bolge b ON b.bolge_id = d.bolge_id
                JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id
                LEFT JOIN kullanim k ON k.dolap_id = d.dolap_id
                GROUP BY d.dolap_id, d.dolap_adi, b.il, b.ilce, s.sube_adi, k.toplam_kullanim, k.tamamlanan_teslim
                ORDER BY doluluk_orani DESC, toplam_kullanim DESC
                """);
    }

    // RAPOR 9: Kupon kullanım oranı
    public Map<String, Object> reportCouponSummary() {
        return jdbc.queryForMap("""
                SELECT
                    COUNT(*) AS toplam_kupon,
                    COUNT(*) FILTER (WHERE kullanildi_mi = TRUE) AS kullanilan_kupon,
                    COUNT(*) FILTER (WHERE kullanildi_mi = FALSE AND son_kullanma >= CURRENT_TIMESTAMP) AS aktif_kupon,
                    COUNT(*) FILTER (WHERE kullanildi_mi = FALSE AND son_kullanma < CURRENT_TIMESTAMP) AS suresi_dolan_kupon,
                    COUNT(*) FILTER (WHERE kaynak_gonderi_id IS NOT NULL) AS gecikme_kaynakli_kupon,
                    CASE WHEN COUNT(*) = 0 THEN 0.00
                         ELSE ROUND(COUNT(*) FILTER (WHERE kullanildi_mi = TRUE) * 100.0 / COUNT(*), 2) END AS kullanim_orani,
                    COALESCE((SELECT SUM(indirim_tutari) FROM fatura), 0.00) AS toplam_indirim_tutari
                FROM kupon
                """);
    }

    public List<Map<String, Object>> reportCouponDetails() {
        return jdbc.queryForList("""
                SELECT k.kod, u.ad || ' ' || u.soyad AS musteri_ad_soyad,
                       k.indirim_orani, k.kullanildi_mi, k.son_kullanma, k.olusturma_nedeni
                FROM kupon k
                JOIN kullanici u ON u.kullanici_id = k.kullanici_id
                ORDER BY k.olusturma_tarihi DESC
                """);
    }

    // RAPOR 10: Tazminat talepleri ve toplam tazminat tutarı
    public List<Map<String, Object>> reportCompensationClaims(String durum) {
        StringBuilder sql = new StringBuilder("""
                SELECT t.talep_id, g.takip_no, u.ad || ' ' || u.soyad AS musteri_ad_soyad,
                       s.beyan_edilen_deger, s.sigorta_bedeli, t.talep_tutari,
                       t.durum, t.olusturma_zamani, t.karar_zamani, t.aciklama
                FROM tazminat_talebi t
                JOIN gonderi g ON g.gonderi_id = t.gonderi_id
                JOIN sigorta s ON s.sigorta_id = t.sigorta_id
                JOIN kullanici u ON u.kullanici_id = g.gonderen_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (durum != null && !durum.isBlank()) {
            sql.append(" AND t.durum = ?");
            params.add(durum);
        }
        sql.append(" ORDER BY t.olusturma_zamani DESC");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    public Map<String, Object> reportCompensationSummary() {
        return jdbc.queryForMap("""
                SELECT
                    COUNT(*) AS toplam_talep,
                    COUNT(*) FILTER (WHERE durum = 'BEKLEMEDE') AS bekleyen_talep,
                    COUNT(*) FILTER (WHERE durum = 'ONAYLANDI') AS onaylanan_talep,
                    COUNT(*) FILTER (WHERE durum = 'REDDEDILDI') AS reddedilen_talep,
                    COALESCE(SUM(talep_tutari), 0.00) AS toplam_talep_tutari,
                    COALESCE(SUM(talep_tutari) FILTER (WHERE durum = 'ONAYLANDI'), 0.00) AS onaylanan_tutar
                FROM tazminat_talebi
                """);
    }
}
