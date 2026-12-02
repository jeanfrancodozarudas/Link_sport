package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.Cupon;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CuponRepository extends JpaRepository<Cupon, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cupon c where upper(c.codigo) = upper(:codigo)")
    Optional<Cupon> buscarParaActualizar(@Param("codigo") String codigo);
}
