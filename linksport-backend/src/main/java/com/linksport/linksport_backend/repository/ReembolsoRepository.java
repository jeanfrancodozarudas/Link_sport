package com.linksport.linksport_backend.repository;

import com.linksport.linksport_backend.model.Reembolso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReembolsoRepository extends JpaRepository<Reembolso, Long> {
    @org.springframework.data.jpa.repository.Query("select coalesce(sum(r.monto), 0) from Reembolso r")
    java.math.BigDecimal montoTotal();
}
