package com.cargoflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Gonderi {
    private Long gonderiId;
    private String takipNo;
    private Long gonderenId;
    private String gonderenAdSoyad;
    private String gonderenTelefon;
    private String aliciAd;
    private String aliciTelefon;
    private String aliciEmail;
    private Long aliciAdresId;
    private String aliciTamAdres;
    private Long cikisSubeId;
    private String cikisSubeAdi;
    private String cikisIl;
    private Long varisSubeId;
    private String varisSubeAdi;
    private String varisIl;
    private Long kuryeId;
    private String kuryeAdSoyad;
    private BigDecimal enCm;
    private BigDecimal boyCm;
    private BigDecimal yukseklikCm;
    private BigDecimal gercekAgirlikKg;
    private BigDecimal desi;
    private String icerikAciklama;
    private String teslimatNotu;
    private String oncelik;
    private BigDecimal ucret;
    private BigDecimal mesafeKm;
    private LocalDateTime tahminiTeslimTarihi;
    private String durum;
    private String teslimTipi;
    private Long dolapId;
    private String dolapAdi;
    private String atamaAciklama;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime teslimTarihi;
    private boolean gecikmisMi;
    private boolean sigortaliMi;
    private boolean degerlendirildiMi;

    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getTakipNo() { return takipNo; }
    public void setTakipNo(String takipNo) { this.takipNo = takipNo; }
    public Long getGonderenId() { return gonderenId; }
    public void setGonderenId(Long gonderenId) { this.gonderenId = gonderenId; }
    public String getGonderenAdSoyad() { return gonderenAdSoyad; }
    public void setGonderenAdSoyad(String gonderenAdSoyad) { this.gonderenAdSoyad = gonderenAdSoyad; }
    public String getGonderenTelefon() { return gonderenTelefon; }
    public void setGonderenTelefon(String gonderenTelefon) { this.gonderenTelefon = gonderenTelefon; }
    public String getAliciAd() { return aliciAd; }
    public void setAliciAd(String aliciAd) { this.aliciAd = aliciAd; }
    public String getAliciTelefon() { return aliciTelefon; }
    public void setAliciTelefon(String aliciTelefon) { this.aliciTelefon = aliciTelefon; }
    public String getAliciEmail() { return aliciEmail; }
    public void setAliciEmail(String aliciEmail) { this.aliciEmail = aliciEmail; }
    public Long getAliciAdresId() { return aliciAdresId; }
    public void setAliciAdresId(Long aliciAdresId) { this.aliciAdresId = aliciAdresId; }
    public String getAliciTamAdres() { return aliciTamAdres; }
    public void setAliciTamAdres(String aliciTamAdres) { this.aliciTamAdres = aliciTamAdres; }
    public Long getCikisSubeId() { return cikisSubeId; }
    public void setCikisSubeId(Long cikisSubeId) { this.cikisSubeId = cikisSubeId; }
    public String getCikisSubeAdi() { return cikisSubeAdi; }
    public void setCikisSubeAdi(String cikisSubeAdi) { this.cikisSubeAdi = cikisSubeAdi; }
    public String getCikisIl() { return cikisIl; }
    public void setCikisIl(String cikisIl) { this.cikisIl = cikisIl; }
    public Long getVarisSubeId() { return varisSubeId; }
    public void setVarisSubeId(Long varisSubeId) { this.varisSubeId = varisSubeId; }
    public String getVarisSubeAdi() { return varisSubeAdi; }
    public void setVarisSubeAdi(String varisSubeAdi) { this.varisSubeAdi = varisSubeAdi; }
    public String getVarisIl() { return varisIl; }
    public void setVarisIl(String varisIl) { this.varisIl = varisIl; }
    public Long getKuryeId() { return kuryeId; }
    public void setKuryeId(Long kuryeId) { this.kuryeId = kuryeId; }
    public String getKuryeAdSoyad() { return kuryeAdSoyad; }
    public void setKuryeAdSoyad(String kuryeAdSoyad) { this.kuryeAdSoyad = kuryeAdSoyad; }
    public BigDecimal getEnCm() { return enCm; }
    public void setEnCm(BigDecimal enCm) { this.enCm = enCm; }
    public BigDecimal getBoyCm() { return boyCm; }
    public void setBoyCm(BigDecimal boyCm) { this.boyCm = boyCm; }
    public BigDecimal getYukseklikCm() { return yukseklikCm; }
    public void setYukseklikCm(BigDecimal yukseklikCm) { this.yukseklikCm = yukseklikCm; }
    public BigDecimal getGercekAgirlikKg() { return gercekAgirlikKg; }
    public void setGercekAgirlikKg(BigDecimal gercekAgirlikKg) { this.gercekAgirlikKg = gercekAgirlikKg; }
    public BigDecimal getDesi() { return desi; }
    public void setDesi(BigDecimal desi) { this.desi = desi; }
    public String getIcerikAciklama() { return icerikAciklama; }
    public void setIcerikAciklama(String icerikAciklama) { this.icerikAciklama = icerikAciklama; }
    public String getTeslimatNotu() { return teslimatNotu; }
    public void setTeslimatNotu(String teslimatNotu) { this.teslimatNotu = teslimatNotu; }
    public String getOncelik() { return oncelik; }
    public void setOncelik(String oncelik) { this.oncelik = oncelik; }
    public BigDecimal getUcret() { return ucret; }
    public void setUcret(BigDecimal ucret) { this.ucret = ucret; }
    public BigDecimal getMesafeKm() { return mesafeKm; }
    public void setMesafeKm(BigDecimal mesafeKm) { this.mesafeKm = mesafeKm; }
    public LocalDateTime getTahminiTeslimTarihi() { return tahminiTeslimTarihi; }
    public void setTahminiTeslimTarihi(LocalDateTime tahminiTeslimTarihi) { this.tahminiTeslimTarihi = tahminiTeslimTarihi; }
    public String getDurum() { return durum; }
    public void setDurum(String durum) { this.durum = durum; }
    public String getTeslimTipi() { return teslimTipi; }
    public void setTeslimTipi(String teslimTipi) { this.teslimTipi = teslimTipi; }
    public Long getDolapId() { return dolapId; }
    public void setDolapId(Long dolapId) { this.dolapId = dolapId; }
    public String getDolapAdi() { return dolapAdi; }
    public void setDolapAdi(String dolapAdi) { this.dolapAdi = dolapAdi; }
    public String getAtamaAciklama() { return atamaAciklama; }
    public void setAtamaAciklama(String atamaAciklama) { this.atamaAciklama = atamaAciklama; }
    public LocalDateTime getOlusturmaTarihi() { return olusturmaTarihi; }
    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) { this.olusturmaTarihi = olusturmaTarihi; }
    public LocalDateTime getTeslimTarihi() { return teslimTarihi; }
    public void setTeslimTarihi(LocalDateTime teslimTarihi) { this.teslimTarihi = teslimTarihi; }
    public boolean isGecikmisMi() { return gecikmisMi; }
    public void setGecikmisMi(boolean gecikmisMi) { this.gecikmisMi = gecikmisMi; }
    public boolean isSigortaliMi() { return sigortaliMi; }
    public void setSigortaliMi(boolean sigortaliMi) { this.sigortaliMi = sigortaliMi; }
    public boolean isDegerlendirildiMi() { return degerlendirildiMi; }
    public void setDegerlendirildiMi(boolean degerlendirildiMi) { this.degerlendirildiMi = degerlendirildiMi; }
}
