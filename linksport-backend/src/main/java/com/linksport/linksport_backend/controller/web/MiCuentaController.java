package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.repository.UsuarioRepository;
import com.linksport.linksport_backend.repository.VentaRepository;
import com.linksport.linksport_backend.service.AvisoStockService;
import com.linksport.linksport_backend.service.UsuarioService;
import com.linksport.linksport_backend.service.VentaService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MiCuentaController {
    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;
    private final AvisoStockService avisos;
    private final VentaService ventas;
    private final VentaRepository pedidosRepo;

    public MiCuentaController(UsuarioRepository usuarios, UsuarioService usuarioService,
            AvisoStockService avisos, VentaService ventas, VentaRepository pedidosRepo) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.avisos = avisos;
        this.ventas = ventas;
        this.pedidosRepo = pedidosRepo;
    }

    @GetMapping("/mi-cuenta")
    public String cuenta(Authentication auth, Model model) {
        var cliente = usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
        model.addAttribute("cliente", cliente);
        model.addAttribute("deportesSeleccionados", usuarioService.obtenerDeportesPractica(auth.getName()));
        model.addAttribute("avisosStock", avisos.notificacionesDe(auth.getName()));
        model.addAttribute("pedidos", ventas.listarDe(auth.getName()));
        model.addAttribute("primeraCompra", !pedidosRepo.clienteTieneCompraAprobada(auth.getName()));
        return "auth/cuenta";
    }
}
