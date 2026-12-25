package com.cargoflow.model;

import java.math.BigDecimal;

public class Kurye {
    private Long kuryeId;
    private Long kullaniciId;
    private String kuryeAdSoyad;
    private String email;
    private String telefon;
    private Long subeId;
    private String subeAdi;
    private Long bolgeId;
    private String bolgeAdi;
    private String il;
    private String ilce;
    private Long aracId;
    private String aracPlaka;
    private String aracTipi;
    private int gunlukKapasite;
    private int mevcutYuk;
    private int kalanKapasite;
    private BigDecimal dolulukYuzdesi;
    private BigDecimal performansPuani;
    private boolean aktif;
    private long tamamlananTeslimat;
    private long degerlendirmeSayisi;
    private BigDecimal ortalamaMusteriPuani;

    public Long getKuryeId() { return kuryeId; }
    public void setKuryeId(Long kuryeId) { this.kuryeId = kuryeId; }
    public Long getKullaniciId() { return kullaniciId; }
    public void setKullaniciId(Long kullaniciId) { this.kullaniciId = kullaniciId; }
    public String getKuryeAdSoyad() { return kuryeAdSoyad; }
    public void setKuryeAdSoyad(String kuryeAdSoyad) { this.kuryeAdSoyad = kuryeAdSoyad; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public Long getSubeId() { return subeId; }
    public void setSubeId(Long subeId) { this.subeId = subeId; }
    public String getSubeAdi() { return subeAdi; }
    public void setSubeAdi(String subeAdi) { this.subeAdi = subeAdi; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public String getBolgeAdi() { return bolgeAdi; }
    public void setBolgeAdi(String bolgeAdi) { this.bolgeAdi = bolgeAdi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getIlce() { return ilce; }
    public void setIlce(String ilce) { this.ilce = ilce; }
    public Long getAracId() { return aracId; }
    public void setAracId(Long aracId) { this.aracId = aracId; }
    public String getAracPlaka() { return aracPlaka; }
    public void setAracPlaka(String aracPlaka) { this.aracPlaka = aracPlaka; }
    public String getAracTipi() { return aracTipi; }
    public void setAracTipi(String aracTipi) { this.aracTipi = aracTipi; }
    public int getGunlukKapasite() { return gunlukKapasite; }
    public void setGunlukKapasite(int gunlukKapasite) { this.gunlukKapasite = gunlukKapasite; }
    public int getMevcutYuk() { return mevcutYuk; }
    public void setMevcutYuk(int mevcutYuk) { this.mevcutYuk = mevcutYuk; }
    public int getKalanKapasite() { return kalanKapasite; }
    public void setKalanKapasite(int kalanKapasite) { this.kalanKapasite = kalanKapasite; }
    public BigDecimal getDolulukYuzdesi() { return dolulukYuzdesi; }
    public void setDolulukYuzdesi(BigDecimal dolulukYuzdesi) { this.dolulukYuzdesi = dolulukYuzdesi; }
    public BigDecimal getPerformansPuani() { return performansPuani; }
    public void setPerformansPuani(BigDecimal performansPuani) { this.performansPuani = performansPuani; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public long getTamamlananTeslimat() { return tamamlananTeslimat; }
    public void setTamamlananTeslimat(long tamamlananTeslimat) { this.tamamlananTeslimat = tamamlananTeslimat; }
    public long getDegerlendirmeSayisi() { return degerlendirmeSayisi; }
    public void setDegerlendirmeSayisi(long degerlendirmeSayisi) { this.degerlendirmeSayisi = degerlendirmeSayisi; }
    public BigDecimal getOrtalamaMusteriPuani() { return ortalamaMusteriPuani; }
    public void setOrtalamaMusteriPuani(BigDecimal ortalamaMusteriPuani) { this.ortalamaMusteriPuani = ortalamaMusteriPuani; }
}
