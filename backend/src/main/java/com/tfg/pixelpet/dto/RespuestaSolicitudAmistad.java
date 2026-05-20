package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.EstadoSolicitudAmistad;
import java.time.Instant;
import java.util.UUID;

public record RespuestaSolicitudAmistad(
    UUID id,
    RespuestaUsuario requester,
    RespuestaUsuario addressee,
    EstadoSolicitudAmistad status,
    Instant createdAt,
    Instant respondedAt
) {
}
