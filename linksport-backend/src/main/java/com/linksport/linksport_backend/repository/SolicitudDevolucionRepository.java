package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.SolicitudDevolucion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudDevolucionRepository extends JpaRepository<SolicitudDevolucion, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitudDevolucion s join fetch s.venta join fetch s.detalle where s.id = :id")
    java.util.Optional<SolicitudDevolucion> buscarParaActualizar(@Param("id") Long id);
    @Query("select s from SolicitudDevolucion s join fetch s.venta v join fetch v.usuario join fetch s.detalle d join fetch d.producto where s.estado in ('PENDIENTE','INSPECCIONADA_APROBABLE','INSPECCIONADA_NO_APROBABLE') order by s.fechaSolicitud")
    java.util.List<SolicitudDevolucion> pendientes();
    @Query("select coalesce(sum(s.cantidad), 0) from SolicitudDevolucion s where s.detalle.id = :detalleId and s.estado <> 'RECHAZADA'")
    long cantidadComprometida(@Param("detalleId") Long detalleId);
    @Query("select coalesce(sum(s.cantidad * d.costoUnitario), 0) from SolicitudDevolucion s join s.detalle d where s.estado = 'APROBADA' and d.costoUnitario is not null")
    java.math.BigDecimal costoDevolucionesAprobadas();
}
