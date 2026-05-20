package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.AuditoriaAdmin;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaAdminRepository extends JpaRepository<AuditoriaAdmin, UUID> {

    List<AuditoriaAdmin> findTop100ByOrderByCreatedAtDesc();
}
