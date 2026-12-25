package com.cargoflow.service;

import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.DatabaseErrorTranslator;
import com.cargoflow.exception.UnauthorizedAccessException;
import com.cargoflow.model.Dolap;
import com.cargoflow.model.DolapGoz;
import com.cargoflow.model.DolapGozKapasite;
import com.cargoflow.model.DolapTeslim;
import com.cargoflow.model.Gonderi;
import com.cargoflow.repository.LockerRepository;
import com.cargoflow.repository.ShipmentRepository;
import com.cargoflow.security.CargoFlowUserDetails;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

/**
 * Akıllı kargo dolabı konuma göre filtreleme, fiziksel göz görselleştirme,
 * dolaba yerleştirme, PIN doğrulama ve yeniden PIN üretme servisi.
 */
@Service
public class LockerService {

    private final LockerRepository lockerRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShipmentService shipmentService;
    private final DatabaseErrorTranslator errorTranslator;
    private final TransactionTemplate requiresNewTx;

    public LockerService(LockerRepository lockerRepository,
                         ShipmentRepository shipmentRepository,
                         ShipmentService shipmentService,
                         DatabaseErrorTranslator errorTranslator,
                         PlatformTransactionManager txManager) {
        this.lockerRepository = lockerRepository;
        this.shipmentRepository = shipmentRepository;
        this.shipmentService = shipmentService;
        this.errorTranslator = errorTranslator;
        this.requiresNewTx = new TransactionTemplate(txManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public List<Dolap> getAllLockers() {
        return lockerRepository.findAllLockers();
    }

    public List<Dolap> getEligibleLockersForDestination(Long varisSubeId, String gozBoyutu,
                                                        BigDecimal enCm, BigDecimal boyCm, BigDecimal yukseklikCm) {
        return lockerRepository.findEligibleLockersForDestination(varisSubeId, gozBoyutu, enCm, boyCm, yukseklikCm);
    }

    public List<DolapGozKapasite> getCapacities(Long dolapId) {
        return lockerRepository.findCapacitiesFromView(dolapId);
    }

    public List<DolapGoz> getCompartments(Long dolapId) {
        return lockerRepository.findCompartmentsByLocker(dolapId);
    }

    public List<DolapTeslim> getCustomerDeliveries(Long kullaniciId) {
        return lockerRepository.findActiveDeliveriesByCustomer(kullaniciId);
    }

    @Transactional
    public void placeParcelInLocker(Long gonderiId, CargoFlowUserDetails user) {
        shipmentService.getShipmentAuthorized(gonderiId, user);
        if ("MUSTERI".equals(user.getRol())) {
            throw new UnauthorizedAccessException("Paketi kargo dolabına yerleştirme yetkiniz bulunmamaktadır.");
        }
        try {
            shipmentRepository.setAuditActor(user.getEmail());
            lockerRepository.callPlaceInLocker(gonderiId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    /**
     * Müşteri PIN doğrulaması ile dolaptan paketi teslim alır.
     * Hatalı PIN girilirse deneme sayacı bağımsız bir transaction ile kalıcı olarak artırılır.
     */
    @Transactional
    public void collectWithPin(Long gonderiId, String pin, CargoFlowUserDetails user) {
        Gonderi g = shipmentService.getShipmentAuthorized(gonderiId, user);
        if (!"MUSTERI".equals(user.getRol()) && !"ADMIN".equals(user.getRol())) {
            throw new UnauthorizedAccessException("Dolaptan teslim alma işlemini yalnızca gönderi sahibi veya yetkili yönetici yapabilir.");
        }
        if (pin == null || !pin.trim().matches("^[0-9]{6}$")) {
            throw new BusinessException("Lütfen 6 haneli sayısal teslim alma PIN kodunu giriniz.");
        }

        try {
            shipmentRepository.setAuditActor(user.getEmail());
            lockerRepository.callCollectFromLocker(g.getGonderiId(), pin.trim());
        } catch (DataAccessException ex) {
            String raw = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
            if (raw.contains("PIN_HATALI")) {
                requiresNewTx.executeWithoutResult(status -> lockerRepository.incrementFailedPinAttempt(gonderiId));
            }
            throw errorTranslator.translate(ex);
        }
    }

    /**
     * Hash üzerinden eski PIN okunmaz; güvenli yeni 6 haneli tek kullanımlık PIN üretilir.
     */
    @Transactional
    public String regeneratePin(Long gonderiId, CargoFlowUserDetails user) {
        Gonderi g = shipmentService.getShipmentAuthorized(gonderiId, user);
        if (!"MUSTERI".equals(user.getRol()) && !"ADMIN".equals(user.getRol())) {
            throw new UnauthorizedAccessException("PIN yenileme yetkiniz bulunmamaktadır.");
        }
        try {
            shipmentRepository.setAuditActor(user.getEmail());
            return lockerRepository.callRegeneratePin(g.getGonderiId());
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public int expireOverduePins() {
        return lockerRepository.callExpirePins();
    }
}
