package com.linksport.linksport_backend.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Genera y valida JSON Web Tokens firmados con HS256 (clave simétrica).
 *
 * Estructura del token:  cabecera.carga.firma
 *   sub   = correo del usuario
 *   roles = ["ROLE_ADMIN"], ["ROLE_VENDEDOR"] o ["ROLE_CLIENTE"]
 *   iss / iat / exp = emisor, emitido en, expira en
 */
@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long expiracionMinutos;
    private final String emisor;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.expiration-minutes:60}") long expiracionMinutos,
            @Value("${app.jwt.issuer:https://linksport.com}") String emisor) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres (256 bits) para firmar con HS256.");
        }
        SecretKey clave = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        this.decoder = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
        this.expiracionMinutos = expiracionMinutos;
        this.emisor = emisor;
    }

    /** Crea un token para el usuario ya autenticado. */
    public String generarToken(Authentication autenticacion) {
        Instant ahora = Instant.now();
        List<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(emisor)
                .issuedAt(ahora)
                .expiresAt(ahora.plus(expiracionMinutos, ChronoUnit.MINUTES))
                .subject(autenticacion.getName())
                .claim("roles", roles)
                .build();

        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
    }

    /**
     * Valida firma y expiración. Lanza JwtException (BadJwtException / JwtValidationException)
     * si el token fue alterado, está mal formado o ya venció.
     */
    public Jwt validar(String token) {
        return decoder.decode(token);
    }

    public long getExpiracionSegundos() {
        return expiracionMinutos * 60;
    }
}
