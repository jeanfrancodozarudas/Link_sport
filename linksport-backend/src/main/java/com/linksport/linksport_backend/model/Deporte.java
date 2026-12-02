package com.linksport.linksport_backend.model;

public enum Deporte {
    RUNNING("Running"), FUTBOL("Fútbol"), GIMNASIO("Gimnasio"), CICLISMO("Ciclismo"), YOGA("Yoga"),
    VOLEIBOL("Vóley"), BASQUET("Básquet"), RUGBY("Rugby"), ATLETISMO("Atletismo"),
    FUTBOL_AMERICANO("Fútbol americano"), ENTRENAMIENTO("Entrenamiento");

    private final String etiqueta;

    Deporte(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
