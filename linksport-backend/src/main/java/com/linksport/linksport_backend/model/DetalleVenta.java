package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "detalles_ventas")
public class DetalleVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "descuento_unitario", nullable = false, precision = 10, scale = 2, columnDefinition = "numeric(10,2) not null default 0")
    private BigDecimal descuentoUnitario = BigDecimal.ZERO;

    @Column(name = "nombre_personalizado", length = 16)
    private String nombrePersonalizado;

    @Column(name = "numero_personalizado")
    private Integer numeroPersonalizado;

    @Column(name = "talla_vendida", length = 12)
    private String tallaVendida;

    @Column(name = "color_vendido", length = 40)
    private String colorVendido;

    @Column(name = "costo_unitario", precision = 10, scale = 2)
    private BigDecimal costoUnitario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variante_id")
    private VarianteProducto variante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    public DetalleVenta() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
    public BigDecimal getDescuentoUnitario() { return descuentoUnitario == null ? BigDecimal.ZERO : descuentoUnitario; }
    public void setDescuentoUnitario(BigDecimal descuentoUnitario) { this.descuentoUnitario = descuentoUnitario; }
    public String getNombrePersonalizado() { return nombrePersonalizado; }
    public void setNombrePersonalizado(String nombrePersonalizado) { this.nombrePersonalizado = nombrePersonalizado; }
    public Integer getNumeroPersonalizado() { return numeroPersonalizado; }
    public void setNumeroPersonalizado(Integer numeroPersonalizado) { this.numeroPersonalizado = numeroPersonalizado; }
    public String getTallaVendida() { return tallaVendida; }
    public void setTallaVendida(String tallaVendida) { this.tallaVendida = tallaVendida; }
    public String getColorVendido() { return colorVendido; }
    public void setColorVendido(String colorVendido) { this.colorVendido = colorVendido; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(BigDecimal costoUnitario) { this.costoUnitario = costoUnitario; }
    public VarianteProducto getVariante() { return variante; }
    public void setVariante(VarianteProducto variante) { this.variante = variante; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
}
