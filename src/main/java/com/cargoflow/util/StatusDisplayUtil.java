package com.cargoflow.util;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Gönderi ve talep durumlarının arayüz etiketlerini, renk sınıflarını ve akış adımlarını yönetir.
 */
@Component("statusUtil")
public class StatusDisplayUtil {

    public String label(String durum) {
        if (durum == null) return "-";
        return switch (durum) {
            case "HAZIRLANDI" -> "Hazırlandı";
            case "SUBEDE" -> "Şubede";
            case "YOLDA" -> "Yolda";
            case "DAGITIMDA" -> "Dağıtımda";
            case "TESLIM_EDILDI" -> "Teslim Edildi";
            case "IPTAL" -> "İptal";
            case "HASARLI" -> "Hasarlı";
            case "IADE" -> "İade";
            case "BEKLEMEDE" -> "Beklemede";
            case "ONAYLANDI" -> "Onaylandı";
            case "REDDEDILDI" -> "Reddedildi";
            case "ADRES" -> "Adrese Teslim";
            case "DOLAP" -> "Akıllı Kargo Dolabı";
            case "SUBE" -> "Şubeden Teslim";
            case "STANDART" -> "Standart";
            case "HIZLI" -> "Hızlı (Ekspres)";
            case "KUCUK" -> "Küçük Göz";
            case "ORTA" -> "Orta Göz";
            case "BUYUK" -> "Büyük Göz";
            case "BOS" -> "Boş";
            case "REZERVE" -> "Rezerve";
            case "DOLU" -> "Dolu";
            case "PASIF" -> "Bakımda";
            case "YERLESTIRILDI" -> "Dolaba Yerleştirildi";
            case "TESLIM_ALINDI" -> "Teslim Alındı";
            case "SURESI_DOLDU" -> "PIN Süresi Doldu";
            case "IADE_BOSALTILDI" -> "İade / Boşaltıldı";
            default -> durum;
        };
    }

    public String badgeClass(String durum) {
        if (durum == null) return "cf-badge-neutral";
        return switch (durum) {
            case "HAZIRLANDI" -> "cf-badge-info";
            case "SUBEDE" -> "cf-badge-navy";
            case "YOLDA" -> "cf-badge-warning";
            case "DAGITIMDA" -> "cf-badge-orange";
            case "TESLIM_EDILDI", "ONAYLANDI", "TESLIM_ALINDI", "BOS" -> "cf-badge-success";
            case "IPTAL", "PASIF", "IADE_BOSALTILDI" -> "cf-badge-neutral";
            case "HASARLI", "REDDEDILDI", "DOLU" -> "cf-badge-danger";
            case "IADE", "BEKLEMEDE", "REZERVE", "SURESI_DOLDU", "YERLESTIRILDI" -> "cf-badge-warning";
            default -> "cf-badge-neutral";
        };
    }

    public int stepIndex(String durum) {
        if (durum == null) return 0;
        return switch (durum) {
            case "HAZIRLANDI" -> 1;
            case "SUBEDE" -> 2;
            case "YOLDA" -> 3;
            case "DAGITIMDA" -> 4;
            case "TESLIM_EDILDI" -> 5;
            default -> -1;
        };
    }

    public List<String> allowedNextStatuses(String current) {
        if (current == null) return List.of();
        return switch (current) {
            case "HAZIRLANDI" -> List.of("SUBEDE", "IPTAL");
            case "SUBEDE" -> List.of("YOLDA");
            case "YOLDA" -> List.of("DAGITIMDA", "HASARLI");
            case "DAGITIMDA" -> List.of("TESLIM_EDILDI", "HASARLI", "IADE");
            case "HASARLI" -> List.of("IADE");
            default -> List.of();
        };
    }
}
