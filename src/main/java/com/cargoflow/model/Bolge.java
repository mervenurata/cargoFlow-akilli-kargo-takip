package com.cargoflow.model;

public class Bolge {
    private Long bolgeId;
    private String bolgeAdi;
    private String il;
    private String ilce;

    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public String getBolgeAdi() { return bolgeAdi; }
    public void setBolgeAdi(String bolgeAdi) { this.bolgeAdi = bolgeAdi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getIlce() { return ilce; }
    public void setIlce(String ilce) { this.ilce = ilce; }
    public String getTamAd() { return il + " / " + ilce + " (" + bolgeAdi + ")"; }
}
