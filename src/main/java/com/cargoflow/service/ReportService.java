package com.cargoflow.service;

import com.cargoflow.dto.DashboardSummaryDto;
import com.cargoflow.repository.CourierRepository;
import com.cargoflow.repository.ReportRepository;
import com.cargoflow.util.CsvExportUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard istatistiklerini, grafik serilerini ve 10 ticari raporu yönetir.
 */
@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final CourierRepository courierRepository;

    public ReportService(ReportRepository reportRepository, CourierRepository courierRepository) {
        this.reportRepository = reportRepository;
        this.courierRepository = courierRepository;
    }

    public DashboardSummaryDto getDashboardSummary() {
        return reportRepository.getDashboardSummary();
    }

    public Map<String, Object> getDashboardCharts() {
        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("aylikTrend", reportRepository.reportMonthlyTrend(null, null, null));
        charts.put("durumDagilimi", reportRepository.getStatusDistribution());
        charts.put("kuryePerformans", reportRepository.reportCourierPerformance(null, null));
        charts.put("subeGelir", reportRepository.reportBranchRevenue(null, null, null, null));
        return charts;
    }

    public Map<String, Object> getCourierPerformanceSummary(Long kuryeId) {
        return courierRepository.callCourierPerformance(kuryeId);
    }

    public Map<String, Object> getBranchPeriodSummary(Long subeId, LocalDate baslangic, LocalDate bitis) {
        return reportRepository.callBranchReportProcedure(subeId, baslangic, bitis);
    }

    public List<Map<String, Object>> getBranchRevenueReport(LocalDate baslangic, LocalDate bitis, Long subeId, String durum) {
        return reportRepository.reportBranchRevenue(baslangic, bitis, subeId, durum);
    }

    public List<Map<String, Object>> getCourierPerformanceReport(Long subeId, Long kuryeId) {
        return reportRepository.reportCourierPerformance(subeId, kuryeId);
    }

    public List<Map<String, Object>> getRegionDelayReport() {
        return reportRepository.reportRegionDelays();
    }

    public List<Map<String, Object>> getCustomerHistoryReport(String arama) {
        return reportRepository.reportCustomerHistory(arama);
    }

    public List<Map<String, Object>> getMonthlyTrendReport(LocalDate baslangic, LocalDate bitis, Long subeId) {
        return reportRepository.reportMonthlyTrend(baslangic, bitis, subeId);
    }

    public List<Map<String, Object>> getBusiestBranchesReport() {
        return reportRepository.reportBusiestBranches();
    }

    public List<Map<String, Object>> getTopCustomersReport() {
        return reportRepository.reportTopCustomers();
    }

    public List<Map<String, Object>> getInvoiceDesiReport(LocalDate baslangic, LocalDate bitis, Long subeId) {
        return reportRepository.reportInvoiceDesiComparison(baslangic, bitis, subeId);
    }

    public List<Map<String, Object>> getLockerOccupancyReport() {
        return reportRepository.reportLockerOccupancy();
    }

    public Map<String, Object> getCouponSummaryReport() {
        return reportRepository.reportCouponSummary();
    }

    public List<Map<String, Object>> getCouponDetailsReport() {
        return reportRepository.reportCouponDetails();
    }

    public List<Map<String, Object>> getCompensationClaimsReport(String durum) {
        return reportRepository.reportCompensationClaims(durum);
    }

    public Map<String, Object> getCompensationSummaryReport() {
        return reportRepository.reportCompensationSummary();
    }

    public byte[] exportReportCsv(String tip, LocalDate baslangic, LocalDate bitis, Long subeId, Long kuryeId, String durum, String arama) {
        return switch (tip) {
            case "sube-gelir" -> CsvExportUtil.toCsv(
                    List.of("Şube Adı", "İl", "İlçe", "Toplam Gönderi", "Teslim Edilen", "İptal", "Teslim Oranı (%)", "Toplam Gelir (TL)", "Ort. Ücret (TL)"),
                    List.of("sube_adi", "il", "ilce", "toplam_gonderi", "teslim_edilen", "iptal_edilen", "teslim_orani", "toplam_gelir", "ortalama_ucret"),
                    getBranchRevenueReport(baslangic, bitis, subeId, durum)
            );
            case "kurye-performans" -> CsvExportUtil.toCsv(
                    List.of("Kurye", "Şube", "Bölge", "Mevcut Yük", "Kapasite", "Performans Puanı", "Teslim Sayısı", "Ort. Süre (Saat)", "Müşteri Puanı"),
                    List.of("kurye_ad_soyad", "sube_adi", "bolge_adi", "mevcut_yuk", "gunluk_kapasite", "performans_puani", "teslim_sayisi", "ort_teslim_saat", "ort_musteri_puani"),
                    getCourierPerformanceReport(subeId, kuryeId)
            );
            case "fatura-desi" -> CsvExportUtil.toCsv(
                    List.of("Takip No", "Gönderen", "Rota", "Gerçek Ağırlık (kg)", "Hesaplanan Desi", "Baz Tipi", "Mesafe (km)", "Ara Tutar", "Toplam (TL)"),
                    List.of("takip_no", "gonderen", "rota", "gercek_agirlik_kg", "hesaplanan_desi", "kullanilan_agirlik_tipi", "mesafe_km", "ara_tutar", "toplam_tutar"),
                    getInvoiceDesiReport(baslangic, bitis, subeId)
            );
            default -> CsvExportUtil.toCsv(
                    List.of("Ay", "Toplam Gönderi", "Teslim Edilen", "İptal", "Hasarlı", "Aylık Gelir (TL)", "Ort. Desi"),
                    List.of("ay", "toplam_gonderi", "teslim_edilen", "iptal_edilen", "hasarli_gonderi", "aylik_gelir", "ortalama_desi"),
                    getMonthlyTrendReport(baslangic, bitis, subeId)
            );
        };
    }
}
