package com.linksport.linksport_backend.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import com.linksport.linksport_backend.model.DistritoLima;
import com.linksport.linksport_backend.repository.VentaRepository;
import org.springframework.security.core.Authentication;

/**
 * Página de la pasarela de pagos. Requiere sesión iniciada (regla anyRequest().authenticated()).
 * El contenido del carrito vive en el navegador (localStorage) y se envía al pagar;
 * el servidor recalcula todo con los precios reales de la base de datos.
 */
@Controller
public class CheckoutController {
    private final VentaRepository ventas;

    public CheckoutController(VentaRepository ventas) { this.ventas = ventas; }

    @GetMapping("/checkout")
    public String checkout(Model model, Authentication autenticacion) {
        model.addAttribute("distritosLima", DistritoLima.values());
        model.addAttribute("primeraCompra", !ventas.clienteTieneCompraAprobada(autenticacion.getName()));
        return "checkout";
    }
}
