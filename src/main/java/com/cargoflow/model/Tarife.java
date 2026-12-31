package com.cargoflow.model;

import java.math.BigDecimal;

public class Tarife {
    private Long tarifeId;
    private String tarifeAdi;
    private BigDecimal minDesi;
    private BigDecimal maxDesi;
    private BigDecimal birimFiyat;
    private BigDecimal kmKatsayi;
    private boolean aktif;

    public Long getTarifeId() { return tarifeId; }
    public void setTarifeId(Long tarifeId) { this.tarifeId = tarifeId; }
    public String getTarifeAdi() { return tarifeAdi; }
    public void setTarifeAdi(String tarifeAdi) { this.tarifeAdi = tarifeAdi; }
    public BigDecimal getMinDesi() { return minDesi; }
    public void setMinDesi(BigDecimal minDesi) { this.minDesi = minDesi; }
    public BigDecimal getMaxDesi() { return maxDesi; }
    public void setMaxDesi(BigDecimal maxDesi) { this.maxDesi = maxDesi; }
    public BigDecimal getBirimFiyat() { return birimFiyat; }
    public void setBirimFiyat(BigDecimal birimFiyat) { this.birimFiyat = birimFiyat; }
    public BigDecimal getKmKatsayi() { return kmKatsayi; }
    public void setKmKatsayi(BigDecimal kmKatsayi) { this.kmKatsayi = kmKatsayi; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
