package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.UUID;

public record RespuestaAuditoriaAdmin(
    UUID id,
    String adminUsername,
    String targetUsername,
    String action,
    String reason,
    String metadata,
    Instant createdAt
) {
}
