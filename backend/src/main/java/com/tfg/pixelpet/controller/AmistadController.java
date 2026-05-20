package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaAmigo;
import com.tfg.pixelpet.dto.RespuestaPerfilAmigo;
import com.tfg.pixelpet.dto.RespuestaSolicitudAmistad;
import com.tfg.pixelpet.dto.SolicitudCrearSolicitudAmistad;
import com.tfg.pixelpet.service.AmistadService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/friends")
@Profile("!nodb")
public class AmistadController {

    private final AmistadService amistadService;

    public AmistadController(AmistadService amistadService) {
        this.amistadService = amistadService;
    }

    @GetMapping
    public List<RespuestaAmigo> consultarAmigos(Authentication authentication) {
        return amistadService.consultarAmigos(authentication);
    }

    @GetMapping("/requests/received")
    public List<RespuestaSolicitudAmistad> consultarSolicitudesRecibidas(Authentication authentication) {
        return amistadService.consultarSolicitudesRecibidas(authentication);
    }

    @GetMapping("/requests/sent")
    public List<RespuestaSolicitudAmistad> consultarSolicitudesEnviadas(Authentication authentication) {
        return amistadService.consultarSolicitudesEnviadas(authentication);
    }

    @GetMapping("/{friendId}/profile")
    public RespuestaPerfilAmigo consultarPerfil(
        Authentication authentication,
        @PathVariable UUID friendId
    ) {
        return amistadService.consultarPerfil(authentication, friendId);
    }

    @PostMapping("/requests")
    public RespuestaSolicitudAmistad enviarSolicitud(
        Authentication authentication,
        @Valid @RequestBody SolicitudCrearSolicitudAmistad solicitud
    ) {
        return amistadService.enviarSolicitud(authentication, solicitud);
    }

    @PostMapping("/requests/{requestId}/accept")
    public RespuestaSolicitudAmistad aceptarSolicitud(
        Authentication authentication,
        @PathVariable UUID requestId
    ) {
        return amistadService.aceptarSolicitud(authentication, requestId);
    }

    @PostMapping("/requests/{requestId}/reject")
    public RespuestaSolicitudAmistad rechazarSolicitud(
        Authentication authentication,
        @PathVariable UUID requestId
    ) {
        return amistadService.rechazarSolicitud(authentication, requestId);
    }

    @DeleteMapping("/{friendId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarAmigo(
        Authentication authentication,
        @PathVariable UUID friendId
    ) {
        amistadService.eliminarAmigo(authentication, friendId);
    }

    @PostMapping("/{friendId}/block")
    public RespuestaSolicitudAmistad bloquearAmigo(
        Authentication authentication,
        @PathVariable UUID friendId
    ) {
        return amistadService.bloquearAmigo(authentication, friendId);
    }
}
