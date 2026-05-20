package com.tfg.pixelpet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.SolicitudAccionMascota;
import com.tfg.pixelpet.dto.SolicitudActualizarMascota;
import com.tfg.pixelpet.dto.SolicitudCrearMascota;
import com.tfg.pixelpet.model.EstadoMascota;
import com.tfg.pixelpet.model.EtapaMascota;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PruebaMascotaService {

    private static final Instant NOW = Instant.parse("2026-05-12T12:00:00Z");

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Spy
    private MascotaEvolucionService mascotaEvolucionService = new MascotaEvolucionService(
        Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Mock
    private LogroService logroService;

    @Mock
    private RutinaDiariaService rutinaDiariaService;

    @InjectMocks
    private MascotaService mascotaService;

    @Test
    void crearMascotaAsignaUsuarioYValoresIniciales() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.existsByUserId(usuario.getId())).thenReturn(false);
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(invocation -> {
            Mascota mascota = invocation.getArgument(0);
            mascota.setId(UUID.randomUUID());
            return mascota;
        });

        RespuestaMascota respuesta = mascotaService.crearMascota(
            authentication(usuario.getEmail()),
            new SolicitudCrearMascota(" Pixel ")
        );

        assertThat(respuesta.name()).isEqualTo("Pixel");
        assertThat(respuesta.userId()).isEqualTo(usuario.getId());
        assertThat(respuesta.stage()).isEqualTo(EtapaMascota.BABY);
        assertThat(respuesta.mood()).isEqualTo(EstadoMascota.NORMAL);
        assertThat(respuesta.satiety()).isEqualTo(80);
        assertThat(respuesta.happiness()).isEqualTo(80);
        assertThat(respuesta.energy()).isEqualTo(80);
        assertThat(respuesta.hygiene()).isEqualTo(80);
        assertThat(respuesta.health()).isEqualTo(100);
        assertThat(respuesta.experience()).isZero();
        assertThat(respuesta.level()).isEqualTo(1);

        ArgumentCaptor<Mascota> mascotaCaptor = ArgumentCaptor.forClass(Mascota.class);
        verify(mascotaRepository).save(mascotaCaptor.capture());
        assertThat(mascotaCaptor.getValue().getUser()).isEqualTo(usuario);
    }

    @Test
    void crearMascotaPermiteMonoComoEspecie() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.existsByUserId(usuario.getId())).thenReturn(false);
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(invocation -> {
            Mascota mascota = invocation.getArgument(0);
            mascota.setId(UUID.randomUUID());
            return mascota;
        });

        RespuestaMascota respuesta = mascotaService.crearMascota(
            authentication(usuario.getEmail()),
            new SolicitudCrearMascota("Mango", "monkey")
        );

        assertThat(respuesta.species()).isEqualTo("MONKEY");
    }

    @Test
    void crearMascotaRechazaUsuarioQueYaTieneMascota() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.existsByUserId(usuario.getId())).thenReturn(true);

        assertThatThrownBy(() -> mascotaService.crearMascota(
            authentication(usuario.getEmail()),
            new SolicitudCrearMascota("Pixel")
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void actualizarMascotaActualCambiaNombre() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.findByUserId(usuario.getId())).thenReturn(Optional.of(mascota));
        when(mascotaRepository.save(mascota)).thenReturn(mascota);

        RespuestaMascota respuesta = mascotaService.actualizarMascotaActual(
            authentication(usuario.getEmail()),
            new SolicitudActualizarMascota("Nina")
        );

        assertThat(respuesta.name()).isEqualTo("Nina");
        assertThat(mascota.getName()).isEqualTo("Nina");
    }

    @Test
    void obtenerMascotaActualDevuelveNotFoundSiNoExiste() {
        Usuario usuario = usuario();
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.findByUserId(usuario.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mascotaService.obtenerMascotaActual(authentication(usuario.getEmail())))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void obtenerMascotaActualAplicaProgresoTemporal() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setLastUpdate(NOW.minusSeconds(60 * 60));
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.obtenerMascotaActual(authentication(usuario.getEmail()));

        assertThat(respuesta.satiety()).isEqualTo(76);
        assertThat(respuesta.happiness()).isEqualTo(77);
        assertThat(respuesta.energy()).isEqualTo(77);
        assertThat(respuesta.hygiene()).isEqualTo(78);
        assertThat(respuesta.health()).isEqualTo(100);
    }

    @Test
    void obtenerMascotaActualPuedeEvolucionar() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setBirthDate(NOW.minusSeconds(72 * 60 * 60));
        mascota.setLastUpdate(NOW);
        mascota.setExperience(420);
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.obtenerMascotaActual(authentication(usuario.getEmail()));

        assertThat(respuesta.level()).isEqualTo(5);
        assertThat(respuesta.stage()).isEqualTo(EtapaMascota.ADULT);
    }

    @Test
    void progresoTemporalPuedeDejarMascotaMuerta() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setSatiety(0);
        mascota.setHygiene(0);
        mascota.setEnergy(0);
        mascota.setHealth(1);
        mascota.setLastUpdate(NOW.minusSeconds(60 * 60));
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.obtenerMascotaActual(authentication(usuario.getEmail()));

        assertThat(respuesta.alive()).isFalse();
        assertThat(respuesta.sleeping()).isFalse();
        assertThat(respuesta.mood()).isEqualTo(EstadoMascota.DEAD);
        assertThat(respuesta.health()).isZero();
    }

    @Test
    void alimentarActualizaEstadisticasConLimites() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setSatiety(92);
        mascota.setEnergy(2);
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.alimentar(authentication(usuario.getEmail()));

        assertThat(respuesta.satiety()).isEqualTo(100);
        assertThat(respuesta.energy()).isZero();
        assertThat(respuesta.health()).isEqualTo(100);
    }

    @Test
    void jugarActualizaFelicidadExperienciaYEnergia() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setHappiness(70);
        mascota.setEnergy(80);
        mascota.setSatiety(80);
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.jugar(authentication(usuario.getEmail()));

        assertThat(respuesta.happiness()).isEqualTo(92);
        assertThat(respuesta.energy()).isEqualTo(66);
        assertThat(respuesta.satiety()).isEqualTo(70);
        assertThat(respuesta.experience()).isEqualTo(8);
        assertThat(respuesta.mood()).isEqualTo(EstadoMascota.HAPPY);
    }

    @Test
    void dormirYDespertarCambianEstado() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setEnergy(50);
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota dormida = mascotaService.dormir(authentication(usuario.getEmail()));
        assertThat(dormida.sleeping()).isTrue();
        assertThat(dormida.mood()).isEqualTo(EstadoMascota.SLEEPING);
        assertThat(dormida.energy()).isEqualTo(68);

        RespuestaMascota despierta = mascotaService.despertar(authentication(usuario.getEmail()));
        assertThat(despierta.sleeping()).isFalse();
        assertThat(despierta.mood()).isEqualTo(EstadoMascota.NORMAL);
    }

    @Test
    void entrenarSubeExperienciaYNivel() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setExperience(95);
        mascota.setEnergy(80);
        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.entrenar(authentication(usuario.getEmail()));

        assertThat(respuesta.experience()).isEqualTo(113);
        assertThat(respuesta.level()).isEqualTo(2);
        assertThat(respuesta.energy()).isEqualTo(60);
    }

    @Test
    void entrenarRechazaEnergiaInsuficiente() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setEnergy(10);
        prepararMascotaSinGuardado(usuario, mascota);

        assertThatThrownBy(() -> mascotaService.entrenar(authentication(usuario.getEmail())))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @ParameterizedTest
    @MethodSource("opcionesAccionDetallada")
    void ejecutarAccionDetalladaAplicaEfectosPorOpcion(
        String action,
        String option,
        int expectedSatiety,
        int expectedHappiness,
        int expectedEnergy,
        int expectedHygiene,
        int expectedHealth,
        int expectedExperience,
        boolean expectedSleeping
    ) {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setSatiety(50);
        mascota.setHappiness(50);
        mascota.setEnergy(50);
        mascota.setHygiene(50);
        mascota.setHealth(50);
        mascota.setExperience(10);
        mascota.setLastUpdate(NOW);

        if ("wake-up".equals(action)) {
            mascota.setSleeping(true);
            mascota.setMood(EstadoMascota.SLEEPING);
        }

        prepararMascotaConGuardado(usuario, mascota);

        RespuestaMascota respuesta = mascotaService.ejecutarAccionDetallada(
            authentication(usuario.getEmail()),
            new SolicitudAccionMascota(action, option)
        );

        assertThat(respuesta.satiety()).isEqualTo(expectedSatiety);
        assertThat(respuesta.happiness()).isEqualTo(expectedHappiness);
        assertThat(respuesta.energy()).isEqualTo(expectedEnergy);
        assertThat(respuesta.hygiene()).isEqualTo(expectedHygiene);
        assertThat(respuesta.health()).isEqualTo(expectedHealth);
        assertThat(respuesta.experience()).isEqualTo(expectedExperience);
        assertThat(respuesta.sleeping()).isEqualTo(expectedSleeping);
    }

    @Test
    void ejecutarAccionDetalladaRechazaOpcionDeOtraAccion() {
        assertThatThrownBy(() -> mascotaService.ejecutarAccionDetallada(
            authentication("pixel@pixelpet.test"),
            new SolicitudAccionMascota("feed", "ball")
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void accionRechazaMascotaDormida() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setSleeping(true);
        mascota.setMood(EstadoMascota.SLEEPING);
        prepararMascotaSinGuardado(usuario, mascota);

        assertThatThrownBy(() -> mascotaService.alimentar(authentication(usuario.getEmail())))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void accionRechazaMascotaMuerta() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario, "Pixel");
        mascota.setAlive(false);
        mascota.setMood(EstadoMascota.DEAD);
        prepararMascotaSinGuardado(usuario, mascota);

        assertThatThrownBy(() -> mascotaService.limpiar(authentication(usuario.getEmail())))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setUsername("pixel");
        usuario.setPasswordHash("hash");
        return usuario;
    }

    private Mascota mascota(Usuario usuario, String name) {
        Mascota mascota = new Mascota();
        mascota.setId(UUID.randomUUID());
        mascota.setUser(usuario);
        mascota.setName(name);
        return mascota;
    }

    private void prepararMascotaConGuardado(Usuario usuario, Mascota mascota) {
        prepararMascotaSinGuardado(usuario, mascota);
        when(mascotaRepository.save(mascota)).thenReturn(mascota);
    }

    private void prepararMascotaSinGuardado(Usuario usuario, Mascota mascota) {
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(mascotaRepository.findByUserId(usuario.getId())).thenReturn(Optional.of(mascota));
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(email, null, List.of());
    }

    private static Stream<Arguments> opcionesAccionDetallada() {
        return Stream.of(
            Arguments.of("feed", "apple", 66, 52, 50, 50, 52, 10, false),
            Arguments.of("feed", "water", 54, 51, 50, 53, 55, 10, false),
            Arguments.of("feed", "soup", 74, 52, 52, 50, 58, 10, false),
            Arguments.of("feed", "cookie", 58, 60, 48, 49, 48, 10, false),
            Arguments.of("play", "ball", 40, 72, 36, 45, 50, 18, false),
            Arguments.of("play", "dance", 42, 68, 34, 47, 50, 20, false),
            Arguments.of("play", "hide", 44, 64, 40, 48, 50, 17, false),
            Arguments.of("play", "stars", 46, 62, 44, 50, 51, 15, false),
            Arguments.of("sleep", "nap", 48, 51, 64, 50, 52, 10, true),
            Arguments.of("sleep", "bed", 50, 50, 72, 50, 54, 10, true),
            Arguments.of("sleep", "blanket", 50, 52, 68, 50, 53, 10, true),
            Arguments.of("wake-up", "curtains", 48, 53, 48, 50, 50, 10, false),
            Arguments.of("wake-up", "pet", 50, 58, 50, 50, 50, 10, false),
            Arguments.of("wake-up", "music", 49, 56, 49, 50, 50, 10, false),
            Arguments.of("clean", "shower", 50, 54, 47, 80, 50, 10, false),
            Arguments.of("clean", "brush", 50, 55, 49, 68, 50, 10, false),
            Arguments.of("clean", "towel", 50, 52, 50, 62, 51, 10, false),
            Arguments.of("heal", "medicine", 50, 48, 48, 50, 82, 10, false),
            Arguments.of("heal", "check", 50, 52, 50, 50, 65, 10, false),
            Arguments.of("heal", "rest", 50, 53, 60, 50, 62, 10, false),
            Arguments.of("train", "jump", 40, 54, 32, 45, 50, 26, false),
            Arguments.of("train", "run", 36, 56, 26, 40, 50, 32, false),
            Arguments.of("train", "trick", 42, 60, 38, 47, 50, 28, false)
        );
    }
}
