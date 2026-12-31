package com.cargoflow.dto;

import com.cargoflow.validation.NoDigits;
import com.cargoflow.validation.TurkishPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Yeni müşteri kayıt formu veri aktarım nesnesi.
 */
public class RegisterRequest {

    @NotBlank(message = "Ad alanı zorunludur.")
    @Size(min = 2, max = 60, message = "Ad en az 2, en fazla 60 karakter olmalıdır.")
    @NoDigits(message = "Ad alanı rakam içeremez.")
    private String ad;

    @NotBlank(message = "Soyad alanı zorunludur.")
    @Size(min = 2, max = 60, message = "Soyad en az 2, en fazla 60 karakter olmalıdır.")
    @NoDigits(message = "Soyad alanı rakam içeremez.")
    private String soyad;

    @NotBlank(message = "E-posta adresi zorunludur.")
    @Email(message = "Lütfen geçerli bir e-posta adresi giriniz.")
    @Size(max = 120)
    private String email;

    @NotBlank(message = "Telefon numarası zorunludur.")
    @TurkishPhone
    private String telefon;

    @NotBlank(message = "Şifre alanı zorunludur.")
    @Size(min = 8, max = 72, message = "Şifreniz en az 8 karakter olmalıdır.")
    private String sifre;

    @NotBlank(message = "Şifre tekrar alanı zorunludur.")
    private String sifreTekrar;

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
    public String getSifreTekrar() { return sifreTekrar; }
    public void setSifreTekrar(String sifreTekrar) { this.sifreTekrar = sifreTekrar; }
}
