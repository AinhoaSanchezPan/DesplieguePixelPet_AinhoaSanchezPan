package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.TipoEfectoObjeto;
import com.tfg.pixelpet.model.TipoObjeto;
import java.time.Instant;
import java.util.UUID;

public record RespuestaObjeto(
    UUID id,
    String code,
    String name,
    String description,
    TipoObjeto type,
    TipoEfectoObjeto effectType,
    Integer effectValue,
    String imageUrl,
    Instant createdAt
) {
}
