package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaAutenticacion;
import com.tfg.pixelpet.dto.RespuestaRegistro;
import com.tfg.pixelpet.dto.RespuestaUsuario;
import com.tfg.pixelpet.dto.SolicitudLogin;
import com.tfg.pixelpet.dto.SolicitudRegistro;
import com.tfg.pixelpet.mapper.MapeadorUsuario;
import com.tfg.pixelpet.model.RolUsuario;
import com.tfg.pixelpet.model.TipoEventoCuenta;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.UsuarioRepository;
import com.tfg.pixelpet.security.JwtService;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class AutenticacionService {

    private static final String FRIEND_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int FRIEND_CODE_LENGTH = 6;
    private static final String PASSWORD_RULE_MESSAGE =
        "La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula, un número y un símbolo.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActividadCuentaService actividadCuentaService;

    public AutenticacionService(
        UsuarioRepository usuarioRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        ActividadCuentaService actividadCuentaService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.actividadCuentaService = actividadCuentaService;
    }

    @Transactional
    public RespuestaRegistro registrar(SolicitudRegistro solicitud) {
        String email = normalizarEmail(solicitud.email());
        String username = solicitud.username().trim();
        validarPasswordRobusta(solicitud.password());

        liberarIdentificadorSiCuentaEliminadaPorEmail(email);
        liberarIdentificadorSiCuentaEliminadaPorUsername(username);

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setUsername(username);
        usuario.setFriendCode(generarCodigoAmigoUnico());
        usuario.setPreferredPetSpecies(normalizarEspeciePreferida(solicitud.preferredPetSpecies()));
        usuario.setPasswordHash(passwordEncoder.encode(solicitud.password()));
        usuario.setRole(RolUsuario.USER);

        Usuario usuarioGuardado = usuarioRepository.save(usuario);
        actividadCuentaService.registrar(usuarioGuardado, null, TipoEventoCuenta.REGISTER, "Cuenta registrada.");
        return new RespuestaRegistro(
            usuarioGuardado.getEmail(),
            usuarioGuardado.getUsername(),
            "Cuenta creada correctamente."
        );
    }

    public RespuestaAutenticacion login(SolicitudLogin solicitud) {
        String email = normalizarEmail(solicitud.email());
        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> credencialesInvalidas());

        if (!passwordEncoder.matches(solicitud.password(), usuario.getPasswordHash())) {
            actividadCuentaService.registrar(usuario, null, TipoEventoCuenta.LOGIN_FAILED, "Intento de acceso con contraseña incorrecta.");
            throw credencialesInvalidas();
        }

        validarCuentaPuedeIniciarSesion(usuario);

        usuario.setLastLoginAt(Instant.now());
        Usuario usuarioGuardado = usuarioRepository.save(usuario);
        actividadCuentaService.registrar(usuarioGuardado, null, TipoEventoCuenta.LOGIN_SUCCESS, "Inicio de sesión correcto.");
        return crearRespuesta(usuarioGuardado);
    }

    public RespuestaUsuario obtenerUsuarioActual(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión iniciada.");
        }

        Usuario usuario = usuarioRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario autenticado no encontrado."));

        return MapeadorUsuario.toResponse(usuario);
    }

    private RespuestaAutenticacion crearRespuesta(Usuario usuario) {
        return new RespuestaAutenticacion(
            jwtService.generarToken(usuario),
            "Bearer",
            jwtService.getExpirationMs(),
            MapeadorUsuario.toResponse(usuario)
        );
    }

    private String generarCodigoAmigoUnico() {
        String friendCode;
        do {
            friendCode = generarCodigoAmigo();
        } while (usuarioRepository.existsByFriendCode(friendCode));

        return friendCode;
    }

    private String generarCodigoAmigo() {
        StringBuilder code = new StringBuilder("PX-");
        for (int index = 0; index < FRIEND_CODE_LENGTH; index++) {
            code.append(FRIEND_CODE_ALPHABET.charAt(RANDOM.nextInt(FRIEND_CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    private void liberarIdentificadorSiCuentaEliminadaPorEmail(String email) {
        usuarioRepository.findByEmail(email).ifPresent(existing -> {
            if (existing.getDeletedAt() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya existe una cuenta con ese correo.");
            }

            anonimizarCuentaEliminada(existing);
        });
    }

    private void liberarIdentificadorSiCuentaEliminadaPorUsername(String username) {
        usuarioRepository.findByUsername(username).ifPresent(existing -> {
            if (existing.getDeletedAt() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya existe una cuenta con ese nombre de usuario.");
            }

            anonimizarCuentaEliminada(existing);
        });
    }

    private void anonimizarCuentaEliminada(Usuario usuario) {
        String suffix = usuario.getId().toString().replace("-", "");
        usuario.setEmail("deleted-" + suffix + "@deleted.pixelpet.local");
        usuario.setUsername("deleted-" + suffix.substring(0, 24));
        usuario.setFriendCode("DL-" + suffix.substring(0, 12).toUpperCase(Locale.ROOT));
        usuarioRepository.saveAndFlush(usuario);
    }

    private void validarPasswordRobusta(String password) {
        if (password == null
            || password.length() < 8
            || password.length() > 72
            || !password.matches(".*[a-z].*")
            || !password.matches(".*[A-Z].*")
            || !password.matches(".*\\d.*")
            || !password.matches(".*[^A-Za-z0-9].*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, PASSWORD_RULE_MESSAGE);
        }
    }

    private void validarCuentaPuedeIniciarSesion(Usuario usuario) {
        if (usuario.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta está eliminada.");
        }

        if (!usuario.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta está desactivada.");
        }

        if (usuario.getLockedUntil() != null && usuario.getLockedUntil().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta está bloqueada temporalmente.");
        }
    }

    private String normalizarEmail(String email) {
        return email.toLowerCase(Locale.ROOT).trim();
    }

    private String normalizarEspeciePreferida(String species) {
        if (species == null || species.isBlank()) {
            return "DOG";
        }

        String normalizedSpecies = species.toUpperCase(Locale.ROOT).trim();
        if (
            normalizedSpecies.equals("CAT")
                || normalizedSpecies.equals("DOG")
                || normalizedSpecies.equals("MONKEY")
                || normalizedSpecies.equals("FERRET")
                || normalizedSpecies.equals("DUCK")
        ) {
            return normalizedSpecies;
        }

        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de mascota no válido.");
    }

    private ResponseStatusException credencialesInvalidas() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
    }
}
