package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.dto.ProductoForm;
import com.linksport.linksport_backend.dto.ProductoResponse;
import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.Categoria;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.Producto;
import com.linksport.linksport_backend.model.VarianteProducto;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.model.NivelDeportista;
import com.linksport.linksport_backend.repository.CategoriaRepository;
import com.linksport.linksport_backend.repository.ProductoRepository;
import com.linksport.linksport_backend.repository.AuditoriaProductoRepository;
import com.linksport.linksport_backend.repository.VarianteProductoRepository;
import com.linksport.linksport_backend.repository.VentaRepository;
import com.linksport.linksport_backend.model.AuditoriaProducto;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.Locale;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Lógica del catálogo. Lectura: pública. Crear/editar: ADMIN o VENDEDOR. Eliminar: SOLO ADMIN
 * (doble protección: reglas de URL en SecurityConfig + @PreAuthorize aquí).
 */
@Service
@Transactional(readOnly = true)
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final AvisoStockService avisoStockService;
    private final AuditoriaProductoRepository auditoriaRepository;
    private final VarianteProductoRepository varianteRepository;
    private final VentaRepository ventas;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
            AvisoStockService avisoStockService, AuditoriaProductoRepository auditoriaRepository,
            VarianteProductoRepository varianteRepository, VentaRepository ventas) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.avisoStockService = avisoStockService;
        this.auditoriaRepository = auditoriaRepository;
        this.varianteRepository = varianteRepository;
        this.ventas = ventas;
    }

    public List<ProductoResponse> listar() {
        return productoRepository.listarActivosConCategoria().stream().map(ProductoResponse::de).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<ProductoResponse> listarAdministracion() {
        return productoRepository.listarConCategoria().stream().map(ProductoResponse::de).toList();
    }

    public List<ProductoResponse> recomendar(Set<Deporte> deportesPractica) {
        if (deportesPractica == null || deportesPractica.isEmpty()) return List.of();
        return productoRepository.listarConCategoria().stream()
                .filter(p -> p.isActivo() && p.getStock() > 0 && p.getDeportes().stream().anyMatch(deportesPractica::contains))
                .sorted(Comparator.comparing(Producto::isDestacado).reversed().thenComparing(Producto::getNombre))
                .limit(8).map(ProductoResponse::de).toList();
    }

    public List<ProductoResponse> filtrar(String texto, Deporte deporte, ActividadRecomendada actividad,
            TipoUso tipoUso, Ajuste ajuste, Clima clima, Boolean transpirable, Boolean elastico,
            Boolean compresivo, Boolean impermeable) {
        Stream<ProductoResponse> productos = listar().stream();
        if (texto != null && !texto.isBlank()) {
            String consulta = texto.trim().toLowerCase(Locale.ROOT);
            productos = productos.filter(p -> p.nombre().toLowerCase(Locale.ROOT).contains(consulta)
                    || (p.marca() != null && p.marca().toLowerCase(Locale.ROOT).contains(consulta)));
        }
        if (deporte != null) productos = productos.filter(p -> p.deportes().contains(deporte));
        if (actividad != null) productos = productos.filter(p -> p.actividadesRecomendadas().contains(actividad));
        if (tipoUso != null) productos = productos.filter(p -> p.tipoUso() == tipoUso);
        if (ajuste != null) productos = productos.filter(p -> p.ajuste() == ajuste);
        if (clima != null) productos = productos.filter(p -> p.climas().contains(clima));
        if (Boolean.TRUE.equals(transpirable)) productos = productos.filter(ProductoResponse::transpirable);
        if (Boolean.TRUE.equals(elastico)) productos = productos.filter(ProductoResponse::elastico);
        if (Boolean.TRUE.equals(compresivo)) productos = productos.filter(ProductoResponse::compresivo);
        if (Boolean.TRUE.equals(impermeable)) productos = productos.filter(ProductoResponse::impermeable);
        return productos.toList();
    }

    public ProductoResponse obtener(Long id) {
        Producto p = buscar(id);
        if (!p.isActivo()) throw new RecursoNoEncontradoException("El producto ya no está disponible.");
        return ProductoResponse.de(p);
    }

    public List<ProductoResponse> relacionados(Long id) {
        Producto actual = buscar(id);
        return productoRepository.listarConCategoria().stream()
                .filter(p -> p.isActivo() && !p.getId().equals(id))
                .sorted(Comparator
                        .comparingInt((Producto p) -> coincidencias(actual, p)).reversed()
                        .thenComparing(Producto::isDestacado, Comparator.reverseOrder())
                        .thenComparing(Producto::getNombre))
                .filter(p -> !java.util.Collections.disjoint(actual.getDeportes(), p.getDeportes())
                        || actual.getCategoria().getId().equals(p.getCategoria().getId()))
                .limit(4).map(ProductoResponse::de).toList();
    }

    private int coincidencias(Producto primero, Producto segundo) {
        int deporte = (int) segundo.getDeportes().stream().filter(primero.getDeportes()::contains).count();
        int categoria = primero.getCategoria().getId().equals(segundo.getCategoria().getId()) ? 1 : 0;
        return deporte * 2 + categoria;
    }

    /** Convierte un producto existente en el formulario de edición. */
    public ProductoForm obtenerParaEditar(Long id) {
        Producto p = buscar(id);
        ProductoForm f = new ProductoForm();
        f.setId(p.getId());
        f.setNombre(p.getNombre());
        f.setMarca(p.getMarca());
        f.setCategoriaId(p.getCategoria().getId());
        f.setPrecio(p.getPrecio());
        f.setCostoAdquisicion(p.getCostoAdquisicion());
        f.setStock(p.getStock());
        f.setImagenSrc(p.getImagenSrc());
        f.setDestacado(p.isDestacado());
        f.setDeportes(new LinkedHashSet<>(p.getDeportes()));
        f.setActividadesRecomendadas(new LinkedHashSet<>(p.getActividadesRecomendadas()));
        f.setTipoUso(p.getTipoUso() == null ? TipoUso.ENTRENAMIENTO : p.getTipoUso());
        f.setAjuste(p.getAjuste() == null ? Ajuste.REGULAR : p.getAjuste());
        f.setClimas(new LinkedHashSet<>(p.getClimas()));
        f.setTranspirable(Boolean.TRUE.equals(p.getTranspirable()));
        f.setElastico(Boolean.TRUE.equals(p.getElastico()));
        f.setCompresivo(Boolean.TRUE.equals(p.getCompresivo()));
        f.setImpermeable(Boolean.TRUE.equals(p.getImpermeable()));
        f.setNivelDeportista(p.getNivelDeportista() == null ? NivelDeportista.INTERMEDIO : p.getNivelDeportista());
        f.setPersonalizable(p.isPersonalizable());
        f.setDescripcion(p.getDescripcion());
        f.setMaterial(p.getMaterial());
        f.setPublicoObjetivo(p.getPublicoObjetivo() == null ? PublicoObjetivo.UNISEX : p.getPublicoObjetivo());
        f.setTallas(new LinkedHashSet<>(p.getTallas()));
        f.setColores(new LinkedHashSet<>(p.getColores()));
        f.setTallasTexto(String.join(", ", p.getTallas()));
        f.setColoresTexto(String.join(", ", p.getColores()));
        List<String> galeria = p.getImagenes().isEmpty() ? List.of(p.getImagenSrc()) : p.getImagenes();
        f.setImagenes(new ArrayList<>(galeria));
        f.setImagenesTexto(galeria.size() > 1 ? String.join(System.lineSeparator(), galeria.subList(1, Math.min(3, galeria.size()))) : "");
        f.setPrecioAnterior(p.getPrecioAnterior());
        f.setEnOferta(Boolean.TRUE.equals(p.getEnOferta()));
        f.setNovedad(Boolean.TRUE.equals(p.getNovedad()));
        f.setVariantesTexto(p.getVariantes().stream().filter(v -> v.isActiva())
                .map(v -> v.getTalla() + "|" + v.getColor() + "|" + v.getStock())
                .collect(java.util.stream.Collectors.joining(System.lineSeparator())));
        return f;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProductoResponse crear(ProductoForm f) {
        Categoria categoria = buscarCategoria(f.getCategoriaId());
        if (productoRepository.existsByNombreIgnoreCaseAndCategoriaId(f.getNombre().trim(), categoria.getId())) {
            throw new ReglaNegocioException("nombre", "Ya existe un producto con ese nombre en la categoría seleccionada.");
        }
        Producto p = new Producto();
        copiar(f, p, categoria);
        return ProductoResponse.de(productoRepository.save(p));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProductoResponse actualizar(Long id, ProductoForm f) {
        Producto p = buscar(id);
        String precioAnterior = p.getPrecio().toPlainString();
        int stockAnterior = p.getStock();
        Categoria categoria = buscarCategoria(f.getCategoriaId());
        if (productoRepository.existsByNombreIgnoreCaseAndCategoriaIdAndIdNot(f.getNombre().trim(),
                categoria.getId(), id)) {
            throw new ReglaNegocioException("nombre", "Ya existe otro producto con ese nombre en la categoría seleccionada.");
        }
        // Se actualizan TODOS los campos: ya no se pierde categoría, stock ni destacado al editar.
        copiar(f, p, categoria);
        Producto actualizado = productoRepository.save(p);
        if (p.getPrecio().compareTo(new java.math.BigDecimal(precioAnterior)) != 0)
            registrarCambio(p, "PRECIO", precioAnterior, p.getPrecio().toPlainString());
        if (p.getStock() != stockAnterior)
            registrarCambio(p, "INVENTARIO", String.valueOf(stockAnterior), String.valueOf(p.getStock()));
        return ProductoResponse.de(actualizado);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditoriaProducto> listarAuditoria() { return auditoriaRepository.findTop200ByOrderByFechaDesc(); }

    private void registrarCambio(Producto p, String campo, String anterior, String nuevo) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth == null || !auth.isAuthenticated() ? "SISTEMA" : auth.getName();
        auditoriaRepository.save(new AuditoriaProducto(p.getId(), p.getNombre(), campo, anterior, nuevo, actor));
    }

    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    @Transactional
    public void ajustarStockVariante(Long varianteId, int stockNuevo, String motivo) {
        if (stockNuevo < 0 || stockNuevo > 100000)
            throw new ReglaNegocioException("El stock debe estar entre 0 y 100000.");
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 250)
            throw new ReglaNegocioException("Indica el motivo del ajuste de inventario (hasta 250 caracteres).");
        VarianteProducto referencia = varianteRepository.findById(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Variante no encontrada."));
        Producto producto = productoRepository.buscarParaActualizar(referencia.getProducto().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado."));
        VarianteProducto variante = varianteRepository.buscarParaActualizar(varianteId, producto.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Variante inactiva o inexistente."));
        int anterior = variante.getStock();
        if (anterior == stockNuevo) return;
        variante.setStock(stockNuevo);
        producto.setStock(producto.getVariantes().stream().filter(VarianteProducto::isActiva)
                .mapToInt(VarianteProducto::getStock).sum());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth == null ? "SISTEMA" : auth.getName();
        String combinacion = variante.getTalla() + " / " + variante.getColor();
        auditoriaRepository.save(new AuditoriaProducto(producto.getId(), producto.getNombre(), "INVENTARIO_VARIANTE",
                String.valueOf(anterior), String.valueOf(stockNuevo), actor, motivo.trim()));
        if (anterior == 0 && stockNuevo > 0) avisoStockService.notificarDisponible(variante);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void eliminar(Long id) {
        Producto p = buscar(id);
        if (ventas.productoTieneHistorialVentas(id)) {
            p.setActivo(false);
            registrarCambio(p, "ACTIVO", "true", "false");
            return;
        }
        try {
            productoRepository.delete(p);
            productoRepository.flush(); // fuerza la validación de llaves foráneas aquí mismo
        } catch (DataIntegrityViolationException e) {
            throw new ReglaNegocioException(
                    "No se puede eliminar \"" + p.getNombre() + "\" porque tiene ventas asociadas.");
        }
    }

    private Producto buscar(Long id) {
        return productoRepository.buscarConCategoria(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto con id " + id + "."));
    }

    private Categoria buscarCategoria(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ReglaNegocioException("categoriaId", "La categoría seleccionada no existe."));
    }

    private void copiar(ProductoForm f, Producto p, Categoria categoria) {
        p.setNombre(f.getNombre().trim());
        p.setMarca(f.getMarca() == null || f.getMarca().isBlank() ? null : f.getMarca().trim());
        p.setPrecio(f.getPrecio());
        p.setCostoAdquisicion(f.getCostoAdquisicion());
        p.setStock(f.getStock());
        p.setImagenSrc(f.getImagenSrc().trim());
        p.setDestacado(f.isDestacado());
        p.setDeportes(f.getDeportes());
        p.setActividadesRecomendadas(f.getActividadesRecomendadas());
        p.setTipoUso(f.getTipoUso());
        p.setAjuste(f.getAjuste());
        p.setClimas(f.getClimas());
        p.setTranspirable(f.isTranspirable());
        p.setElastico(f.isElastico());
        p.setCompresivo(f.isCompresivo());
        p.setImpermeable(f.isImpermeable());
        p.setNivelDeportista(f.getNivelDeportista() == null ? NivelDeportista.INTERMEDIO : f.getNivelDeportista());
        p.setPersonalizable(f.isPersonalizable());
        p.setDescripcion(f.getDescripcion().trim());
        p.setMaterial(f.getMaterial().trim());
        p.setPublicoObjetivo(f.getPublicoObjetivo());
        p.setTallas(parseLista(f.getTallasTexto(), f.getTallas()));
        p.setColores(parseLista(f.getColoresTexto(), f.getColores()));
        p.setImagenes(parseGaleria(f));
        p.setPrecioAnterior(f.isEnOferta() ? f.getPrecioAnterior() : null);
        p.setEnOferta(f.isEnOferta());
        p.setNovedad(f.isNovedad());
        p.setCategoria(categoria);
        actualizarVariantes(p, f.getVariantesTexto());
    }

    private void actualizarVariantes(Producto p, String texto) {
        if (texto == null || texto.isBlank()) {
            if (!p.getVariantes().isEmpty()) {
                p.setStock(p.getVariantes().stream().filter(v -> v.isActiva()).mapToInt(v -> v.getStock()).sum());
                return;
            }
            List<String> tallas = new ArrayList<>(p.getTallas());
            List<String> colores = new ArrayList<>(p.getColores());
            if (tallas.isEmpty() || colores.isEmpty()) return;
            List<String[]> combinaciones = tallas.stream().flatMap(t -> colores.stream().map(c -> new String[]{t, c})).toList();
            int stockTotal = p.getStock();
            for (int i = 0; i < combinaciones.size(); i++) {
                String[] c = combinaciones.get(i);
                VarianteProducto v = new VarianteProducto();
                v.setProducto(p); v.setTalla(c[0]); v.setColor(c[1]);
                v.setStock(stockTotal / combinaciones.size() + (i < stockTotal % combinaciones.size() ? 1 : 0));
                p.getVariantes().add(v);
            }
            return;
        }
        Set<String> vistas = new java.util.HashSet<>();
        for (String linea : texto.split("[\\r\\n]+")) {
            if (linea.isBlank()) continue;
            String[] columnas = linea.split("\\|", -1);
            if (columnas.length != 3 || columnas[0].isBlank() || columnas[1].isBlank()) {
                throw new ReglaNegocioException("variantesTexto", "Use una combinación por línea: talla|color|stock.");
            }
            int stock;
            try { stock = Integer.parseInt(columnas[2].trim()); }
            catch (NumberFormatException ex) { throw new ReglaNegocioException("variantesTexto", "El stock por variante debe ser un entero no negativo."); }
            String talla = columnas[0].trim(), color = columnas[1].trim();
            if (p.getTallas().stream().noneMatch(x -> x.equalsIgnoreCase(talla))
                    || p.getColores().stream().noneMatch(x -> x.equalsIgnoreCase(color))) {
                throw new ReglaNegocioException("variantesTexto", "La talla y el color deben estar incluidos en las opciones del producto.");
            }
            if (stock < 0 || talla.length() > 12 || color.length() > 40) {
                throw new ReglaNegocioException("variantesTexto", "Revise el stock, talla o color de la variante.");
            }
            String clave = (talla + "|" + color).toLowerCase(Locale.ROOT);
            if (!vistas.add(clave)) throw new ReglaNegocioException("variantesTexto", "No repita una combinación de talla y color.");
            VarianteProducto v = p.getVariantes().stream().filter(x -> x.getTalla().equalsIgnoreCase(talla)
                    && x.getColor().equalsIgnoreCase(color)).findFirst().orElseGet(() -> {
                        VarianteProducto nueva = new VarianteProducto(); nueva.setProducto(p); p.getVariantes().add(nueva); return nueva;
                    });
            int stockAnterior = v.getStock();
            v.setTalla(talla); v.setColor(color); v.setStock(stock); v.setActiva(true);
            if (stockAnterior == 0 && stock > 0) avisoStockService.notificarDisponible(v);
        }
        p.getVariantes().stream().filter(v -> !vistas.contains((v.getTalla() + "|" + v.getColor()).toLowerCase(Locale.ROOT)))
                .forEach(v -> v.setActiva(false));
        p.setStock(p.getVariantes().stream().filter(v -> v.isActiva()).mapToInt(VarianteProducto::getStock).sum());
    }

    private List<String> parseGaleria(ProductoForm f) {
        List<String> imagenes = new ArrayList<>();
        if (f.getImagenesTexto() != null && !f.getImagenesTexto().isBlank()) {
            imagenes.add(f.getImagenSrc().trim());
            Arrays.stream(f.getImagenesTexto().split("[,\\r\\n]+"))
                    .map(String::trim).filter(s -> !s.isBlank()).forEach(imagenes::add);
        } else if (f.getImagenes() != null && !f.getImagenes().isEmpty()) {
            imagenes.addAll(f.getImagenes());
            if (!imagenes.get(0).equals(f.getImagenSrc().trim())) {
                imagenes.remove(f.getImagenSrc().trim());
                imagenes.add(0, f.getImagenSrc().trim());
            }
        } else {
            imagenes.add(f.getImagenSrc().trim());
        }
        imagenes = imagenes.stream().map(String::trim).filter(s -> !s.isBlank()).distinct().toList();
        if (imagenes.size() > 3 || imagenes.isEmpty()) {
            throw new ReglaNegocioException("imagenesTexto", "Indique entre una y tres fotografías del producto.");
        }
        for (String imagen : imagenes) {
            if (!imagen.matches("(?i)^(https?://\\S+|[\\w\\-./]+\\.(webp|jpg|jpeg|png|gif))$")) {
                throw new ReglaNegocioException("imagenesTexto", "Cada fotografía debe ser una ruta o URL de imagen válida.");
            }
        }
        return imagenes;
    }

    private Set<String> parseLista(String texto, Set<String> valores) {
        if (texto == null || texto.isBlank()) {
            return valores == null ? Set.of() : valores.stream().map(String::trim).filter(s -> !s.isBlank())
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        }
        return Arrays.stream(texto.split("[,\\r\\n]+"))
                .map(String::trim).filter(s -> !s.isBlank())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }
}
