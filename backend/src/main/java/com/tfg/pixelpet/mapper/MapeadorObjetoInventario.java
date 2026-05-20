package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaObjetoInventario;
import com.tfg.pixelpet.model.ObjetoInventario;

public final class MapeadorObjetoInventario {

    private MapeadorObjetoInventario() {
    }

    public static RespuestaObjetoInventario toResponse(ObjetoInventario inventoryItem) {
        return new RespuestaObjetoInventario(
            inventoryItem.getId(),
            inventoryItem.getUser().getId(),
            MapeadorObjeto.toResponse(inventoryItem.getItem()),
            inventoryItem.getQuantity(),
            inventoryItem.getCreatedAt(),
            inventoryItem.getUpdatedAt()
        );
    }
}
