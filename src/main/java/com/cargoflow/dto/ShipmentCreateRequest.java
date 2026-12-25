package com.cargoflow.dto;

import com.cargoflow.validation.NoDigits;
import com.cargoflow.validation.TurkishPhone;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Gönderi oluşturma sihirbazından gelen tüm alanları doğrular.
 */
public class ShipmentCreateRequest {

    @NotBlank(message = "Alıcı adı ve soyadı zorunludur.")
    @Size(min = 3, max = 120, message = "Alıcı adı en az 3 karakter olmalıdır.")
    @NoDigits(message = "Alıcı adı ve soyadı rakam içeremez.")
    private String aliciAd;

    @NotBlank(message = "Alıcı telefon numarası zorunludur.")
    @TurkishPhone
    private String aliciTelefon;

    @Email(message = "Lütfen geçerli bir alıcı e-posta adresi giriniz.")
    @Size(max = 120)
    private String aliciEmail;

    @NotNull(message = "Çıkış şubesi seçilmelidir.")
    private Long cikisSubeId;

    @NotNull(message = "Varış şubesi seçilmelidir.")
    private Long varisSubeId;

    @NotNull(message = "Paket eni zorunludur.")
    @DecimalMin(value = "0.1", message = "Paket eni sıfırdan büyük olmalıdır.")
    @DecimalMax(value = "300", message = "Paket eni en fazla 300 cm olabilir.")
    private BigDecimal enCm;

    @NotNull(message = "Paket boyu zorunludur.")
    @DecimalMin(value = "0.1", message = "Paket boyu sıfırdan büyük olmalıdır.")
    @DecimalMax(value = "300", message = "Paket boyu en fazla 300 cm olabilir.")
    private BigDecimal boyCm;

    @NotNull(message = "Paket yüksekliği zorunludur.")
    @DecimalMin(value = "0.1", message = "Paket yüksekliği sıfırdan büyük olmalıdır.")
    @DecimalMax(value = "300", message = "Paket yüksekliği en fazla 300 cm olabilir.")
    private BigDecimal yukseklikCm;

    @NotNull(message = "Paket ağırlığı zorunludur.")
    @DecimalMin(value = "0.1", message = "Paket ağırlığı sıfırdan büyük olmalıdır.")
    @DecimalMax(value = "500", message = "Paket ağırlığı en fazla 500 kg olabilir.")
    private BigDecimal gercekAgirlikKg;

    @NotBlank(message = "Paket içeriği açıklaması zorunludur.")
    @Size(min = 2, max = 250, message = "Paket içeriği en az 2 karakter olmalıdır.")
    private String icerikAciklama;

    @Size(max = 300, message = "Teslimat notu en fazla 300 karakter olabilir.")
    private String teslimatNotu;

    @NotBlank(message = "Teslimat önceliği seçilmelidir.")
    private String oncelik = "STANDART";

    @NotBlank(message = "Teslimat tipi seçilmelidir.")
    private String teslimTipi = "ADRES";

    // Adrese teslimat alanları
    private Long aliciAdresId;
    private Long yeniAdresBolgeId;
    private String yeniAdresMahalle;
    private String yeniAdresAcik;
    private String yeniAdresPostaKodu;

    // Akıllı dolap teslimat alanı
    private Long dolapId;

    // Sigorta ve kupon
    private boolean sigortaSecildi;

    @DecimalMin(value = "0.00", message = "Beyan edilen paket değeri negatif olamaz.")
    private BigDecimal beyanEdilenDeger = BigDecimal.ZERO;

    private String kuponKodu;

    public String getAliciAd() { return aliciAd; }
    public void setAliciAd(String aliciAd) { this.aliciAd = aliciAd; }
    public String getAliciTelefon() { return aliciTelefon; }
    public void setAliciTelefon(String aliciTelefon) { this.aliciTelefon = aliciTelefon; }
    public String getAliciEmail() { return aliciEmail; }
    public void setAliciEmail(String aliciEmail) { this.aliciEmail = aliciEmail; }
    public Long getCikisSubeId() { return cikisSubeId; }
    public void setCikisSubeId(Long cikisSubeId) { this.cikisSubeId = cikisSubeId; }
    public Long getVarisSubeId() { return varisSubeId; }
    public void setVarisSubeId(Long varisSubeId) { this.varisSubeId = varisSubeId; }
    public BigDecimal getEnCm() { return enCm; }
    public void setEnCm(BigDecimal enCm) { this.enCm = enCm; }
    public BigDecimal getBoyCm() { return boyCm; }
    public void setBoyCm(BigDecimal boyCm) { this.boyCm = boyCm; }
    public BigDecimal getYukseklikCm() { return yukseklikCm; }
    public void setYukseklikCm(BigDecimal yukseklikCm) { this.yukseklikCm = yukseklikCm; }
    public BigDecimal getGercekAgirlikKg() { return gercekAgirlikKg; }
    public void setGercekAgirlikKg(BigDecimal gercekAgirlikKg) { this.gercekAgirlikKg = gercekAgirlikKg; }
    public String getIcerikAciklama() { return icerikAciklama; }
    public void setIcerikAciklama(String icerikAciklama) { this.icerikAciklama = icerikAciklama; }
    public String getTeslimatNotu() { return teslimatNotu; }
    public void setTeslimatNotu(String teslimatNotu) { this.teslimatNotu = teslimatNotu; }
    public String getOncelik() { return oncelik; }
    public void setOncelik(String oncelik) { this.oncelik = oncelik; }
    public String getTeslimTipi() { return teslimTipi; }
    public void setTeslimTipi(String teslimTipi) { this.teslimTipi = teslimTipi; }
    public Long getAliciAdresId() { return aliciAdresId; }
    public void setAliciAdresId(Long aliciAdresId) { this.aliciAdresId = aliciAdresId; }
    public Long getYeniAdresBolgeId() { return yeniAdresBolgeId; }
    public void setYeniAdresBolgeId(Long yeniAdresBolgeId) { this.yeniAdresBolgeId = yeniAdresBolgeId; }
    public String getYeniAdresMahalle() { return yeniAdresMahalle; }
    public void setYeniAdresMahalle(String yeniAdresMahalle) { this.yeniAdresMahalle = yeniAdresMahalle; }
    public String getYeniAdresAcik() { return yeniAdresAcik; }
    public void setYeniAdresAcik(String yeniAdresAcik) { this.yeniAdresAcik = yeniAdresAcik; }
    public String getYeniAdresPostaKodu() { return yeniAdresPostaKodu; }
    public void setYeniAdresPostaKodu(String yeniAdresPostaKodu) { this.yeniAdresPostaKodu = yeniAdresPostaKodu; }
    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public boolean isSigortaSecildi() { return sigortaSecildi; }
    public void setSigortaSecildi(boolean sigortaSecildi) { this.sigortaSecildi = sigortaSecildi; }
    public BigDecimal getBeyanEdilenDeger() { return beyanEdilenDeger; }
    public void setBeyanEdilenDeger(BigDecimal beyanEdilenDeger) { this.beyanEdilenDeger = beyanEdilenDeger; }
    public String getKuponKodu() { return kuponKodu; }
    public void setKuponKodu(String kuponKodu) { this.kuponKodu = kuponKodu; }
}
