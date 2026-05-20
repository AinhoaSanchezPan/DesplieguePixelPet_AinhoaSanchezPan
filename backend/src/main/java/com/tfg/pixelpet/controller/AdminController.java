package com.tfg.pixelpet.controller;

import com.tfg.pixelpet.dto.RespuestaActividadCuenta;
import com.tfg.pixelpet.dto.RespuestaAdminResumen;
import com.tfg.pixelpet.dto.RespuestaAdminUsuario;
import com.tfg.pixelpet.dto.RespuestaAuditoriaAdmin;
import com.tfg.pixelpet.dto.RespuestaResetPassword;
import com.tfg.pixelpet.dto.SolicitudAccionAdmin;
import com.tfg.pixelpet.dto.SolicitudCambiarRol;
import com.tfg.pixelpet.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Profile("!nodb")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public RespuestaAdminResumen consultarResumen() {
        return adminService.consultarResumen();
    }

    @GetMapping("/users")
    public Page<RespuestaAdminUsuario> listarUsuarios(
        @RequestParam(defaultValue = "") String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return adminService.listarUsuarios(search, page, size);
    }

    @GetMapping("/users/{userId}")
    public RespuestaAdminUsuario obtenerUsuario(@PathVariable UUID userId) {
        return adminService.obtenerUsuario(userId);
    }

    @GetMapping("/users/{userId}/activity")
    public List<RespuestaActividadCuenta> consultarActividad(@PathVariable UUID userId) {
        return adminService.consultarActividad(userId);
    }

    @PatchMapping("/users/{userId}/disable")
    public RespuestaAdminUsuario desactivarUsuario(
        Authentication authentication,
        @PathVariable UUID userId,
        @Valid @RequestBody(required = false) SolicitudAccionAdmin solicitud
    ) {
        return adminService.desactivarUsuario(authentication, userId, solicitud);
    }

    @PatchMapping("/users/{userId}/enable")
    public RespuestaAdminUsuario activarUsuario(
        Authentication authentication,
        @PathVariable UUID userId,
        @Valid @RequestBody(required = false) SolicitudAccionAdmin solicitud
    ) {
        return adminService.activarUsuario(authentication, userId, solicitud);
    }

    @PatchMapping("/users/{userId}/role")
    public RespuestaAdminUsuario cambiarRol(
        Authentication authentication,
        @PathVariable UUID userId,
        @Valid @RequestBody SolicitudCambiarRol solicitud
    ) {
        return adminService.cambiarRol(authentication, userId, solicitud);
    }

    @PostMapping("/users/{userId}/reset-password")
    public RespuestaResetPassword resetearPassword(
        Authentication authentication,
        @PathVariable UUID userId,
        @Valid @RequestBody(required = false) SolicitudAccionAdmin solicitud
    ) {
        return adminService.resetearPassword(authentication, userId, solicitud);
    }

    @DeleteMapping("/users/{userId}")
    public RespuestaAdminUsuario eliminarUsuario(
        Authentication authentication,
        @PathVariable UUID userId,
        @Valid @RequestBody(required = false) SolicitudAccionAdmin solicitud
    ) {
        return adminService.eliminarUsuario(authentication, userId, solicitud);
    }

    @GetMapping("/audit-logs")
    public List<RespuestaAuditoriaAdmin> consultarAuditoria() {
        return adminService.consultarAuditoria();
    }
}
