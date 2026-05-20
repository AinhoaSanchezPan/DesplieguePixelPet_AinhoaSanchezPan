package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.ObjetoInventario;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjetoInventarioRepository extends JpaRepository<ObjetoInventario, UUID> {

    List<ObjetoInventario> findByUserId(UUID userId);

    Optional<ObjetoInventario> findByUserIdAndItemId(UUID userId, UUID itemId);
}
