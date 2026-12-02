package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.AuditoriaProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditoriaProductoRepository extends JpaRepository<AuditoriaProducto, Long> {
    List<AuditoriaProducto> findTop200ByOrderByFechaDesc();
}
