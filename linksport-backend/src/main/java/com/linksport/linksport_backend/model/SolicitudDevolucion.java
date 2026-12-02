package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_devolucion")
public class SolicitudDevolucion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "detalle_venta_id", nullable = false)
    private DetalleVenta detalle;
    @Column(nullable = false) private int cantidad;
    @Column(nullable = false, length = 500) private String motivo;
    @Column(nullable = false, length = 24) private String tipo = "DEVOLUCION";
    @Column(nullable = false, length = 32) private String estado = "PENDIENTE";
    @Column(name = "importe_reembolso", nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) not null default 0") private java.math.BigDecimal importeReembolso = java.math.BigDecimal.ZERO;
    @Column(name = "inspeccionado_por", length = 150) private String inspeccionadoPor;
    @Column(name = "condicion_venta", length = 24) private String condicionVenta;
    @Column(name = "fecha_solicitud", nullable = false) private LocalDateTime fechaSolicitud = LocalDateTime.now();
    public Long getId() { return id; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public DetalleVenta getDetalle() { return detalle; }
    public void setDetalle(DetalleVenta detalle) { this.detalle = detalle; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public java.math.BigDecimal getImporteReembolso() { return importeReembolso; }
    public void setImporteReembolso(java.math.BigDecimal importeReembolso) { this.importeReembolso = importeReembolso; }
    public String getInspeccionadoPor() { return inspeccionadoPor; }
    public void setInspeccionadoPor(String inspeccionadoPor) { this.inspeccionadoPor = inspeccionadoPor; }
    public String getCondicionVenta() { return condicionVenta; }
    public void setCondicionVenta(String condicionVenta) { this.condicionVenta = condicionVenta; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
}
