package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaRecompensaRutinaDiaria;
import com.tfg.pixelpet.dto.RespuestaRutinaDiaria;
import com.tfg.pixelpet.dto.RespuestaTareaRutinaDiaria;
import com.tfg.pixelpet.model.AccionMascota;
import com.tfg.pixelpet.model.RutinaDiaria;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.RutinaDiariaRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class RutinaDiariaService {

    private static final int FEED_TARGET = 1;
    private static final int PLAY_TARGET = 2;
    private static final int CLEAN_TARGET = 1;
    private static final int CHECK_TARGET = 1;
    private static final ZoneId DAILY_ZONE = ZoneId.of("Europe/Madrid");

    private static final List<RespuestaRecompensaRutinaDiaria> REWARDS = List.of(
        new RespuestaRecompensaRutinaDiaria("APPLE", "Manzana", 1),
        new RespuestaRecompensaRutinaDiaria("BALL", "Pelota", 1)
    );

    private final RutinaDiariaRepository rutinaDiariaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjetoInventarioService objetoInventarioService;
    private final Clock clock;

    public RutinaDiariaService(
        RutinaDiariaRepository rutinaDiariaRepository,
        UsuarioRepository usuarioRepository,
        ObjetoInventarioService objetoInventarioService,
        Clock clock
    ) {
        this.rutinaDiariaRepository = rutinaDiariaRepository;
        this.usuarioRepository = usuarioRepository;
        this.objetoInventarioService = objetoInventarioService;
        this.clock = clock;
    }

    @Transactional
    public RespuestaRutinaDiaria consultarRutina(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        return toResponse(obtenerOCrearRutina(usuario));
    }

    @Transactional
    public RespuestaRutinaDiaria reclamarRecompensa(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        RutinaDiaria rutina = obtenerOCrearRutina(usuario);

        if (!rutinaCompleta(rutina)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Completa todas las rutinas antes de reclamar.");
        }

        if (rutina.getRewardClaimedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La recompensa diaria ya fue reclamada.");
        }

        for (RespuestaRecompensaRutinaDiaria reward : REWARDS) {
            objetoInventarioService.entregarRecompensa(usuario, reward.itemCode(), reward.quantity());
        }

        rutina.setRewardClaimedAt(Instant.now(clock));
        return toResponse(rutinaDiariaRepository.save(rutina));
    }

    @Transactional
    public void registrarRevisionEstado(Usuario usuario) {
        RutinaDiaria rutina = obtenerOCrearRutina(usuario);
        if (!Boolean.TRUE.equals(rutina.getStatusChecked())) {
            rutina.setStatusChecked(true);
            rutinaDiariaRepository.save(rutina);
        }
    }

    @Transactional
    public void registrarAccion(Usuario usuario, AccionMascota accion) {
        RutinaDiaria rutina = obtenerOCrearRutina(usuario);
        boolean changed = false;

        if (accion == AccionMascota.FEED && valor(rutina.getFeedCount()) < FEED_TARGET) {
            rutina.setFeedCount(valor(rutina.getFeedCount()) + 1);
            changed = true;
        }

        if (accion == AccionMascota.PLAY && valor(rutina.getPlayCount()) < PLAY_TARGET) {
            rutina.setPlayCount(valor(rutina.getPlayCount()) + 1);
            changed = true;
        }

        if (accion == AccionMascota.CLEAN && valor(rutina.getCleanCount()) < CLEAN_TARGET) {
            rutina.setCleanCount(valor(rutina.getCleanCount()) + 1);
            changed = true;
        }

        if (changed) {
            rutinaDiariaRepository.save(rutina);
        }
    }

    private RutinaDiaria obtenerOCrearRutina(Usuario usuario) {
        LocalDate today = LocalDate.now(clock.withZone(DAILY_ZONE));
        return rutinaDiariaRepository.findByUserIdAndRoutineDate(usuario.getId(), today)
            .orElseGet(() -> {
                RutinaDiaria rutina = new RutinaDiaria();
                rutina.setUser(usuario);
                rutina.setRoutineDate(today);
                return rutinaDiariaRepository.save(rutina);
            });
    }

    private RespuestaRutinaDiaria toResponse(RutinaDiaria rutina) {
        List<RespuestaTareaRutinaDiaria> tasks = List.of(
            tarea("FEED_ONCE", "Alimentar", "Alimenta a tu mascota una vez.", "bi-egg-fried", rutina.getFeedCount(), FEED_TARGET),
            tarea("PLAY_TWICE", "Jugar dos veces", "Juega con tu mascota dos veces.", "bi-joystick", rutina.getPlayCount(), PLAY_TARGET),
            tarea("CLEAN_ONCE", "Limpiar", "Limpia a tu mascota una vez.", "bi-droplet-fill", rutina.getCleanCount(), CLEAN_TARGET),
            tarea(
                "CHECK_STATUS",
                "Revisar estado",
                "Entra y revisa cómo está tu mascota.",
                "bi-activity",
                Boolean.TRUE.equals(rutina.getStatusChecked()) ? 1 : 0,
                CHECK_TARGET
            )
        );
        long completedTasks = tasks.stream().filter(RespuestaTareaRutinaDiaria::completed).count();

        return new RespuestaRutinaDiaria(
            rutina.getRoutineDate(),
            Math.toIntExact(completedTasks),
            tasks.size(),
            completedTasks == tasks.size() && rutina.getRewardClaimedAt() == null,
            rutina.getRewardClaimedAt() != null,
            tasks,
            REWARDS
        );
    }

    private RespuestaTareaRutinaDiaria tarea(
        String code,
        String title,
        String description,
        String icon,
        Integer currentValue,
        int targetValue
    ) {
        int current = Math.min(valor(currentValue), targetValue);
        return new RespuestaTareaRutinaDiaria(
            code,
            title,
            description,
            icon,
            current,
            targetValue,
            current >= targetValue
        );
    }

    private boolean rutinaCompleta(RutinaDiaria rutina) {
        return valor(rutina.getFeedCount()) >= FEED_TARGET
            && valor(rutina.getPlayCount()) >= PLAY_TARGET
            && valor(rutina.getCleanCount()) >= CLEAN_TARGET
            && Boolean.TRUE.equals(rutina.getStatusChecked());
    }

    private int valor(Integer value) {
        return value == null ? 0 : value;
    }

    private Usuario obtenerUsuarioAutenticado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión iniciada.");
        }

        String email = authentication.getName().toLowerCase(Locale.ROOT).trim();
        return usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario autenticado no encontrado."));
    }
}
