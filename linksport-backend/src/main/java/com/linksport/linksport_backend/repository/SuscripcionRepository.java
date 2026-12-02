package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.Suscripcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuscripcionRepository extends JpaRepository<Suscripcion, Long> {

    boolean existsByCorreoIgnoreCase(String correo);

    List<Suscripcion> findAllByOrderByIdDesc();
}
