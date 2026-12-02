package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.service.VentaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.linksport.linksport_backend.model.EstadoPedido;

/**
 * Dos vistas con la MISMA plantilla (ventas/lista):
 *  - /admin/ventas : el ADMIN ve todas las ventas.
 *  - /mis-pedidos  : cualquier usuario autenticado ve SOLO sus pedidos.
 */
@Controller
public class VentaWebController {

    private final VentaService ventaService;

    public VentaWebController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping("/admin/ventas")
    public String todas(Model model, Authentication auth) {
        model.addAttribute("titulo", "Ventas registradas");
        model.addAttribute("ventas", ventaService.listarTodas());
        model.addAttribute("verCliente", true);
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("esAdmin", admin);
        model.addAttribute("esPersonal", admin || auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR")));
        model.addAttribute("devoluciones", ventaService.devolucionesPendientes());
        return "ventas/lista";
    }

    @GetMapping("/mis-pedidos")
    public String misPedidos(Authentication autenticacion, Model model) {
        model.addAttribute("titulo", "Mis pedidos");
        model.addAttribute("ventas", ventaService.listarDe(autenticacion.getName()));
        model.addAttribute("verCliente", false);
        model.addAttribute("esAdmin", false);
        model.addAttribute("esPersonal", false);
        return "ventas/lista";
    }

    @PostMapping("/pedidos/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try { ventaService.cancelar(id, auth.getName()); flash.addFlashAttribute("mensajeExito", "Solicitud de cancelación registrada."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/mis-pedidos";
    }

    @PostMapping("/pedidos/{id}/devoluciones")
    public String solicitarDevolucion(@PathVariable Long id, @RequestParam Long detalleId,
            @RequestParam int cantidad, @RequestParam String motivo, @RequestParam(defaultValue = "DEVOLUCION") String tipo,
            Authentication auth, RedirectAttributes flash) {
        try { ventaService.solicitarDevolucion(id, detalleId, cantidad, motivo, tipo, auth.getName()); flash.addFlashAttribute("mensajeExito", "Solicitud registrada para revisi?n."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/mis-pedidos";
    }

    @PostMapping("/admin/devoluciones/{id}/inspeccion")
    public String inspeccionarDevolucion(@PathVariable Long id, @RequestParam boolean condicionesDeVenta,
            Authentication auth, RedirectAttributes flash) {
        try { ventaService.inspeccionarDevolucion(id, condicionesDeVenta, auth.getName()); flash.addFlashAttribute("mensajeExito", "Inspecci?n registrada para revisi?n del administrador."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }

    @PostMapping("/admin/ventas/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam EstadoPedido estado, RedirectAttributes flash) {
        try { ventaService.cambiarEstado(id, estado); flash.addFlashAttribute("mensajeExito", "Estado del pedido actualizado."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }

    @PostMapping("/admin/ventas/{id}/pago")
    public String confirmarPago(@PathVariable Long id, RedirectAttributes flash) {
        try { ventaService.confirmarPagoTransferencia(id); flash.addFlashAttribute("mensajeExito", "Pago conciliado y stock confirmado."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }

    @PostMapping("/admin/ventas/{id}/recojo")
    public String confirmarRecojo(@PathVariable Long id, @RequestParam String codigo,
            Authentication auth, RedirectAttributes flash) {
        try { ventaService.confirmarRecojo(id, codigo, auth.getName()); flash.addFlashAttribute("mensajeExito", "Recojo confirmado."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }

    @PostMapping("/admin/ventas/{id}/cancelacion")
    public String resolverCancelacion(@PathVariable Long id, @RequestParam boolean aprobar,
            Authentication auth, RedirectAttributes flash) {
        try { ventaService.resolverCancelacion(id, aprobar, auth.getName()); flash.addFlashAttribute("mensajeExito", "Solicitud de cancelación procesada."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }

    @PostMapping("/admin/devoluciones/{id}")
    public String resolverDevolucion(@PathVariable Long id, @RequestParam boolean aprobar, RedirectAttributes flash) {
        try { ventaService.resolverDevolucion(id, aprobar); flash.addFlashAttribute("mensajeExito", "Solicitud procesada."); }
        catch (RuntimeException e) { flash.addFlashAttribute("mensajeError", e.getMessage()); }
        return "redirect:/admin/ventas";
    }
}
