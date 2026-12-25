package com.cargoflow.controller;

import com.cargoflow.dto.AddressForm;
import com.cargoflow.dto.EvaluationRequest;
import com.cargoflow.dto.ShipmentCreateRequest;
import com.cargoflow.dto.ShipmentCreateResult;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.model.*;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.security.SecurityUtils;
import com.cargoflow.service.AdminService;
import com.cargoflow.service.AuthService;
import com.cargoflow.service.LockerService;
import com.cargoflow.service.ShipmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Müşteri paneli: gönderi sihirbazı, gönderi listesi, takip detayı, fatura,
 * akıllı kargo dolabı, kuponlarım, adreslerim ve teslimat sonrası değerlendirme.
 */
@Controller
@RequestMapping("/musteri")
public class CustomerController {

    private final ShipmentService shipmentService;
    private final LockerService lockerService;
    private final AuthService authService;
    private final AdminService adminService;

    public CustomerController(ShipmentService shipmentService,
                              LockerService lockerService,
                              AuthService authService,
                              AdminService adminService) {
        this.shipmentService = shipmentService;
        this.lockerService = lockerService;
        this.authService = authService;
        this.adminService = adminService;
    }

    @GetMapping("/panel")
    public String dashboard(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        List<Gonderi> gonderiler = shipmentService.getCustomerShipments(user.getKullaniciId(), null);
        List<Kupon> aktifKuponlar = shipmentService.getCustomerCoupons(user.getKullaniciId(), true);
        List<DolapTeslim> dolapTeslimler = lockerService.getCustomerDeliveries(user.getKullaniciId());

        long aktifSayisi = gonderiler.stream().filter(g -> !"TESLIM_EDILDI".equals(g.getDurum()) && !"IPTAL".equals(g.getDurum()) && !"IADE".equals(g.getDurum())).count();
        long teslimSayisi = gonderiler.stream().filter(g -> "TESLIM_EDILDI".equals(g.getDurum())).count();
        long degerlendirmeBekleyen = gonderiler.stream().filter(g -> "TESLIM_EDILDI".equals(g.getDurum()) && !g.isDegerlendirildiMi()).count();

        model.addAttribute("user", user);
        model.addAttribute("gonderiler", gonderiler.stream().limit(6).toList());
        model.addAttribute("toplamGonderi", gonderiler.size());
        model.addAttribute("aktifGonderi", aktifSayisi);
        model.addAttribute("teslimEdilen", teslimSayisi);
        model.addAttribute("aktifKuponSayisi", aktifKuponlar.size());
        model.addAttribute("aktifKuponlar", aktifKuponlar);
        model.addAttribute("dolapTeslimler", dolapTeslimler);
        model.addAttribute("degerlendirmeBekleyen", degerlendirmeBekleyen);
        model.addAttribute("activeMenu", "panel");
        return "customer/panel";
    }

    @GetMapping("/gonderi-olustur")
    public String createShipmentForm(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        populateWizardModel(model, user, new ShipmentCreateRequest());
        return "customer/gonderi-olustur";
    }

    @PostMapping("/gonderi-olustur")
    public String createShipmentSubmit(@Valid @ModelAttribute("shipmentRequest") ShipmentCreateRequest req,
                                       BindingResult bindingResult,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        if (req.getCikisSubeId() != null && req.getCikisSubeId().equals(req.getVarisSubeId())) {
            bindingResult.rejectValue("varisSubeId", "same", "Çıkış ve varış şubesi birbirinden farklı olmalıdır.");
        }
        if (bindingResult.hasErrors()) {
            populateWizardModel(model, user, req);
            model.addAttribute("hataMesaj", "Lütfen işaretli alanları eksiksiz ve geçerli formatta doldurunuz.");
            return "customer/gonderi-olustur";
        }
        try {
            ShipmentCreateResult result = shipmentService.createShipment(user, req);
            redirectAttributes.addFlashAttribute("basariMesaj",
                    "Gönderiniz başarıyla oluşturuldu! Takip numaranız: " + result.takipNo());
            redirectAttributes.addFlashAttribute("yeniOlusturuldu", true);
            if (result.dolapPin() != null) {
                redirectAttributes.addFlashAttribute("yeniDolapPin", result.dolapPin());
            }
            return "redirect:/musteri/gonderi/" + result.gonderiId();
        } catch (BusinessException ex) {
            populateWizardModel(model, user, req);
            model.addAttribute("hataMesaj", ex.getMessage());
            return "customer/gonderi-olustur";
        }
    }

    private void populateWizardModel(Model model, CargoFlowUserDetails user, ShipmentCreateRequest req) {
        model.addAttribute("user", user);
        model.addAttribute("shipmentRequest", req);
        model.addAttribute("subeler", adminService.getActiveBranches());
        model.addAttribute("adresler", authService.getUserAddresses(user.getKullaniciId()));
        model.addAttribute("kuponlar", shipmentService.getCustomerCoupons(user.getKullaniciId(), true));
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("activeMenu", "olustur");
    }

    @GetMapping("/gonderiler")
    public String myShipments(@RequestParam(required = false) String durum, Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        model.addAttribute("user", user);
        model.addAttribute("gonderiler", shipmentService.getCustomerShipments(user.getKullaniciId(), durum));
        model.addAttribute("seciliDurum", durum);
        model.addAttribute("activeMenu", "gonderiler");
        return "customer/gonderiler";
    }

