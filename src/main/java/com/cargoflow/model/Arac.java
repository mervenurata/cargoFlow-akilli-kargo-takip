package com.cargoflow.model;

import java.math.BigDecimal;

public class Arac {
    private Long aracId;
    private String plaka;
    private String tip;
    private BigDecimal kapasiteDesi;
    private Long subeId;
    private String subeAdi;
    private boolean aktif;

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
    public String getSubeAdi() { return subeAdi; }
    public void setSubeAdi(String subeAdi) { this.subeAdi = subeAdi; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
