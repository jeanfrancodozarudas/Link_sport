package com.linksport.linksport_backend.model;

public enum PublicoObjetivo {
    MUJER("Mujer"), HOMBRE("Hombre"), UNISEX("Unisex");

    private final String etiqueta;

    PublicoObjetivo(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
