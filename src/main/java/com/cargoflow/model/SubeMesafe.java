package com.cargoflow.model;

import java.math.BigDecimal;

public class SubeMesafe {
    private Long subeAId;
    private String subeAAdi;
    private Long subeBId;
    private String subeBAdi;
    private BigDecimal mesafeKm;

    public Long getSubeAId() { return subeAId; }
    public void setSubeAId(Long subeAId) { this.subeAId = subeAId; }
    public String getSubeAAdi() { return subeAAdi; }
    public void setSubeAAdi(String subeAAdi) { this.subeAAdi = subeAAdi; }
    public Long getSubeBId() { return subeBId; }
    public void setSubeBId(Long subeBId) { this.subeBId = subeBId; }
    public String getSubeBAdi() { return subeBAdi; }
    public void setSubeBAdi(String subeBAdi) { this.subeBAdi = subeBAdi; }
    public BigDecimal getMesafeKm() { return mesafeKm; }
    public void setMesafeKm(BigDecimal mesafeKm) { this.mesafeKm = mesafeKm; }
}
