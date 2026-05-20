package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SolicitudUsarObjeto(
    @NotNull UUID itemId
) {
}
