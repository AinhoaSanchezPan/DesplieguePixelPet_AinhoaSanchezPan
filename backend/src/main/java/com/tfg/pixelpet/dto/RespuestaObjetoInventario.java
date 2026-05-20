package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.UUID;

public record RespuestaObjetoInventario(
    UUID id,
    UUID userId,
    RespuestaObjeto item,
    Integer quantity,
    Instant createdAt,
    Instant updatedAt
) {
}
