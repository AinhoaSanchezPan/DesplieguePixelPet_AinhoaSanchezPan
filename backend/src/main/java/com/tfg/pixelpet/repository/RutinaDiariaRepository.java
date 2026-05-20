package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.RutinaDiaria;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RutinaDiariaRepository extends JpaRepository<RutinaDiaria, UUID> {

    Optional<RutinaDiaria> findByUserIdAndRoutineDate(UUID userId, LocalDate routineDate);
}
