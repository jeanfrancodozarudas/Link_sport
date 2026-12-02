package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.dto.SuscripcionForm;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.service.SuscripcionService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Formulario de suscripción de la portada (público) y listado para el ADMIN.
 * Patrón Post-Redirect-Get: si hay errores se devuelven con flash attributes a la portada.
 */
@Controller
public class SuscripcionController {

    private final SuscripcionService suscripcionService;

    public SuscripcionController(SuscripcionService suscripcionService) {
        this.suscripcionService = suscripcionService;
    }

    @PostMapping("/suscripcion")
    public String suscribir(@Valid @ModelAttribute("suscripcionForm") SuscripcionForm form,
            BindingResult result, RedirectAttributes flash) {

        if (!result.hasErrors()) {
            try {
                suscripcionService.suscribir(form);
                flash.addFlashAttribute("mensajeSuscripcion", "¡Suscripción exitosa! Pronto recibirás tus promociones.");
                return "redirect:/#suscripcion";
            } catch (ReglaNegocioException e) {
                result.rejectValue("correo", "duplicado", e.getMessage());
            }
        }
        flash.addFlashAttribute("org.springframework.validation.BindingResult.suscripcionForm", result);
        flash.addFlashAttribute("suscripcionForm", form);
        return "redirect:/#suscripcion";
    }

    /** Solo ADMIN (ver regla en SecurityConfig). */
    @GetMapping("/admin/suscripciones")
    public String listar(Model model) {
        model.addAttribute("suscripciones", suscripcionService.listar());
        return "admin/suscripciones/lista";
    }
}
