package com.cargoflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TazminatTalebi {
    private Long talepId;
    private Long gonderiId;
    private String takipNo;
    private Long sigortaId;
    private String musteriAdSoyad;
    private BigDecimal beyanEdilenDeger;
    private BigDecimal sigortaBedeli;
    private BigDecimal talepTutari;
    private String durum;
    private LocalDateTime olusturmaZamani;
    private LocalDateTime kararZamani;
    private String aciklama;

    public Long getTalepId() { return talepId; }
    public void setTalepId(Long talepId) { this.talepId = talepId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public String getTakipNo() { return takipNo; }
    public void setTakipNo(String takipNo) { this.takipNo = takipNo; }
    public Long getSigortaId() { return sigortaId; }
    public void setSigortaId(Long sigortaId) { this.sigortaId = sigortaId; }
    public String getMusteriAdSoyad() { return musteriAdSoyad; }
    public void setMusteriAdSoyad(String musteriAdSoyad) { this.musteriAdSoyad = musteriAdSoyad; }
    public BigDecimal getBeyanEdilenDeger() { return beyanEdilenDeger; }
    public void setBeyanEdilenDeger(BigDecimal beyanEdilenDeger) { this.beyanEdilenDeger = beyanEdilenDeger; }
    public BigDecimal getSigortaBedeli() { return sigortaBedeli; }
    public void setSigortaBedeli(BigDecimal sigortaBedeli) { this.sigortaBedeli = sigortaBedeli; }
    public BigDecimal getTalepTutari() { return talepTutari; }
    public void setTalepTutari(BigDecimal talepTutari) { this.talepTutari = talepTutari; }
    public String getDurum() { return durum; }
    public void setDurum(String durum) { this.durum = durum; }
    public LocalDateTime getOlusturmaZamani() { return olusturmaZamani; }
    public void setOlusturmaZamani(LocalDateTime olusturmaZamani) { this.olusturmaZamani = olusturmaZamani; }
    public LocalDateTime getKararZamani() { return kararZamani; }
    public void setKararZamani(LocalDateTime kararZamani) { this.kararZamani = kararZamani; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
}
