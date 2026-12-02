package com.linksport.linksport_backend.model;

public enum ActividadRecomendada {
    CARRERA("Carrera"), ENTRENAMIENTO_FUERZA("Entrenamiento de fuerza"), FUTBOL("Fútbol"),
    CICLISMO("Ciclismo"), YOGA_ESTIRAMIENTO("Yoga y estiramiento"), USO_DIARIO("Uso diario"),
    VOLEIBOL("Vóley"), BASQUET("Básquet"), RUGBY("Rugby"), ATLETISMO("Atletismo"),
    FUTBOL_AMERICANO("Fútbol americano");

    private final String etiqueta;

    ActividadRecomendada(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
