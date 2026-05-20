package com.tfg.pixelpet.dto;

import java.util.UUID;

public record RespuestaResetPassword(
    UUID userId,
    String temporaryPassword,
    String message
) {
}
