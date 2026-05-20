package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.RolUsuario;
import java.time.Instant;
import java.util.UUID;

public record RespuestaAdminUsuario(
    UUID id,
    String email,
    String username,
    String friendCode,
    RolUsuario role,
    boolean enabled,
    boolean deleted,
    Instant disabledAt,
    Instant deletedAt,
    Instant lockedUntil,
    Instant lastLoginAt,
    Instant createdAt,
    Instant updatedAt,
    boolean hasPet,
    String petName,
    String petSpecies,
    String petStage
) {
}
