package com.cargoflow.model;

import java.time.LocalDateTime;

public class Degerlendirme {
    private Long degerlendirmeId;
    private Long gonderiId;
    private String takipNo;
    private Long kuryeId;
    private String kuryeAdSoyad;
    private Long musteriId;
    private String musteriAdSoyad;
    private int puan;
    private int hizPuani;
    private int paketDurumPuani;
    private int iletisimPuani;
    private String yorum;
    private LocalDateTime tarih;

    public Long getDegerlendirmeId() { return degerlendirmeId; }
    public void setDegerlendirmeId(Long degerlendirmeId) { this.degerlendirmeId = degerlendirmeId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getTakipNo() { return takipNo; }
    public void setTakipNo(String takipNo) { this.takipNo = takipNo; }
    public Long getKuryeId() { return kuryeId; }
    public void setKuryeId(Long kuryeId) { this.kuryeId = kuryeId; }
    public String getKuryeAdSoyad() { return kuryeAdSoyad; }
    public void setKuryeAdSoyad(String kuryeAdSoyad) { this.kuryeAdSoyad = kuryeAdSoyad; }
    public Long getMusteriId() { return musteriId; }
    public void setMusteriId(Long musteriId) { this.musteriId = musteriId; }
    public String getMusteriAdSoyad() { return musteriAdSoyad; }
    public void setMusteriAdSoyad(String musteriAdSoyad) { this.musteriAdSoyad = musteriAdSoyad; }
    public int getPuan() { return puan; }
    public void setPuan(int puan) { this.puan = puan; }
    public int getHizPuani() { return hizPuani; }
    public void setHizPuani(int hizPuani) { this.hizPuani = hizPuani; }
    public int getPaketDurumPuani() { return paketDurumPuani; }
    public void setPaketDurumPuani(int paketDurumPuani) { this.paketDurumPuani = paketDurumPuani; }
    public int getIletisimPuani() { return iletisimPuani; }
    public void setIletisimPuani(int iletisimPuani) { this.iletisimPuani = iletisimPuani; }
    public String getYorum() { return yorum; }
    public void setYorum(String yorum) { this.yorum = yorum; }
    public LocalDateTime getTarih() { return tarih; }
    public void setTarih(LocalDateTime tarih) { this.tarih = tarih; }
}
