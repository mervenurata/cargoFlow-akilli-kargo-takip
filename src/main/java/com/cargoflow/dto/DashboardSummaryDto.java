package com.cargoflow.dto;

import java.math.BigDecimal;

public class DashboardSummaryDto {
    private long toplamGonderi;
    private long hazirlananGonderi;
    private long yoldakiGonderi;
    private long dagitimdakiGonderi;
    private long teslimEdilenGonderi;
    private long gecikenGonderi;
    private long aktifKurye;
    private long bekleyenTazminat;
    private BigDecimal toplamGelir;
    private BigDecimal dolapDolulukOrani;

    public long getToplamGonderi() { return toplamGonderi; }
    public void setToplamGonderi(long toplamGonderi) { this.toplamGonderi = toplamGonderi; }
    public long getHazirlananGonderi() { return hazirlananGonderi; }
    public void setHazirlananGonderi(long hazirlananGonderi) { this.hazirlananGonderi = hazirlananGonderi; }
    public long getYoldakiGonderi() { return yoldakiGonderi; }
    public void setYoldakiGonderi(long yoldakiGonderi) { this.yoldakiGonderi = yoldakiGonderi; }
    public long getDagitimdakiGonderi() { return dagitimdakiGonderi; }
    public void setDagitimdakiGonderi(long dagitimdakiGonderi) { this.dagitimdakiGonderi = dagitimdakiGonderi; }
    public long getTeslimEdilenGonderi() { return teslimEdilenGonderi; }
    public void setTeslimEdilenGonderi(long teslimEdilenGonderi) { this.teslimEdilenGonderi = teslimEdilenGonderi; }
    public long getGecikenGonderi() { return gecikenGonderi; }
    public void setGecikenGonderi(long gecikenGonderi) { this.gecikenGonderi = gecikenGonderi; }
    public long getAktifKurye() { return aktifKurye; }
    public void setAktifKurye(long aktifKurye) { this.aktifKurye = aktifKurye; }
    public long getBekleyenTazminat() { return bekleyenTazminat; }
    public void setBekleyenTazminat(long bekleyenTazminat) { this.bekleyenTazminat = bekleyenTazminat; }
    public BigDecimal getToplamGelir() { return toplamGelir; }
    public void setToplamGelir(BigDecimal toplamGelir) { this.toplamGelir = toplamGelir; }
    public BigDecimal getDolapDolulukOrani() { return dolapDolulukOrani; }
    public void setDolapDolulukOrani(BigDecimal dolapDolulukOrani) { this.dolapDolulukOrani = dolapDolulukOrani; }
}
