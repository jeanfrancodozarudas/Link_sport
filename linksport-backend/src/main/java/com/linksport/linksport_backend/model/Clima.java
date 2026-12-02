package com.linksport.linksport_backend.model;

public enum Clima {
    CALIDO("Cálido"), TEMPLADO("Templado"), FRIO("Frío"), LLUVIA("Lluvia");

    private final String etiqueta;

    Clima(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
