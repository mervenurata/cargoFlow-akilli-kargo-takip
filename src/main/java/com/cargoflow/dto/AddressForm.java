package com.cargoflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AddressForm {
    @NotBlank(message = "Adres başlığı zorunludur.")
    @Size(max = 80)
    private String baslik;

    @NotBlank(message = "Mahalle bilgisi zorunludur.")
    @Size(max = 100)
    private String mahalle;

    @NotBlank(message = "Açık adres zorunludur.")
    @Size(max = 300)
    private String acikAdres;

    @NotBlank(message = "Posta kodu zorunludur.")
    @Pattern(regexp = "^[0-9]{5}$", message = "Posta kodu 5 rakamdan oluşmalıdır (Örn: 06490).")
    private String postaKodu;

    @NotNull(message = "Bölge seçimi zorunludur.")
    private Long bolgeId;

    public String getBaslik() { return baslik; }
    public void setBaslik(String baslik) { this.baslik = baslik; }
    public String getMahalle() { return mahalle; }
    public void setMahalle(String mahalle) { this.mahalle = mahalle; }
    public String getAcikAdres() { return acikAdres; }
    public void setAcikAdres(String acikAdres) { this.acikAdres = acikAdres; }
    public String getPostaKodu() { return postaKodu; }
    public void setPostaKodu(String postaKodu) { this.postaKodu = postaKodu; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
}
