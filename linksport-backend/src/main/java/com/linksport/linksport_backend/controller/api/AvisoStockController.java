package com.linksport.linksport_backend.controller.api;

import com.linksport.linksport_backend.service.AvisoStockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/avisos-stock")
public class AvisoStockController {
    public record Solicitud(@NotNull Long varianteId) { }
    public record Respuesta(String mensaje) { }

    private final AvisoStockService servicio;
    public AvisoStockController(AvisoStockService servicio) { this.servicio = servicio; }

    @PostMapping
    public Respuesta solicitar(@Valid @RequestBody Solicitud solicitud, Authentication autenticacion) {
        servicio.solicitar(autenticacion.getName(), solicitud.varianteId());
        return new Respuesta("Te avisaremos en tu perfil cuando vuelva esta talla y color.");
    }
}
