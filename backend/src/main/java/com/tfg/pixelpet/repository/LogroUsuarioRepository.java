package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.LogroUsuario;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogroUsuarioRepository extends JpaRepository<LogroUsuario, UUID> {

    List<LogroUsuario> findByUserId(UUID userId);

    Optional<LogroUsuario> findByUserIdAndAchievementId(UUID userId, UUID achievementId);

    boolean existsByUserIdAndAchievementId(UUID userId, UUID achievementId);
}
