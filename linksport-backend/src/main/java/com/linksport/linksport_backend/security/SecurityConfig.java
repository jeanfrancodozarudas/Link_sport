package com.linksport.linksport_backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * DOS cadenas de seguridad que conviven en la misma aplicación:
 *
 *  1) /api/**  -> API REST: SIN sesión, autenticada con JWT (Bearer), sin CSRF.
 *  2) el resto -> Vistas Thymeleaf: CON sesión (formulario de login), CSRF activo.
 *
 * Roles: ADMIN (todo), VENDEDOR (productos + ver ventas) y CLIENTE (comprar y ver sus pedidos).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // habilita @PreAuthorize en los servicios
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Lo usa la API para validar correo/contraseña en POST /api/auth/login. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    // ------------------------------------------------------------------
    // CADENA 1: API REST con JWT
    // ------------------------------------------------------------------
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, JwtService jwtService,
            ApiSecurityErrorHandler errores) throws Exception {

        http.securityMatcher("/api/**")
                .csrf(AbstractHttpConfigurer::disable) // sin cookies de sesión no hay riesgo CSRF
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/productos/**").hasRole("ADMIN")
                        .requestMatchers("/api/productos", "/api/productos/**").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers("/api/usuarios", "/api/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/ventas").hasAnyRole("ADMIN", "VENDEDOR")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // ------------------------------------------------------------------
    // CADENA 2: vistas Thymeleaf con sesión y formulario de login
    // ------------------------------------------------------------------
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {

        http
                .authorizeHttpRequests(auth -> auth
                        // Recursos estáticos y páginas públicas
                        .requestMatchers("/css/**", "/js/**", "/imagenes/**", "/vendor/**", "/favicon.ico").permitAll()
                        .requestMatchers("/", "/catalogo", "/equipos", "/login", "/registro", "/productos/**", "/error", "/error/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/suscripcion").permitAll()
                        // Solo ADMIN: usuarios y eliminar productos (las reglas más específicas van primero)
                        .requestMatchers("/admin/usuarios", "/admin/usuarios/**").hasRole("ADMIN")
                        .requestMatchers("/admin/productos/eliminar").hasRole("ADMIN")
                        .requestMatchers("/admin/suscripciones").hasRole("ADMIN")
                        // ADMIN y VENDEDOR: panel de productos y ventas
                        .requestMatchers("/admin/**").hasAnyRole("ADMIN", "VENDEDOR")
                        // Cualquier otra ruta (checkout, mis-pedidos, pedidos/pagar...) exige iniciar sesión
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("correo")
                        .passwordParameter("password")
                        .successHandler(redireccionSegunRol())
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout") // se invoca por POST (con token CSRF)
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())
                .exceptionHandling(e -> e.accessDeniedPage("/acceso-denegado"))
                .csrf(Customizer.withDefaults()); // CSRF activo: th:action lo agrega solo

        return http.build();
    }

    /** ADMIN y VENDEDOR entran al panel; el CLIENTE vuelve a la tienda. */
    private AuthenticationSuccessHandler redireccionSegunRol() {
        return (request, response, autenticacion) -> {
            boolean personal = autenticacion.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_VENDEDOR"));
            response.sendRedirect(request.getContextPath() + (personal ? "/admin/productos" : "/"));
        };
    }
}
