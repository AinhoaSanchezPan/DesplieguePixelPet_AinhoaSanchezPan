package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaActividadCuenta;
import com.tfg.pixelpet.dto.RespuestaAdminResumen;
import com.tfg.pixelpet.dto.RespuestaAdminUsuario;
import com.tfg.pixelpet.dto.RespuestaAuditoriaAdmin;
import com.tfg.pixelpet.dto.RespuestaResetPassword;
import com.tfg.pixelpet.dto.SolicitudAccionAdmin;
import com.tfg.pixelpet.dto.SolicitudCambiarRol;
import com.tfg.pixelpet.model.ActividadCuenta;
import com.tfg.pixelpet.model.AuditoriaAdmin;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.RolUsuario;
import com.tfg.pixelpet.model.TipoEventoCuenta;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.ActividadCuentaRepository;
import com.tfg.pixelpet.repository.AuditoriaAdminRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class AdminService {

    private static final String PASSWORD_ALPHABET =
        "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
    private static final int TEMPORARY_PASSWORD_LENGTH = 14;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final ActividadCuentaRepository actividadCuentaRepository;
    private final AuditoriaAdminRepository auditoriaAdminRepository;
    private final ActividadCuentaService actividadCuentaService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
        UsuarioRepository usuarioRepository,
        ActividadCuentaRepository actividadCuentaRepository,
        AuditoriaAdminRepository auditoriaAdminRepository,
        ActividadCuentaService actividadCuentaService,
        PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.actividadCuentaRepository = actividadCuentaRepository;
        this.auditoriaAdminRepository = auditoriaAdminRepository;
        this.actividadCuentaService = actividadCuentaService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<RespuestaAdminUsuario> listarUsuarios(String search, int page, int size) {
        Pageable pageable = PageRequest.of(
            Math.max(page, 0),
            Math.min(Math.max(size, 1), 50),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        String query = search == null ? "" : search.trim();

        Page<Usuario> users = query.isBlank()
            ? usuarioRepository.findAll(pageable)
            : usuarioRepository.findByEmailContainingIgnoreCaseOrUsernameContainingIgnoreCaseOrFriendCodeContainingIgnoreCase(
                query,
                query,
                query,
                pageable
            );

        return users.map(this::toAdminUserResponse);
    }

    @Transactional(readOnly = true)
    public RespuestaAdminUsuario obtenerUsuario(UUID userId) {
        return toAdminUserResponse(obtenerUsuarioPorId(userId));
    }

    @Transactional(readOnly = true)
    public List<RespuestaActividadCuenta> consultarActividad(UUID userId) {
        return actividadCuentaRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toActivityResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RespuestaAuditoriaAdmin> consultarAuditoria() {
        return auditoriaAdminRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .map(this::toAuditResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public RespuestaAdminResumen consultarResumen() {
        return new RespuestaAdminResumen(
            usuarioRepository.countByDeletedAtIsNull(),
            usuarioRepository.countByRoleAndDeletedAtIsNull(RolUsuario.ADMIN),
            usuarioRepository.countByEnabledFalseAndDeletedAtIsNull()
        );
    }

    @Transactional
    public RespuestaAdminUsuario desactivarUsuario(Authentication authentication, UUID userId, SolicitudAccionAdmin solicitud) {
        Usuario admin = obtenerAdmin(authentication);
        Usuario target = obtenerUsuarioPorId(userId);
        validarNoUltimoAdminCritico(target);

        target.setEnabled(false);
        target.setDisabledAt(Instant.now());
        Usuario saved = usuarioRepository.save(target);

        registrarAccion(admin, saved, "ACCOUNT_DISABLED", motivo(solicitud), "Cuenta desactivada por administración.");
        actividadCuentaService.registrar(saved, admin, TipoEventoCuenta.ACCOUNT_DISABLED, "Cuenta desactivada por administración.");
        return toAdminUserResponse(saved);
    }

    @Transactional
    public RespuestaAdminUsuario activarUsuario(Authentication authentication, UUID userId, SolicitudAccionAdmin solicitud) {
        Usuario admin = obtenerAdmin(authentication);
        Usuario target = obtenerUsuarioPorId(userId);

        if (target.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reactivar una cuenta eliminada.");
        }

        target.setEnabled(true);
        target.setDisabledAt(null);
        target.setLockedUntil(null);
        Usuario saved = usuarioRepository.save(target);

        registrarAccion(admin, saved, "ACCOUNT_ENABLED", motivo(solicitud), "Cuenta reactivada por administración.");
        actividadCuentaService.registrar(saved, admin, TipoEventoCuenta.ACCOUNT_ENABLED, "Cuenta reactivada por administración.");
        return toAdminUserResponse(saved);
    }

    @Transactional
    public RespuestaAdminUsuario cambiarRol(Authentication authentication, UUID userId, SolicitudCambiarRol solicitud) {
        Usuario admin = obtenerAdmin(authentication);
        Usuario target = obtenerUsuarioPorId(userId);

        if (target.getRole() == RolUsuario.ADMIN && solicitud.role() != RolUsuario.ADMIN) {
            validarNoUltimoAdminCritico(target);
        }

        target.setRole(solicitud.role());
        Usuario saved = usuarioRepository.save(target);

        registrarAccion(admin, saved, "ROLE_CHANGED", solicitud.reason(), "Nuevo rol: " + etiquetaRol(solicitud.role()));
        actividadCuentaService.registrar(saved, admin, TipoEventoCuenta.ROLE_CHANGED, "Rol actualizado a " + etiquetaRol(solicitud.role()) + ".");
        return toAdminUserResponse(saved);
    }

    @Transactional
    public RespuestaResetPassword resetearPassword(Authentication authentication, UUID userId, SolicitudAccionAdmin solicitud) {
        Usuario admin = obtenerAdmin(authentication);
        Usuario target = obtenerUsuarioPorId(userId);
        String temporaryPassword = generarPasswordTemporal();

        target.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        usuarioRepository.save(target);

        registrarAccion(admin, target, "PASSWORD_RESET", motivo(solicitud), "Contraseña temporal generada.");
        actividadCuentaService.registrar(
            target,
            admin,
            TipoEventoCuenta.PASSWORD_RESET_REQUESTED,
            "Contraseña restablecida por administración."
        );

        return new RespuestaResetPassword(
            target.getId(),
            temporaryPassword,
            "Contraseña temporal generada. Debe comunicarse al usuario por un canal seguro."
        );
    }

    @Transactional
    public RespuestaAdminUsuario eliminarUsuario(Authentication authentication, UUID userId, SolicitudAccionAdmin solicitud) {
        Usuario admin = obtenerAdmin(authentication);
        Usuario target = obtenerUsuarioPorId(userId);
        validarNoUltimoAdminCritico(target);

        target.setEnabled(false);
        target.setDeletedAt(Instant.now());
        target.setDisabledAt(Instant.now());
        anonimizarCuentaEliminada(target);
        Usuario saved = usuarioRepository.save(target);

        registrarAccion(admin, saved, "ACCOUNT_DELETED", motivo(solicitud), "Borrado lógico de cuenta.");
        actividadCuentaService.registrar(saved, admin, TipoEventoCuenta.ACCOUNT_DELETED, "Cuenta eliminada logicamente.");
        return toAdminUserResponse(saved);
    }

    private Usuario obtenerAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión iniciada.");
        }

        Usuario admin = usuarioRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrador autenticado no encontrado."));

        if (admin.getRole() != RolUsuario.ADMIN || !admin.isEnabled() || admin.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos de administración.");
        }

        return admin;
    }

    private Usuario obtenerUsuarioPorId(UUID userId) {
        return usuarioRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    private void validarNoUltimoAdminCritico(Usuario target) {
        if (target.getRole() == RolUsuario.ADMIN
            && usuarioRepository.countByRoleAndEnabledTrueAndDeletedAtIsNull(RolUsuario.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede modificar el ultimo administrador activo.");
        }
    }

    private void registrarAccion(Usuario admin, Usuario target, String action, String reason, String metadata) {
        AuditoriaAdmin audit = new AuditoriaAdmin();
        audit.setAdminUser(admin);
        audit.setTargetUser(target);
        audit.setAction(action);
        audit.setReason(reason);
        audit.setMetadata(metadata);
        auditoriaAdminRepository.save(audit);
    }

    private RespuestaAdminUsuario toAdminUserResponse(Usuario user) {
        Mascota pet = user.getPet();
        return new RespuestaAdminUsuario(
            user.getId(),
            user.getEmail(),
            user.getUsername(),
            user.getFriendCode(),
            user.getRole(),
            user.isEnabled(),
            user.getDeletedAt() != null,
            user.getDisabledAt(),
            user.getDeletedAt(),
            user.getLockedUntil(),
            user.getLastLoginAt(),
            user.getCreatedAt(),
            user.getUpdatedAt(),
            pet != null,
            pet == null ? null : pet.getName(),
            pet == null ? null : pet.getSpecies(),
            pet == null ? null : pet.getStage().name()
        );
    }

    private RespuestaActividadCuenta toActivityResponse(ActividadCuenta activity) {
        Usuario actor = activity.getActorUser();
        return new RespuestaActividadCuenta(
            activity.getId(),
            activity.getEventType(),
            activity.getDescription(),
            actor == null ? null : actor.getUsername(),
            activity.getIpAddress(),
            activity.getUserAgent(),
            activity.getCreatedAt()
        );
    }

    private RespuestaAuditoriaAdmin toAuditResponse(AuditoriaAdmin audit) {
        Usuario admin = audit.getAdminUser();
        Usuario target = audit.getTargetUser();
        return new RespuestaAuditoriaAdmin(
            audit.getId(),
            admin == null ? null : admin.getUsername(),
            target == null ? null : target.getUsername(),
            audit.getAction(),
            audit.getReason(),
            audit.getMetadata(),
            audit.getCreatedAt()
        );
    }

    private String generarPasswordTemporal() {
        StringBuilder password = new StringBuilder("A1!");
        while (password.length() < TEMPORARY_PASSWORD_LENGTH) {
            password.append(PASSWORD_ALPHABET.charAt(RANDOM.nextInt(PASSWORD_ALPHABET.length())));
        }
        return password.toString();
    }

    private String etiquetaRol(RolUsuario role) {
        return role == RolUsuario.ADMIN ? "Administrador" : "Usuario";
    }

    private void anonimizarCuentaEliminada(Usuario usuario) {
        String suffix = usuario.getId().toString().replace("-", "");
        usuario.setEmail("deleted-" + suffix + "@deleted.pixelpet.local");
        usuario.setUsername("deleted-" + suffix.substring(0, 24));
        usuario.setFriendCode("DL-" + suffix.substring(0, 12).toUpperCase(Locale.ROOT));
        usuario.setLockedUntil(null);
    }

    private String motivo(SolicitudAccionAdmin solicitud) {
        return solicitud == null ? null : solicitud.reason();
    }
}
