package com.linksport.linksport_backend.model;

import java.math.BigDecimal;

/** Tarifas ficticias para la demostración de entregas dentro de Lima Metropolitana. */
public enum DistritoLima {
    ANCON("Ancón",15), ATE("Ate",13), BARRANCO("Barranco",9), BRENA("Breña",8), CARABAYLLO("Carabayllo",15),
    CHACLACAYO("Chaclacayo",15), CHORRILLOS("Chorrillos",12), CIENEGUILLA("Cieneguilla",15), COMAS("Comas",14),
    EL_AGUSTINO("El Agustino",10), INDEPENDENCIA("Independencia",12), JESUS_MARIA("Jesús María",8),
    LA_MOLINA("La Molina",12), LA_VICTORIA("La Victoria",9), LINCE("Lince",8), LOS_OLIVOS("Los Olivos",13),
    LURIGANCHO("Lurigancho-Chosica",16), LURIN("Lurín",16), MAGDALENA("Magdalena del Mar",9),
    MIRAFLORES("Miraflores",9), PACHACAMAC("Pachacámac",16), PUCUSANA("Pucusana",18), PUEBLO_LIBRE("Pueblo Libre",9),
    PUENTE_PIEDRA("Puente Piedra",15), PUNTA_HERMOSA("Punta Hermosa",18), PUNTA_NEGRA("Punta Negra",18),
    RIMAC("Rímac",9), SAN_BARTOLO("San Bartolo",20), SAN_BORJA("San Borja",9), SAN_ISIDRO("San Isidro",8),
    SAN_JUAN_DE_LURIGANCHO("San Juan de Lurigancho",13), SAN_JUAN_DE_MIRAFLORES("San Juan de Miraflores",12),
    SAN_LUIS("San Luis",9), SAN_MARTIN_DE_PORRES("San Martín de Porres",12), SAN_MIGUEL("San Miguel",9),
    SANTA_ANITA("Santa Anita",11), SANTA_MARIA_DEL_MAR("Santa María del Mar",20), SANTA_ROSA("Santa Rosa",17),
    SANTIAGO_DE_SURCO("Santiago de Surco",10), SURQUILLO("Surquillo",8), VILLA_EL_SALVADOR("Villa El Salvador",13),
    VILLA_MARIA_DEL_TRIUNFO("Villa María del Triunfo",13), CERCADO_DE_LIMA("Cercado de Lima",8);

    private final String etiqueta;
    private final int tarifa;
    DistritoLima(String etiqueta, int tarifa) { this.etiqueta=etiqueta; this.tarifa=tarifa; }
    public String getEtiqueta() { return etiqueta; }
    public BigDecimal getTarifa() { return BigDecimal.valueOf(tarifa); }
}
