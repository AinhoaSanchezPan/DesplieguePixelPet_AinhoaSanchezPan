package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.ActividadCuenta;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActividadCuentaRepository extends JpaRepository<ActividadCuenta, UUID> {

    List<ActividadCuenta> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);
}
