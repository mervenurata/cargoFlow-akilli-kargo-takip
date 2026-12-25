package com.cargoflow.service;

import com.cargoflow.dto.EvaluationRequest;
import com.cargoflow.dto.PricePreviewResponse;
import com.cargoflow.dto.ShipmentCreateRequest;
import com.cargoflow.dto.ShipmentCreateResult;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.DatabaseErrorTranslator;
import com.cargoflow.exception.ResourceNotFoundException;
import com.cargoflow.exception.UnauthorizedAccessException;
import com.cargoflow.model.*;
import com.cargoflow.repository.BranchRepository;
import com.cargoflow.repository.CourierRepository;
import com.cargoflow.repository.LockerRepository;
import com.cargoflow.repository.ShipmentRepository;
import com.cargoflow.repository.UserRepository;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.validation.PhoneNormalizer;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Gönderi yaşam döngüsü, dinamik fiyat önizleme, durum güncelleme, iptal,
 * kurye atama ve teslimat sonrası değerlendirme iş akışlarını yönetir.
 */
@Service
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final CourierRepository courierRepository;
    private final LockerRepository lockerRepository;
    private final DatabaseErrorTranslator errorTranslator;

    public ShipmentService(ShipmentRepository shipmentRepository,
                           UserRepository userRepository,
                           BranchRepository branchRepository,
                           CourierRepository courierRepository,
                           LockerRepository lockerRepository,
                           DatabaseErrorTranslator errorTranslator) {
        this.shipmentRepository = shipmentRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.courierRepository = courierRepository;
        this.lockerRepository = lockerRepository;
        this.errorTranslator = errorTranslator;
    }

    public PricePreviewResponse previewPrice(Long kullaniciId, Long cikisSubeId, Long varisSubeId,
                                             BigDecimal enCm, BigDecimal boyCm, BigDecimal yukseklikCm,
                                             BigDecimal agirlikKg, String oncelik, boolean sigortaSecildi,
                                             BigDecimal beyanEdilenDeger, String kuponKodu) {
        if (cikisSubeId == null || varisSubeId == null) {
            throw new BusinessException("Lütfen çıkış ve varış şubesini seçiniz.");
        }
        if (cikisSubeId.equals(varisSubeId)) {
            throw new BusinessException("Çıkış ve varış şubesi birbirinden farklı olmalıdır.");
        }
        try {
            return shipmentRepository.callPricePreview(
                    kullaniciId, cikisSubeId, varisSubeId, enCm, boyCm, yukseklikCm,
                    agirlikKg, oncelik, sigortaSecildi, beyanEdilenDeger, kuponKodu
            );
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    /**
     * Yeni gönderiyi tek bir atomik transaction içinde oluşturur.
     * Adres ekleme, gönderi, fatura, kupon kullanımı, sigorta, dolap rezervasyonu
     * ve otomatik kurye atamasından herhangi biri başarısız olursa tamamı geri alınır.
     */
    @Transactional
    public ShipmentCreateResult createShipment(CargoFlowUserDetails user, ShipmentCreateRequest req) {
        if (req.getCikisSubeId().equals(req.getVarisSubeId())) {
            throw new BusinessException("Çıkış ve varış şubesi birbirinden farklı olmalıdır.");
        }

        String normalizedPhone = PhoneNormalizer.normalize(req.getAliciTelefon());
        if (!PhoneNormalizer.isValid(normalizedPhone)) {
            throw new BusinessException("Lütfen telefon numaranızı 532-123-4567 formatında giriniz.");
        }
        req.setAliciTelefon(normalizedPhone);

        Sube varisSube = branchRepository.findBranchById(req.getVarisSubeId())
                .orElseThrow(() -> new BusinessException("Seçilen varış şubesi bulunamadı."));

        try {
            shipmentRepository.setAuditActor(user.getEmail());

            Long aliciAdresId = null;
            if ("ADRES".equalsIgnoreCase(req.getTeslimTipi())) {
                if (req.getAliciAdresId() != null) {
                    Adres seciliAdres = userRepository.findAddressById(req.getAliciAdresId())
                            .orElseThrow(() -> new BusinessException("Seçilen alıcı adresi bulunamadı."));
                    if (!seciliAdres.getKullaniciId().equals(user.getKullaniciId())) {
                        throw new UnauthorizedAccessException("Bu adres kaydına erişim yetkiniz yok.");
                    }
                    if (!seciliAdres.getIl().equalsIgnoreCase(varisSube.getIl())) {
                        throw new BusinessException("Seçilen alıcı adresi varış şubesinin bulunduğu il ile uyumlu olmalıdır (" + varisSube.getIl() + ").");
                    }
                    aliciAdresId = seciliAdres.getAdresId();
                } else {
                    if (req.getYeniAdresBolgeId() == null || req.getYeniAdresAcik() == null || req.getYeniAdresAcik().isBlank()) {
                        throw new BusinessException("Adrese teslimat için kayıtlı bir adres seçiniz veya yeni alıcı adresi giriniz.");
                    }
                    if (req.getYeniAdresPostaKodu() == null || !req.getYeniAdresPostaKodu().matches("^[0-9]{5}$")) {
                        throw new BusinessException("Posta kodu 5 rakamdan oluşmalıdır (Örn: 06490).");
                    }
                    // Yeni adresin seçilen varış iline uygun olduğunu doğrula
                    boolean ilUyumlu = branchRepository.findRegionsByIl(varisSube.getIl()).stream()
                            .anyMatch(b -> b.getBolgeId().equals(req.getYeniAdresBolgeId()));
                    if (!ilUyumlu) {
                        throw new BusinessException("Seçilen ilçe/bölge varış şubesinin bulunduğu " + varisSube.getIl() + " ili ile uyumlu değildir.");
                    }
                    aliciAdresId = userRepository.insertAddress(
                            user.getKullaniciId(),
                            "Alıcı: " + req.getAliciAd().trim(),
                            req.getYeniAdresMahalle() != null ? req.getYeniAdresMahalle().trim() : "",
                            req.getYeniAdresAcik().trim(),
                            req.getYeniAdresPostaKodu().trim(),
                            req.getYeniAdresBolgeId()
                    );
                }
            }

            return shipmentRepository.callCreateShipment(user.getKullaniciId(), req, aliciAdresId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    public Gonderi getShipmentAuthorized(Long gonderiId, CargoFlowUserDetails user) {
        Gonderi g = shipmentRepository.findById(gonderiId)
                .orElseThrow(() -> new ResourceNotFoundException("Gönderi kaydı bulunamadı."));

        if ("ADMIN".equals(user.getRol())) {
            return g;
        }
        if ("MUSTERI".equals(user.getRol())) {
            if (!g.getGonderenId().equals(user.getKullaniciId())) {
                throw new UnauthorizedAccessException("Başka bir müşteriye ait gönderi bilgilerine erişemezsiniz.");
            }
            return g;
        }
        if ("KURYE".equals(user.getRol())) {
            Kurye kurye = courierRepository.findByKullaniciId(user.getKullaniciId())
                    .orElseThrow(() -> new UnauthorizedAccessException("Kurye profiliniz bulunamadı."));
            if (g.getKuryeId() == null || !g.getKuryeId().equals(kurye.getKuryeId())) {
                throw new UnauthorizedAccessException("Yalnızca size atanmış gönderileri görüntüleyebilirsiniz.");
            }
            return g;
        }
        throw new UnauthorizedAccessException("Yetkisiz erişim.");
    }

    public Gonderi findPublicTracking(String takipNo) {
        return shipmentRepository.findByTrackingNumber(takipNo)
                .orElseThrow(() -> new ResourceNotFoundException("Bu takip numarasına ait gönderi bulunamadı."));
    }

    public List<GonderiHareket> getMovements(Long gonderiId) {
        return shipmentRepository.findMovementsByShipmentId(gonderiId);
    }

    public Fatura getInvoiceAuthorized(Long gonderiId, CargoFlowUserDetails user) {
        getShipmentAuthorized(gonderiId, user);
        return shipmentRepository.findInvoiceByShipmentId(gonderiId)
                .orElseThrow(() -> new ResourceNotFoundException("Gönderiye ait fatura bulunamadı."));
    }

    public List<Gonderi> getCustomerShipments(Long kullaniciId, String durum) {
        return shipmentRepository.findByCustomer(kullaniciId, durum);
    }

    public List<Kupon> getCustomerCoupons(Long kullaniciId, boolean onlyAvailable) {
        return shipmentRepository.findCouponsByUser(kullaniciId, onlyAvailable);
    }

    public List<Gonderi> getCourierShipments(Long kullaniciId, boolean onlyActive) {
        Kurye kurye = courierRepository.findByKullaniciId(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kurye profili bulunamadı."));
        return shipmentRepository.findByCourier(kurye.getKuryeId(), onlyActive);
    }

    @Transactional
    public void cancelByCustomer(Long gonderiId, CargoFlowUserDetails user, String neden) {
        Gonderi g = getShipmentAuthorized(gonderiId, user);
        if (!"MUSTERI".equals(user.getRol()) && !"ADMIN".equals(user.getRol())) {
            throw new UnauthorizedAccessException("Gönderi iptal yetkiniz bulunmamaktadır.");
        }
        try {
            shipmentRepository.setAuditActor(user.getEmail());
            shipmentRepository.callCancelShipment(g.getGonderiId(), neden);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void updateStatus(Long gonderiId, String yeniDurum, String aciklama, CargoFlowUserDetails user) {
        Gonderi g = getShipmentAuthorized(gonderiId, user);
        if ("MUSTERI".equals(user.getRol())) {
            throw new UnauthorizedAccessException("Müşteri hesapları gönderi operasyon durumunu değiştiremez.");
        }
        try {
            shipmentRepository.setAuditActor(user.getEmail());
            Long subeId = ("HAZIRLANDI".equals(yeniDurum) || "SUBEDE".equals(yeniDurum) || "YOLDA".equals(yeniDurum))
                    ? g.getCikisSubeId() : g.getVarisSubeId();
            shipmentRepository.callUpdateStatus(gonderiId, yeniDurum, subeId, aciklama);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public Map<String, Object> assignCourier(Long gonderiId, Long manuelKuryeId, CargoFlowUserDetails admin) {
        if (!"ADMIN".equals(admin.getRol())) {
            throw new UnauthorizedAccessException("Kurye atama işlemi yalnızca yöneticiler tarafından yapılabilir.");
        }
        try {
            shipmentRepository.setAuditActor(admin.getEmail());
            return shipmentRepository.callAssignCourier(gonderiId, manuelKuryeId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void submitEvaluation(Long gonderiId, EvaluationRequest req, CargoFlowUserDetails customer) {
        Gonderi g = getShipmentAuthorized(gonderiId, customer);
        if (!"MUSTERI".equals(customer.getRol())) {
            throw new UnauthorizedAccessException("Kurye değerlendirmesi yalnızca gönderi sahibi müşteri tarafından yapılabilir.");
        }
        if (g.getKuryeId() == null) {
            throw new BusinessException("Bu gönderiye atanmış bir kurye kaydı bulunmamaktadır.");
        }
        try {
            shipmentRepository.insertEvaluation(
                    gonderiId, g.getKuryeId(), customer.getKullaniciId(),
                    req.getPuan(), req.getHizPuani(), req.getPaketDurumPuani(),
                    req.getIletisimPuani(), req.getYorum()
            );
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    public Sigorta getInsurance(Long gonderiId) {
        return shipmentRepository.findInsuranceByShipmentId(gonderiId).orElse(null);
    }

    public TazminatTalebi getClaim(Long gonderiId) {
        return shipmentRepository.findClaimByShipmentId(gonderiId).orElse(null);
    }

    public Degerlendirme getEvaluation(Long gonderiId) {
        return shipmentRepository.findEvaluationByShipmentId(gonderiId).orElse(null);
    }

    public DolapTeslim getLockerDelivery(Long gonderiId) {
        return lockerRepository.findDeliveryByShipmentId(gonderiId).orElse(null);
    }
}
