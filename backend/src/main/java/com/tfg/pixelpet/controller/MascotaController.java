package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.SolicitudAccionMascota;
import com.tfg.pixelpet.dto.SolicitudActualizarMascota;
import com.tfg.pixelpet.dto.SolicitudCrearMascota;
import com.tfg.pixelpet.service.MascotaService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pets")
@Profile("!nodb")
public class MascotaController {

    private final MascotaService mascotaService;

    public MascotaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    @PostMapping
    public RespuestaMascota crear(@Valid @RequestBody SolicitudCrearMascota solicitud, Authentication authentication) {
        return mascotaService.crearMascota(authentication, solicitud);
    }

    @GetMapping("/current")
    public RespuestaMascota obtenerActual(Authentication authentication) {
        return mascotaService.obtenerMascotaActual(authentication);
    }

    @PutMapping("/current")
    public RespuestaMascota actualizarActual(
        @Valid @RequestBody SolicitudActualizarMascota solicitud,
        Authentication authentication
    ) {
        return mascotaService.actualizarMascotaActual(authentication, solicitud);
    }

    @PostMapping("/current/feed")
    public RespuestaMascota alimentar(Authentication authentication) {
        return mascotaService.alimentar(authentication);
    }

    @PostMapping("/current/action")
    public RespuestaMascota ejecutarAccionDetallada(
        @Valid @RequestBody SolicitudAccionMascota solicitud,
        Authentication authentication
    ) {
        return mascotaService.ejecutarAccionDetallada(authentication, solicitud);
    }

    @PostMapping("/current/play")
    public RespuestaMascota jugar(Authentication authentication) {
        return mascotaService.jugar(authentication);
    }

    @PostMapping("/current/sleep")
    public RespuestaMascota dormir(Authentication authentication) {
        return mascotaService.dormir(authentication);
    }

    @PostMapping("/current/wake-up")
    public RespuestaMascota despertar(Authentication authentication) {
        return mascotaService.despertar(authentication);
    }

    @PostMapping("/current/clean")
    public RespuestaMascota limpiar(Authentication authentication) {
        return mascotaService.limpiar(authentication);
    }

    @PostMapping("/current/heal")
    public RespuestaMascota curar(Authentication authentication) {
        return mascotaService.curar(authentication);
    }

    @PostMapping("/current/train")
    public RespuestaMascota entrenar(Authentication authentication) {
        return mascotaService.entrenar(authentication);
    }
}
