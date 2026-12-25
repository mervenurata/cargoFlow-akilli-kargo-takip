package com.cargoflow.model;

import java.time.LocalDateTime;

public class GonderiHareket {
    private Long hareketId;
    private Long gonderiId;
    private String eskiDurum;
    private String yeniDurum;
    private Long subeId;
    private String subeAdi;
    private String aciklama;
    private LocalDateTime islemZamani;

    public Long getHareketId() { return hareketId; }
    public void setHareketId(Long hareketId) { this.hareketId = hareketId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getEskiDurum() { return eskiDurum; }
    public void setEskiDurum(String eskiDurum) { this.eskiDurum = eskiDurum; }
    public String getYeniDurum() { return yeniDurum; }
    public void setYeniDurum(String yeniDurum) { this.yeniDurum = yeniDurum; }
    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public String getSubeAdi() { return subeAdi; }
    public void setSubeAdi(String subeAdi) { this.subeAdi = subeAdi; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public LocalDateTime getIslemZamani() { return islemZamani; }
    public void setIslemZamani(LocalDateTime islemZamani) { this.islemZamani = islemZamani; }
}
