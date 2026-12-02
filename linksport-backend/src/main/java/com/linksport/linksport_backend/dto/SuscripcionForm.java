package com.linksport.linksport_backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Formulario de suscripción (validaciones aportadas por el Avance04 del compañero). */
public class SuscripcionForm {

    @NotBlank(message = "Por favor, ingresa tus nombres y apellidos.")
    @Size(min = 5, max = 100, message = "El nombre completo debe tener entre 5 y 100 caracteres.")
    private String nombre;

    @NotBlank(message = "El número de celular es obligatorio.")
    @Pattern(regexp = "^9\\d{8}$", message = "El celular debe empezar con 9 y tener 9 dígitos.")
    private String celular;

    @NotNull(message = "La fecha de nacimiento es obligatoria.")
    @Past(message = "La fecha de nacimiento debe ser anterior a hoy.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El correo electrónico es obligatorio.")
    @Email(message = "Ingresa un formato de correo electrónico válido.")
    @Size(max = 150, message = "El correo no puede superar 150 caracteres.")
    private String correo;

    @AssertTrue(message = "Debes aceptar las políticas de protección de datos.")
    private boolean aceptoPoliticas;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public boolean isAceptoPoliticas() { return aceptoPoliticas; }
    public void setAceptoPoliticas(boolean aceptoPoliticas) { this.aceptoPoliticas = aceptoPoliticas; }
}
