package com.cargoflow.service;

import com.cargoflow.dto.AddressForm;
import com.cargoflow.dto.RegisterRequest;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.DatabaseErrorTranslator;
import com.cargoflow.model.Adres;
import com.cargoflow.repository.UserRepository;
import com.cargoflow.validation.PhoneNormalizer;
import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Kullanıcı kayıt, şifre hashleme ve müşteri adres defteri işlemlerini yönetir.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DatabaseErrorTranslator errorTranslator;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       DatabaseErrorTranslator errorTranslator) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.errorTranslator = errorTranslator;
    }

    @Transactional
    public Long registerCustomer(RegisterRequest req) {
        if (req.getSifre() == null || !req.getSifre().equals(req.getSifreTekrar())) {
            throw new BusinessException("Girilen şifreler birbiriyle eşleşmiyor.");
        }

        String normalizedPhone = PhoneNormalizer.normalize(req.getTelefon());
        if (!PhoneNormalizer.isValid(normalizedPhone)) {
            throw new BusinessException("Lütfen telefon numaranızı 532-123-4567 formatında giriniz.");
        }

        if (userRepository.findByEmail(req.getEmail().trim().toLowerCase()).isPresent()) {
            throw new BusinessException("Bu e-posta adresi ile kayıtlı bir hesap zaten bulunmaktadır.");
        }

        try {
            String hash = passwordEncoder.encode(req.getSifre());
            return userRepository.insertUser(
                    req.getAd().trim(),
                    req.getSoyad().trim(),
                    req.getEmail().trim().toLowerCase(),
                    hash,
                    normalizedPhone,
                    "MUSTERI"
            );
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    public List<Adres> getUserAddresses(Long kullaniciId) {
        return userRepository.findAddressesByUser(kullaniciId);
    }

    public List<Adres> getUserAddressesByCity(Long kullaniciId, String il) {
        return userRepository.findAddressesByUserAndIl(kullaniciId, il);
    }

    @Transactional
    public Long addAddress(Long kullaniciId, AddressForm form) {
        try {
            return userRepository.insertAddress(
                    kullaniciId, form.getBaslik(), form.getMahalle(),
                    form.getAcikAdres(), form.getPostaKodu(), form.getBolgeId()
            );
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }

    @Transactional
    public void deleteAddress(Long adresId, Long kullaniciId) {
        try {
            userRepository.deleteAddress(adresId, kullaniciId);
        } catch (DataAccessException ex) {
            throw errorTranslator.translate(ex);
        }
    }
}
