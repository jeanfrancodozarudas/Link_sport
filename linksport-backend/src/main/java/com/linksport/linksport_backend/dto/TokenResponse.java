package com.linksport.linksport_backend.dto;

/** Respuesta de POST /api/auth/login */
public record TokenResponse(String token, String tipo, long expiraEnSegundos, String correo, String rol) {
}
