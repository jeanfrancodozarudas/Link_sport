package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.dto.SuscripcionForm;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.Suscripcion;
import com.linksport.linksport_backend.repository.SuscripcionRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SuscripcionService {

    private final SuscripcionRepository suscripcionRepository;

    public SuscripcionService(SuscripcionRepository suscripcionRepository) {
        this.suscripcionRepository = suscripcionRepository;
    }

    /** Pública: cualquier visitante puede suscribirse (un correo solo una vez). */
    @Transactional
    public void suscribir(SuscripcionForm form) {
        String correo = form.getCorreo().trim().toLowerCase();
        if (suscripcionRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("correo", "Este correo ya está suscrito.");
        }
        Suscripcion s = new Suscripcion();
        s.setNombre(form.getNombre().trim());
        s.setCelular(form.getCelular());
        s.setFechaNacimiento(form.getFechaNacimiento());
        s.setCorreo(correo);
        suscripcionRepository.save(s);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Suscripcion> listar() {
        return suscripcionRepository.findAllByOrderByIdDesc();
    }
}
