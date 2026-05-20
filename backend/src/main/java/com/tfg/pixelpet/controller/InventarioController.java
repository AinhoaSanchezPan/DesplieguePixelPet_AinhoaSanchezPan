package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.RespuestaObjetoInventario;
import com.tfg.pixelpet.dto.SolicitudUsarObjeto;
import com.tfg.pixelpet.service.ObjetoInventarioService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
@Profile("!nodb")
public class InventarioController {

    private final ObjetoInventarioService objetoInventarioService;

    public InventarioController(ObjetoInventarioService objetoInventarioService) {
        this.objetoInventarioService = objetoInventarioService;
    }

    @GetMapping
    public List<RespuestaObjetoInventario> consultar(Authentication authentication) {
        return objetoInventarioService.consultarInventario(authentication);
    }

    @PostMapping("/use-item")
    public RespuestaMascota usarObjeto(
        @Valid @RequestBody SolicitudUsarObjeto solicitud,
        Authentication authentication
    ) {
        return objetoInventarioService.usarObjeto(authentication, solicitud);
    }
}
