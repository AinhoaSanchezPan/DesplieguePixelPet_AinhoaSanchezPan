package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaLogro;
import com.tfg.pixelpet.model.Logro;

public final class MapeadorLogro {

    private MapeadorLogro() {
    }

    public static RespuestaLogro toResponse(Logro achievement) {
        return new RespuestaLogro(
            achievement.getId(),
            achievement.getCode(),
            achievement.getName(),
            achievement.getDescription(),
            achievement.getConditionType(),
            achievement.getTargetValue(),
            achievement.getRewardItemCode(),
            achievement.getRewardQuantity(),
            achievement.getCreatedAt()
        );
    }
}
