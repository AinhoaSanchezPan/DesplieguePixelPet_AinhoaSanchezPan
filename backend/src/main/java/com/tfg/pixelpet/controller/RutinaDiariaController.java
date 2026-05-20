package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaRutinaDiaria;
import com.tfg.pixelpet.service.RutinaDiariaService;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/daily-routines")
@Profile("!nodb")
public class RutinaDiariaController {

    private final RutinaDiariaService rutinaDiariaService;

    public RutinaDiariaController(RutinaDiariaService rutinaDiariaService) {
        this.rutinaDiariaService = rutinaDiariaService;
    }

    @GetMapping("/current")
    public RespuestaRutinaDiaria consultarActual(Authentication authentication) {
        return rutinaDiariaService.consultarRutina(authentication);
    }

    @PostMapping("/claim")
    public RespuestaRutinaDiaria reclamar(Authentication authentication) {
        return rutinaDiariaService.reclamarRecompensa(authentication);
    }
}
