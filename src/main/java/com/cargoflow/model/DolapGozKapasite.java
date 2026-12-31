package com.cargoflow.model;

import java.math.BigDecimal;

public class DolapGozKapasite {
    private Long dolapId;
    private String dolapAdi;
    private String gozBoyutu;
    private int toplamGoz;
    private int bosGoz;
    private int doluGoz;
    private BigDecimal dolulukYuzdesi;
    private BigDecimal maksEnCm;
    private BigDecimal maksBoyCm;
    private BigDecimal maksYukseklikCm;

    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public String getDolapAdi() { return dolapAdi; }
    public void setDolapAdi(String dolapAdi) { this.dolapAdi = dolapAdi; }
    public String getGozBoyutu() { return gozBoyutu; }
    public void setGozBoyutu(String gozBoyutu) { this.gozBoyutu = gozBoyutu; }
    public int getToplamGoz() { return toplamGoz; }
    public void setToplamGoz(int toplamGoz) { this.toplamGoz = toplamGoz; }
    public int getBosGoz() { return bosGoz; }
    public void setBosGoz(int bosGoz) { this.bosGoz = bosGoz; }
    public int getDoluGoz() { return doluGoz; }
    public void setDoluGoz(int doluGoz) { this.doluGoz = doluGoz; }
    public BigDecimal getDolulukYuzdesi() { return dolulukYuzdesi; }
    public void setDolulukYuzdesi(BigDecimal dolulukYuzdesi) { this.dolulukYuzdesi = dolulukYuzdesi; }
    public BigDecimal getMaksEnCm() { return maksEnCm; }
    public void setMaksEnCm(BigDecimal maksEnCm) { this.maksEnCm = maksEnCm; }
    public BigDecimal getMaksBoyCm() { return maksBoyCm; }
    public void setMaksBoyCm(BigDecimal maksBoyCm) { this.maksBoyCm = maksBoyCm; }
    public BigDecimal getMaksYukseklikCm() { return maksYukseklikCm; }
    public void setMaksYukseklikCm(BigDecimal maksYukseklikCm) { this.maksYukseklikCm = maksYukseklikCm; }
}
