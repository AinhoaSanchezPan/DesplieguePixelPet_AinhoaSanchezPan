package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaLogro;
import com.tfg.pixelpet.dto.RespuestaLogroUsuario;
import com.tfg.pixelpet.dto.RespuestaProgresoLogro;
import com.tfg.pixelpet.mapper.MapeadorLogro;
import com.tfg.pixelpet.mapper.MapeadorLogroUsuario;
import com.tfg.pixelpet.model.EtapaMascota;
import com.tfg.pixelpet.model.Logro;
import com.tfg.pixelpet.model.LogroUsuario;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.TipoCondicionLogro;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.LogroRepository;
import com.tfg.pixelpet.repository.LogroUsuarioRepository;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class LogroService {

    private static final List<LogroInicial> LOGROS_INICIALES = List.of(
        new LogroInicial("FIRST_MEAL", "Primera comida", "Alimenta a tu mascota por primera vez.", TipoCondicionLogro.FEED_COUNT, 1, "APPLE", 1),
        new LogroInicial("MEALS_5", "Merienda favorita", "Alimenta a tu mascota 5 veces.", TipoCondicionLogro.FEED_COUNT, 5, "APPLE", 2),
        new LogroInicial("MEALS_15", "Despensa llena", "Alimenta a tu mascota 15 veces.", TipoCondicionLogro.FEED_COUNT, 15, "APPLE", 4),
        new LogroInicial("FIRST_GAME", "Primer juego", "Juega con tu mascota por primera vez.", TipoCondicionLogro.PLAY_COUNT, 1, "BALL", 1),
        new LogroInicial("GAMES_5", "Tarde de juegos", "Juega con tu mascota 5 veces.", TipoCondicionLogro.PLAY_COUNT, 5, "BALL", 2),
        new LogroInicial("GAMES_15", "Campeona del salon", "Juega con tu mascota 15 veces.", TipoCondicionLogro.PLAY_COUNT, 15, "BALL", 4),
        new LogroInicial("LEVEL_2", "Primer nivel extra", "Consigue que tu mascota alcance el nivel 2.", TipoCondicionLogro.PET_LEVEL, 2, "SOAP", 1),
        new LogroInicial("LEVEL_5", "Nivel 5", "Consigue que tu mascota alcance el nivel 5.", TipoCondicionLogro.PET_LEVEL, 5, "MEDICINE_BASIC", 2),
        new LogroInicial("LEVEL_10", "Mascota experta", "Consigue que tu mascota alcance el nivel 10.", TipoCondicionLogro.PET_LEVEL, 10, "BALL", 3),
        new LogroInicial("ADULT_PET", "Mascota adulta", "Consigue que tu mascota evolucione a adulta.", TipoCondicionLogro.PET_STAGE_ADULT, 1, "MEDICINE_BASIC", 3),
        new LogroInicial("ACTIONS_10", "Rutina de cuidados", "Realiza 10 acciones con tu mascota.", TipoCondicionLogro.ACTION_COUNT, 10, "SOAP", 2),
        new LogroInicial("ACTIONS_25", "Cuidadora constante", "Realiza 25 acciones con tu mascota.", TipoCondicionLogro.ACTION_COUNT, 25, "APPLE", 3),
        new LogroInicial("ACTIONS_50", "Compañía inseparable", "Realiza 50 acciones con tu mascota.", TipoCondicionLogro.ACTION_COUNT, 50, "BALL", 5)
    );

    private final LogroRepository logroRepository;
    private final LogroUsuarioRepository logroUsuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjetoInventarioService objetoInventarioService;
    private final Clock clock;

    public LogroService(
        LogroRepository logroRepository,
        LogroUsuarioRepository logroUsuarioRepository,
        MascotaRepository mascotaRepository,
        UsuarioRepository usuarioRepository,
        ObjetoInventarioService objetoInventarioService,
        Clock clock
    ) {
        this.logroRepository = logroRepository;
        this.logroUsuarioRepository = logroUsuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.objetoInventarioService = objetoInventarioService;
        this.clock = clock;
    }

    @Transactional
    public List<RespuestaLogro> consultarLogrosDisponibles() {
        return asegurarLogrosIniciales().stream()
            .sorted(Comparator.comparing(Logro::getName))
            .map(MapeadorLogro::toResponse)
            .toList();
    }

    @Transactional
    public List<RespuestaLogroUsuario> consultarLogrosUsuario(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        asegurarLogrosIniciales();

        return logroUsuarioRepository.findByUserId(usuario.getId()).stream()
            .sorted(Comparator.comparing(LogroUsuario::getUnlockedAt).reversed())
            .map(MapeadorLogroUsuario::toResponse)
            .toList();
    }

    @Transactional
    public List<RespuestaProgresoLogro> consultarProgresoUsuario(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));

        comprobarYDesbloquear(usuario, mascota);

        return asegurarLogrosIniciales().stream()
            .sorted(Comparator.comparing(Logro::getName))
            .map(logro -> toProgressResponse(usuario, mascota, logro))
            .toList();
    }

    @Transactional
    public RespuestaProgresoLogro reclamarLogro(Authentication authentication, UUID achievementId) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));
        asegurarLogrosIniciales();
        Logro logro = logroRepository.findById(achievementId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Logro no encontrado."));

        comprobarYDesbloquear(usuario, mascota);

        LogroUsuario logroUsuario = logroUsuarioRepository
            .findByUserIdAndAchievementId(usuario.getId(), logro.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Este logro todavía no está listo para reclamar."));

        if (logroUsuario.getClaimedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este logro ya se ha reclamado.");
        }

        objetoInventarioService.entregarRecompensa(usuario, logro.getRewardItemCode(), logro.getRewardQuantity());
        logroUsuario.setClaimedAt(Instant.now(clock));
        logroUsuarioRepository.save(logroUsuario);

        return toProgressResponse(usuario, mascota, logro);
    }

    @Transactional
    public void comprobarYDesbloquear(Usuario usuario, Mascota mascota) {
        for (Logro logro : asegurarLogrosIniciales()) {
            if (cumpleCondicion(logro, mascota)
                && !logroUsuarioRepository.existsByUserIdAndAchievementId(usuario.getId(), logro.getId())) {
                LogroUsuario logroUsuario = new LogroUsuario();
                logroUsuario.setUser(usuario);
                logroUsuario.setAchievement(logro);
                logroUsuario.setUnlockedAt(Instant.now(clock));
                logroUsuarioRepository.save(logroUsuario);
            }
        }
    }

    private List<Logro> asegurarLogrosIniciales() {
        for (LogroInicial logroInicial : LOGROS_INICIALES) {
            Logro logro = logroRepository.findByCode(logroInicial.code())
                .orElseGet(() -> logroRepository.save(crearLogro(logroInicial)));
            actualizarLogroInicialSiHaceFalta(logro, logroInicial);
        }

        return logroRepository.findAll();
    }

    private void actualizarLogroInicialSiHaceFalta(Logro logro, LogroInicial logroInicial) {
        boolean modificado = false;

        if (!Objects.equals(logro.getName(), logroInicial.name())) {
            logro.setName(logroInicial.name());
            modificado = true;
        }
        if (!Objects.equals(logro.getDescription(), logroInicial.description())) {
            logro.setDescription(logroInicial.description());
            modificado = true;
        }
        if (logro.getConditionType() != logroInicial.conditionType()) {
            logro.setConditionType(logroInicial.conditionType());
            modificado = true;
        }
        if (!Objects.equals(logro.getTargetValue(), logroInicial.targetValue())) {
            logro.setTargetValue(logroInicial.targetValue());
            modificado = true;
        }
        if (!Objects.equals(logro.getRewardItemCode(), logroInicial.rewardItemCode())) {
            logro.setRewardItemCode(logroInicial.rewardItemCode());
            modificado = true;
        }
        if (!Objects.equals(logro.getRewardQuantity(), logroInicial.rewardQuantity())) {
            logro.setRewardQuantity(logroInicial.rewardQuantity());
            modificado = true;
        }

        if (modificado) {
            logroRepository.save(logro);
        }
    }

    private Logro crearLogro(LogroInicial logroInicial) {
        Logro logro = new Logro();
        logro.setCode(logroInicial.code());
        logro.setName(logroInicial.name());
        logro.setDescription(logroInicial.description());
        logro.setConditionType(logroInicial.conditionType());
        logro.setTargetValue(logroInicial.targetValue());
        logro.setRewardItemCode(logroInicial.rewardItemCode());
        logro.setRewardQuantity(logroInicial.rewardQuantity());
        return logro;
    }

    private boolean cumpleCondicion(Logro logro, Mascota mascota) {
        return switch (logro.getConditionType()) {
            case FEED_COUNT -> valor(mascota.getFeedCount()) >= logro.getTargetValue();
            case PLAY_COUNT -> valor(mascota.getPlayCount()) >= logro.getTargetValue();
            case PET_LEVEL -> mascota.getLevel() >= logro.getTargetValue();
            case PET_STAGE_ADULT -> mascota.getStage() == EtapaMascota.ADULT || mascota.getStage() == EtapaMascota.ELDER;
            case ACTION_COUNT -> valor(mascota.getActionCount()) >= logro.getTargetValue();
        };
    }

    private RespuestaProgresoLogro toProgressResponse(Usuario usuario, Mascota mascota, Logro logro) {
        LogroUsuario logroUsuario = logroUsuarioRepository
            .findByUserIdAndAchievementId(usuario.getId(), logro.getId())
            .orElse(null);
        int currentValue = valorActual(logro, mascota);
        int targetValue = logro.getTargetValue();
        int progressPercent = Math.min(100, (currentValue * 100) / targetValue);

        return new RespuestaProgresoLogro(
            MapeadorLogro.toResponse(logro),
            currentValue,
            targetValue,
            progressPercent,
            logroUsuario != null,
            logroUsuario != null && logroUsuario.getClaimedAt() != null,
            logroUsuario == null ? null : logroUsuario.getUnlockedAt(),
            logroUsuario == null ? null : logroUsuario.getClaimedAt()
        );
    }

    private int valorActual(Logro logro, Mascota mascota) {
        return switch (logro.getConditionType()) {
            case FEED_COUNT -> valor(mascota.getFeedCount());
            case PLAY_COUNT -> valor(mascota.getPlayCount());
            case PET_LEVEL -> valor(mascota.getLevel());
            case PET_STAGE_ADULT -> mascota.getStage() == EtapaMascota.ADULT || mascota.getStage() == EtapaMascota.ELDER ? 1 : 0;
            case ACTION_COUNT -> valor(mascota.getActionCount());
        };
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

    private record LogroInicial(
        String code,
        String name,
        String description,
        TipoCondicionLogro conditionType,
        Integer targetValue,
        String rewardItemCode,
        Integer rewardQuantity
    ) {
    }
}
