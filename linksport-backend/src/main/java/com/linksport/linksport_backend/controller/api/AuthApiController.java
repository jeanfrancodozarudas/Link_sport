package com.linksport.linksport_backend.controller.api;

import com.linksport.linksport_backend.dto.LoginRequest;
import com.linksport.linksport_backend.dto.RegistroRequest;
import com.linksport.linksport_backend.dto.TokenResponse;
import com.linksport.linksport_backend.dto.UsuarioResponse;
import com.linksport.linksport_backend.security.JwtService;
import com.linksport.linksport_backend.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints PÚBLICOS para obtener un JWT. */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioService usuarioService;

    public AuthApiController(AuthenticationManager authenticationManager, JwtService jwtService,
            UsuarioService usuarioService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarioService = usuarioService;
    }

    /** Valida correo + contraseña (BCrypt) y devuelve el token JWT. */
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication autenticacion = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.correo().trim().toLowerCase(), request.password()));

        String token = jwtService.generarToken(autenticacion);
        String rol = autenticacion.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("CLIENTE");

        return new TokenResponse(token, "Bearer", jwtService.getExpiracionSegundos(), autenticacion.getName(), rol);
    }

    /** Registro público: crea un usuario con rol CLIENTE. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registro(@Valid @RequestBody RegistroRequest request) {
        return usuarioService.registrar(request.nombre(), request.correo(), request.password(), request.deportesPractica());
    }
}
