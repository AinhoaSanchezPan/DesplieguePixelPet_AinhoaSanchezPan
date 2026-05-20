package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.UUID;

public record RespuestaLogroUsuario(
    UUID id,
    UUID userId,
    RespuestaLogro achievement,
    Instant unlockedAt,
    Instant claimedAt
) {
}
