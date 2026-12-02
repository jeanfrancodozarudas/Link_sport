package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.VarianteProducto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Long> {
    List<VarianteProducto> findAllByProductoIdAndActivaTrueOrderByTallaAscColorAsc(Long productoId);

    Optional<VarianteProducto> findByProductoIdAndTallaIgnoreCaseAndColorIgnoreCase(Long productoId, String talla, String color);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from VarianteProducto v where v.id = :id and v.producto.id = :productoId and v.activa = true")
    Optional<VarianteProducto> buscarParaActualizar(@Param("id") Long id, @Param("productoId") Long productoId);

    long countByProductoId(Long productoId);
}
