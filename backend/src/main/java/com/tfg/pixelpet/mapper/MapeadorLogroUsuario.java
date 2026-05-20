package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaLogroUsuario;
import com.tfg.pixelpet.model.LogroUsuario;

public final class MapeadorLogroUsuario {

    private MapeadorLogroUsuario() {
    }

    public static RespuestaLogroUsuario toResponse(LogroUsuario userAchievement) {
        return new RespuestaLogroUsuario(
            userAchievement.getId(),
            userAchievement.getUser().getId(),
            MapeadorLogro.toResponse(userAchievement.getAchievement()),
            userAchievement.getUnlockedAt(),
            userAchievement.getClaimedAt()
        );
    }
}
