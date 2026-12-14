package com.senai.monsai.domain.repository;

import com.senai.monsai.domain.entity.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlertaRepository extends JpaRepository<Alerta, UUID> {

    List<Alerta> findAllByOrderByDataHoraDesc();

    List<Alerta> findByIdosoIdOrderByDataHoraDesc(Long idosoId);
}
