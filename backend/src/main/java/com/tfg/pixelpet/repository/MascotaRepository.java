package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.Mascota;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MascotaRepository extends JpaRepository<Mascota, UUID> {

    Optional<Mascota> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}
