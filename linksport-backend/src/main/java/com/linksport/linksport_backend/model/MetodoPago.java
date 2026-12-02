package com.linksport.linksport_backend.model;

/** Métodos de pago aceptados por la pasarela. */
public enum MetodoPago {
    TARJETA_CREDITO("Tarjeta de crédito"),
    TARJETA_DEBITO("Tarjeta de débito"),
    YAPE("Yape"),
    PLIN("Plin"),
    PAYPAL("PayPal"),
    TRANSFERENCIA("Transferencia bancaria");

    private final String etiqueta;

    MetodoPago(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
