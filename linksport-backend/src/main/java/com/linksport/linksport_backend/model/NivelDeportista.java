package com.linksport.linksport_backend.model;

public enum NivelDeportista {
    PRINCIPIANTE("Principiante"), INTERMEDIO("Intermedio"), AVANZADO("Experimentado");

    private final String etiqueta;

    NivelDeportista(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
