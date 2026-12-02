package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.service.UsuarioService;
import com.linksport.linksport_backend.service.AvisoStockService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
public class PerfilController {

    private final UsuarioService usuarioService;
    private final AvisoStockService avisoStockService;

    public PerfilController(UsuarioService usuarioService, AvisoStockService avisoStockService) {
        this.usuarioService = usuarioService;
        this.avisoStockService = avisoStockService;
    }

    @GetMapping("/mi-perfil")
    public String perfil(Authentication autenticacion, Model model) {
        model.addAttribute("deportes", Deporte.values());
        model.addAttribute("deportesSeleccionados", usuarioService.obtenerDeportesPractica(autenticacion.getName()));
        model.addAttribute("avisosStock", avisoStockService.notificacionesDe(autenticacion.getName()));
        return "auth/perfil";
    }

    @PostMapping("/mi-perfil/deportes")
    public String guardarDeportes(Authentication autenticacion,
            @RequestParam(required = false) Set<Deporte> deportesPractica, RedirectAttributes flash) {
        usuarioService.actualizarDeportesPractica(autenticacion.getName(), deportesPractica);
        flash.addFlashAttribute("mensajeExito", "Tus deportes y recomendaciones se actualizaron.");
        return "redirect:/mi-perfil";
    }
}
