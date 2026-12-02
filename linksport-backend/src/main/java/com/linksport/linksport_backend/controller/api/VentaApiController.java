package com.linksport.linksport_backend.controller.api;

import com.linksport.linksport_backend.dto.PedidoRequest;
import com.linksport.linksport_backend.dto.VentaResponse;
import com.linksport.linksport_backend.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Ventas vía API (JWT). Cada usuario compra y consulta solo lo suyo; el ADMIN ve todas. */
@RestController
@RequestMapping("/api/ventas")
public class VentaApiController {

    private final VentaService ventaService;

    public VentaApiController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VentaResponse comprar(@Valid @RequestBody PedidoRequest pedido, Authentication autenticacion) {
        return ventaService.registrar(autenticacion.getName(), pedido);
    }

    @GetMapping("/mias")
    public List<VentaResponse> misVentas(Authentication autenticacion) {
        return ventaService.listarDe(autenticacion.getName());
    }

    @GetMapping
    public List<VentaResponse> todas() {
        return ventaService.listarTodas();
    }
}
