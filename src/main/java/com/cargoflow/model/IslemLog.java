package com.cargoflow.model;

import java.time.LocalDateTime;

/**
 * Yönetici işlem geçmişinde yalnızca sade ve ticari aktivite özetlerini taşır.
 */
public class IslemLog {
    private Long logId;
    private String kategori;
    private String islemTipi;
    private String ozetAciklama;
    private String kullanici;
    private LocalDateTime zaman;

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public String getIslemTipi() { return islemTipi; }
    public void setIslemTipi(String islemTipi) { this.islemTipi = islemTipi; }
    public String getOzetAciklama() { return ozetAciklama; }
    public void setOzetAciklama(String ozetAciklama) { this.ozetAciklama = ozetAciklama; }
    public String getKullanici() { return kullanici; }
    public void setKullanici(String kullanici) { this.kullanici = kullanici; }
    public LocalDateTime getZaman() { return zaman; }
    public void setZaman(LocalDateTime zaman) { this.zaman = zaman; }
}
