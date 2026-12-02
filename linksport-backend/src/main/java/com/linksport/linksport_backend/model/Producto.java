package com.linksport.linksport_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Producto del catálogo. El nombre es único DENTRO de una categoría
 * (misma regla de negocio que ya existía, ahora respaldada por la base de datos).
 */
@Entity
@Table(name = "productos", uniqueConstraints = @UniqueConstraint(name = "uk_producto_nombre_categoria", columnNames = {
        "nombre", "categoria_id" }))
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 40)
    private String marca;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "costo_adquisicion", precision = 10, scale = 2)
    private BigDecimal costoAdquisicion;

    @Column(name = "imagen_src", nullable = false, length = 300)
    private String imagenSrc;

    @Column(length = 1200)
    private String descripcion;

    @Column(length = 180)
    private String material;

    @Enumerated(EnumType.STRING)
    @Column(name = "publico_objetivo", length = 20)
    private PublicoObjetivo publicoObjetivo = PublicoObjetivo.UNISEX;

    @ElementCollection
    @CollectionTable(name = "producto_tallas", joinColumns = @JoinColumn(name = "producto_id"))
    @Column(name = "talla", length = 12)
    private Set<String> tallas = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "producto_colores", joinColumns = @JoinColumn(name = "producto_id"))
    @Column(name = "color", length = 40)
    private Set<String> colores = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "producto_imagenes", joinColumns = @JoinColumn(name = "producto_id"))
    @OrderColumn(name = "posicion")
    @Column(name = "imagen_src", nullable = false, length = 300)
    private List<String> imagenes = new ArrayList<>();

    @Column(name = "precio_anterior", precision = 10, scale = 2)
    private BigDecimal precioAnterior;

    @Column(name = "en_oferta")
    private Boolean enOferta = false;

    @Column(name = "novedad")
    private Boolean novedad = false;

    /** Unidades disponibles en inventario (antes "cantidad"). */
    @Column(nullable = false)
    private int stock;

    @Column(name = "activo")
    private Boolean activo = true;

    @Column(nullable = false)
    private boolean destacado = false;

    @ElementCollection
    @CollectionTable(name = "producto_deportes", joinColumns = @JoinColumn(name = "producto_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "deporte", nullable = false, length = 20)
    private Set<Deporte> deportes = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "producto_actividades", joinColumns = @JoinColumn(name = "producto_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "actividad", nullable = false, length = 30)
    private Set<ActividadRecomendada> actividadesRecomendadas = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_uso", length = 20)
    private TipoUso tipoUso = TipoUso.ENTRENAMIENTO;

    @Enumerated(EnumType.STRING)
    @Column(name = "ajuste", length = 20)
    private Ajuste ajuste = Ajuste.REGULAR;

    @ElementCollection
    @CollectionTable(name = "producto_climas", joinColumns = @JoinColumn(name = "producto_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "clima", nullable = false, length = 20)
    private Set<Clima> climas = new LinkedHashSet<>();

    @Column(nullable = true)
    private Boolean transpirable = false;

    @Column(nullable = true)
    private Boolean elastico = false;

    @Column(nullable = true)
    private Boolean compresivo = false;

    @Column(nullable = true)
    private Boolean impermeable = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_deportista", length = 20)
    private NivelDeportista nivelDeportista = NivelDeportista.INTERMEDIO;

    @Column(nullable = true)
    private Boolean personalizable = false;

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VarianteProducto> variantes = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    public Producto() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public BigDecimal getCostoAdquisicion() { return costoAdquisicion; }
    public void setCostoAdquisicion(BigDecimal costoAdquisicion) { this.costoAdquisicion = costoAdquisicion; }
    public String getImagenSrc() { return imagenSrc; }
    public void setImagenSrc(String imagenSrc) { this.imagenSrc = imagenSrc; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public PublicoObjetivo getPublicoObjetivo() { return publicoObjetivo; }
    public void setPublicoObjetivo(PublicoObjetivo publicoObjetivo) { this.publicoObjetivo = publicoObjetivo; }
    public Set<String> getTallas() { return tallas; }
    public void setTallas(Set<String> tallas) { this.tallas = tallas == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tallas); }
    public Set<String> getColores() { return colores; }
    public void setColores(Set<String> colores) { this.colores = colores == null ? new LinkedHashSet<>() : new LinkedHashSet<>(colores); }
    public List<String> getImagenes() { return imagenes; }
    public void setImagenes(List<String> imagenes) { this.imagenes = imagenes == null ? new ArrayList<>() : new ArrayList<>(imagenes); }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public void setPrecioAnterior(BigDecimal precioAnterior) { this.precioAnterior = precioAnterior; }
    public Boolean getEnOferta() { return enOferta; }
    public void setEnOferta(Boolean enOferta) { this.enOferta = enOferta; }
    public Boolean getNovedad() { return novedad; }
    public void setNovedad(Boolean novedad) { this.novedad = novedad; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public boolean isActivo() { return Boolean.TRUE.equals(activo); }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
    public Set<Deporte> getDeportes() { return deportes; }
    public void setDeportes(Set<Deporte> deportes) { this.deportes = deportes == null ? new LinkedHashSet<>() : new LinkedHashSet<>(deportes); }
    public Set<ActividadRecomendada> getActividadesRecomendadas() { return actividadesRecomendadas; }
    public void setActividadesRecomendadas(Set<ActividadRecomendada> actividadesRecomendadas) { this.actividadesRecomendadas = actividadesRecomendadas == null ? new LinkedHashSet<>() : new LinkedHashSet<>(actividadesRecomendadas); }
    public TipoUso getTipoUso() { return tipoUso; }
    public void setTipoUso(TipoUso tipoUso) { this.tipoUso = tipoUso; }
    public Ajuste getAjuste() { return ajuste; }
    public void setAjuste(Ajuste ajuste) { this.ajuste = ajuste; }
    public Set<Clima> getClimas() { return climas; }
    public void setClimas(Set<Clima> climas) { this.climas = climas == null ? new LinkedHashSet<>() : new LinkedHashSet<>(climas); }
    public Boolean getTranspirable() { return transpirable; }
    public void setTranspirable(Boolean transpirable) { this.transpirable = transpirable; }
    public Boolean getElastico() { return elastico; }
    public void setElastico(Boolean elastico) { this.elastico = elastico; }
    public Boolean getCompresivo() { return compresivo; }
    public void setCompresivo(Boolean compresivo) { this.compresivo = compresivo; }
    public Boolean getImpermeable() { return impermeable; }
    public void setImpermeable(Boolean impermeable) { this.impermeable = impermeable; }
    public NivelDeportista getNivelDeportista() { return nivelDeportista; }
    public void setNivelDeportista(NivelDeportista nivelDeportista) { this.nivelDeportista = nivelDeportista; }
    public boolean isPersonalizable() { return Boolean.TRUE.equals(personalizable); }
    public void setPersonalizable(boolean personalizable) { this.personalizable = personalizable; }
    public List<VarianteProducto> getVariantes() { return variantes; }
    public void setVariantes(List<VarianteProducto> variantes) { this.variantes = variantes == null ? new ArrayList<>() : new ArrayList<>(variantes); }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
}
