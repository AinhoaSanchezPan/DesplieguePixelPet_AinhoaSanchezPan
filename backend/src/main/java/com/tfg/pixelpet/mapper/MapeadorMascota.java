package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.model.Mascota;

public final class MapeadorMascota {

    private MapeadorMascota() {
    }

    public static RespuestaMascota toResponse(Mascota pet) {
        return new RespuestaMascota(
            pet.getId(),
            pet.getUser().getId(),
            pet.getName(),
            pet.getSpecies(),
            pet.getStage(),
            pet.getMood(),
            pet.getSatiety(),
            pet.getHappiness(),
            pet.getEnergy(),
            pet.getHygiene(),
            pet.getHealth(),
            pet.getExperience(),
            pet.getLevel(),
            pet.getAlive(),
            pet.getSleeping(),
            pet.getBirthDate(),
            pet.getLastUpdate(),
            pet.getCreatedAt(),
            pet.getUpdatedAt()
        );
    }
}
