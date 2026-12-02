package com.linksport.linksport_backend.dto;

import com.linksport.linksport_backend.model.Deporte;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulario web de registro (Thymeleaf). Es una clase con getters/setters para usar th:field. */
public class RegistroForm {

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres.")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "Ingrese un correo con formato válido.")
    @Size(max = 150, message = "El correo no puede superar 150 caracteres.")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria.")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "La contraseña debe incluir letras y números.")
    private String password;

    @NotBlank(message = "Debe confirmar la contraseña.")
    private String confirmarPassword;

    private Set<Deporte> deportesPractica = new LinkedHashSet<>();

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }
    public Set<Deporte> getDeportesPractica() { return deportesPractica; }
    public void setDeportesPractica(Set<Deporte> deportesPractica) {
        this.deportesPractica = deportesPractica == null ? new LinkedHashSet<>() : deportesPractica;
    }
}
