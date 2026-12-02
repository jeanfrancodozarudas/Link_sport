package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_compra", nullable = false)
    private LocalDateTime fechaCompra = LocalDateTime.now();

    /** Suma de los productos antes del descuento. */
    @Column(precision = 12, scale = 2)
    private BigDecimal subtotal;

    /** Descuento aplicado por iniciar sesión (monto en soles). */
    @Column(precision = 12, scale = 2)
    private BigDecimal descuento;

    /** Total efectivamente cobrado (subtotal - descuento). */
    @Column(name = "total_pagar", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPagar = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", length = 20)
    private MetodoPago metodoPago;

    /** Dato ENMASCARADO del medio de pago, ej. "Visa ****1111". Nunca se guarda el número completo ni el CVV. */
    @Column(name = "detalle_pago", length = 80)
    private String detallePago;

    @Column(name = "referencia_pago", length = 30, unique = true)
    private String referenciaPago;

    @Column(name = "pedido_equipo", nullable = true)
    private Boolean pedidoEquipo = false;

    @Column(name = "nombre_equipo", length = 80)
    private String nombreEquipo;

    @Column(name = "participantes_equipo")
    private Integer participantesEquipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pedido", length = 24)
    private EstadoPedido estado = EstadoPedido.PENDIENTE_DESPACHO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago", length = 24)
    private EstadoPago estadoPago = EstadoPago.APROBADO;

    @Column(name = "reserva_hasta")
    private LocalDateTime reservaHasta;

    @Column(name = "personalizacion_iniciada", nullable = false, columnDefinition = "boolean not null default false")
    private boolean personalizacionIniciada;

    @Column(name = "codigo_recojo", length = 12, unique = true)
    private String codigoRecojo;

    @Column(name = "fecha_entrega")
    private LocalDateTime fechaEntrega;

    @Column(name = "responsable_entrega", length = 150)
    private String responsableEntrega;

    @Column(name = "clave_idempotencia", unique = true, length = 80)
    private String claveIdempotencia;

    @Column(name = "codigo_cupon", length = 32)
    private String codigoCupon;

    @Enumerated(EnumType.STRING) @Column(name = "tipo_entrega", length = 20)
    private TipoEntrega tipoEntrega = TipoEntrega.RECOJO_TIENDA;
    @Enumerated(EnumType.STRING) @Column(name = "distrito_entrega", length = 32)
    private DistritoLima distritoEntrega;
    @Column(name = "direccion_entrega", length = 200)
    private String direccionEntrega;
    @Column(name = "costo_envio", precision = 8, scale = 2)
    private BigDecimal costoEnvio = BigDecimal.ZERO;

    @Column(name = "monto_reembolsado", precision = 12, scale = 2, nullable = false, columnDefinition = "numeric(12,2) not null default 0")
    private BigDecimal montoReembolsado = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_previo_cancelacion", length = 24)
    private EstadoPedido estadoPrevioCancelacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleVenta> detalles = new ArrayList<>();

    public Venta() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getFechaCompra() { return fechaCompra; }
    public void setFechaCompra(LocalDateTime fechaCompra) { this.fechaCompra = fechaCompra; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public BigDecimal getTotalPagar() { return totalPagar; }
    public void setTotalPagar(BigDecimal totalPagar) { this.totalPagar = totalPagar; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
    public String getDetallePago() { return detallePago; }
    public void setDetallePago(String detallePago) { this.detallePago = detallePago; }
    public String getReferenciaPago() { return referenciaPago; }
    public void setReferenciaPago(String referenciaPago) { this.referenciaPago = referenciaPago; }
    public boolean isPedidoEquipo() { return Boolean.TRUE.equals(pedidoEquipo); }
    public void setPedidoEquipo(boolean pedidoEquipo) { this.pedidoEquipo = pedidoEquipo; }
    public String getNombreEquipo() { return nombreEquipo; }
    public void setNombreEquipo(String nombreEquipo) { this.nombreEquipo = nombreEquipo; }
    public Integer getParticipantesEquipo() { return participantesEquipo; }
    public void setParticipantesEquipo(Integer participantesEquipo) { this.participantesEquipo = participantesEquipo; }
    public EstadoPedido getEstado() { return estado; }
    public void setEstado(EstadoPedido estado) { this.estado = estado; }
    public EstadoPago getEstadoPago() { return estadoPago == null ? EstadoPago.APROBADO : estadoPago; }
    public void setEstadoPago(EstadoPago estadoPago) { this.estadoPago = estadoPago; }
    public LocalDateTime getReservaHasta() { return reservaHasta; }
    public void setReservaHasta(LocalDateTime reservaHasta) { this.reservaHasta = reservaHasta; }
    public boolean isPersonalizacionIniciada() { return personalizacionIniciada; }
    public void setPersonalizacionIniciada(boolean iniciada) { this.personalizacionIniciada = iniciada; }
    public String getCodigoRecojo() { return codigoRecojo; }
    public void setCodigoRecojo(String codigoRecojo) { this.codigoRecojo = codigoRecojo; }
    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDateTime fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public String getResponsableEntrega() { return responsableEntrega; }
    public void setResponsableEntrega(String responsableEntrega) { this.responsableEntrega = responsableEntrega; }
    public String getClaveIdempotencia() { return claveIdempotencia; }
    public void setClaveIdempotencia(String claveIdempotencia) { this.claveIdempotencia = claveIdempotencia; }
    public String getCodigoCupon() { return codigoCupon; }
    public void setCodigoCupon(String codigoCupon) { this.codigoCupon = codigoCupon; }
    public TipoEntrega getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(TipoEntrega tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public DistritoLima getDistritoEntrega() { return distritoEntrega; }
    public void setDistritoEntrega(DistritoLima distritoEntrega) { this.distritoEntrega = distritoEntrega; }
    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String direccionEntrega) { this.direccionEntrega = direccionEntrega; }
    public BigDecimal getCostoEnvio() { return costoEnvio; }
    public void setCostoEnvio(BigDecimal costoEnvio) { this.costoEnvio = costoEnvio; }
    public BigDecimal getMontoReembolsado() { return montoReembolsado == null ? BigDecimal.ZERO : montoReembolsado; }
    public void setMontoReembolsado(BigDecimal montoReembolsado) { this.montoReembolsado = montoReembolsado; }
    public EstadoPedido getEstadoPrevioCancelacion() { return estadoPrevioCancelacion; }
    public void setEstadoPrevioCancelacion(EstadoPedido estadoPrevioCancelacion) { this.estadoPrevioCancelacion = estadoPrevioCancelacion; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public List<DetalleVenta> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleVenta> detalles) { this.detalles = detalles; }
}
