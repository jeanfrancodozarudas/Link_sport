package com.linksport.linksport_backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.AssertTrue;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.model.NivelDeportista;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos de entrada de un producto. Sirve para el formulario web (admin)
 * y también como cuerpo JSON de POST/PUT /api/productos.
 */
public class ProductoForm {

    private Long id;

    @NotBlank(message = "El nombre del artículo deportivo es obligatorio.")
    @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.")
    private String nombre;

    @Size(max = 40, message = "La marca no puede superar 40 caracteres.")
    private String marca;

    @NotNull(message = "Debe seleccionar una categoría.")
    private Long categoriaId;

    @NotNull(message = "El precio es obligatorio.")
    @DecimalMin(value = "1.00", message = "El precio mínimo permitido es S/. 1.00.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal precio;

    @DecimalMin(value = "0.00", message = "El costo no puede ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal costoAdquisicion;

    @NotNull(message = "El stock es obligatorio.")
    @Min(value = 0, message = "El stock no puede ser negativo.")
    @Max(value = 100000, message = "El stock máximo permitido es 100000.")
    private Integer stock;

    @NotBlank(message = "La imagen es obligatoria (ruta como imagenes/producto1.jpg o URL https://...).")
    @Size(max = 300, message = "La ruta de la imagen no puede superar 300 caracteres.")
    @Pattern(regexp = "^(https?://\\S+|[\\w\\-./]+\\.(jpg|jpeg|png|webp|gif))$", flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Use una URL http(s) o una ruta de imagen válida (.jpg, .png, .webp, .gif).")
    private String imagenSrc;

    private boolean destacado;

    @NotEmpty(message = "Seleccione al menos un deporte relacionado.")
    private Set<Deporte> deportes = new LinkedHashSet<>();

    @NotEmpty(message = "Seleccione al menos una actividad recomendada.")
    private Set<ActividadRecomendada> actividadesRecomendadas = new LinkedHashSet<>();

    @NotNull(message = "Seleccione el tipo de uso.")
    private TipoUso tipoUso;

    @NotNull(message = "Seleccione el ajuste.")
    private Ajuste ajuste;

    @NotEmpty(message = "Seleccione al menos una condición climática.")
    private Set<Clima> climas = new LinkedHashSet<>();

    private boolean transpirable;
    private boolean elastico;
    private boolean compresivo;
    private boolean impermeable;

    private NivelDeportista nivelDeportista = NivelDeportista.INTERMEDIO;
    private boolean personalizable;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(min = 20, max = 1200, message = "La descripción debe tener entre 20 y 1200 caracteres.")
    private String descripcion;

    @NotBlank(message = "Indique los materiales de la prenda.")
    @Size(max = 180, message = "El campo de material es demasiado largo.")
    private String material;

    @NotNull(message = "Seleccione el público objetivo.")
    private PublicoObjetivo publicoObjetivo;

    private Set<String> tallas = new LinkedHashSet<>();
    private Set<String> colores = new LinkedHashSet<>();
    private List<String> imagenes = new ArrayList<>();
    private String tallasTexto;
    private String coloresTexto;
    private String imagenesTexto;
    private String variantesTexto;

    private BigDecimal precioAnterior;
    private boolean enOferta;
    private boolean novedad;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public BigDecimal getCostoAdquisicion() { return costoAdquisicion; }
    public void setCostoAdquisicion(BigDecimal costoAdquisicion) { this.costoAdquisicion = costoAdquisicion; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getImagenSrc() { return imagenSrc; }
    public void setImagenSrc(String imagenSrc) { this.imagenSrc = imagenSrc; }
    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
    public Set<Deporte> getDeportes() { return deportes; }
    public void setDeportes(Set<Deporte> deportes) { this.deportes = deportes; }
    public Set<ActividadRecomendada> getActividadesRecomendadas() { return actividadesRecomendadas; }
    public void setActividadesRecomendadas(Set<ActividadRecomendada> actividadesRecomendadas) { this.actividadesRecomendadas = actividadesRecomendadas; }
    public TipoUso getTipoUso() { return tipoUso; }
    public void setTipoUso(TipoUso tipoUso) { this.tipoUso = tipoUso; }
    public Ajuste getAjuste() { return ajuste; }
    public void setAjuste(Ajuste ajuste) { this.ajuste = ajuste; }
    public Set<Clima> getClimas() { return climas; }
    public void setClimas(Set<Clima> climas) { this.climas = climas; }
    public boolean isTranspirable() { return transpirable; }
    public void setTranspirable(boolean transpirable) { this.transpirable = transpirable; }
    public boolean isElastico() { return elastico; }
    public void setElastico(boolean elastico) { this.elastico = elastico; }
    public boolean isCompresivo() { return compresivo; }
    public void setCompresivo(boolean compresivo) { this.compresivo = compresivo; }
    public boolean isImpermeable() { return impermeable; }
    public void setImpermeable(boolean impermeable) { this.impermeable = impermeable; }
    public NivelDeportista getNivelDeportista() { return nivelDeportista; }
    public void setNivelDeportista(NivelDeportista nivelDeportista) { this.nivelDeportista = nivelDeportista; }
    public boolean isPersonalizable() { return personalizable; }
    public void setPersonalizable(boolean personalizable) { this.personalizable = personalizable; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public PublicoObjetivo getPublicoObjetivo() { return publicoObjetivo; }
    public void setPublicoObjetivo(PublicoObjetivo publicoObjetivo) { this.publicoObjetivo = publicoObjetivo; }
    public Set<String> getTallas() { return tallas; }
    public void setTallas(Set<String> tallas) { this.tallas = tallas; }
    public Set<String> getColores() { return colores; }
    public void setColores(Set<String> colores) { this.colores = colores; }
    public List<String> getImagenes() { return imagenes; }
    public void setImagenes(List<String> imagenes) { this.imagenes = imagenes; }
    public String getTallasTexto() { return tallasTexto; }
    public void setTallasTexto(String tallasTexto) { this.tallasTexto = tallasTexto; }
    public String getColoresTexto() { return coloresTexto; }
    public void setColoresTexto(String coloresTexto) { this.coloresTexto = coloresTexto; }
    public String getImagenesTexto() { return imagenesTexto; }
    public void setImagenesTexto(String imagenesTexto) { this.imagenesTexto = imagenesTexto; }
    public String getVariantesTexto() { return variantesTexto; }
    public void setVariantesTexto(String variantesTexto) { this.variantesTexto = variantesTexto; }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public void setPrecioAnterior(BigDecimal precioAnterior) { this.precioAnterior = precioAnterior; }
    public boolean isEnOferta() { return enOferta; }
    public void setEnOferta(boolean enOferta) { this.enOferta = enOferta; }
    public boolean isNovedad() { return novedad; }
    public void setNovedad(boolean novedad) { this.novedad = novedad; }
    @AssertTrue(message = "Para una oferta, el precio anterior debe ser mayor que el precio actual.")
    public boolean isPrecioAnteriorValido() {
        return !enOferta || (precioAnterior != null && precio != null && precioAnterior.compareTo(precio) > 0);
    }
}
