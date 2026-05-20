package com.tfg.pixelpet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.tfg.pixelpet.dto.RespuestaMascota;
import com.tfg.pixelpet.dto.SolicitudUsarObjeto;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.Objeto;
import com.tfg.pixelpet.model.ObjetoInventario;
import com.tfg.pixelpet.model.TipoEfectoObjeto;
import com.tfg.pixelpet.model.TipoObjeto;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.ObjetoInventarioRepository;
import com.tfg.pixelpet.repository.ObjetoRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class PruebaObjetoInventarioService {

    private static final Instant NOW = Instant.parse("2026-05-13T12:00:00Z");

    @Mock
    private ObjetoInventarioRepository objetoInventarioRepository;

    @Mock
    private ObjetoRepository objetoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Spy
    private MascotaEvolucionService mascotaEvolucionService = new MascotaEvolucionService(
        Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @InjectMocks
    private ObjetoInventarioService objetoInventarioService;

    @Test
    void usarObjetoAplicaEfectoYReduceCantidad() {
        Usuario usuario = usuario();
        Mascota mascota = mascota(usuario);
        mascota.setSatiety(90);
        Objeto objeto = objeto(TipoEfectoObjeto.SATIETY, 15);
        ObjetoInventario inventoryItem = inventoryItem(usuario, objeto, 2);

        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(objetoInventarioRepository.findByUserId(usuario.getId())).thenReturn(List.of(inventoryItem));
        when(objetoInventarioRepository.findByUserIdAndItemId(usuario.getId(), objeto.getId()))
            .thenReturn(Optional.of(inventoryItem));
        when(mascotaRepository.findByUserId(usuario.getId())).thenReturn(Optional.of(mascota));
        when(objetoInventarioRepository.save(inventoryItem)).thenReturn(inventoryItem);
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RespuestaMascota respuesta = objetoInventarioService.usarObjeto(
            authentication(usuario.getEmail()),
            new SolicitudUsarObjeto(objeto.getId())
        );

        assertThat(respuesta.satiety()).isEqualTo(100);
        assertThat(inventoryItem.getQuantity()).isEqualTo(1);
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setUsername("pixel");
        usuario.setPasswordHash("hash");
        return usuario;
    }

    private Mascota mascota(Usuario usuario) {
        Mascota mascota = new Mascota();
        mascota.setId(UUID.randomUUID());
        mascota.setUser(usuario);
        mascota.setName("Pixel");
        mascota.setLastUpdate(NOW);
        mascota.setBirthDate(NOW);
        return mascota;
    }

    private Objeto objeto(TipoEfectoObjeto effectType, int effectValue) {
        Objeto objeto = new Objeto();
        objeto.setId(UUID.randomUUID());
        objeto.setCode("APPLE");
        objeto.setName("Manzana");
        objeto.setType(TipoObjeto.FOOD);
        objeto.setEffectType(effectType);
        objeto.setEffectValue(effectValue);
        return objeto;
    }

    private ObjetoInventario inventoryItem(Usuario usuario, Objeto objeto, int quantity) {
        ObjetoInventario inventoryItem = new ObjetoInventario();
        inventoryItem.setId(UUID.randomUUID());
        inventoryItem.setUser(usuario);
        inventoryItem.setItem(objeto);
        inventoryItem.setQuantity(quantity);
        return inventoryItem;
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(email, null, List.of());
    }
}
