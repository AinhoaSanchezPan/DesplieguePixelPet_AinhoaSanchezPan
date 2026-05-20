package com.tfg.pixelpet.dto;

public record RespuestaAutenticacion(
    String token,
    String tokenType,
    long expiresIn,
    RespuestaUsuario user
) {
}
