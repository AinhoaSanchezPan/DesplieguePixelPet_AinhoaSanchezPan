package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.Usuario;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByFriendCode(String friendCode);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByFriendCode(String friendCode);

    Page<Usuario> findByEmailContainingIgnoreCaseOrUsernameContainingIgnoreCaseOrFriendCodeContainingIgnoreCase(
        String email,
        String username,
        String friendCode,
        Pageable pageable
    );

    long countByDeletedAtIsNull();

    long countByRoleAndDeletedAtIsNull(com.tfg.pixelpet.model.RolUsuario role);

    long countByEnabledFalseAndDeletedAtIsNull();

    long countByRoleAndEnabledTrueAndDeletedAtIsNull(com.tfg.pixelpet.model.RolUsuario role);
}
