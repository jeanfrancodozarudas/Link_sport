package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/productos")
public class ProductoWebController {
    private final ProductoService productoService;

    public ProductoWebController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        var producto = productoService.obtener(id);
        model.addAttribute("producto", producto);
        model.addAttribute("relacionados", productoService.relacionados(id));
        return "producto-detalle";
    }
}
