package com.linksport.linksport_backend.dto;

import com.linksport.linksport_backend.model.Venta;
import com.linksport.linksport_backend.model.TipoEntrega;
import com.linksport.linksport_backend.model.DistritoLima;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record VentaResponse(Long id, LocalDateTime fecha, String cliente, String correo, BigDecimal subtotal,
        BigDecimal descuento, BigDecimal total, String metodoPago, String detallePago, String referenciaPago,
        boolean pedidoEquipo, String nombreEquipo, Integer participantesEquipo, String estado,
        String estadoPago, LocalDateTime reservaHasta, String codigoRecojo,
        TipoEntrega tipoEntrega, String distritoEntrega, String direccionEntrega, BigDecimal costoEnvio, List<Linea> lineas) {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public record Linea(Long detalleId, Long productoId, String producto, int cantidad, BigDecimal precioUnitario,
            BigDecimal costoUnitario, BigDecimal subtotal, String nombrePersonalizado, Integer numeroPersonalizado, String talla, String color) {
    }

    public static VentaResponse de(Venta v) {
        List<Linea> lineas = v.getDetalles().stream()
                .map(d -> new Linea(d.getId(), d.getProducto().getId(), d.getProducto().getNombre(), d.getCantidad(),
                        d.getPrecioUnitario(), d.getCostoUnitario(),
                        d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())),
                        d.getNombrePersonalizado(), d.getNumeroPersonalizado(), d.getTallaVendida(), d.getColorVendido()))
                .toList();
        // Ventas antiguas (sin pasarela) pueden tener estos campos en null
        BigDecimal subtotal = v.getSubtotal() != null ? v.getSubtotal() : v.getTotalPagar();
        BigDecimal descuento = v.getDescuento() != null ? v.getDescuento() : BigDecimal.ZERO;
        String metodo = v.getMetodoPago() != null ? v.getMetodoPago().getEtiqueta() : "—";
        return new VentaResponse(v.getId(), v.getFechaCompra(), v.getUsuario().getNombre(),
                v.getUsuario().getCorreo(), subtotal, descuento, v.getTotalPagar(), metodo,
                v.getDetallePago(), v.getReferenciaPago(), v.isPedidoEquipo(), v.getNombreEquipo(),
                v.getParticipantesEquipo(), v.getEstado() == null ? "PENDIENTE_DESPACHO" : v.getEstado().name(),
                v.getEstadoPago().name(), v.getReservaHasta(), v.getCodigoRecojo(),
                v.getTipoEntrega() == null ? TipoEntrega.RECOJO_TIENDA : v.getTipoEntrega(),
                v.getDistritoEntrega() == null ? null : v.getDistritoEntrega().getEtiqueta(), v.getDireccionEntrega(),
                v.getCostoEnvio() == null ? BigDecimal.ZERO : v.getCostoEnvio(), lineas);
    }

    public String fechaTexto() {
        return fecha.format(FORMATO);
    }
}
