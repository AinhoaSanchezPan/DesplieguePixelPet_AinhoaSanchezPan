package com.tfg.pixelpet.dto;

import com.tfg.pixelpet.model.EstadoMascota;
import com.tfg.pixelpet.model.EtapaMascota;
import java.time.Instant;
import java.util.UUID;

public record RespuestaMascota(
    UUID id,
    UUID userId,
    String name,
    String species,
    EtapaMascota stage,
    EstadoMascota mood,
    Integer satiety,
    Integer happiness,
    Integer energy,
    Integer hygiene,
    Integer health,
    Integer experience,
    Integer level,
    Boolean alive,
    Boolean sleeping,
    Instant birthDate,
    Instant lastUpdate,
    Instant createdAt,
    Instant updatedAt
) {
}
