package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaLogro;
import com.tfg.pixelpet.dto.RespuestaLogroUsuario;
import com.tfg.pixelpet.dto.RespuestaProgresoLogro;
import com.tfg.pixelpet.service.LogroService;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!nodb")
public class LogroController {

    private final LogroService logroService;

    public LogroController(LogroService logroService) {
        this.logroService = logroService;
    }

    @GetMapping("/api/achievements")
    public List<RespuestaLogro> consultarDisponibles() {
        return logroService.consultarLogrosDisponibles();
    }

    @GetMapping("/api/users/me/achievements")
    public List<RespuestaLogroUsuario> consultarUsuario(Authentication authentication) {
        return logroService.consultarLogrosUsuario(authentication);
    }

    @GetMapping("/api/users/me/achievements/progress")
    public List<RespuestaProgresoLogro> consultarProgresoUsuario(Authentication authentication) {
        return logroService.consultarProgresoUsuario(authentication);
    }

    @PostMapping("/api/users/me/achievements/{achievementId}/claim")
    public RespuestaProgresoLogro reclamarLogro(
        Authentication authentication,
        @PathVariable UUID achievementId
    ) {
        return logroService.reclamarLogro(authentication, achievementId);
    }
}
