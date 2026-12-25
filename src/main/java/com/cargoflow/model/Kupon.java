package com.cargoflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Kupon {
    private Long kuponId;
    private Long kullaniciId;
    private Long kaynakGonderiId;
    private Long kullanilanGonderiId;
    private String kod;
    private BigDecimal indirimOrani;
    private boolean kullanildiMi;
    private LocalDateTime sonKullanma;
    private String olusturmaNedeni;
    private LocalDateTime olusturmaTarihi;

    public Long getKuponId() { return kuponId; }
    public void setKuponId(Long kuponId) { this.kuponId = kuponId; }
    public Long getKullaniciId() { return kullaniciId; }
    public void setKullaniciId(Long kullaniciId) { this.kullaniciId = kullaniciId; }
    public Long getKaynakGonderiId() { return kaynakGonderiId; }
    public void setKaynakGonderiId(Long kaynakGonderiId) { this.kaynakGonderiId = kaynakGonderiId; }
    public Long getKullanilanGonderiId() { return kullanilanGonderiId; }
    public void setKullanilanGonderiId(Long kullanilanGonderiId) { this.kullanilanGonderiId = kullanilanGonderiId; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public BigDecimal getIndirimOrani() { return indirimOrani; }
    public void setIndirimOrani(BigDecimal indirimOrani) { this.indirimOrani = indirimOrani; }
    public boolean isKullanildiMi() { return kullanildiMi; }
    public void setKullanildiMi(boolean kullanildiMi) { this.kullanildiMi = kullanildiMi; }
    public LocalDateTime getSonKullanma() { return sonKullanma; }
    public void setSonKullanma(LocalDateTime sonKullanma) { this.sonKullanma = sonKullanma; }
    public String getOlusturmaNedeni() { return olusturmaNedeni; }
    public void setOlusturmaNedeni(String olusturmaNedeni) { this.olusturmaNedeni = olusturmaNedeni; }
    public LocalDateTime getOlusturmaTarihi() { return olusturmaTarihi; }
    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) { this.olusturmaTarihi = olusturmaTarihi; }
    public boolean isSuresiDoldu() { return sonKullanma != null && sonKullanma.isBefore(LocalDateTime.now()); }
    public boolean isKullanilabilir() { return !kullanildiMi && !isSuresiDoldu(); }
}
