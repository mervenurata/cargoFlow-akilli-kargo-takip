package com.cargoflow.controller;

import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.ResourceNotFoundException;
import com.cargoflow.model.Degerlendirme;
import com.cargoflow.model.Gonderi;
import com.cargoflow.model.Kurye;
import com.cargoflow.repository.CourierRepository;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.security.SecurityUtils;
import com.cargoflow.service.LockerService;
import com.cargoflow.service.ReportService;
import com.cargoflow.service.ShipmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * Kurye operasyon paneli: aktif teslimatlar, kapasite takibi, dağıtıma çıkarma,
 * durum güncelleme, dolaba yerleştirme, hasar/iade bildirimi, teslimat geçmişi ve değerlendirmeler.
 */
@Controller
@RequestMapping("/kurye")
public class CourierController {

    private final CourierRepository courierRepository;
    private final ShipmentService shipmentService;
    private final LockerService lockerService;
    private final ReportService reportService;

    public CourierController(CourierRepository courierRepository,
                             ShipmentService shipmentService,
                             LockerService lockerService,
                             ReportService reportService) {
        this.courierRepository = courierRepository;
        this.shipmentService = shipmentService;
        this.lockerService = lockerService;
        this.reportService = reportService;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Kurye kurye = courierRepository.findByKullaniciId(user.getKullaniciId())
                .orElseThrow(() -> new ResourceNotFoundException("Kurye profiliniz bulunamadı."));
        List<Gonderi> aktifGonderiler = shipmentService.getCourierShipments(user.getKullaniciId(), true);
        Map<String, Object> performans = reportService.getCourierPerformanceSummary(kurye.getKuryeId());

        model.addAttribute("user", user);
        model.addAttribute("kurye", kurye);
        model.addAttribute("aktifGonderiler", aktifGonderiler);
        model.addAttribute("performans", performans);
        model.addAttribute("activeMenu", "panel");
        return "courier/panel";
    }

    @GetMapping("/gecmis")
    public String history(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Kurye kurye = courierRepository.findByKullaniciId(user.getKullaniciId())
                .orElseThrow(() -> new ResourceNotFoundException("Kurye profiliniz bulunamadı."));
        List<Gonderi> tumGonderiler = shipmentService.getCourierShipments(user.getKullaniciId(), false);

        model.addAttribute("user", user);
        model.addAttribute("kurye", kurye);
        model.addAttribute("gonderiler", tumGonderiler);
        model.addAttribute("activeMenu", "gecmis");
        return "courier/gecmis";
    }

    @GetMapping("/degerlendirmeler")
    public String evaluations(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Kurye kurye = courierRepository.findByKullaniciId(user.getKullaniciId())
                .orElseThrow(() -> new ResourceNotFoundException("Kurye profiliniz bulunamadı."));
        List<Degerlendirme> degerlendirmeler = courierRepository.findEvaluationsByCourier(kurye.getKuryeId());

        model.addAttribute("user", user);
        model.addAttribute("kurye", kurye);
        model.addAttribute("degerlendirmeler", degerlendirmeler);
        model.addAttribute("activeMenu", "degerlendirmeler");
        return "courier/degerlendirmeler";
    }

    @GetMapping("/gonderi/{id}")
    public String shipmentDetail(@PathVariable Long id, Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Kurye kurye = courierRepository.findByKullaniciId(user.getKullaniciId())
                .orElseThrow(() -> new ResourceNotFoundException("Kurye profiliniz bulunamadı."));
        Gonderi gonderi = shipmentService.getShipmentAuthorized(id, user);

        model.addAttribute("user", user);
        model.addAttribute("kurye", kurye);
        model.addAttribute("gonderi", gonderi);
        model.addAttribute("hareketler", shipmentService.getMovements(id));
        model.addAttribute("dolapTeslim", shipmentService.getLockerDelivery(id));
        model.addAttribute("activeMenu", "panel");
        return "courier/gonderi-detay";
    }

    @PostMapping("/gonderi/{id}/durum")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String yeniDurum,
                               @RequestParam(required = false) String aciklama,
                               RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        try {
            shipmentService.updateStatus(id, yeniDurum, aciklama, user);
            String mesaj = switch (yeniDurum) {
                case "DAGITIMDA" -> "Gönderi başarıyla dağıtıma çıkarıldı.";
                case "TESLIM_EDILDI" -> "Gönderi başarıyla teslim edildi.";
                case "HASARLI" -> "Hasarlı gönderi bildirimi kaydedildi.";
                case "IADE" -> "Gönderi iade sürecine alındı.";
                default -> "Gönderi durumu başarıyla güncellendi.";
            };
            redirectAttributes.addFlashAttribute("basariMesaj", mesaj);
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/kurye/gonderi/" + id;
    }

    @PostMapping("/gonderi/{id}/dolaba-yerlestir")
    public String placeInLocker(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        try {
            lockerService.placeParcelInLocker(id, user);
            redirectAttributes.addFlashAttribute("basariMesaj", "Paket akıllı kargo dolabına başarıyla yerleştirildi. Alıcı PIN ile teslim alabilir.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/kurye/gonderi/" + id;
    }
}
