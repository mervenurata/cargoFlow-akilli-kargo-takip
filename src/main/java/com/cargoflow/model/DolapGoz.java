package com.cargoflow.model;

import java.time.LocalDateTime;

public class DolapGoz {
    private Long gozId;
    private Long dolapId;
    private String gozKodu;
    private String gozBoyutu;
    private String durum;
    private Long aktifGonderiId;
    private String aktifTakipNo;
    private String aliciAd;
    private String teslimDurum;
    private LocalDateTime pinSonKullanma;

    public Long getGozId() { return gozId; }
    public void setGozId(Long gozId) { this.gozId = gozId; }
    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public String getGozKodu() { return gozKodu; }
    public void setGozKodu(String gozKodu) { this.gozKodu = gozKodu; }
    public String getGozBoyutu() { return gozBoyutu; }
    public void setGozBoyutu(String gozBoyutu) { this.gozBoyutu = gozBoyutu; }
    public String getDurum() { return durum; }
    public void setDurum(String durum) { this.durum = durum; }
    public Long getAktifGonderiId() { return aktifGonderiId; }
    public void setAktifGonderiId(Long aktifGonderiId) { this.aktifGonderiId = aktifGonderiId; }
    public String getAktifTakipNo() { return aktifTakipNo; }
    public void setAktifTakipNo(String aktifTakipNo) { this.aktifTakipNo = aktifTakipNo; }
    public String getAliciAd() { return aliciAd; }
    public void setAliciAd(String aliciAd) { this.aliciAd = aliciAd; }
    public String getTeslimDurum() { return teslimDurum; }
    public void setTeslimDurum(String teslimDurum) { this.teslimDurum = teslimDurum; }
    public LocalDateTime getPinSonKullanma() { return pinSonKullanma; }
    public void setPinSonKullanma(LocalDateTime pinSonKullanma) { this.pinSonKullanma = pinSonKullanma; }
}
