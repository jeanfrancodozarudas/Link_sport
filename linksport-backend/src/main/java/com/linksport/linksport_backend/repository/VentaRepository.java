package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.time.LocalDateTime;
import com.linksport.linksport_backend.model.EstadoPago;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("select case when count(v) > 0 then true else false end from Venta v join v.usuario u " +
            "where lower(u.correo) = lower(:correo) and upper(v.codigoCupon) = upper(:codigo)")
    boolean clienteYaUsoCupon(@Param("correo") String correo, @Param("codigo") String codigo);

    @Query("select case when count(v) > 0 then true else false end from Venta v join v.usuario u " +
            "where lower(u.correo) = lower(:correo) and (v.estadoPago is null or v.estadoPago not in (com.linksport.linksport_backend.model.EstadoPago.PENDIENTE, com.linksport.linksport_backend.model.EstadoPago.RECHAZADO))")
    boolean clienteTieneCompraAprobada(@Param("correo") String correo);

    @Query("select case when count(v) > 0 then true else false end from Venta v join v.detalles d where d.producto.id=:productoId")
    boolean productoTieneHistorialVentas(@Param("productoId") Long productoId);

    @Query("select v from Venta v where v.estadoPago = :estado and v.reservaHasta < :ahora")
    List<Venta> reservasVencidas(@Param("estado") EstadoPago estado, @Param("ahora") LocalDateTime ahora);

    @Query("select case when count(v) > 0 then true else false end from Venta v join v.usuario u " +
            "where lower(u.correo)=lower(:correo) and upper(v.codigoCupon)=upper(:codigo) and v.id<>:ventaId")
    boolean clienteUsoOtroPedidoCupon(@Param("correo") String correo, @Param("codigo") String codigo, @Param("ventaId") Long ventaId);

    @Query("select count(v) from Venta v where upper(v.codigoCupon)=upper(:codigo) and v.estadoPago=com.linksport.linksport_backend.model.EstadoPago.PENDIENTE")
    long usosPendientesCupon(@Param("codigo") String codigo);

    @Query("select count(v) from Venta v where upper(v.codigoCupon)=upper(:codigo) and v.estadoPago=com.linksport.linksport_backend.model.EstadoPago.PENDIENTE and v.id<>:ventaId")
    long otrosUsosPendientesCupon(@Param("codigo") String codigo, @Param("ventaId") Long ventaId);

    @Query("select distinct v from Venta v join fetch v.usuario left join fetch v.detalles d left join fetch d.producto where v.claveIdempotencia = :clave")
    java.util.Optional<Venta> buscarPorClaveIdempotencia(@Param("clave") String clave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venta v join fetch v.usuario where v.id = :id")
    java.util.Optional<Venta> buscarParaActualizar(@Param("id") Long id);

    @Query("""
            select distinct v from Venta v
            join fetch v.usuario
            left join fetch v.detalles d
            left join fetch d.producto
            order by v.id desc
            """)
    List<Venta> listarTodas();

    @Query("""
            select distinct v from Venta v
            join fetch v.usuario u
            left join fetch v.detalles d
            left join fetch d.producto
            where lower(u.correo) = lower(:correo)
            order by v.id desc
            """)
    List<Venta> listarPorCorreo(@Param("correo") String correo);
}
