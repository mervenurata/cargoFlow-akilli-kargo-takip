package com.cargoflow.security;

import com.cargoflow.model.Kullanici;
import com.cargoflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * E-posta adresine göre PostgreSQL kullanici tablosundan kullanıcı bilgisini yükler.
 */
@Service
public class CargoFlowUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CargoFlowUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Kullanici kullanici = userRepository.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı"));
        return new CargoFlowUserDetails(kullanici);
    }
}
