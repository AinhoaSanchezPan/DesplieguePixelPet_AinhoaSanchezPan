package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.RolUsuario;
import java.time.Instant;
import java.util.UUID;

public record RespuestaUsuario(
    UUID id,
    String email,
    String username,
    String friendCode,
    String preferredPetSpecies,
    RolUsuario role,
    Instant createdAt,
    Instant updatedAt
) {
}
