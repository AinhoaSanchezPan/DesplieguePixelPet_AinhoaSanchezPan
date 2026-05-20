package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.RolUsuario;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SolicitudCambiarRol(
    @NotNull
    RolUsuario role,

    @Size(max = 500)
    String reason
) {
}
