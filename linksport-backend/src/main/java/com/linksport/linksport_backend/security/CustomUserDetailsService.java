package com.linksport.linksport_backend.security;

import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Puente entre Spring Security y nuestra tabla "usuarios" (JPA).
 * Se usa tanto en el login web (formulario) como en el login de la API (JWT).
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return User.withUsername(u.getCorreo())
                .password(u.getPassword())          // hash BCrypt
                .roles(u.getRol().name())           // "ADMIN" -> autoridad ROLE_ADMIN
                .disabled(!u.isActivo())            // cuenta desactivada = no puede ingresar
                .build();
    }
}
