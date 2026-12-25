package com.cargoflow.model;

import java.time.LocalDateTime;

/**
 * Sistem kullanıcılarını (Müşteri, Kurye, Yönetici) temsil eden model sınıfı.
 */
public class Kullanici {
    private Long kullaniciId;
    private String ad;
    private String soyad;
    private String email;
    private String sifreHash;
    private String telefon;
    private String rol;
    private boolean aktif;
    private LocalDateTime olusturmaTarihi;

    public Long getKullaniciId() { return kullaniciId; }
    public void setKullaniciId(Long kullaniciId) { this.kullaniciId = kullaniciId; }
    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public String getSoyad() { return soyad; }
    public void setSoyad(String soyad) { this.soyad = soyad; }
    public String getAdSoyad() { return (ad != null ? ad : "") + " " + (soyad != null ? soyad : ""); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSifreHash() { return sifreHash; }
    public void setSifreHash(String sifreHash) { this.sifreHash = sifreHash; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public LocalDateTime getOlusturmaTarihi() { return olusturmaTarihi; }
    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) { this.olusturmaTarihi = olusturmaTarihi; }
}
