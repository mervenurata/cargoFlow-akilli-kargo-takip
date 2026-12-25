package com.cargoflow.controller;

import com.cargoflow.dto.EvaluationRequest;
import com.cargoflow.dto.PricePreviewResponse;
import com.cargoflow.model.*;
import com.cargoflow.repository.BranchRepository;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.security.SecurityUtils;
import com.cargoflow.service.AuthService;
import com.cargoflow.service.LockerService;
import com.cargoflow.service.ReportService;
import com.cargoflow.service.ShipmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * Dinamik fiyat önizleme, varış şubesine göre akıllı filtreleme, kupon listeleme,
 * animasyonlu dağıtım güncelleme, dolap PIN teslimatı ve grafik verileri için JSON uç noktaları.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final ShipmentService shipmentService;
    private final LockerService lockerService;
    private final AuthService authService;
    private final BranchRepository branchRepository;
    private final ReportService reportService;

    public ApiController(ShipmentService shipmentService,
                         LockerService lockerService,
                         AuthService authService,
                         BranchRepository branchRepository,
                         ReportService reportService) {
        this.shipmentService = shipmentService;
        this.lockerService = lockerService;
        this.authService = authService;
        this.branchRepository = branchRepository;
        this.reportService = reportService;
    }

    /**
     * Gönderi sihirbazı için canlı fiyat, desi, indirim, sigorta ve tahmini teslim önizlemesi.
     */
    @GetMapping("/fiyat-onizle")
    public ResponseEntity<Map<String, Object>> previewPrice(
            @RequestParam Long cikisSubeId,
            @RequestParam Long varisSubeId,
            @RequestParam BigDecimal enCm,
            @RequestParam BigDecimal boyCm,
            @RequestParam BigDecimal yukseklikCm,
            @RequestParam BigDecimal agirlikKg,
            @RequestParam(defaultValue = "STANDART") String oncelik,
            @RequestParam(defaultValue = "false") boolean sigortaSecildi,
            @RequestParam(defaultValue = "0") BigDecimal beyanEdilenDeger,
            @RequestParam(required = false) String kuponKodu) {

        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        PricePreviewResponse resp = shipmentService.previewPrice(
                user.getKullaniciId(), cikisSubeId, varisSubeId,
                enCm, boyCm, yukseklikCm, agirlikKg, oncelik,
                sigortaSecildi, beyanEdilenDeger, kuponKodu
        );
        return ResponseEntity.ok(Map.of("basarili", true, "veri", resp));
    }

    /**
     * Varış şubesine göre o ildeki bölgeleri, müşterinin uyumlu adreslerini
     * ve paketin sığabileceği uygun kargo dolaplarını dinamik filtreler.
     */
    @GetMapping("/varis-secenekleri")
    public ResponseEntity<Map<String, Object>> destinationOptions(
            @RequestParam Long varisSubeId,
            @RequestParam(required = false) BigDecimal enCm,
            @RequestParam(required = false) BigDecimal boyCm,
            @RequestParam(required = false) BigDecimal yukseklikCm) {

        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Sube varisSube = branchRepository.findBranchById(varisSubeId).orElse(null);
        if (varisSube == null) {
            return ResponseEntity.badRequest().body(Map.of("basarili", false, "mesaj", "Seçilen varış şubesi bulunamadı."));
        }

        String gozBoyutu = null;
        boolean dolabaSigar = true;
        if (enCm != null && boyCm != null && yukseklikCm != null
                && enCm.compareTo(BigDecimal.ZERO) > 0
                && boyCm.compareTo(BigDecimal.ZERO) > 0
                && yukseklikCm.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal desi = enCm.multiply(boyCm).multiply(yukseklikCm)
                    .divide(BigDecimal.valueOf(3000), 2, java.math.RoundingMode.HALF_UP);
            if (desi.compareTo(BigDecimal.valueOf(5)) <= 0) gozBoyutu = "KUCUK";
            else if (desi.compareTo(BigDecimal.valueOf(20)) <= 0) gozBoyutu = "ORTA";
            else if (desi.compareTo(BigDecimal.valueOf(60)) <= 0) gozBoyutu = "BUYUK";
            else dolabaSigar = false;
        }

        List<Bolge> bolgeler = branchRepository.findRegionsByIl(varisSube.getIl());
        List<Adres> uyumluAdresler = authService.getUserAddressesByCity(user.getKullaniciId(), varisSube.getIl());
        List<Dolap> dolaplar = dolabaSigar
                ? lockerService.getEligibleLockersForDestination(varisSubeId, gozBoyutu, enCm, boyCm, yukseklikCm)
                : List.of();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("basarili", true);
        result.put("varisIl", varisSube.getIl());
        result.put("varisIlce", varisSube.getIlce());
        result.put("gozBoyutu", gozBoyutu);
        result.put("dolabaSigar", dolabaSigar);
        result.put("bolgeler", bolgeler);
        result.put("adresler", uyumluAdresler);
        result.put("dolaplar", dolaplar);
        return ResponseEntity.ok(result);
    }

    /**
     * Müşterinin kullanılabilir aktif indirim kuponlarını getirir.
     */
    @GetMapping("/kuponlarim")
    public ResponseEntity<Map<String, Object>> availableCoupons() {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        List<Kupon> kuponlar = shipmentService.getCustomerCoupons(user.getKullaniciId(), true);
        return ResponseEntity.ok(Map.of("basarili", true, "kuponlar", kuponlar));
    }

    /**
     * Animasyonlu dağıtıma çıkarma ve durum güncelleme için JSON uç noktası.
     * Animasyon yalnızca bu işlem backend'de başarıyla tamamlandığında başlar.
     */
    @PostMapping("/gonderi/{id}/durum")
    public ResponseEntity<Map<String, Object>> updateStatusApi(
            @PathVariable Long id,
            @RequestParam String yeniDurum,
            @RequestParam(required = false) String aciklama) {

        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        shipmentService.updateStatus(id, yeniDurum, aciklama, user);
        Gonderi guncel = shipmentService.getShipmentAuthorized(id, user);
        List<GonderiHareket> hareketler = shipmentService.getMovements(id);

        String mesaj = switch (yeniDurum) {
            case "DAGITIMDA" -> "Gönderi başarıyla dağıtıma çıkarıldı.";
            case "TESLIM_EDILDI" -> "Teslimat başarıyla tamamlandı.";
            case "HASARLI" -> "Hasarlı gönderi bildirimi oluşturuldu.";
            case "IADE" -> "Gönderi iade sürecine alındı.";
            case "SUBEDE" -> "Gönderi şubeye kabul edildi.";
            case "YOLDA" -> "Gönderi yola çıkarıldı.";
            default -> "Gönderi durumu güncellendi.";
        };

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("basarili", true);
        body.put("mesaj", mesaj);
        body.put("gonderi", guncel);
        body.put("hareketler", hareketler);
        return ResponseEntity.ok(body);
    }

    /**
     * Akıllı kargo dolabı fiziksel göz detaylarını döndürür.
     */
    @GetMapping("/dolap/{dolapId}/gozler")
    public ResponseEntity<Map<String, Object>> lockerCompartments(@PathVariable Long dolapId) {
        return ResponseEntity.ok(Map.of(
                "basarili", true,
                "kapasiteler", lockerService.getCapacities(dolapId),
                "gozler", lockerService.getCompartments(dolapId)
        ));
    }

    /**
     * Müşterinin 6 haneli PIN kodu ile akıllı dolaptan paket teslim alması.
     * Doğru PIN ile kapak açılma animasyonu tetiklenir; hatalı PIN'de açıklayıcı mesaj döner.
     */
    @PostMapping("/dolap/{gonderiId}/teslim-al")
    public ResponseEntity<Map<String, Object>> collectFromLocker(
            @PathVariable Long gonderiId,
            @RequestParam String pin) {

        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        lockerService.collectWithPin(gonderiId, pin, user);
        return ResponseEntity.ok(Map.of(
                "basarili", true,
                "mesaj", "PIN doğrulandı! Dolap kapağı açıldı ve teslimatınız başarıyla tamamlandı."
        ));
    }

    /**
     * Teslimat sonrası kurye değerlendirme AJAX uç noktası.
     */
    @PostMapping("/gonderi/{id}/degerlendir")
    public ResponseEntity<Map<String, Object>> submitEvaluationApi(
            @PathVariable Long id,
            @Valid @RequestBody EvaluationRequest req) {

        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        shipmentService.submitEvaluation(id, req, user);
        return ResponseEntity.ok(Map.of(
                "basarili", true,
                "mesaj", "Değerlendirmeniz için teşekkür ederiz!"
        ));
    }

    /**
     * Yönetici Dashboard grafik verileri (doğrudan PostgreSQL sorgularından).
     */
    @GetMapping("/admin/grafikler")
    public ResponseEntity<Map<String, Object>> adminCharts() {
        return ResponseEntity.ok(reportService.getDashboardCharts());
    }
}
