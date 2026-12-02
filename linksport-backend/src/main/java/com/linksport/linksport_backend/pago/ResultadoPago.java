package com.linksport.linksport_backend.pago;

/** Resultado de intentar cobrar. */
public record ResultadoPago(boolean aprobado, boolean pendiente, String referencia, String detalle, String mensaje) {

    public static ResultadoPago aprobado(String referencia, String detalle) {
        return new ResultadoPago(true, false, referencia, detalle, "Pago aprobado");
    }

    public static ResultadoPago rechazado(String mensaje) {
        return new ResultadoPago(false, false, null, null, mensaje);
    }

    public static ResultadoPago pendiente(String referencia, String detalle) {
        return new ResultadoPago(false, true, referencia, detalle, "Transferencia pendiente de conciliación");
    }
}
