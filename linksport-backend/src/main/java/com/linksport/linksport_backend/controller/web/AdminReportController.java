package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.dto.VentaResponse;
import com.linksport.linksport_backend.service.ProductoService;
import com.linksport.linksport_backend.service.VentaService;
import com.linksport.linksport_backend.repository.ReembolsoRepository;
import com.linksport.linksport_backend.repository.SolicitudDevolucionRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/reportes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {
    private final ProductoService productos;
    private final VentaService ventas;
    private final ReembolsoRepository reembolsos;
    private final SolicitudDevolucionRepository devoluciones;
    public AdminReportController(ProductoService productos, VentaService ventas,
            ReembolsoRepository reembolsos, SolicitudDevolucionRepository devoluciones) {
        this.productos=productos; this.ventas=ventas; this.reembolsos=reembolsos; this.devoluciones=devoluciones;
    }

    @GetMapping
    public String reportes(Model model) {
        var catalogo = productos.listar();
        var pedidos = ventas.listarTodas().stream()
                .filter(v -> List.of("APROBADO", "REEMBOLSO_PARCIAL", "REEMBOLSADO").contains(v.estadoPago())).toList();
        BigDecimal valorInventario = catalogo.stream().map(p -> p.precio().multiply(BigDecimal.valueOf(p.stock())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var bajoStock = catalogo.stream().filter(p -> p.stock() <= 5).toList();
        var vendidos = new HashMap<Long, Integer>();
        var tallas = new TreeMap<String, Integer>(); var colores = new TreeMap<String, Integer>();
        var clientes = new HashMap<String, Integer>(); var meses = new TreeMap<String, BigDecimal>();
        BigDecimal margen = BigDecimal.ZERO; boolean costosCompletos = true;
        BigDecimal ventasBrutas = BigDecimal.ZERO, descuentos = BigDecimal.ZERO;
        for (VentaResponse v : pedidos) {
            if ("CANCELADO".equals(v.estado())) continue;
            clientes.merge(v.correo(), 1, Integer::sum);
            ventasBrutas = ventasBrutas.add(v.subtotal());
            descuentos = descuentos.add(v.descuento());
            String mes = YearMonth.from(v.fecha()).toString(); meses.merge(mes, v.total(), BigDecimal::add);
            BigDecimal margenPedido = BigDecimal.ZERO;
            BigDecimal ventasConCostoConocido = BigDecimal.ZERO;
            for (VentaResponse.Linea l : v.lineas()) {
                vendidos.merge(l.productoId(), l.cantidad(), Integer::sum);
                if (l.talla() != null) tallas.merge(l.talla(), l.cantidad(), Integer::sum);
                if (l.color() != null) colores.merge(l.color(), l.cantidad(), Integer::sum);
                if (l.costoUnitario() == null) costosCompletos = false;
                else {
                    ventasConCostoConocido = ventasConCostoConocido.add(l.subtotal());
                    margenPedido = margenPedido.add(l.subtotal()
                            .subtract(l.costoUnitario().multiply(BigDecimal.valueOf(l.cantidad()))));
                }
            }
            if (v.subtotal().signum() > 0 && v.descuento().signum() > 0) {
                BigDecimal descuentoAsignado = v.descuento().multiply(ventasConCostoConocido)
                        .divide(v.subtotal(), 2, RoundingMode.HALF_UP);
                margenPedido = margenPedido.subtract(descuentoAsignado);
            }
            margen = margen.add(margenPedido);
        }
        BigDecimal montoReembolsado = reembolsos.montoTotal();
        reembolsos.findAll().forEach(r -> meses.merge(YearMonth.from(r.getFecha()).toString(), r.getMonto().negate(), BigDecimal::add));
        BigDecimal ingresosNetos = pedidos.stream().filter(v -> !"CANCELADO".equals(v.estado()))
                .map(VentaResponse::total).reduce(BigDecimal.ZERO, BigDecimal::add).subtract(montoReembolsado).max(BigDecimal.ZERO);
        margen = margen.add(devoluciones.costoDevolucionesAprobadas()).subtract(montoReembolsado);
        var bajaRotacion = catalogo.stream().filter(p -> vendidos.getOrDefault(p.id(), 0) < 2).toList();
        model.addAttribute("productos", catalogo); model.addAttribute("bajoStock", bajoStock);
        model.addAttribute("bajaRotacion", bajaRotacion); model.addAttribute("valorInventario", valorInventario);
        model.addAttribute("totalVentas", pedidos.size()); model.addAttribute("clientesRecurrentes", clientes.values().stream().filter(n -> n > 1).count());
        model.addAttribute("tallas", tallas); model.addAttribute("colores", colores); model.addAttribute("meses", meses);
        model.addAttribute("margen", margen); model.addAttribute("costosCompletos", costosCompletos);
        model.addAttribute("ventasBrutas", ventasBrutas); model.addAttribute("descuentos", descuentos);
        model.addAttribute("montoReembolsado", montoReembolsado); model.addAttribute("ingresosNetos", ingresosNetos);
        return "admin/reportes";
    }

    @GetMapping("/auditoria")
    public String auditoria(Model model) { model.addAttribute("cambios", productos.listarAuditoria()); return "admin/auditoria"; }
}
