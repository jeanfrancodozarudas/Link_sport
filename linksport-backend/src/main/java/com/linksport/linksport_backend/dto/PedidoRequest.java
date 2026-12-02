package com.linksport.linksport_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import com.linksport.linksport_backend.model.TipoEntrega;
import com.linksport.linksport_backend.model.DistritoLima;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.util.List;

/**
 * Pedido + pago enviados desde el checkout. SOLO viaja id y cantidad de cada producto:
 * precios, descuento y total los calcula siempre el servidor.
 */
public record PedidoRequest(
        @NotEmpty(message = "El pedido debe tener al menos un producto.")
        @Valid
        List<ItemPedido> items,

        @NotNull(message = "Los datos de pago son obligatorios.")
        @Valid
        PagoRequest pago,

        boolean pedidoEquipo,

        @Size(max = 80, message = "El nombre del equipo no puede superar 80 caracteres.")
        String nombreEquipo,

        @Min(value = 2, message = "Un pedido de equipo debe incluir al menos 2 integrantes.")
        @Max(value = 100, message = "El pedido de equipo admite hasta 100 integrantes.")
        Integer participantesEquipo,

        @Size(max = 80) String claveIdempotencia,
        @Size(max = 32) String codigoCupon,
        TipoEntrega tipoEntrega,
        DistritoLima distrito,
        @Size(max = 200) String direccionEntrega) {

    public PedidoRequest(List<ItemPedido> items, PagoRequest pago, boolean pedidoEquipo, String nombreEquipo,
            Integer participantesEquipo) {
        this(items, pago, pedidoEquipo, nombreEquipo, participantesEquipo, null, null, TipoEntrega.RECOJO_TIENDA, null, null);
    }

    public PedidoRequest(List<ItemPedido> items, PagoRequest pago, boolean pedidoEquipo, String nombreEquipo,
            Integer participantesEquipo, String claveIdempotencia, String codigoCupon) {
        this(items, pago, pedidoEquipo, nombreEquipo, participantesEquipo, claveIdempotencia, codigoCupon,
                TipoEntrega.RECOJO_TIENDA, null, null);
    }

    public record ItemPedido(
            @NotNull(message = "El producto es obligatorio.")
            Long productoId,

            @NotNull(message = "La cantidad es obligatoria.")
            @Min(value = 1, message = "La cantidad mínima es 1.")
            @Max(value = 100, message = "La cantidad máxima por producto es 100.")
            Integer cantidad,

            @Size(max = 16, message = "El nombre personalizado admite hasta 16 caracteres.")
            @Pattern(regexp = "[\\p{L}\\p{N} .'-]{2,16}", message = "El nombre de camiseta contiene caracteres inválidos.")
            String nombrePersonalizado,

            @Min(value = 0, message = "El número debe estar entre 0 y 99.")
            @Max(value = 99, message = "El número debe estar entre 0 y 99.")
            Integer numeroPersonalizado,

            Long varianteId) {

        public ItemPedido(Long productoId, Integer cantidad, String nombrePersonalizado, Integer numeroPersonalizado) {
            this(productoId, cantidad, nombrePersonalizado, numeroPersonalizado, null);
        }
    }
}
