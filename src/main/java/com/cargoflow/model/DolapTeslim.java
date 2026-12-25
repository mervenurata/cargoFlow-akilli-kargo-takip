package com.cargoflow.model;

import java.time.LocalDateTime;

public class DolapTeslim {
    private Long teslimId;
    private Long gonderiId;
    private String takipNo;
    private Long dolapId;
    private String dolapAdi;
    private String konumAciklama;
    private Long gozId;
    private String gozKodu;
    private String gozBoyutu;
    private String durum;
    private LocalDateTime pinSonKullanma;
    private int hataliDenemeSayisi;
    private boolean alindiMi;
    private LocalDateTime yerlestirmeZamani;
    private LocalDateTime teslimAlmaZamani;

    public Long getTeslimId() { return teslimId; }
    public void setTeslimId(Long teslimId) { this.teslimId = teslimId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getTakipNo() { return takipNo; }
    public void setTakipNo(String takipNo) { this.takipNo = takipNo; }
    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public String getDolapAdi() { return dolapAdi; }
    public void setDolapAdi(String dolapAdi) { this.dolapAdi = dolapAdi; }
    public String getKonumAciklama() { return konumAciklama; }
    public void setKonumAciklama(String konumAciklama) { this.konumAciklama = konumAciklama; }
    public Long getGozId() { return gozId; }
    public void setGozId(Long gozId) { this.gozId = gozId; }
    public String getGozKodu() { return gozKodu; }
    public void setGozKodu(String gozKodu) { this.gozKodu = gozKodu; }
    public String getGozBoyutu() { return gozBoyutu; }
    public void setGozBoyutu(String gozBoyutu) { this.gozBoyutu = gozBoyutu; }
    public String getDurum() { return durum; }
    public void setDurum(String durum) { this.durum = durum; }
    public LocalDateTime getPinSonKullanma() { return pinSonKullanma; }
    public void setPinSonKullanma(LocalDateTime pinSonKullanma) { this.pinSonKullanma = pinSonKullanma; }
    public int getHataliDenemeSayisi() { return hataliDenemeSayisi; }
    public void setHataliDenemeSayisi(int hataliDenemeSayisi) { this.hataliDenemeSayisi = hataliDenemeSayisi; }
    public boolean isAlindiMi() { return alindiMi; }
    public void setAlindiMi(boolean alindiMi) { this.alindiMi = alindiMi; }
    public LocalDateTime getYerlestirmeZamani() { return yerlestirmeZamani; }
    public void setYerlestirmeZamani(LocalDateTime yerlestirmeZamani) { this.yerlestirmeZamani = yerlestirmeZamani; }
    public LocalDateTime getTeslimAlmaZamani() { return teslimAlmaZamani; }
    public void setTeslimAlmaZamani(LocalDateTime teslimAlmaZamani) { this.teslimAlmaZamani = teslimAlmaZamani; }
}
