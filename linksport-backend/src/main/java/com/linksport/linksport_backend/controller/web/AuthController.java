package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.dto.RegistroForm;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.service.UsuarioService;
import com.linksport.linksport_backend.model.Deporte;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.Objects;

/**
 * Pantallas de acceso. El POST /login lo procesa Spring Security (formLogin),
 * por eso aquí solo se muestra la vista.
 */
@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String registroForm(Model model) {
        model.addAttribute("registroForm", new RegistroForm());
        model.addAttribute("deportes", Deporte.values());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroForm") RegistroForm form, BindingResult result, Model model) {

        if (!result.hasFieldErrors("confirmarPassword") && !result.hasFieldErrors("password")
                && !Objects.equals(form.getPassword(), form.getConfirmarPassword())) {
            result.rejectValue("confirmarPassword", "noCoincide", "Las contraseñas no coinciden.");
        }

        if (!result.hasErrors()) {
            try {
                usuarioService.registrar(form.getNombre(), form.getCorreo(), form.getPassword(), form.getDeportesPractica());
                return "redirect:/login?registrado";
            } catch (ReglaNegocioException e) {
                result.rejectValue("correo", "duplicado", e.getMessage());
            }
        }
        model.addAttribute("deportes", Deporte.values());
        return "auth/registro";
    }

    @GetMapping("/acceso-denegado")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesoDenegado() {
        return "error/403";
    }
}
