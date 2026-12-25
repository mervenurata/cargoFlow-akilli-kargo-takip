package com.cargoflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Fatura {
    private Long faturaId;
    private Long gonderiId;
    private String takipNo;
    private BigDecimal hesaplananDesi;
    private String kullanilanAgirlikTipi;
    private BigDecimal mesafeKm;
    private BigDecimal araTutar;
    private BigDecimal indirimTutari;
    private BigDecimal sigortaBedeli;
    private BigDecimal toplamTutar;
    private LocalDateTime kesimTarihi;

    public Long getFaturaId() { return faturaId; }
    public void setFaturaId(Long faturaId) { this.faturaId = faturaId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getTakipNo() { return takipNo; }
    public void setTakipNo(String takipNo) { this.takipNo = takipNo; }
    public BigDecimal getHesaplananDesi() { return hesaplananDesi; }
    public void setHesaplananDesi(BigDecimal hesaplananDesi) { this.hesaplananDesi = hesaplananDesi; }
    public String getKullanilanAgirlikTipi() { return kullanilanAgirlikTipi; }
    public void setKullanilanAgirlikTipi(String kullanilanAgirlikTipi) { this.kullanilanAgirlikTipi = kullanilanAgirlikTipi; }
    public BigDecimal getMesafeKm() { return mesafeKm; }
    public void setMesafeKm(BigDecimal mesafeKm) { this.mesafeKm = mesafeKm; }
    public BigDecimal getAraTutar() { return araTutar; }
    public void setAraTutar(BigDecimal araTutar) { this.araTutar = araTutar; }
    public BigDecimal getIndirimTutari() { return indirimTutari; }
    public void setIndirimTutari(BigDecimal indirimTutari) { this.indirimTutari = indirimTutari; }
    public BigDecimal getSigortaBedeli() { return sigortaBedeli; }
    public void setSigortaBedeli(BigDecimal sigortaBedeli) { this.sigortaBedeli = sigortaBedeli; }
    public BigDecimal getToplamTutar() { return toplamTutar; }
    public void setToplamTutar(BigDecimal toplamTutar) { this.toplamTutar = toplamTutar; }
    public LocalDateTime getKesimTarihi() { return kesimTarihi; }
    public void setKesimTarihi(LocalDateTime kesimTarihi) { this.kesimTarihi = kesimTarihi; }
}
