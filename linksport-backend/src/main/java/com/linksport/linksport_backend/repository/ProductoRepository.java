package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Carga productos junto con su categoría en UNA consulta (evita LazyInitializationException y N+1). */
    @Query("select p from Producto p join fetch p.categoria order by p.id")
    List<Producto> listarConCategoria();

    @Query("select p from Producto p join fetch p.categoria where p.activo = true order by p.id")
    List<Producto> listarActivosConCategoria();

    @Query("select p from Producto p join fetch p.categoria where p.id = :id")
    Optional<Producto> buscarConCategoria(@Param("id") Long id);

    /** Bloqueo pesimista: evita que dos compras simultáneas vendan el mismo stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> buscarParaActualizar(@Param("id") Long id);

    boolean existsByNombreIgnoreCaseAndCategoriaId(String nombre, Long categoriaId);

    boolean existsByNombreIgnoreCaseAndCategoriaIdAndIdNot(String nombre, Long categoriaId, Long id);

    Optional<Producto> findFirstByImagenSrc(String imagenSrc);
}
