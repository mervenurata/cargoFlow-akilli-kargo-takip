package com.cargoflow.dto;

import com.cargoflow.validation.TurkishPlate;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class VehicleForm {
    private Long aracId;

    @NotBlank(message = "Araç plakası zorunludur.")
    @TurkishPlate
    private String plaka;

    @NotBlank(message = "Araç tipi seçilmelidir.")
    private String tip;

    @NotNull(message = "Kapasite (desi) zorunludur.")
    @DecimalMin(value = "1.0", message = "Araç kapasitesi sıfırdan büyük olmalıdır.")
    private BigDecimal kapasiteDesi;

    @NotNull(message = "Şube seçilmelidir.")
    private Long subeId;

    private boolean aktif = true;

    public Long getAracId() { return aracId; }
    public void setAracId(Long aracId) { this.aracId = aracId; }
    public String getPlaka() { return plaka; }
    public void setPlaka(String plaka) { this.plaka = plaka; }
    public String getTip() { return tip; }
    public void setTip(String tip) { this.tip = tip; }
    public BigDecimal getKapasiteDesi() { return kapasiteDesi; }
    public void setKapasiteDesi(BigDecimal kapasiteDesi) { this.kapasiteDesi = kapasiteDesi; }
    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
