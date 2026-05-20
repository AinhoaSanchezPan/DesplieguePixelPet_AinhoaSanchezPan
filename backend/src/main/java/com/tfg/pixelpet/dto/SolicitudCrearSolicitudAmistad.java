package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolicitudCrearSolicitudAmistad(
    @NotBlank
    @Size(max = 16)
    String friendCode
) {
}
