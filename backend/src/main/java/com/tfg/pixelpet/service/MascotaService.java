package com.tfg.pixelpet.service;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.SolicitudAccionMascota;
import com.tfg.pixelpet.dto.SolicitudActualizarMascota;
import com.tfg.pixelpet.dto.SolicitudCrearMascota;
import com.tfg.pixelpet.mapper.MapeadorMascota;
import com.tfg.pixelpet.model.AccionMascota;
import com.tfg.pixelpet.model.EstadoMascota;
import com.tfg.pixelpet.model.EtapaMascota;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.OpcionAccionMascota;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Instant;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("!nodb")
public class MascotaService {

    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MascotaEvolucionService mascotaEvolucionService;
    private final LogroService logroService;
    private final RutinaDiariaService rutinaDiariaService;

    public MascotaService(
        MascotaRepository mascotaRepository,
        UsuarioRepository usuarioRepository,
        MascotaEvolucionService mascotaEvolucionService,
        LogroService logroService,
        RutinaDiariaService rutinaDiariaService
    ) {
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.mascotaEvolucionService = mascotaEvolucionService;
        this.logroService = logroService;
        this.rutinaDiariaService = rutinaDiariaService;
    }

    @Transactional
    public RespuestaMascota crearMascota(Authentication authentication, SolicitudCrearMascota solicitud) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        if (mascotaRepository.existsByUserId(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este usuario ya tiene una mascota.");
        }

        Mascota mascota = new Mascota();
        mascota.setUser(usuario);
        mascota.setName(solicitud.name().trim());
        mascota.setSpecies(normalizarEspecie(solicitud.species()));
        mascota.setStage(EtapaMascota.BABY);
        mascota.setMood(EstadoMascota.NORMAL);
        mascota.setSatiety(80);
        mascota.setHappiness(80);
        mascota.setEnergy(80);
        mascota.setHygiene(80);
        mascota.setHealth(100);
        mascota.setExperience(0);
        mascota.setFeedCount(0);
        mascota.setPlayCount(0);
        mascota.setActionCount(0);
        mascota.setLevel(1);
        mascota.setAlive(true);
        mascota.setSleeping(false);
        mascota.setBirthDate(Instant.now());
        mascota.setLastUpdate(Instant.now());

        return MapeadorMascota.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public RespuestaMascota obtenerMascotaActual(Authentication authentication) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));

        Mascota mascotaSincronizada = sincronizarMascota(mascota);
        logroService.comprobarYDesbloquear(usuario, mascotaSincronizada);
        rutinaDiariaService.registrarRevisionEstado(usuario);
        return MapeadorMascota.toResponse(mascotaSincronizada);
    }

    @Transactional
    public RespuestaMascota actualizarMascotaActual(
        Authentication authentication,
        SolicitudActualizarMascota solicitud
    ) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));

        mascotaEvolucionService.aplicarProgresoTemporal(mascota);
        mascota.setName(solicitud.name().trim());
        mascotaEvolucionService.actualizarTrasAccion(mascota);
        logroService.comprobarYDesbloquear(usuario, mascota);

        return MapeadorMascota.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public RespuestaMascota alimentar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.FEED);
        registrarAccion(mascota, AccionMascota.FEED);

        mascota.setSatiety(aumentar(mascota.getSatiety(), 22));
        mascota.setHappiness(aumentar(mascota.getHappiness(), 4));
        mascota.setEnergy(reducir(mascota.getEnergy(), 4));
        mascota.setHealth(aumentar(mascota.getHealth(), 2));

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota jugar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.PLAY);
        registrarAccion(mascota, AccionMascota.PLAY);

        mascota.setHappiness(aumentar(mascota.getHappiness(), 22));
        mascota.setEnergy(reducir(mascota.getEnergy(), 14));
        mascota.setSatiety(reducir(mascota.getSatiety(), 10));
        mascota.setHygiene(reducir(mascota.getHygiene(), 5));
        mascota.setExperience(mascota.getExperience() + 8);

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota dormir(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.SLEEP);
        registrarAccion(mascota, AccionMascota.SLEEP);

        mascota.setSleeping(true);
        mascota.setEnergy(aumentar(mascota.getEnergy(), 18));
        mascotaEvolucionService.actualizarTrasAccion(mascota);
        logroService.comprobarYDesbloquear(mascota.getUser(), mascota);

        return MapeadorMascota.toResponse(mascotaRepository.save(mascota));
    }

    @Transactional
    public RespuestaMascota despertar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.WAKE_UP);
        registrarAccion(mascota, AccionMascota.WAKE_UP);

        mascota.setSleeping(false);

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota limpiar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.CLEAN);
        registrarAccion(mascota, AccionMascota.CLEAN);

        mascota.setHygiene(aumentar(mascota.getHygiene(), 28));
        mascota.setHappiness(aumentar(mascota.getHappiness(), 4));

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota curar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.HEAL);
        registrarAccion(mascota, AccionMascota.HEAL);

        mascota.setHealth(aumentar(mascota.getHealth(), 30));
        mascota.setHappiness(aumentar(mascota.getHappiness(), 3));

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota entrenar(Authentication authentication) {
        Mascota mascota = obtenerMascotaParaAccion(authentication, AccionMascota.TRAIN);
        registrarAccion(mascota, AccionMascota.TRAIN);

        mascota.setExperience(mascota.getExperience() + 18);
        mascota.setEnergy(reducir(mascota.getEnergy(), 20));
        mascota.setSatiety(reducir(mascota.getSatiety(), 12));
        mascota.setHygiene(reducir(mascota.getHygiene(), 8));
        mascota.setHappiness(aumentar(mascota.getHappiness(), 5));

        return guardarTrasAccion(mascota);
    }

    @Transactional
    public RespuestaMascota ejecutarAccionDetallada(
        Authentication authentication,
        SolicitudAccionMascota solicitud
    ) {
        AccionMascota accion = obtenerAccion(solicitud.action());
        OpcionAccionMascota opcion = OpcionAccionMascota.fromCode(solicitud.option());

        if (opcion.getAction() != accion) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La opción no pertenece a esa acción.");
        }

        Mascota mascota = obtenerMascotaParaAccion(authentication, accion);
        registrarAccion(mascota, accion);

        if (accion == AccionMascota.SLEEP) {
            mascota.setSleeping(true);
        }

        if (accion == AccionMascota.WAKE_UP) {
            mascota.setSleeping(false);
        }

        mascota.setSatiety(modificar(mascota.getSatiety(), opcion.getSatietyDelta()));
        mascota.setHappiness(modificar(mascota.getHappiness(), opcion.getHappinessDelta()));
        mascota.setEnergy(modificar(mascota.getEnergy(), opcion.getEnergyDelta()));
        mascota.setHygiene(modificar(mascota.getHygiene(), opcion.getHygieneDelta()));
        mascota.setHealth(modificar(mascota.getHealth(), opcion.getHealthDelta()));
        mascota.setExperience(valor(mascota.getExperience()) + opcion.getExperienceDelta());

        return guardarTrasAccion(mascota);
    }

    private Mascota obtenerMascotaParaAccion(Authentication authentication, AccionMascota accion) {
        Usuario usuario = obtenerUsuarioAutenticado(authentication);
        Mascota mascota = mascotaRepository.findByUserId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todavía no tienes una mascota."));

        mascotaEvolucionService.aplicarProgresoTemporal(mascota);
        mascotaEvolucionService.actualizarNivelEtapaYEstado(mascota);
        validarAccionPermitida(mascota, accion);
        return mascota;
    }

    private void validarAccionPermitida(Mascota mascota, AccionMascota accion) {
        if (!Boolean.TRUE.equals(mascota.getAlive()) || mascota.getMood() == EstadoMascota.DEAD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La mascota no puede realizar acciones.");
        }

        if (accion == AccionMascota.WAKE_UP && !Boolean.TRUE.equals(mascota.getSleeping())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La mascota no está dormida.");
        }

        if (accion == AccionMascota.SLEEP && Boolean.TRUE.equals(mascota.getSleeping())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La mascota ya está dormida.");
        }

        if (Boolean.TRUE.equals(mascota.getSleeping()) && accion != AccionMascota.WAKE_UP) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La mascota está dormida.");
        }

        if (accion == AccionMascota.TRAIN && mascota.getEnergy() < 20) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La mascota no tiene energia suficiente.");
        }
    }

    private RespuestaMascota guardarTrasAccion(Mascota mascota) {
        mascotaEvolucionService.actualizarTrasAccion(mascota);
        logroService.comprobarYDesbloquear(mascota.getUser(), mascota);

        return MapeadorMascota.toResponse(mascotaRepository.save(mascota));
    }

    private void registrarAccion(Mascota mascota, AccionMascota accion) {
        mascota.setActionCount(valor(mascota.getActionCount()) + 1);

        if (accion == AccionMascota.FEED) {
            mascota.setFeedCount(valor(mascota.getFeedCount()) + 1);
        }

        if (accion == AccionMascota.PLAY) {
            mascota.setPlayCount(valor(mascota.getPlayCount()) + 1);
        }

        rutinaDiariaService.registrarAccion(mascota.getUser(), accion);
    }

    private int valor(Integer value) {
        return value == null ? 0 : value;
    }

    private Mascota sincronizarMascota(Mascota mascota) {
        mascotaEvolucionService.aplicarProgresoTemporal(mascota);
        mascotaEvolucionService.actualizarNivelEtapaYEstado(mascota);
        return mascotaRepository.save(mascota);
    }

    private int aumentar(Integer value, int amount) {
        return modificar(value, amount);
    }

    private int reducir(Integer value, int amount) {
        return modificar(value, -amount);
    }

    private int modificar(Integer value, int amount) {
        return limitar(valor(value) + amount);
    }

    private int limitar(Integer value) {
        return Math.max(0, Math.min(100, value));
    }

    private AccionMascota obtenerAccion(String action) {
        if (action == null || action.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes elegir una acción.");
        }

        try {
            return AccionMascota.valueOf(action.trim().replace("-", "_").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Acción no válida.");
        }
    }

    private String normalizarEspecie(String species) {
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

        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de mascota no valido.");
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
