package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaAutenticacion;
import com.tfg.pixelpet.dto.RespuestaRegistro;
import com.tfg.pixelpet.dto.RespuestaUsuario;
import com.tfg.pixelpet.dto.SolicitudLogin;
import com.tfg.pixelpet.dto.SolicitudRegistro;
import com.tfg.pixelpet.service.AutenticacionService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Profile("!nodb")
public class AutenticacionController {

    private final AutenticacionService autenticacionService;

    public AutenticacionController(AutenticacionService autenticacionService) {
        this.autenticacionService = autenticacionService;
    }

    @PostMapping("/register")
    public RespuestaRegistro registrar(@Valid @RequestBody SolicitudRegistro solicitud) {
        return autenticacionService.registrar(solicitud);
    }

    @PostMapping("/login")
    public RespuestaAutenticacion login(@Valid @RequestBody SolicitudLogin solicitud) {
        return autenticacionService.login(solicitud);
    }

    @GetMapping("/me")
    public RespuestaUsuario me(Authentication authentication) {
        return autenticacionService.obtenerUsuarioActual(authentication);
    }
}
