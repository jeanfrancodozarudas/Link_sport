package com.linksport.linksport_backend.dto;

import com.linksport.linksport_backend.model.Rol;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.model.Deporte;
import java.util.Set;

import java.time.LocalDateTime;

/** Usuario SIN contraseña (nunca se devuelve el hash). */
public record UsuarioResponse(Long id, String nombre, String correo, Rol rol, boolean activo,
        LocalDateTime fechaRegistro, Set<Deporte> deportesPractica) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.isActivo(),
                u.getFechaRegistro(), Set.copyOf(u.getDeportesPractica()));
    }
}
