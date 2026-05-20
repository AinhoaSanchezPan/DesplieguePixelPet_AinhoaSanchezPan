package com.tfg.pixelpet.mapper;

import com.tfg.pixelpet.dto.RespuestaAmigo;
import com.tfg.pixelpet.dto.RespuestaSolicitudAmistad;
import com.tfg.pixelpet.model.SolicitudAmistad;
import com.tfg.pixelpet.model.Usuario;

public final class MapeadorAmistad {

    private MapeadorAmistad() {
    }

    public static RespuestaSolicitudAmistad toSolicitudResponse(SolicitudAmistad solicitud) {
        return new RespuestaSolicitudAmistad(
            solicitud.getId(),
            MapeadorUsuario.toResponse(solicitud.getRequester()),
            MapeadorUsuario.toResponse(solicitud.getAddressee()),
            solicitud.getStatus(),
            solicitud.getCreatedAt(),
            solicitud.getRespondedAt()
        );
    }

    public static RespuestaAmigo toAmigoResponse(SolicitudAmistad amistad, Usuario usuarioActual) {
        Usuario amigo = amistad.getRequester().getId().equals(usuarioActual.getId())
            ? amistad.getAddressee()
            : amistad.getRequester();

        return new RespuestaAmigo(
            amistad.getId(),
            amigo.getId(),
            amigo.getUsername(),
            amistad.getRespondedAt() == null ? amistad.getCreatedAt() : amistad.getRespondedAt()
        );
    }
}
