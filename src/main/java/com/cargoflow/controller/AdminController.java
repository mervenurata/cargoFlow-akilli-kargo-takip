package com.cargoflow.controller;

import com.cargoflow.dto.BranchForm;
import com.cargoflow.dto.CourierForm;
import com.cargoflow.dto.VehicleForm;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.model.*;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.security.SecurityUtils;
import com.cargoflow.service.AdminService;
import com.cargoflow.service.LockerService;
import com.cargoflow.service.ReportService;
import com.cargoflow.service.ShipmentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Şube Yöneticisi (Admin) paneli: dashboard, gönderiler, tüm CRUD ekranları,
 * kurye atama, işlem geçmişi ve ticari yönetim raporları.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final ShipmentService shipmentService;
    private final LockerService lockerService;
    private final ReportService reportService;

    public AdminController(AdminService adminService,
                           ShipmentService shipmentService,
                           LockerService lockerService,
                           ReportService reportService) {
        this.adminService = adminService;
        this.shipmentService = shipmentService;
        this.lockerService = lockerService;
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        CargoFlowUserDetails admin = SecurityUtils.getCurrentUser();
        model.addAttribute("user", admin);
        model.addAttribute("ozet", reportService.getDashboardSummary());
        model.addAttribute("sonGonderiler", adminService.getFilteredShipments(null, null, null).stream().limit(8).toList());
        model.addAttribute("kuryeler", adminService.getAllCouriers().stream().limit(6).toList());
        model.addAttribute("activeMenu", "dashboard");
        return "admin/dashboard";
    }

    // --- GÖNDERİ YÖNETİMİ ---
    @GetMapping("/gonderiler")
    public String shipments(@RequestParam(required = false) String arama,
                            @RequestParam(required = false) String durum,
                            @RequestParam(required = false) Long subeId,
                            Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("gonderiler", adminService.getFilteredShipments(arama, durum, subeId));
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("arama", arama);
        model.addAttribute("seciliDurum", durum);
        model.addAttribute("seciliSubeId", subeId);
        model.addAttribute("activeMenu", "gonderiler");
        return "admin/gonderiler";
    }

    @GetMapping("/gonderi/{id}")
    public String shipmentDetail(@PathVariable Long id, Model model) {
        CargoFlowUserDetails admin = SecurityUtils.getCurrentUser();
        Gonderi gonderi = shipmentService.getShipmentAuthorized(id, admin);
        model.addAttribute("user", admin);
        model.addAttribute("gonderi", gonderi);
        model.addAttribute("hareketler", shipmentService.getMovements(id));
        model.addAttribute("fatura", shipmentService.getInvoiceAuthorized(id, admin));
        model.addAttribute("dolapTeslim", shipmentService.getLockerDelivery(id));
        model.addAttribute("degerlendirme", shipmentService.getEvaluation(id));
        model.addAttribute("kuryeler", adminService.getAllCouriers());
        model.addAttribute("activeMenu", "gonderiler");
        return "admin/gonderi-detay";
    }

    @PostMapping("/gonderi/{id}/durum")
    public String updateShipmentStatus(@PathVariable Long id,
                                       @RequestParam String yeniDurum,
                                       @RequestParam(required = false) String aciklama,
                                       RedirectAttributes ra) {
        try {
            shipmentService.updateStatus(id, yeniDurum, aciklama, SecurityUtils.getCurrentUser());
            String mesaj = switch (yeniDurum) {
                case "SUBEDE" -> "Gönderi şubeye kabul edildi.";
                case "YOLDA" -> "Gönderi yola çıkarıldı.";
                case "DAGITIMDA" -> "Gönderi başarıyla dağıtıma çıkarıldı.";
                case "TESLIM_EDILDI" -> "Gönderi başarıyla teslim edildi.";
                case "HASARLI" -> "Hasarlı gönderi bildirimi kaydedildi.";
                case "IADE" -> "Gönderi iade sürecine alındı.";
                case "IPTAL" -> "Gönderi iptal edildi.";
                default -> "Gönderi durumu başarıyla güncellendi.";
            };
            ra.addFlashAttribute("basariMesaj", mesaj);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/gonderi/" + id;
    }

    @PostMapping("/gonderi/{id}/kurye-ata")
    public String assignCourier(@PathVariable Long id,
                                @RequestParam(required = false) Long kuryeId,
                                RedirectAttributes ra) {
        try {
            Map<String, Object> sonuc = shipmentService.assignCourier(id, kuryeId, SecurityUtils.getCurrentUser());
            if (sonuc.get("kuryeId") != null) {
                ra.addFlashAttribute("basariMesaj", "Kurye başarıyla atandı. " + sonuc.get("aciklama"));
            } else {
                ra.addFlashAttribute("uyariMesaj", String.valueOf(sonuc.get("aciklama")));
            }
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/gonderi/" + id;
    }

    @PostMapping("/gonderi/{id}/dolaba-yerlestir")
    public String placeInLockerAdmin(@PathVariable Long id, RedirectAttributes ra) {
        try {
            lockerService.placeParcelInLocker(id, SecurityUtils.getCurrentUser());
            ra.addFlashAttribute("basariMesaj", "Paket akıllı kargo dolabına yerleştirildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/gonderi/" + id;
    }

    // --- ŞUBE CRUD ---
    @GetMapping("/subeler")
    public String branches(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("branchForm", new BranchForm());
        model.addAttribute("activeMenu", "subeler");
        return "admin/subeler";
    }

    @PostMapping("/subeler")
    public String saveBranch(@Valid @ModelAttribute("branchForm") BranchForm form,
                             BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("hataMesaj", br.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/subeler";
        }
        try {
            adminService.saveBranch(form, SecurityUtils.getCurrentUser());
            ra.addFlashAttribute("basariMesaj", "Şube bilgileri başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/subeler";
    }

    @PostMapping("/subeler/{id}/sil")
    public String deleteBranch(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminService.deleteBranch(id, SecurityUtils.getCurrentUser());
            ra.addFlashAttribute("basariMesaj", "Şube kaydı silindi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/subeler";
    }

    // --- KURYE CRUD ---
    @GetMapping("/kuryeler")
    public String couriers(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("kuryeler", adminService.getAllCouriers());
        model.addAttribute("degerlendirmeler", adminService.getAllEvaluations());
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("araclar", adminService.getAllVehicles());
        model.addAttribute("courierForm", new CourierForm());
        model.addAttribute("activeMenu", "kuryeler");
        return "admin/kuryeler";
    }

    @PostMapping("/kuryeler")
    public String saveCourier(@Valid @ModelAttribute("courierForm") CourierForm form,
                              BindingResult br, RedirectAttributes ra) {
        if (form.getKuryeId() == null && br.hasErrors()) {
            ra.addFlashAttribute("hataMesaj", br.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/kuryeler";
        }
        try {
            adminService.saveCourier(form, SecurityUtils.getCurrentUser());
            ra.addFlashAttribute("basariMesaj", "Kurye kaydı başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/kuryeler";
    }

    @PostMapping("/kuryeler/{id}/sil")
    public String deleteCourier(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminService.deleteCourier(id, SecurityUtils.getCurrentUser());
            ra.addFlashAttribute("basariMesaj", "Kurye kaydı silindi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/kuryeler";
    }

    // --- ARAÇ CRUD ---
    @GetMapping("/araclar")
    public String vehicles(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("araclar", adminService.getAllVehicles());
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("vehicleForm", new VehicleForm());
        model.addAttribute("activeMenu", "araclar");
        return "admin/araclar";
    }

    @PostMapping("/araclar")
    public String saveVehicle(@Valid @ModelAttribute("vehicleForm") VehicleForm form,
                              BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("hataMesaj", br.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/araclar";
        }
        try {
            adminService.saveVehicle(form);
            ra.addFlashAttribute("basariMesaj", "Araç kaydı başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/araclar";
    }

    @PostMapping("/araclar/{id}/sil")
    public String deleteVehicle(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminService.deleteVehicle(id);
            ra.addFlashAttribute("basariMesaj", "Araç kaydı silindi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/araclar";
    }

    // --- BÖLGE CRUD ---
    @GetMapping("/bolgeler")
    public String regions(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("activeMenu", "bolgeler");
        return "admin/bolgeler";
    }

    @PostMapping("/bolgeler")
    public String saveRegion(@RequestParam(required = false) Long bolgeId,
                             @RequestParam String bolgeAdi,
                             @RequestParam String il,
                             @RequestParam String ilce,
                             RedirectAttributes ra) {
        try {
            adminService.saveRegion(bolgeId, bolgeAdi, il, ilce);
            ra.addFlashAttribute("basariMesaj", "Bölge kaydı başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/bolgeler";
    }

    @PostMapping("/bolgeler/{id}/sil")
    public String deleteRegion(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminService.deleteRegion(id);
            ra.addFlashAttribute("basariMesaj", "Bölge kaydı silindi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/bolgeler";
    }

    // --- MESAFE & TARİFE & KULLANICI & DOLAP ---
    @GetMapping("/mesafeler")
    public String distances(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("mesafeler", adminService.getAllDistances());
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("activeMenu", "mesafeler");
        return "admin/mesafeler";
    }

    @PostMapping("/mesafeler")
    public String saveDistance(@RequestParam Long subeAId,
                               @RequestParam Long subeBId,
                               @RequestParam BigDecimal mesafeKm,
                               RedirectAttributes ra) {
        try {
            adminService.saveDistance(subeAId, subeBId, mesafeKm);
            ra.addFlashAttribute("basariMesaj", "Şubeler arası mesafe kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/mesafeler";
    }

    @PostMapping("/mesafeler/sil")
    public String deleteDistance(@RequestParam Long subeAId, @RequestParam Long subeBId, RedirectAttributes ra) {
        try {
            adminService.deleteDistance(subeAId, subeBId);
            ra.addFlashAttribute("basariMesaj", "Mesafe kaydı kaldırıldı.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/mesafeler";
    }

    @GetMapping("/tarifeler")
    public String tariffs(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("tarifeler", adminService.getAllTariffs());
        model.addAttribute("activeMenu", "tarifeler");
        return "admin/tarifeler";
    }

    @PostMapping("/tarifeler")
    public String saveTariff(@RequestParam(required = false) Long tarifeId,
                             @RequestParam String tarifeAdi,
                             @RequestParam BigDecimal minDesi,
                             @RequestParam BigDecimal maxDesi,
                             @RequestParam BigDecimal birimFiyat,
                             @RequestParam BigDecimal kmKatsayi,
                             @RequestParam(defaultValue = "true") boolean aktif,
                             RedirectAttributes ra) {
        try {
            adminService.saveTariff(tarifeId, tarifeAdi, minDesi, maxDesi, birimFiyat, kmKatsayi, aktif);
            ra.addFlashAttribute("basariMesaj", "Fiyat tarifesi başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/tarifeler";
    }

    @PostMapping("/tarifeler/{id}/sil")
    public String deleteTariff(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminService.deleteTariff(id);
            ra.addFlashAttribute("basariMesaj", "Tarife kaydı silindi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/tarifeler";
    }

    @GetMapping("/dolaplar")
    public String lockers(@RequestParam(required = false) Long dolapId, Model model) {
        List<Dolap> dolaplar = lockerService.getAllLockers();
        Long secili = dolapId != null ? dolapId : (dolaplar.isEmpty() ? null : dolaplar.get(0).getDolapId());
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("dolaplar", dolaplar);
        model.addAttribute("seciliDolapId", secili);
        if (secili != null) {
            model.addAttribute("kapasiteler", lockerService.getCapacities(secili));
            model.addAttribute("gozler", lockerService.getCompartments(secili));
        }
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("activeMenu", "dolaplar");
        return "admin/dolaplar";
    }

    @PostMapping("/dolaplar")
    public String createLocker(@RequestParam String dolapAdi,
                               @RequestParam String konumAciklama,
                               @RequestParam Long bolgeId,
                               @RequestParam Long subeId,
                               @RequestParam(defaultValue = "6") int kucukSayi,
                               @RequestParam(defaultValue = "4") int ortaSayi,
                               @RequestParam(defaultValue = "2") int buyukSayi,
                               RedirectAttributes ra) {
        try {
            adminService.createLocker(dolapAdi, konumAciklama, bolgeId, subeId, kucukSayi, ortaSayi, buyukSayi);
            ra.addFlashAttribute("basariMesaj", "Yeni akıllı kargo dolabı başarıyla eklendi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/dolaplar";
    }

    @PostMapping("/dolaplar/{id}/durum")
    public String toggleLocker(@PathVariable Long id, @RequestParam boolean aktif, RedirectAttributes ra) {
        try {
            adminService.toggleLockerStatus(id, aktif);
            ra.addFlashAttribute("basariMesaj", "Kargo dolabı durumu güncellendi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/dolaplar?dolapId=" + id;
    }

    @GetMapping("/kullanicilar")
    public String users(@RequestParam(required = false) String rol, Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("kullanicilar", adminService.getAllUsers(rol));
        model.addAttribute("seciliRol", rol);
        model.addAttribute("activeMenu", "kullanicilar");
        return "admin/kullanicilar";
    }

    @PostMapping("/kullanicilar/{id}")
    public String updateUser(@PathVariable Long id,
                             @RequestParam String rol,
                             @RequestParam(defaultValue = "false") boolean aktif,
                             RedirectAttributes ra) {
        try {
            adminService.updateUser(id, rol, aktif);
            ra.addFlashAttribute("basariMesaj", "Kullanıcı bilgileri güncellendi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/admin/kullanicilar";
    }

    // --- İŞLEM GEÇMİŞİ ---
    @GetMapping("/islemler")
    public String activityHistory(Model model) {
        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("islemler", adminService.getRecentActivities(100));
        model.addAttribute("activeMenu", "islemler");
        return "admin/islemler";
    }

    // --- TİCARİ RAPOR PANELİ (Sıfır teknik SQL gösterimi) ---
    @GetMapping("/raporlar")
    public String reports(
            @RequestParam(defaultValue = "sube-gelir") String sekme,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            @RequestParam(required = false) Long kuryeId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String arama,
            Model model) {

        if ("bolge-gecikme".equals(sekme) || "kupon".equals(sekme) || "tazminat".equals(sekme)) {
            sekme = "sube-gelir";
        }

        model.addAttribute("user", SecurityUtils.getCurrentUser());
        model.addAttribute("sekme", sekme);
        model.addAttribute("baslangic", baslangic);
        model.addAttribute("bitis", bitis);
        model.addAttribute("seciliSubeId", subeId);
        model.addAttribute("seciliKuryeId", kuryeId);
        model.addAttribute("seciliDurum", durum);
        model.addAttribute("arama", arama);
        model.addAttribute("subeler", adminService.getAllBranches());
        model.addAttribute("kuryeler", adminService.getAllCouriers());

        // Yönetim raporu verilerini canlı PostgreSQL'den yükle
        model.addAttribute("subeGelir", reportService.getBranchRevenueReport(baslangic, bitis, subeId, durum));
        if (subeId != null) {
            model.addAttribute("seciliSubeOzet", reportService.getBranchPeriodSummary(subeId, baslangic, bitis));
        }
        model.addAttribute("kuryePerformans", reportService.getCourierPerformanceReport(subeId, kuryeId));
        model.addAttribute("musteriGecmis", reportService.getCustomerHistoryReport(arama));
        model.addAttribute("aylikTrend", reportService.getMonthlyTrendReport(baslangic, bitis, subeId));
        model.addAttribute("yogunSubeler", reportService.getBusiestBranchesReport());
        model.addAttribute("enCokMusteriler", reportService.getTopCustomersReport());
        model.addAttribute("faturaDesi", reportService.getInvoiceDesiReport(baslangic, bitis, subeId));
        model.addAttribute("dolapDoluluk", reportService.getLockerOccupancyReport());
        model.addAttribute("activeMenu", "raporlar");
        return "admin/raporlar";
    }

    @GetMapping("/raporlar/export/{tip}")
    public ResponseEntity<byte[]> exportCsv(
            @PathVariable String tip,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            @RequestParam(required = false) Long kuryeId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String arama) {
        byte[] csv = reportService.exportReportCsv(tip, baslangic, bitis, subeId, kuryeId, durum, arama);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cargoflow-rapor-" + tip + ".csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
