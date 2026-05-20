package com.tfg.pixelpet.dto;

public record RespuestaAdminResumen(
    long totalUsers,
    long adminUsers,
    long disabledUsers
) {
}
