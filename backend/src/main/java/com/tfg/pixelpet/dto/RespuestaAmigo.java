package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.UUID;

public record RespuestaAmigo(
    UUID friendshipId,
    UUID userId,
    String username,
    Instant friendsSince
) {
}
