package com.linksport.linksport_backend.controller.api;

import com.linksport.linksport_backend.dto.PedidoRequest;
import com.linksport.linksport_backend.dto.VentaResponse;
import com.linksport.linksport_backend.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lo llama la página /checkout con fetch() para pagar con la pasarela.
 * Ojo: pertenece a la cadena WEB (sesión + token CSRF en la cabecera), NO a /api/** (JWT).
 */
@RestController
@RequestMapping("/pedidos")
public class PedidoCheckoutController {

    private final VentaService ventaService;

    public PedidoCheckoutController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @PostMapping("/pagar")
    @ResponseStatus(HttpStatus.CREATED)
    public VentaResponse pagar(@Valid @RequestBody PedidoRequest pedido, Authentication autenticacion) {
        return ventaService.registrar(autenticacion.getName(), pedido);
    }
}
