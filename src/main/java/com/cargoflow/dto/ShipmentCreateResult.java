package com.cargoflow.dto;

import java.math.BigDecimal;

public record ShipmentCreateResult(
        Long gonderiId,
        String takipNo,
        BigDecimal toplamTutar,
        String dolapPin,
        Long atananKuryeId
) {}
