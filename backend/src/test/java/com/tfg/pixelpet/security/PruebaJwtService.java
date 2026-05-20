package com.tfg.pixelpet.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tfg.pixelpet.model.RolUsuario;
import com.tfg.pixelpet.model.Usuario;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class PruebaJwtService {

    private final JwtService jwtService = new JwtService(
        "clave-de-pruebas-suficientemente-larga-para-hs256",
        86_400_000L
    );

    @Test
    void generaYValidaTokenFirmado() {
        Usuario usuario = usuario();
        String token = jwtService.generarToken(usuario);
        UserDetails userDetails = User.withUsername(usuario.getEmail())
            .password("hash")
            .authorities("ROLE_USER")
            .build();

        assertThat(jwtService.obtenerEmail(token)).isEqualTo(usuario.getEmail());
        assertThat(jwtService.esTokenValido(token, userDetails)).isTrue();
    }

    @Test
    void rechazaTokenManipulado() {
        String token = jwtService.generarToken(usuario());
        String tokenManipulado = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwtService.obtenerEmail(tokenManipulado))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("pixel@pixelpet.test");
        usuario.setUsername("pixel");
        usuario.setRole(RolUsuario.USER);
        return usuario;
    }
}
