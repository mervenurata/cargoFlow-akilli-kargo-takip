package com.cargoflow.service;

import com.cargoflow.dto.BranchForm;
import com.cargoflow.dto.CourierForm;
import com.cargoflow.dto.VehicleForm;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.DatabaseErrorTranslator;
import com.cargoflow.model.*;
import com.cargoflow.repository.*;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.validation.PhoneNormalizer;
import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Yönetici panelindeki tüm CRUD operasyonları (Şube, Bölge, Kurye, Araç,
 * Mesafe, Tarife, Dolap, Kullanıcı, Tazminat, Gecikme ve Aktivite Geçmişi).
 */
@Service
public class AdminService {

    private final BranchRepository branchRepository;
    private final CourierRepository courierRepository;
    private final UserRepository userRepository;
    private final LockerRepository lockerRepository;
    private final ShipmentRepository shipmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final DatabaseErrorTranslator errorTranslator;

    public AdminService(BranchRepository branchRepository,
                        CourierRepository courierRepository,
                        UserRepository userRepository,
                        LockerRepository lockerRepository,
                        ShipmentRepository shipmentRepository,
                        PasswordEncoder passwordEncoder,
                        DatabaseErrorTranslator errorTranslator) {
        this.branchRepository = branchRepository;
        this.courierRepository = courierRepository;
        this.userRepository = userRepository;
        this.lockerRepository = lockerRepository;
        this.shipmentRepository = shipmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.errorTranslator = errorTranslator;
    }

    // --- ŞUBE CRUD ---
    public List<Sube> getAllBranches() { return branchRepository.findAllBranches(); }
    public List<Sube> getActiveBranches() { return branchRepository.findActiveBranches(); }

