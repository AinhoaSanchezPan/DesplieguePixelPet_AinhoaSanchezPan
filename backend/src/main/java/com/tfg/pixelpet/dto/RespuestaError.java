package com.tfg.pixelpet.dto;

import java.time.Instant;
import java.util.List;

public record RespuestaError(
    Instant timestamp,
    int status,
    String message,
    String path,
    List<String> errors
) {
}
