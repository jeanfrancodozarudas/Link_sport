package com.linksport.linksport_backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Pruebas unitarias del JWT (no necesitan base de datos ni levantar Spring). */
class JwtServiceTest {

    private static final String SECRETO = "clave-de-pruebas-linksport-con-mas-de-32-caracteres-123456";

    private Authentication admin() {
        return UsernamePasswordAuthenticationToken.authenticated("admin@linksport.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void generaYValidaTokenConCorreoYRoles() {
        JwtService servicio = new JwtService(SECRETO, 60, "https://linksport.com");

        String token = servicio.generarToken(admin());
        Jwt jwt = servicio.validar(token);

        assertEquals("admin@linksport.com", jwt.getSubject());
        assertEquals(List.of("ROLE_ADMIN"), jwt.getClaimAsStringList("roles"));
        assertEquals("https://linksport.com", jwt.getClaimAsString("iss"));
    }

    @Test
    void rechazaTokenAlterado() {
        JwtService servicio = new JwtService(SECRETO, 60, "https://linksport.com");
        String[] partes = servicio.generarToken(admin()).split("\\.");
        String alterado = partes[0] + "." + partes[1].substring(0, partes[1].length() - 2) + "xx." + partes[2];

        assertThrows(JwtException.class, () -> servicio.validar(alterado));
    }

    @Test
    void rechazaTokenVencido() {
        Instant ahora = Instant.now();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("https://linksport.com")
                .issuedAt(ahora.minusSeconds(600)).expiresAt(ahora.minusSeconds(300))
                .subject("admin@linksport.com").claim("roles", List.of("ROLE_ADMIN")).build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        JwtService servicio = new JwtService(SECRETO, 60, "https://linksport.com");

        assertThrows(JwtException.class, () -> servicio.validar(token));
    }

    @Test
    void rechazaTokenFirmadoConOtraClave() {
        String token = new JwtService(SECRETO, 60, "https://linksport.com").generarToken(admin());
        JwtService otro = new JwtService("otra-clave-totalmente-distinta-de-32-caracteres-o-mas-999", 60, "https://linksport.com");

        assertThrows(JwtException.class, () -> otro.validar(token));
    }

    @Test
    void exigeSecretoDeAlMenos32Caracteres() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 60, "https://linksport.com"));
    }
}
