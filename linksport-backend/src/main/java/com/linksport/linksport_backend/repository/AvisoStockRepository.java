package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.AvisoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvisoStockRepository extends JpaRepository<AvisoStock, Long> {
    Optional<AvisoStock> findFirstByUsuarioIdAndVarianteIdAndFechaNotificacionIsNull(Long usuarioId, Long varianteId);

    List<AvisoStock> findAllByVarianteIdAndFechaNotificacionIsNull(Long varianteId);

    @Query("select a from AvisoStock a join fetch a.variante v join fetch v.producto p " +
            "where lower(a.usuario.correo) = lower(:correo) and a.fechaNotificacion is not null " +
            "order by a.fechaNotificacion desc")
    List<AvisoStock> notificacionesDe(@Param("correo") String correo);
}
