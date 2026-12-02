package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.Rol;
import com.linksport.linksport_backend.service.UsuarioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestión de usuarios (solo ADMIN). Reemplaza al antiguo admin-usuarios.html huérfano. */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;

    public AdminUsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listar());
        model.addAttribute("roles", Rol.values());
        return "admin/usuarios/lista";
    }

    @PostMapping("/{id}/rol")
    public String cambiarRol(@PathVariable Long id, @RequestParam Rol rol, Authentication autenticacion,
            RedirectAttributes flash) {
        try {
            usuarioService.cambiarRol(id, rol, autenticacion.getName());
            flash.addFlashAttribute("mensajeExito", "Rol actualizado correctamente.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/estado")
    public String alternarEstado(@PathVariable Long id, Authentication autenticacion, RedirectAttributes flash) {
        try {
            usuarioService.alternarActivo(id, autenticacion.getName());
            flash.addFlashAttribute("mensajeExito", "Estado de la cuenta actualizado.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
