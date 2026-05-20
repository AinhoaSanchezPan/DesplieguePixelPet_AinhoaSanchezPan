package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.Size;

public record SolicitudAccionAdmin(
    @Size(max = 500)
    String reason
) {
}
