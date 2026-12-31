package com.cargoflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Teslimat sonrası kurye değerlendirme formu veri aktarım nesnesi.
 */
public class EvaluationRequest {

    @Min(value = 1, message = "Genel puan 1 ile 5 arasında olmalıdır.")
    @Max(value = 5, message = "Genel puan 1 ile 5 arasında olmalıdır.")
    private int puan = 5;

    @Min(value = 1, message = "Teslimat hızı puanı 1 ile 5 arasında olmalıdır.")
    @Max(value = 5, message = "Teslimat hızı puanı 1 ile 5 arasında olmalıdır.")
    private int hizPuani = 5;

    @Min(value = 1, message = "Paket durumu puanı 1 ile 5 arasında olmalıdır.")
    @Max(value = 5, message = "Paket durumu puanı 1 ile 5 arasında olmalıdır.")
    private int paketDurumPuani = 5;

    @Min(value = 1, message = "Kurye iletişimi puanı 1 ile 5 arasında olmalıdır.")
    @Max(value = 5, message = "Kurye iletişimi puanı 1 ile 5 arasında olmalıdır.")
    private int iletisimPuani = 5;

    @Size(max = 500, message = "Yorum en fazla 500 karakter olabilir.")
    private String yorum;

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
}
