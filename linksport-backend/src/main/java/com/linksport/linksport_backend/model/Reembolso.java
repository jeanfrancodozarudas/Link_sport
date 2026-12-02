package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "reembolsos")
public class Reembolso {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "venta_id", nullable = false) private Venta venta;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "devolucion_id") private SolicitudDevolucion devolucion;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal monto;
    @Column(name = "referencia_pago_original", length = 30) private String referenciaPagoOriginal;
    @Column(name = "referencia_reembolso", nullable = false, length = 30, unique = true) private String referenciaReembolso;
    @Column(nullable = false, length = 150) private String autorizadoPor;
    @Column(nullable = false) private LocalDateTime fecha = LocalDateTime.now();
    public Reembolso() {}
    public Reembolso(Venta venta, SolicitudDevolucion devolucion, BigDecimal monto, String autorizadoPor) {
        this.venta=venta; this.devolucion=devolucion; this.monto=monto;
        this.referenciaPagoOriginal=venta.getReferenciaPago(); this.autorizadoPor=autorizadoPor;
        this.referenciaReembolso="REF-"+java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }
    public Long getId(){return id;} public Venta getVenta(){return venta;} public SolicitudDevolucion getDevolucion(){return devolucion;}
    public BigDecimal getMonto(){return monto;} public String getReferenciaPagoOriginal(){return referenciaPagoOriginal;}
    public String getReferenciaReembolso(){return referenciaReembolso;} public String getAutorizadoPor(){return autorizadoPor;} public LocalDateTime getFecha(){return fecha;}
}
