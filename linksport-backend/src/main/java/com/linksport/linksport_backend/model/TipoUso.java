package com.linksport.linksport_backend.model;

public enum TipoUso {
    ENTRENAMIENTO("Entrenamiento"), CASUAL("Deportivo casual");

    private final String etiqueta;

    TipoUso(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
