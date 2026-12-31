package com.cargoflow.controller;

import com.cargoflow.dto.RegisterRequest;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.ResourceNotFoundException;
import com.cargoflow.model.Gonderi;
import com.cargoflow.model.GonderiHareket;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.security.SecurityUtils;
import com.cargoflow.service.AuthService;
import com.cargoflow.service.ShipmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Herkese açık giriş, kayıt ve takip numarasıyla kargo sorgulama ekranlarını yönetir.
 */
@Controller
public class PublicController {

    private final AuthService authService;
    private final ShipmentService shipmentService;

    public PublicController(AuthService authService, ShipmentService shipmentService) {
        this.authService = authService;
        this.shipmentService = shipmentService;
    }

    @GetMapping("/")
    public String home() {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUserOrNull();
        if (user != null) {
            return switch (user.getRol()) {
                case "ADMIN" -> "redirect:/admin/dashboard";
                case "KURYE" -> "redirect:/kurye/panel";
                default -> "redirect:/musteri/panel";
            };
        }
        return "redirect:/giris";
    }

    @GetMapping("/giris")
    public String loginPage(@RequestParam(required = false) String hata,
                            @RequestParam(required = false) String cikis,
                            Model model) {
        if (hata != null) {
            model.addAttribute("hataMesaj", "E-posta adresi veya şifre hatalı. Lütfen bilgilerinizi kontrol ediniz.");
        }
        if (cikis != null) {
            model.addAttribute("bilgiMesaj", "Oturumunuz güvenli şekilde kapatıldı.");
        }
        return "public/giris";
    }

    @GetMapping("/kayit")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        return "public/kayit";
    }

    @PostMapping("/kayit")
    public String registerSubmit(@Valid @ModelAttribute("registerRequest") RegisterRequest req,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (req.getSifre() != null && !req.getSifre().equals(req.getSifreTekrar())) {
            bindingResult.rejectValue("sifreTekrar", "mismatch", "Şifreler birbiriyle eşleşmiyor.");
        }
        if (bindingResult.hasErrors()) {
            return "public/kayit";
        }
        try {
            authService.registerCustomer(req);
            redirectAttributes.addFlashAttribute("basariMesaj",
                    "Hesabınız başarıyla oluşturuldu. E-posta adresiniz ve şifrenizle giriş yapabilirsiniz.");
            return "redirect:/giris";
        } catch (BusinessException ex) {
            model.addAttribute("hataMesaj", ex.getMessage());
            return "public/kayit";
        }
    }

    @GetMapping("/takip")
    public String trackPage(@RequestParam(required = false) String takipNo, Model model) {
        if (takipNo != null && !takipNo.isBlank()) {
            return loadTrackingView(takipNo.trim(), model);
        }
        return "public/takip";
    }

    @GetMapping("/takip/{takipNo}")
    public String trackByCode(@PathVariable String takipNo, Model model) {
        return loadTrackingView(takipNo.trim(), model);
    }

    private String loadTrackingView(String takipNo, Model model) {
        model.addAttribute("arananTakipNo", takipNo);
        try {
            Gonderi gonderi = shipmentService.findPublicTracking(takipNo);
            List<GonderiHareket> hareketler = shipmentService.getMovements(gonderi.getGonderiId());
            model.addAttribute("gonderi", gonderi);
            model.addAttribute("hareketler", hareketler);
        } catch (ResourceNotFoundException ex) {
            model.addAttribute("hataMesaj", "Bu takip numarasına ait aktif bir gönderi bulunamadı.");
        }
        return "public/takip";
    }

    @GetMapping("/yetkisiz")
    public String accessDenied(Model model) {
        model.addAttribute("hataBaslik", "Erişim Yetkiniz Yok");
        model.addAttribute("hataMesaj", "Bu sayfayı görüntülemek için gerekli yetkiye sahip değilsiniz.");
        return "error/yetkisiz";
    }
}
