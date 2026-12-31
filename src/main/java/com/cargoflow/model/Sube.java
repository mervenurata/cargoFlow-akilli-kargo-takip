package com.cargoflow.model;

import java.math.BigDecimal;

public class Sube {
    private Long subeId;
    private String subeAdi;
    private String adres;
    private String telefon;
    private Long bolgeId;
    private String bolgeAdi;
    private String il;
    private String ilce;
    private BigDecimal performansPuani;
    private boolean aktif;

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
    public String getBolgeAdi() { return bolgeAdi; }
    public void setBolgeAdi(String bolgeAdi) { this.bolgeAdi = bolgeAdi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getIlce() { return ilce; }
    public void setIlce(String ilce) { this.ilce = ilce; }
    public BigDecimal getPerformansPuani() { return performansPuani; }
    public void setPerformansPuani(BigDecimal performansPuani) { this.performansPuani = performansPuani; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
