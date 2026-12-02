package com.linksport.linksport_backend.model;

public enum Ajuste {
    HOLGADO("Holgado"), REGULAR("Regular"), COMPRESIVO("Compresivo");

    private final String etiqueta;

    Ajuste(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
