package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.dto.UsuarioResponse;
import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.Rol;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Registro público: SIEMPRE crea un usuario con rol CLIENTE (nadie se auto-asigna ADMIN). */
    @Transactional
    public UsuarioResponse registrar(String nombre, String correo, String passwordPlano) {
        return registrar(nombre, correo, passwordPlano, Set.of());
    }

    @Transactional
    public UsuarioResponse registrar(String nombre, String correo, String passwordPlano, Set<Deporte> deportesPractica) {
        String correoNormalizado = correo.trim().toLowerCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new ReglaNegocioException("correo", "Ya existe una cuenta registrada con ese correo.");
        }
        Usuario u = new Usuario(nombre.trim(), correoNormalizado, passwordEncoder.encode(passwordPlano), Rol.CLIENTE);
        u.setDeportesPractica(deportesPractica);
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    public Set<Deporte> obtenerDeportesPractica(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .map(u -> Set.copyOf(u.getDeportesPractica())).orElseGet(Set::of);
    }

    @Transactional
    public void actualizarDeportesPractica(String correo, Set<Deporte> deportesPractica) {
        Usuario u = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
        u.setDeportesPractica(new LinkedHashSet<>(deportesPractica == null ? Set.of() : deportesPractica));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByIdAsc().stream().map(UsuarioResponse::de).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void cambiarRol(Long id, Rol nuevoRol, String correoActual) {
        Usuario u = buscar(id);
        if (u.getCorreo().equalsIgnoreCase(correoActual)) {
            throw new ReglaNegocioException("No puedes cambiar tu propio rol.");
        }
        u.setRol(nuevoRol);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void alternarActivo(Long id, String correoActual) {
        Usuario u = buscar(id);
        if (u.getCorreo().equalsIgnoreCase(correoActual)) {
            throw new ReglaNegocioException("No puedes desactivar tu propia cuenta.");
        }
        u.setActivo(!u.isActivo());
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));
    }
}
