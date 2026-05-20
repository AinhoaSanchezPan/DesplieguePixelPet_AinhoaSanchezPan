package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.UUID;

public record RespuestaPerfilAmigo(
    UUID userId,
    String username,
    Instant friendsSince,
    RespuestaMascota mascota
) {
}
