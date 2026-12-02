package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_productos")
public class AuditoriaProducto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "producto_id", nullable = false) private Long productoId;
    @Column(name = "producto_nombre", nullable = false, length = 100) private String productoNombre;
    @Column(nullable = false, length = 20) private String campo;
    @Column(name = "valor_anterior", length = 100) private String valorAnterior;
    @Column(name = "valor_nuevo", length = 100) private String valorNuevo;
    @Column(length = 250) private String motivo;
    @Column(nullable = false, length = 150) private String actor;
    @Column(nullable = false) private LocalDateTime fecha = LocalDateTime.now();
    public AuditoriaProducto() {}
    public AuditoriaProducto(Long productoId, String productoNombre, String campo, String valorAnterior, String valorNuevo, String actor) {
        this.productoId=productoId; this.productoNombre=productoNombre; this.campo=campo;
        this.valorAnterior=valorAnterior; this.valorNuevo=valorNuevo; this.actor=actor;
    }
    public AuditoriaProducto(Long productoId, String productoNombre, String campo, String valorAnterior, String valorNuevo, String actor, String motivo) {
        this(productoId, productoNombre, campo, valorAnterior, valorNuevo, actor); this.motivo=motivo;
    }
    public Long getId(){return id;} public Long getProductoId(){return productoId;} public String getProductoNombre(){return productoNombre;}
    public String getCampo(){return campo;} public String getValorAnterior(){return valorAnterior;} public String getValorNuevo(){return valorNuevo;}
    public String getMotivo(){return motivo;}
    public String getActor(){return actor;} public LocalDateTime getFecha(){return fecha;}
}
