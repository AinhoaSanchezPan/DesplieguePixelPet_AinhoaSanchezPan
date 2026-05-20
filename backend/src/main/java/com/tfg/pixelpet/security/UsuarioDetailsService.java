package com.tfg.pixelpet.security;

import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.time.Instant;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@Profile("!nodb")
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        String normalizedEmail = email.toLowerCase(Locale.ROOT).trim();
        Usuario usuario = usuarioRepository.findByEmail(normalizedEmail)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado."));
        boolean locked = usuario.getLockedUntil() != null && usuario.getLockedUntil().isAfter(Instant.now());

        return User.withUsername(usuario.getEmail())
            .password(usuario.getPasswordHash())
            .authorities("ROLE_" + usuario.getRole().name())
            .disabled(!usuario.isEnabled() || usuario.getDeletedAt() != null)
            .accountLocked(locked)
            .build();
    }
}
