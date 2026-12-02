package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Datos de sesión disponibles en TODAS las vistas Thymeleaf:
 * Así el menú muestra solo lo que cada rol puede usar (sin librerías extra).
 * Recuerde: ocultar un botón NO es seguridad; la seguridad real está en SecurityConfig.
 */
@ControllerAdvice(basePackages = "com.linksport.linksport_backend.controller.web")
public class GlobalWebAdvice {

    @ModelAttribute
    public void datosDeSesion(Model model) {
        agregarSesion(model);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(RecursoNoEncontradoException ex, Model model) {
        agregarSesion(model);
        model.addAttribute("detalle", ex.getMessage());
        return "error/404";
    }

    private void agregarSesion(Model model) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        boolean autenticado = a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);

        String rol = null;
        if (autenticado) {
            rol = a.getAuthorities().stream()
                    .map(x -> x.getAuthority())
                    .filter(x -> x.startsWith("ROLE_"))
                    .map(x -> x.substring(5))
                    .findFirst().orElse(null);
        }
        model.addAttribute("autenticado", autenticado);
        model.addAttribute("rolActual", rol);
        model.addAttribute("esAdmin", "ADMIN".equals(rol));
        model.addAttribute("esVendedor", "VENDEDOR".equals(rol));
        model.addAttribute("nombreUsuario", autenticado ? a.getName() : null);
    }
}
