package com.linksport.linksport_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Cuerpo JSON de POST /api/auth/login */
public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "Ingrese un correo con formato válido.")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria.")
        String password) {
}
