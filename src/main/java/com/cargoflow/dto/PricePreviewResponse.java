package com.cargoflow.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PricePreviewResponse(
        BigDecimal desi,
        BigDecimal bazAgirlik,
        String kullanilanAgirlikTipi,
        BigDecimal mesafeKm,
        BigDecimal araTutar,
        BigDecimal indirimTutari,
        BigDecimal sigortaBedeli,
        BigDecimal toplamTutar,
        String gozBoyutu,
        LocalDateTime tahminiTeslim,
        boolean kuponGecerli,
        String kuponMesaj
) {}