    @Transactional
    public void saveBranch(BranchForm form, CargoFlowUserDetails admin) {
        String phone = PhoneNormalizer.normalize(form.getTelefon());
        if (!PhoneNormalizer.isValid(phone)) {
            throw new BusinessException("Lütfen telefon numaranızı 532-123-4567 formatında giriniz.");
        }
        try {
            shipmentRepository.setAuditActor(admin.getEmail());
            if (form.getSubeId() == null) {
                branchRepository.insertBranch(form.getSubeAdi(), form.getAdres(), phone, form.getBolgeId());
            } else {
                branchRepository.updateBranch(form.getSubeId(), form.getSubeAdi(), form.getAdres(), phone, form.getBolgeId(), form.isAktif());
            }
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteBranch(Long subeId, CargoFlowUserDetails admin) {
        try {
            shipmentRepository.setAuditActor(admin.getEmail());
            branchRepository.deleteBranch(subeId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- BÖLGE CRUD ---
    public List<Bolge> getAllRegions() { return branchRepository.findAllRegions(); }
    public List<Bolge> getRegionsByCity(String il) { return branchRepository.findRegionsByIl(il); }

    @Transactional
    public void saveRegion(Long bolgeId, String bolgeAdi, String il, String ilce) {
        if (bolgeAdi == null || bolgeAdi.isBlank() || il == null || il.isBlank() || ilce == null || ilce.isBlank()) {
            throw new BusinessException("Bölge adı, il ve ilçe alanları zorunludur.");
        }
        try {
            if (bolgeId == null) branchRepository.insertRegion(bolgeAdi, il, ilce);
            else branchRepository.updateRegion(bolgeId, bolgeAdi, il, ilce);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteRegion(Long bolgeId) {
        try {
            branchRepository.deleteRegion(bolgeId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- ARAÇ CRUD ---
    public List<Arac> getAllVehicles() { return branchRepository.findAllVehicles(); }

    @Transactional
    public void saveVehicle(VehicleForm form) {
        try {
            if (form.getAracId() == null) {
                branchRepository.insertVehicle(form.getPlaka(), form.getTip(), form.getKapasiteDesi(), form.getSubeId());
            } else {
                branchRepository.updateVehicle(form.getAracId(), form.getPlaka(), form.getTip(), form.getKapasiteDesi(), form.getSubeId(), form.isAktif());
            }
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteVehicle(Long aracId) {
        try {
            branchRepository.deleteVehicle(aracId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- KURYE CRUD ---
    public List<Kurye> getAllCouriers() { return courierRepository.findAllFromView(); }
    public List<Degerlendirme> getAllEvaluations() { return courierRepository.findAllEvaluations(); }

    @Transactional
    public void saveCourier(CourierForm form, CargoFlowUserDetails admin) {
        try {
            shipmentRepository.setAuditActor(admin.getEmail());
            if (form.getKuryeId() == null) {
                if (form.getSifre() == null || form.getSifre().length() < 8) {
                    throw new BusinessException("Yeni kurye hesabı için en az 8 karakterli bir şifre belirleyiniz.");
                }
                String phone = PhoneNormalizer.normalize(form.getTelefon());
                if (!PhoneNormalizer.isValid(phone)) {
                    throw new BusinessException("Lütfen telefon numaranızı 532-123-4567 formatında giriniz.");
                }
                Long userId = userRepository.insertUser(
                        form.getAd(), form.getSoyad(), form.getEmail(),
                        passwordEncoder.encode(form.getSifre()), phone, "KURYE"
                );
                courierRepository.insertCourier(userId, form.getSubeId(), form.getBolgeId(), form.getAracId(), form.getGunlukKapasite());
            } else {
                courierRepository.updateCourier(form.getKuryeId(), form.getSubeId(), form.getBolgeId(), form.getAracId(), form.getGunlukKapasite(), form.isAktif());
            }
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteCourier(Long kuryeId, CargoFlowUserDetails admin) {
        try {
            shipmentRepository.setAuditActor(admin.getEmail());
            courierRepository.deleteCourier(kuryeId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- MESAFE CRUD ---
    public List<SubeMesafe> getAllDistances() { return branchRepository.findAllDistances(); }

    @Transactional
    public void saveDistance(Long subeAId, Long subeBId, BigDecimal mesafeKm) {
        if (subeAId == null || subeBId == null || subeAId.equals(subeBId)) {
            throw new BusinessException("Lütfen birbirinden farklı iki şube seçiniz.");
        }
        if (mesafeKm == null || mesafeKm.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Mesafe değeri sıfırdan büyük olmalıdır.");
        }
        try {
            branchRepository.upsertDistance(subeAId, subeBId, mesafeKm);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteDistance(Long subeAId, Long subeBId) {
        try {
            branchRepository.deleteDistance(subeAId, subeBId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- TARİFE CRUD ---
    public List<Tarife> getAllTariffs() { return branchRepository.findAllTariffs(); }

    @Transactional
    public void saveTariff(Long tarifeId, String tarifeAdi, BigDecimal minDesi, BigDecimal maxDesi,
                           BigDecimal birimFiyat, BigDecimal kmKatsayi, boolean aktif) {
        if (minDesi == null || maxDesi == null || maxDesi.compareTo(minDesi) <= 0) {
            throw new BusinessException("Maksimum desi değeri minimum desi değerinden büyük olmalıdır.");
        }
        try {
            if (tarifeId == null) {
                branchRepository.insertTariff(tarifeAdi, minDesi, maxDesi, birimFiyat, kmKatsayi);
            } else {
                branchRepository.updateTariff(tarifeId, tarifeAdi, minDesi, maxDesi, birimFiyat, kmKatsayi, aktif);
            }
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteTariff(Long tarifeId) {
        try {
            branchRepository.deleteTariff(tarifeId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- DOLAP CRUD ---
    @Transactional
    public void createLocker(String dolapAdi, String konumAciklama, Long bolgeId, Long subeId,
                             int kucukSayi, int ortaSayi, int buyukSayi) {
        if (kucukSayi < 0 || ortaSayi < 0 || buyukSayi < 0 || (kucukSayi + ortaSayi + buyukSayi) == 0) {
            throw new BusinessException("En az bir göz kapasitesi tanımlanmalıdır.");
        }
        try {
            lockerRepository.insertLocker(dolapAdi, konumAciklama, bolgeId, subeId, kucukSayi, ortaSayi, buyukSayi);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void toggleLockerStatus(Long dolapId, boolean aktif) {
        try {
            lockerRepository.updateLockerStatus(dolapId, aktif);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- KULLANICI YÖNETİMİ ---
    public List<Kullanici> getAllUsers(String rolFilter) { return userRepository.findAll(rolFilter); }

    @Transactional
    public void updateUser(Long kullaniciId, String rol, boolean aktif) {
        try {
            userRepository.updateUserStatusAndRole(kullaniciId, rol, aktif);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    // --- GÖNDERİ, GECİKME, TAZMİNAT, AKTİVİTE ---
    public List<Gonderi> getFilteredShipments(String arama, String durum, Long subeId) {
        return shipmentRepository.findAllFiltered(arama, durum, subeId);
    }

    public List<Map<String, Object>> getActiveDelayedShipments() {
        return shipmentRepository.findActiveDelayedShipments();
    }

    public List<Map<String, Object>> getDelayLogs() {
        return shipmentRepository.findDelayLogs();
    }

    public List<TazminatTalebi> getClaims(String durum) {
        return shipmentRepository.findAllClaims(durum);
    }

    @Transactional
    public void decideClaim(Long talepId, String karar, String aciklama) {
        if (!"ONAYLANDI".equals(karar) && !"REDDEDILDI".equals(karar)) {
            throw new BusinessException("Geçersiz tazminat kararı.");
        }
        try {
            shipmentRepository.updateClaimDecision(talepId, karar, aciklama);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    public List<IslemLog> getRecentActivities(int limit) {
        return shipmentRepository.findRecentActivityLogs(limit);
    }
}