    @GetMapping("/gonderi/{id}")
    public String shipmentDetail(@PathVariable Long id, Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Gonderi gonderi = shipmentService.getShipmentAuthorized(id, user);
        model.addAttribute("user", user);
        model.addAttribute("gonderi", gonderi);
        model.addAttribute("hareketler", shipmentService.getMovements(id));
        model.addAttribute("fatura", shipmentService.getInvoiceAuthorized(id, user));
        model.addAttribute("sigorta", shipmentService.getInsurance(id));
        model.addAttribute("tazminat", shipmentService.getClaim(id));
        model.addAttribute("dolapTeslim", shipmentService.getLockerDelivery(id));
        model.addAttribute("degerlendirme", shipmentService.getEvaluation(id));
        model.addAttribute("evalForm", new EvaluationRequest());
        model.addAttribute("activeMenu", "gonderiler");
        return "customer/gonderi-detay";
    }

    @PostMapping("/gonderi/{id}/iptal")
    public String cancelShipment(@PathVariable Long id,
                                 @RequestParam(required = false) String neden,
                                 RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        try {
            shipmentService.cancelByCustomer(id, user, neden);
            redirectAttributes.addFlashAttribute("basariMesaj", "Gönderiniz başarıyla iptal edildi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/musteri/gonderi/" + id;
    }

    @PostMapping("/gonderi/{id}/degerlendir")
    public String evaluateCourier(@PathVariable Long id,
                                  @Valid @ModelAttribute("evalForm") EvaluationRequest req,
                                  BindingResult bindingResult,
                                  RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("hataMesaj", "Lütfen tüm puanları 1 ile 5 arasında seçiniz.");
            return "redirect:/musteri/gonderi/" + id;
        }
        try {
            shipmentService.submitEvaluation(id, req, user);
            redirectAttributes.addFlashAttribute("degerlendirmeBasarili", true);
            redirectAttributes.addFlashAttribute("basariMesaj", "Değerlendirmeniz için teşekkür ederiz!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/musteri/gonderi/" + id;
    }

    @PostMapping("/gonderi/{id}/pin-yenile")
    public String regeneratePin(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        try {
            String yeniPin = lockerService.regeneratePin(id, user);
            redirectAttributes.addFlashAttribute("yeniDolapPin", yeniPin);
            redirectAttributes.addFlashAttribute("basariMesaj", "Yeni tek kullanımlık 6 haneli teslim alma PIN kodunuz oluşturuldu.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/musteri/gonderi/" + id;
    }

    @GetMapping("/fatura/{id}")
    public String viewInvoice(@PathVariable Long id, Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        Gonderi gonderi = shipmentService.getShipmentAuthorized(id, user);
        Fatura fatura = shipmentService.getInvoiceAuthorized(id, user);
        model.addAttribute("user", user);
        model.addAttribute("gonderi", gonderi);
        model.addAttribute("fatura", fatura);
        model.addAttribute("sigorta", shipmentService.getInsurance(id));
        model.addAttribute("activeMenu", "gonderiler");
        return "customer/fatura";
    }

    @GetMapping("/kuponlar")
    public String myCoupons(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        List<Kupon> tumKuponlar = shipmentService.getCustomerCoupons(user.getKullaniciId(), false);
        model.addAttribute("user", user);
        model.addAttribute("aktifKuponlar", tumKuponlar.stream().filter(Kupon::isKullanilabilir).toList());
        model.addAttribute("gecmisKuponlar", tumKuponlar.stream().filter(k -> !k.isKullanilabilir()).toList());
        model.addAttribute("activeMenu", "kuponlar");
        return "customer/kuponlar";
    }

    @GetMapping("/dolaplar")
    public String smartLockers(@RequestParam(required = false) Long dolapId, Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        List<Dolap> dolaplar = lockerService.getAllLockers();
        Long seciliDolapId = dolapId != null ? dolapId : (dolaplar.isEmpty() ? null : dolaplar.get(0).getDolapId());

        model.addAttribute("user", user);
        model.addAttribute("dolaplar", dolaplar);
        model.addAttribute("seciliDolapId", seciliDolapId);
        if (seciliDolapId != null) {
            model.addAttribute("kapasiteler", lockerService.getCapacities(seciliDolapId));
            model.addAttribute("gozler", lockerService.getCompartments(seciliDolapId));
        }
        model.addAttribute("teslimatlarim", lockerService.getCustomerDeliveries(user.getKullaniciId()));
        model.addAttribute("activeMenu", "dolaplar");
        return "customer/dolaplar";
    }

    @GetMapping("/adresler")
    public String myAddresses(Model model) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        model.addAttribute("user", user);
        model.addAttribute("adresler", authService.getUserAddresses(user.getKullaniciId()));
        model.addAttribute("bolgeler", adminService.getAllRegions());
        model.addAttribute("addressForm", new AddressForm());
        model.addAttribute("activeMenu", "adresler");
        return "customer/adresler";
    }

    @PostMapping("/adresler")
    public String addAddress(@Valid @ModelAttribute("addressForm") AddressForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        if (bindingResult.hasErrors()) {
            model.addAttribute("user", user);
            model.addAttribute("adresler", authService.getUserAddresses(user.getKullaniciId()));
            model.addAttribute("bolgeler", adminService.getAllRegions());
            model.addAttribute("activeMenu", "adresler");
            return "customer/adresler";
        }
        try {
            authService.addAddress(user.getKullaniciId(), form);
            redirectAttributes.addFlashAttribute("basariMesaj", "Yeni adresiniz başarıyla kaydedildi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/musteri/adresler";
    }

    @PostMapping("/adresler/{id}/sil")
    public String deleteAddress(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        CargoFlowUserDetails user = SecurityUtils.getCurrentUser();
        try {
            authService.deleteAddress(id, user.getKullaniciId());
            redirectAttributes.addFlashAttribute("basariMesaj", "Adres kaydı silindi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("hataMesaj", ex.getMessage());
        }
        return "redirect:/musteri/adresler";
    }
}
