package com.cargoflow.model;

public class Adres {
    private Long adresId;
    private Long kullaniciId;
    private String baslik;
    private String mahalle;
    private String acikAdres;
    private String postaKodu;
    private Long bolgeId;
    private String bolgeAdi;
    private String il;
    private String ilce;

    public Long getAdresId() { return adresId; }
    public void setAdresId(Long adresId) { this.adresId = adresId; }
    public Long getKullaniciId() { return kullaniciId; }
    public void setKullaniciId(Long kullaniciId) { this.kullaniciId = kullaniciId; }
    public String getBaslik() { return baslik; }
    public void setBaslik(String baslik) { this.baslik = baslik; }
    public String getMahalle() { return mahalle; }
    public void setMahalle(String mahalle) { this.mahalle = mahalle; }
    public String getAcikAdres() { return acikAdres; }
    public void setAcikAdres(String acikAdres) { this.acikAdres = acikAdres; }
    public String getPostaKodu() { return postaKodu; }
    public void setPostaKodu(String postaKodu) { this.postaKodu = postaKodu; }
    public Long getBolgeId() { return bolgeId; }
    public void setBolgeId(Long bolgeId) { this.bolgeId = bolgeId; }
    public String getBolgeAdi() { return bolgeAdi; }
    public void setBolgeAdi(String bolgeAdi) { this.bolgeAdi = bolgeAdi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getIlce() { return ilce; }
    public void setIlce(String ilce) { this.ilce = ilce; }
    public String getTamAdres() {
        return (mahalle != null && !mahalle.isBlank() ? mahalle + ", " : "") + acikAdres + " " + postaKodu + " " + ilce + "/" + il;
    }
}
