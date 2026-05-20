package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaUsuario;
import com.tfg.pixelpet.model.Usuario;

public final class MapeadorUsuario {

    private MapeadorUsuario() {
    }

    public static RespuestaUsuario toResponse(Usuario user) {
        return new RespuestaUsuario(
            user.getId(),
            user.getEmail(),
            user.getUsername(),
            user.getFriendCode(),
            user.getPreferredPetSpecies(),
            user.getRole(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
