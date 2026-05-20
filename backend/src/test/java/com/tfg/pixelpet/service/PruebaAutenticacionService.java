package com.tfg.pixelpet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tfg.pixelpet.dto.RespuestaAutenticacion;
import com.tfg.pixelpet.dto.RespuestaRegistro;
import com.tfg.pixelpet.dto.SolicitudLogin;
import com.tfg.pixelpet.dto.SolicitudRegistro;
import com.tfg.pixelpet.model.RolUsuario;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.UsuarioRepository;
import com.tfg.pixelpet.security.JwtService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PruebaAutenticacionService {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private ActividadCuentaService actividadCuentaService;

    @InjectMocks
    private AutenticacionService autenticacionService;

    @Test
    void registrarCreaUsuarioConPasswordEncriptadaYEnviaCodigo() {
        SolicitudRegistro solicitud = new SolicitudRegistro("NUEVO@PIXELPET.TEST", "pixel", "Password123!", "ferret");

        when(usuarioRepository.findByEmail("nuevo@pixelpet.test")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername("pixel")).thenReturn(Optional.empty());
        when(usuarioRepository.existsByFriendCode(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(UUID.randomUUID());
            return usuario;
        });
        RespuestaRegistro respuesta = autenticacionService.registrar(solicitud);

        assertThat(respuesta.email()).isEqualTo("nuevo@pixelpet.test");
        assertThat(respuesta.username()).isEqualTo("pixel");

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        assertThat(usuarioCaptor.getValue().getPasswordHash()).isEqualTo("hash");
        assertThat(usuarioCaptor.getValue().getFriendCode()).startsWith("PX-");
        assertThat(usuarioCaptor.getValue().getPreferredPetSpecies()).isEqualTo("FERRET");
    }

    @Test
    void registrarRechazaEmailDuplicado() {
        SolicitudRegistro solicitud = new SolicitudRegistro("existe@pixelpet.test", "pixel", "Password123!", "DOG");
        Usuario usuarioExistente = new Usuario();
        usuarioExistente.setEmail("existe@pixelpet.test");

        when(usuarioRepository.findByEmail("existe@pixelpet.test")).thenReturn(Optional.of(usuarioExistente));

        assertThatThrownBy(() -> autenticacionService.registrar(solicitud))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void registrarPermiteReutilizarEmailDeCuentaEliminada() {
        SolicitudRegistro solicitud = new SolicitudRegistro("existe@pixelpet.test", "nuevo", "Password123!", "CAT");
        Usuario usuarioEliminado = new Usuario();
        usuarioEliminado.setId(UUID.randomUUID());
        usuarioEliminado.setEmail("existe@pixelpet.test");
        usuarioEliminado.setUsername("antiguo");
        usuarioEliminado.setFriendCode("PX-OLD123");
        usuarioEliminado.setDeletedAt(Instant.now());

        when(usuarioRepository.findByEmail("existe@pixelpet.test")).thenReturn(Optional.of(usuarioEliminado));
        when(usuarioRepository.findByUsername("nuevo")).thenReturn(Optional.empty());
        when(usuarioRepository.existsByFriendCode(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(UUID.randomUUID());
            return usuario;
        });

        RespuestaRegistro respuesta = autenticacionService.registrar(solicitud);

        assertThat(respuesta.email()).isEqualTo("existe@pixelpet.test");
        assertThat(usuarioEliminado.getEmail()).startsWith("deleted-");
        assertThat(usuarioEliminado.getUsername()).startsWith("deleted-");
        verify(usuarioRepository).saveAndFlush(usuarioEliminado);
    }

    @Test
    void registrarRechazaPasswordDebil() {
        SolicitudRegistro solicitud = new SolicitudRegistro("nuevo@pixelpet.test", "pixel", "password123", "DOG");

        assertThatThrownBy(() -> autenticacionService.registrar(solicitud))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void loginRechazaPasswordIncorrecta() {
        Usuario usuario = new Usuario();
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setPasswordHash("hash");

        when(usuarioRepository.findByEmail("pixel@pixelpet.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mal-password", "hash")).thenReturn(false);

        assertThatThrownBy(() -> autenticacionService.login(new SolicitudLogin("pixel@pixelpet.test", "mal-password")))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginPermiteCuentaActivaSinPasoDeCodigo() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setUsername("pixel");
        usuario.setFriendCode("PX-ABC123");
        usuario.setPreferredPetSpecies("DOG");
        usuario.setPasswordHash("hash");
        usuario.setRole(RolUsuario.USER);

        when(usuarioRepository.findByEmail("pixel@pixelpet.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(86_400_000L);

        RespuestaAutenticacion respuesta = autenticacionService.login(new SolicitudLogin("pixel@pixelpet.test", "password123"));

        assertThat(respuesta.token()).isEqualTo("jwt-token");
        assertThat(respuesta.user().email()).isEqualTo("pixel@pixelpet.test");
        assertThat(respuesta.user().preferredPetSpecies()).isEqualTo("DOG");
    }

    @Test
    void loginRechazaCuentaDesactivada() {
        Usuario usuario = usuarioActivo();
        usuario.setEnabled(false);

        when(usuarioRepository.findByEmail("pixel@pixelpet.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> autenticacionService.login(new SolicitudLogin("pixel@pixelpet.test", "password123")))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void loginRechazaCuentaEliminada() {
        Usuario usuario = usuarioActivo();
        usuario.setDeletedAt(Instant.now());

        when(usuarioRepository.findByEmail("pixel@pixelpet.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> autenticacionService.login(new SolicitudLogin("pixel@pixelpet.test", "password123")))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void obtenerUsuarioActualDevuelveUsuarioAutenticado() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));

        var respuesta = autenticacionService.obtenerUsuarioActual(authentication(usuario.getEmail()));

        assertThat(respuesta.email()).isEqualTo(usuario.getEmail());
        assertThat(respuesta.friendCode()).isEqualTo("PX-ABC123");
        assertThat(respuesta.preferredPetSpecies()).isEqualTo("DUCK");
    }

    private Usuario usuarioActivo() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setUsername("pixel");
        usuario.setFriendCode("PX-ABC123");
        usuario.setPreferredPetSpecies("DUCK");
        usuario.setPasswordHash("hash");
        usuario.setRole(RolUsuario.USER);
        usuario.setEnabled(true);
        return usuario;
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(email, null, List.of());
    }
}
