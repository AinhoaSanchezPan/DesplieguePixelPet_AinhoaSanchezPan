package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaObjeto;
import com.tfg.pixelpet.model.Objeto;

public final class MapeadorObjeto {

    private MapeadorObjeto() {
    }

    public static RespuestaObjeto toResponse(Objeto item) {
        return new RespuestaObjeto(
            item.getId(),
            item.getCode(),
            item.getName(),
            item.getDescription(),
            item.getType(),
            item.getEffectType(),
            item.getEffectValue(),
            item.getImageUrl(),
            item.getCreatedAt()
        );
    }
}
