package com.linksport.linksport_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro de la cadena /api/**: lee "Authorization: Bearer <token>", valida el JWT
 * y, si es correcto, deja al usuario autenticado para ESA petición (sin sesión).
 * Si el token es inválido simplemente no autentica; el EntryPoint responderá 401.
 *
 * Nota: NO es un @Component a propósito. Se crea dentro de SecurityConfig para que
 * Spring Boot no lo registre además como filtro global del servidor.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            String token = cabecera.substring(PREFIJO.length()).trim();
            try {
                Jwt jwt = jwtService.validar(token);
                List<String> roles = jwt.getClaimAsStringList("roles");
                List<GrantedAuthority> autoridades = (roles == null ? List.<String>of() : roles).stream()
                        .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                        .toList();

                UsernamePasswordAuthenticationToken autenticacion = UsernamePasswordAuthenticationToken
                        .authenticated(jwt.getSubject(), null, autoridades);
                autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
