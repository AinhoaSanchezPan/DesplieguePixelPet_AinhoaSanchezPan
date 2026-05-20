package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolicitudActualizarMascota(
    @NotBlank
    @Size(min = 2, max = 80)
    String name
) {
}
