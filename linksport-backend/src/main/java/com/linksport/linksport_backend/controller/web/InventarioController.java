package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/inventario")
public class InventarioController {
    private final ProductoService productos;
    public InventarioController(ProductoService productos) { this.productos=productos; }

    @GetMapping
    public String inventario(Model model) {
        model.addAttribute("productos", productos.listar());
        return "admin/inventario";
    }

    @PostMapping("/{varianteId}")
    public String ajustar(@PathVariable Long varianteId, @RequestParam int stock, @RequestParam String motivo,
            RedirectAttributes flash) {
        try { productos.ajustarStockVariante(varianteId, stock, motivo); flash.addFlashAttribute("mensajeExito", "Inventario actualizado y auditado."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/inventario";
    }
}
