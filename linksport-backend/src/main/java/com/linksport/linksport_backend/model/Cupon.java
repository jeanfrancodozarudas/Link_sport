package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cupones")
public class Cupon {
    @Id @Column(length = 32) private String codigo;
    @Column(nullable = false) private int porcentaje;
    @Column(name = "compra_minima", nullable = false, precision = 10, scale = 2) private BigDecimal compraMinima = BigDecimal.ZERO;
    @Column(name = "maximo_usos", nullable = false) private int maximoUsos;
    @Column(nullable = false) private int usos;
    @Column(nullable = false) private boolean activo = true;
    @Column(name = "fecha_inicio") private LocalDate fechaInicio;
    @Column(name = "fecha_fin") private LocalDate fechaFin;
    public Cupon() {}
    public Cupon(String codigo, int porcentaje, BigDecimal compraMinima, int maximoUsos) {
        this.codigo=codigo; this.porcentaje=porcentaje; this.compraMinima=compraMinima; this.maximoUsos=maximoUsos;
    }
    public Cupon(String codigo, int porcentaje, BigDecimal compraMinima, int maximoUsos, LocalDate fechaInicio, LocalDate fechaFin) {
        this(codigo, porcentaje, compraMinima, maximoUsos); this.fechaInicio=fechaInicio; this.fechaFin=fechaFin;
    }
    public String getCodigo(){return codigo;} public int getPorcentaje(){return porcentaje;} public BigDecimal getCompraMinima(){return compraMinima;}
    public int getMaximoUsos(){return maximoUsos;} public int getUsos(){return usos;} public void setUsos(int usos){this.usos=usos;}
    public boolean isActivo(){return activo;} public void setActivo(boolean activo){this.activo=activo;}
    public LocalDate getFechaInicio(){return fechaInicio;} public LocalDate getFechaFin(){return fechaFin;}
    public void setFechaInicio(LocalDate fechaInicio){this.fechaInicio=fechaInicio;} public void setFechaFin(LocalDate fechaFin){this.fechaFin=fechaFin;}
    public boolean estaVigente(LocalDate hoy){return activo && (fechaInicio == null || !hoy.isBefore(fechaInicio)) && (fechaFin == null || !hoy.isAfter(fechaFin));}
}
