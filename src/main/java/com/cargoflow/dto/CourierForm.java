package com.cargoflow.dto;

import com.cargoflow.validation.NoDigits;
import com.cargoflow.validation.TurkishPhone;
import jakarta.validation.constraints.*;

public class CourierForm {
    private Long kuryeId;

    @NotBlank(message = "Kurye adı zorunludur.")
    @NoDigits(message = "Ad alanı rakam içeremez.")
    private String ad;

    @NotBlank(message = "Kurye soyadı zorunludur.")
    @NoDigits(message = "Soyad alanı rakam içeremez.")
    private String soyad;

    @NotBlank(message = "E-posta adresi zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @NotBlank(message = "Telefon numarası zorunludur.")
    @TurkishPhone
    private String telefon;

    private String sifre;

    @NotNull(message = "Şube seçilmelidir.")
    private Long subeId;

    @NotNull(message = "Bölge seçilmelidir.")
    private Long bolgeId;

    private Long aracId;

    @Min(value = 1, message = "Günlük kapasite en az 1 olmalıdır.")
    @Max(value = 200, message = "Günlük kapasite en fazla 200 olabilir.")
    private int gunlukKapasite = 15;

    private boolean aktif = true;

    public Long getKuryeId() { return kuryeId; }
    public void setKuryeId(Long kuryeId) { this.kuryeId = kuryeId; }
    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public String getSoyad() { return soyad; }
    public void setSoyad(String soyad) { this.soyad = soyad; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public String getSifre() { return sifre; }
    public void setSifre(String sifre) { this.sifre = sifre; }
    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public Long getAracId() { return aracId; }
    public void setAracId(Long aracId) { this.aracId = aracId; }
    public int getGunlukKapasite() { return gunlukKapasite; }
    public void setGunlukKapasite(int gunlukKapasite) { this.gunlukKapasite = gunlukKapasite; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
