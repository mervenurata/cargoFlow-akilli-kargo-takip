package com.cargoflow.dto;

import com.cargoflow.validation.TurkishPhone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class BranchForm {
    private Long subeId;

    @NotBlank(message = "Şube adı zorunludur.")
    @Size(min = 3, max = 120)
    private String subeAdi;

    @NotBlank(message = "Şube adresi zorunludur.")
    @Size(min = 5, max = 300)
    private String adres;

    @NotBlank(message = "Şube telefonu zorunludur.")
    @TurkishPhone
    private String telefon;

    @NotNull(message = "Bölge seçilmelidir.")
    private Long bolgeId;

    private boolean aktif = true;

    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public String getSubeAdi() { return subeAdi; }
    public void setSubeAdi(String subeAdi) { this.subeAdi = subeAdi; }
    public String getAdres() { return adres; }
    public void setAdres(String adres) { this.adres = adres; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
