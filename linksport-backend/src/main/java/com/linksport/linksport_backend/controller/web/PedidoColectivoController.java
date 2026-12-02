package com.linksport.linksport_backend.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PedidoColectivoController {
    @GetMapping("/equipos")
    public String equipos() { return "equipos"; }
}
