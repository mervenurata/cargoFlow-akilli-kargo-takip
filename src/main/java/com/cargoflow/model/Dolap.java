package com.cargoflow.model;

import java.math.BigDecimal;

public class Dolap {
    private Long dolapId;
    private String dolapAdi;
    private String konumAciklama;
    private Long bolgeId;
    private String bolgeAdi;
    private String il;
    private String ilce;
    private Long subeId;
    private String subeAdi;
    private boolean aktif;
    private int toplamGoz;
    private int bosGoz;
    private BigDecimal dolulukYuzdesi;

    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public String getDolapAdi() { return dolapAdi; }
    public void setDolapAdi(String dolapAdi) { this.dolapAdi = dolapAdi; }
    public String getKonumAciklama() { return konumAciklama; }
    public void setKonumAciklama(String konumAciklama) { this.konumAciklama = konumAciklama; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public String getBolgeAdi() { return bolgeAdi; }
    public void setBolgeAdi(String bolgeAdi) { this.bolgeAdi = bolgeAdi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getIlce() { return ilce; }
    public void setIlce(String ilce) { this.ilce = ilce; }
    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public String getSubeAdi() { return subeAdi; }
    public void setSubeAdi(String subeAdi) { this.subeAdi = subeAdi; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public int getToplamGoz() { return toplamGoz; }
    public void setToplamGoz(int toplamGoz) { this.toplamGoz = toplamGoz; }
    public int getBosGoz() { return bosGoz; }
    public void setBosGoz(int bosGoz) { this.bosGoz = bosGoz; }
    public BigDecimal getDolulukYuzdesi() { return dolulukYuzdesi; }
    public void setDolulukYuzdesi(BigDecimal dolulukYuzdesi) { this.dolulukYuzdesi = dolulukYuzdesi; }
}
