package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.Objeto;
import com.tfg.pixelpet.model.TipoObjeto;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjetoRepository extends JpaRepository<Objeto, UUID> {

    Optional<Objeto> findByCode(String code);

    List<Objeto> findByType(TipoObjeto type);
}
