package com.linksport.linksport_backend.dto;

import com.linksport.linksport_backend.model.Producto;
import com.linksport.linksport_backend.model.VarianteProducto;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.model.NivelDeportista;

import java.math.BigDecimal;
import java.util.Set;
import java.util.List;

/** Producto "aplanado" para vistas y JSON (evita exponer entidades JPA y problemas de lazy loading). */
public record ProductoResponse(Long id, String nombre, String marca, BigDecimal precio, String imagenSrc, int stock,
        boolean destacado, Long categoriaId, String categoriaNombre, Set<Deporte> deportes,
        Set<ActividadRecomendada> actividadesRecomendadas, TipoUso tipoUso, Ajuste ajuste, Set<Clima> climas,
        boolean transpirable, boolean elastico, boolean compresivo, boolean impermeable, String descripcion,
        String material, PublicoObjetivo publicoObjetivo, Set<String> tallas, Set<String> colores,
        List<String> imagenes, BigDecimal precioAnterior, boolean enOferta, boolean novedad,
        NivelDeportista nivelDeportista, boolean personalizable, List<VarianteResponse> variantes) {

    public record VarianteResponse(Long id, String talla, String color, int stock) { }

    public ProductoResponse {
        deportes = Set.copyOf(deportes);
        actividadesRecomendadas = Set.copyOf(actividadesRecomendadas);
        climas = Set.copyOf(climas);
        tallas = Set.copyOf(tallas);
        colores = Set.copyOf(colores);
        imagenes = List.copyOf(imagenes);
        variantes = List.copyOf(variantes);
    }

    public static ProductoResponse de(Producto p) {
        return new ProductoResponse(p.getId(), p.getNombre(), p.getMarca(), p.getPrecio(), p.getImagenSrc(), p.getStock(),
                p.isDestacado(), p.getCategoria().getId(), p.getCategoria().getNombre(), Set.copyOf(p.getDeportes()),
                Set.copyOf(p.getActividadesRecomendadas()),
                p.getTipoUso() == null ? TipoUso.ENTRENAMIENTO : p.getTipoUso(),
                p.getAjuste() == null ? Ajuste.REGULAR : p.getAjuste(), Set.copyOf(p.getClimas()),
                Boolean.TRUE.equals(p.getTranspirable()), Boolean.TRUE.equals(p.getElastico()),
                Boolean.TRUE.equals(p.getCompresivo()), Boolean.TRUE.equals(p.getImpermeable()),
                p.getDescripcion(), p.getMaterial(), p.getPublicoObjetivo() == null ? PublicoObjetivo.UNISEX : p.getPublicoObjetivo(),
                Set.copyOf(p.getTallas()), Set.copyOf(p.getColores()),
                p.getImagenes().isEmpty() ? List.of(p.getImagenSrc()) : List.copyOf(p.getImagenes()),
                p.getPrecioAnterior(), Boolean.TRUE.equals(p.getEnOferta()), Boolean.TRUE.equals(p.getNovedad()),
                p.getNivelDeportista() == null ? NivelDeportista.INTERMEDIO : p.getNivelDeportista(), p.isPersonalizable(),
                p.getVariantes().stream().filter(VarianteProducto::isActiva)
                        .map(v -> new VarianteResponse(v.getId(), v.getTalla(), v.getColor(), v.getStock())).toList());
    }

    /** URL lista para usar en <img>: respeta URLs http(s) y convierte rutas relativas en absolutas. */
    public String imagenUrl() {
        if (imagenSrc.regionMatches(true, 0, "http", 0, 4)) {
            return imagenSrc;
        }
        return imagenSrc.startsWith("/") ? imagenSrc : "/" + imagenSrc;
    }
}
