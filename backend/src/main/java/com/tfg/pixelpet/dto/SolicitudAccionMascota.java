package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.NotBlank;

public record SolicitudAccionMascota(
    @NotBlank
    String action,

    @NotBlank
    String option
) {
}
