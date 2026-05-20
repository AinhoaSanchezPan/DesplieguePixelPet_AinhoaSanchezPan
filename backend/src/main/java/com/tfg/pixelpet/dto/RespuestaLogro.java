package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.TipoCondicionLogro;
import java.time.Instant;
import java.util.UUID;

public record RespuestaLogro(
    UUID id,
    String code,
    String name,
    String description,
    TipoCondicionLogro conditionType,
    Integer targetValue,
    String rewardItemCode,
    Integer rewardQuantity,
    Instant createdAt
) {
}
