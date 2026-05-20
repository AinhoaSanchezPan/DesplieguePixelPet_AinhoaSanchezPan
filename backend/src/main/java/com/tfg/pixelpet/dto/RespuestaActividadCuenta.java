package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.TipoEventoCuenta;
import java.time.Instant;
import java.util.UUID;

public record RespuestaActividadCuenta(
    UUID id,
    TipoEventoCuenta eventType,
    String description,
    String actorUsername,
    String ipAddress,
    String userAgent,
    Instant createdAt
) {
}
