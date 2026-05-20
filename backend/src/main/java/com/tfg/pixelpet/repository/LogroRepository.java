package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.Logro;
import com.tfg.pixelpet.model.TipoCondicionLogro;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogroRepository extends JpaRepository<Logro, UUID> {

    Optional<Logro> findByCode(String code);

    List<Logro> findByConditionType(TipoCondicionLogro conditionType);
}
