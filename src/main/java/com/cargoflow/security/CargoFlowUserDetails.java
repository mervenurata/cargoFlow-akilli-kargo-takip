package com.cargoflow.security;

import com.cargoflow.model.Kullanici;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Oturum açmış kullanıcının kimlik ve rol bilgilerini taşıyan Spring Security nesnesi.
 */
public class CargoFlowUserDetails implements UserDetails {

    private final Long kullaniciId;
    private final String ad;
    private final String soyad;
    private final String email;
    private final String sifreHash;
    private final String telefon;
    private final String rol;
    private final boolean aktif;

    public CargoFlowUserDetails(Kullanici k) {
        this.kullaniciId = k.getKullaniciId();
        this.ad = k.getAd();
        this.soyad = k.getSoyad();
        this.email = k.getEmail();
        this.sifreHash = k.getSifreHash();
        this.telefon = k.getTelefon();
        this.rol = k.getRol();
        this.aktif = k.isAktif();
    }

    public Long getKullaniciId() { return kullaniciId; }
    public String getAd() { return ad; }
    public String getSoyad() { return soyad; }
    public String getAdSoyad() { return ad + " " + soyad; }
    public String getEmail() { return email; }
    public String getTelefon() { return telefon; }
    public String getRol() { return rol; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Override
    public String getPassword() { return sifreHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return aktif; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return aktif; }
}
