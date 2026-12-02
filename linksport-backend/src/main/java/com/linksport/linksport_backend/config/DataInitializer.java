package com.linksport.linksport_backend.config;

import com.linksport.linksport_backend.model.Categoria;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.Producto;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.model.NivelDeportista;
import com.linksport.linksport_backend.model.Rol;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.repository.CategoriaRepository;
import com.linksport.linksport_backend.repository.ProductoRepository;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import com.linksport.linksport_backend.repository.CuponRepository;
import com.linksport.linksport_backend.model.Cupon;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.List;

/**
 * Carga datos iniciales SOLO si no existen (reemplaza al antiguo import.sql).
 * Así las contraseñas se guardan con BCrypt y los datos sobreviven a los reinicios.
 *
 * USUARIOS DE PRUEBA (cámbielos o elimínelos antes de una entrega real):
 *   ADMIN    -> admin@linksport.com    / Admin123*
 *   VENDEDOR -> vendedor@linksport.com / Vendedor123*
 *   CLIENTE  -> cliente@linksport.com  / Cliente123*
 *   CLIENTE  -> juan@linksport.com     / Juan1234*   (usuario de ejemplo original del proyecto)
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CuponRepository cuponRepository;

    public DataInitializer(CategoriaRepository categoriaRepository, ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, CuponRepository cuponRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.cuponRepository = cuponRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        productoRepository.findAll().stream().filter(p -> p.getActivo() == null).forEach(p -> p.setActivo(true));
        java.time.LocalDate inicioPromociones = java.time.LocalDate.of(2026, 1, 1);
        java.time.LocalDate finPromociones = java.time.LocalDate.of(2027, 12, 31);
        if (!cuponRepository.existsById("ACTIVA15")) cuponRepository.save(new Cupon("ACTIVA15", 15, new BigDecimal("150.00"), 500, inicioPromociones, finPromociones));
        if (!cuponRepository.existsById("EQUIPO20")) cuponRepository.save(new Cupon("EQUIPO20", 20, new BigDecimal("500.00"), 100, inicioPromociones, finPromociones));
        if (!cuponRepository.existsById("BIENVENIDA10")) cuponRepository.save(new Cupon("BIENVENIDA10", 10, BigDecimal.ZERO, Integer.MAX_VALUE, inicioPromociones, finPromociones));
        for (String codigo : List.of("ACTIVA15", "EQUIPO20", "BIENVENIDA10")) {
            Cupon cupon = cuponRepository.findById(codigo).orElseThrow();
            if (cupon.getFechaInicio() == null) cupon.setFechaInicio(inicioPromociones);
            if (cupon.getFechaFin() == null) cupon.setFechaFin(finPromociones);
        }
        crearUsuarioSiNoExiste("Administrador LinkSport", "admin@linksport.com", "Admin123*", Rol.ADMIN);
        crearUsuarioSiNoExiste("Carlos Vendedor", "vendedor@linksport.com", "Vendedor123*", Rol.VENDEDOR);
        crearUsuarioSiNoExiste("Cliente Demo", "cliente@linksport.com", "Cliente123*", Rol.CLIENTE);
        crearUsuarioSiNoExiste("Juan Pérez Linksport", "juan@linksport.com", "Juan1234*", Rol.CLIENTE);

        Categoria running = obtenerOCrearCategoria("Running");
        Categoria futbol = obtenerOCrearCategoria("Fútbol");
        Categoria accesorios = obtenerOCrearCategoria("Accesorios");

        completarAtributosCatalogoInicial();
        cargarCatalogoDemostrativo();
        desactivarCatalogoFotoperiodistico();
        limpiarDescripcionesCatalogo();
        crearVariantesIniciales();
    }

    private void crearUsuarioSiNoExiste(String nombre, String correo, String passwordPlano, Rol rol) {
        if (!usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            usuarioRepository.save(new Usuario(nombre, correo, passwordEncoder.encode(passwordPlano), rol));
        }
    }

    private void producto(String nombre, String precio, String imagen, int stock, boolean destacado,
            Categoria categoria) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setPrecio(new BigDecimal(precio));
        p.setImagenSrc(imagen);
        p.setStock(stock);
        p.setDestacado(destacado);
        p.setCategoria(categoria);
        productoRepository.save(p);
    }

    private Categoria obtenerOCrearCategoria(String nombre) {
        return categoriaRepository.findAllByOrderByIdAsc().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(nombre))
                .findFirst()
                .orElseGet(() -> categoriaRepository.save(new Categoria(nombre)));
    }

    /** Carga el lote visual del demo sin duplicarlo y sin tocar pedidos/productos existentes. */
    private void cargarCatalogoDemostrativo() {
        List<String[]> filas = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/catalogo-demo.csv"), StandardCharsets.UTF_8))) {
            reader.lines().filter(linea -> !linea.isBlank() && !linea.startsWith("#"))
                    .forEach(linea -> filas.add(linea.split("\\|", -1)));
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo leer catalogo-demo.csv", ex);
        }

        Map<String, Categoria> categorias = new HashMap<>();
        for (String[] fila : filas) categorias.computeIfAbsent(fila[1], this::obtenerOCrearCategoria);

        for (String[] fila : filas) {
            if (fila.length < 13) throw new IllegalStateException("Fila inválida en catalogo-demo.csv: " + Arrays.toString(fila));
            String slug = fila[0];
            String nombre = fila[2];
            Categoria categoria = categorias.get(fila[1]);
            String rutaImagen = "imagenes/catalogo/multimarca/" + slug + "-01.jpg";
            Producto existente = productoRepository.findFirstByImagenSrc(rutaImagen).orElse(null);
            if (existente != null) {
                // Conserva inventario y pedidos, y solo sincroniza nombre/categoría del catálogo demostrativo.
                if (!existente.getNombre().equals(nombre)) existente.setNombre(nombre);
                existente.setMarca(fila[11]);
                existente.setActivo(true);
                existente.setCategoria(categoria);
                List<String> galeria = new ArrayList<>();
                galeria.add(rutaImagen);
                if (fila.length > 12 && !fila[12].isBlank()) {
                    for (String imagen : fila[12].split(","))
                        galeria.add("imagenes/catalogo/multimarca/" + imagen.trim());
                }
                existente.setImagenes(galeria);
                if (fila.length > 13 && !fila[13].isBlank()) existente.setDescripcion(fila[13]);
                if (fila.length > 14 && !fila[14].isBlank()) existente.setMaterial(fila[14]);
                productoRepository.save(existente);
                continue;
            }
            if (productoRepository.existsByNombreIgnoreCaseAndCategoriaId(nombre, categoria.getId())) continue;

            Deporte deporte = Deporte.valueOf(fila[5]);
            Producto p = new Producto();
            p.setNombre(nombre);
            p.setMarca(fila[11]);
            p.setPrecio(new BigDecimal(fila[3]));
            p.setImagenSrc(rutaImagen);
            p.setCategoria(categoria);
            p.setStock(Integer.parseInt(fila[7]));
            p.setDestacado(Boolean.parseBoolean(fila[8]));
            p.setEnOferta(Boolean.parseBoolean(fila[9]));
            p.setNovedad(Boolean.parseBoolean(fila[10]));
            p.setPublicoObjetivo(PublicoObjetivo.valueOf(fila[4]));
            p.setDeportes(Set.of(deporte));
            p.setActividadesRecomendadas(Set.of(actividadPara(deporte)));
            p.setTipoUso(TipoUso.ENTRENAMIENTO);
            p.setAjuste(fila[1].equals("Yoga") ? Ajuste.COMPRESIVO : Ajuste.REGULAR);
            p.setClimas(climasPara(deporte));
            p.setTranspirable(true);
            p.setElastico(Set.of(Deporte.YOGA, Deporte.RUNNING, Deporte.CICLISMO, Deporte.VOLEIBOL).contains(deporte));
            p.setCompresivo(deporte == Deporte.YOGA);
            p.setImpermeable(false);
            p.setNivelDeportista(nivelPara(deporte));
            String nombreCatalogo = nombre.toLowerCase(Locale.ROOT);
            p.setPersonalizable(nombreCatalogo.contains("jersey") || nombreCatalogo.contains("camiseta"));
            p.setDescripcion("Prenda deportiva " + fila[6].toLowerCase(Locale.ROOT)
                    + " para " + actividadPara(deporte).getEtiqueta().toLowerCase(Locale.ROOT)
                    + ", con comodidad y libertad de movimiento para entrenar.");
            p.setMaterial(deporte == Deporte.CICLISMO || deporte == Deporte.RUNNING
                    ? "Poliéster técnico y elastano" : "Poliéster deportivo de secado rápido");
            p.setTallas(Set.of("S", "M", "L", "XL"));
            p.setColores(Set.of(fila[6]));
            List<String> galeria = new ArrayList<>();
            galeria.add(p.getImagenSrc());
            if (!fila[12].isBlank()) for (String imagen : fila[12].split(","))
                galeria.add("imagenes/catalogo/multimarca/" + imagen.trim());
            p.setImagenes(galeria);
            if (fila.length > 13 && !fila[13].isBlank()) p.setDescripcion(fila[13]);
            if (fila.length > 14 && !fila[14].isBlank()) p.setMaterial(fila[14]);
            if (Boolean.parseBoolean(fila[9])) p.setPrecioAnterior(new BigDecimal(fila[3]).multiply(new BigDecimal("1.15")).setScale(2, java.math.RoundingMode.HALF_UP));
            productoRepository.save(p);
        }
    }

    /** Oculta de la tienda el lote anterior de fotos de competencia de terceros. */
    private void desactivarCatalogoFotoperiodistico() {
        for (Producto p : productoRepository.findAll()) {
            String imagen = p.getImagenSrc();
            if (imagen != null && imagen.startsWith("imagenes/catalogo/")
                    && (!imagen.startsWith("imagenes/catalogo/multimarca/")
                            || p.getMarca() == null || p.getMarca().isBlank())) {
                p.setActivo(false);
            }
        }
    }

    private ActividadRecomendada actividadPara(Deporte deporte) {
        return switch (deporte) {
            case RUNNING -> ActividadRecomendada.CARRERA;
            case FUTBOL -> ActividadRecomendada.FUTBOL;
            case FUTBOL_AMERICANO -> ActividadRecomendada.FUTBOL_AMERICANO;
            case CICLISMO -> ActividadRecomendada.CICLISMO;
            case YOGA -> ActividadRecomendada.YOGA_ESTIRAMIENTO;
            case VOLEIBOL -> ActividadRecomendada.VOLEIBOL;
            case BASQUET -> ActividadRecomendada.BASQUET;
            case RUGBY -> ActividadRecomendada.RUGBY;
            case ATLETISMO -> ActividadRecomendada.ATLETISMO;
            default -> ActividadRecomendada.ENTRENAMIENTO_FUERZA;
        };
    }

    private Set<Clima> climasPara(Deporte deporte) {
        return switch (deporte) {
            case CICLISMO -> Set.of(Clima.TEMPLADO, Clima.CALIDO);
            case RUNNING, ATLETISMO -> Set.of(Clima.CALIDO, Clima.TEMPLADO);
            default -> Set.of(Clima.TEMPLADO, Clima.CALIDO);
        };
    }

    private NivelDeportista nivelPara(Deporte deporte) {
        return switch (deporte) {
            case RUNNING, GIMNASIO, YOGA, ENTRENAMIENTO -> NivelDeportista.PRINCIPIANTE;
            case FUTBOL_AMERICANO, RUGBY -> NivelDeportista.AVANZADO;
            default -> NivelDeportista.INTERMEDIO;
        };
    }

    private void crearVariantesIniciales() {
        for (Producto p : productoRepository.findAll()) {
            if (!p.getVariantes().isEmpty() || p.getTallas().isEmpty() || p.getColores().isEmpty()) continue;
            List<String> tallas = p.getTallas().stream().sorted().toList();
            List<String> colores = p.getColores().stream().sorted().toList();
            int combinaciones = tallas.size() * colores.size();
            int posicion = 0;
            for (String talla : tallas) for (String color : colores) {
                com.linksport.linksport_backend.model.VarianteProducto v = new com.linksport.linksport_backend.model.VarianteProducto();
                v.setProducto(p); v.setTalla(talla); v.setColor(color);
                v.setStock(p.getStock() / combinaciones + (posicion < p.getStock() % combinaciones ? 1 : 0));
                p.getVariantes().add(v); posicion++;
            }
            productoRepository.save(p);
        }
    }

    /** Completa una sola vez los atributos de los productos demo ya creados por versiones anteriores. */
    private void completarAtributosCatalogoInicial() {
        for (Producto p : productoRepository.findAll()) {
            String imagenAnterior = p.getImagenSrc();
            if (imagenAnterior != null && imagenAnterior.matches("imagenes/producto\\d+\\.jpg")) {
                String numero = imagenAnterior.replaceAll("\\D", "");
                p.setImagenSrc("imagenes/catalogo/linksport-legado-%02d.webp".formatted(Integer.parseInt(numero)));
                if (p.getImagenes().isEmpty()) p.setImagenes(List.of(p.getImagenSrc()));
            }
            if (!p.getDeportes().isEmpty()) {
                completarFichaLegada(p);
                productoRepository.save(p);
                continue;
            }

            String nombre = p.getNombre().toLowerCase(Locale.ROOT);
            if (nombre.contains("running") || nombre.contains("zapatillas") || nombre.contains("dry-fit") || nombre.contains("jogger")) {
                p.setDeportes(nombre.contains("jogger")
                        ? Set.of(Deporte.RUNNING, Deporte.GIMNASIO, Deporte.YOGA)
                        : Set.of(Deporte.RUNNING, Deporte.GIMNASIO));
                p.setActividadesRecomendadas(nombre.contains("jogger")
                        ? Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.ENTRENAMIENTO_FUERZA, ActividadRecomendada.YOGA_ESTIRAMIENTO)
                        : Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.ENTRENAMIENTO_FUERZA));
                p.setClimas(Set.of(Clima.CALIDO, Clima.TEMPLADO));
                p.setTranspirable(true);
                p.setElastico(true);
            } else if (nombre.contains("cortaviento")) {
                p.setDeportes(Set.of(Deporte.RUNNING, Deporte.CICLISMO));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.CICLISMO));
                p.setClimas(Set.of(Clima.FRIO, Clima.LLUVIA));
                p.setImpermeable(true);
            } else if (nombre.contains("predator") || nombre.contains("fútbol") || nombre.contains("futbol")
                    || nombre.contains("camiseta oficial") || nombre.contains("short oficial")) {
                p.setDeportes(Set.of(Deporte.FUTBOL));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.FUTBOL));
                p.setClimas(Set.of(Clima.CALIDO, Clima.TEMPLADO));
                p.setTranspirable(true);
                p.setElastico(true);
            } else if (nombre.contains("compresión") || nombre.contains("compresion")) {
                p.setDeportes(Set.of(Deporte.RUNNING, Deporte.CICLISMO));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.CICLISMO));
                p.setClimas(Set.of(Clima.CALIDO, Clima.TEMPLADO));
                p.setAjuste(Ajuste.COMPRESIVO);
                p.setCompresivo(true);
                p.setTranspirable(true);
            } else if (nombre.contains("guantes")) {
                p.setDeportes(Set.of(Deporte.GIMNASIO));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.ENTRENAMIENTO_FUERZA));
                p.setClimas(Set.of(Clima.TEMPLADO));
            } else if (nombre.contains("gorra")) {
                p.setDeportes(Set.of(Deporte.RUNNING, Deporte.CICLISMO));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.CICLISMO));
                p.setClimas(Set.of(Clima.CALIDO));
                p.setTranspirable(true);
            } else if (nombre.contains("mochila") || nombre.contains("tomatodo")) {
                p.setDeportes(Set.of(Deporte.RUNNING, Deporte.GIMNASIO, Deporte.CICLISMO));
                p.setActividadesRecomendadas(Set.of(ActividadRecomendada.CARRERA, ActividadRecomendada.ENTRENAMIENTO_FUERZA, ActividadRecomendada.CICLISMO));
                p.setClimas(Set.of(Clima.CALIDO, Clima.TEMPLADO, Clima.FRIO));
                if (nombre.contains("waterproof")) p.setImpermeable(true);
            } else {
                completarFichaLegada(p);
                productoRepository.save(p);
                continue;
            }

            if (p.getTipoUso() == null) p.setTipoUso(TipoUso.ENTRENAMIENTO);
            if (p.getAjuste() == null) p.setAjuste(Ajuste.REGULAR);
            if (nombre.contains("camiseta oficial")) p.setTipoUso(TipoUso.CASUAL);
            if (p.getNivelDeportista() == null) p.setNivelDeportista(NivelDeportista.PRINCIPIANTE);
            if (!p.isPersonalizable() && (nombre.contains("jersey") || nombre.contains("camiseta"))) p.setPersonalizable(true);
            completarFichaLegada(p);
            productoRepository.save(p);
        }
    }

    private void completarFichaLegada(Producto p) {
        String nombre = p.getNombre().toLowerCase(Locale.ROOT);
        if (p.getNivelDeportista() == null) p.setNivelDeportista(NivelDeportista.PRINCIPIANTE);
        if (nombre.contains("jersey") || nombre.contains("camiseta")) p.setPersonalizable(true);
        if (p.getDescripcion() == null || p.getDescripcion().isBlank()) {
            String descripcion = nombre.contains("zapatillas") ? "Calzado de running ligero con exterior de malla y suela para entrenamiento urbano."
                    : nombre.contains("jogger") ? "Pantalón deportivo de pierna ajustada para movilidad, calentamiento y uso diario."
                    : nombre.contains("cortaviento") ? "Casaca ligera para proteger del viento durante entrenamientos al aire libre."
                    : nombre.contains("dry-fit") ? "Polo técnico de secado rápido para sesiones de carrera y gimnasio."
                    : nombre.contains("chimpunes") ? "Calzado con tapones para tracción en superficies de césped."
                    : nombre.contains("camiseta") ? "Camiseta deportiva de secado rápido para entrenar o alentar a tu equipo."
                    : nombre.contains("short") ? "Short ligero para entrenamientos y partidos de alta movilidad."
                    : nombre.contains("medias") ? "Medias deportivas de ajuste firme para carrera y ciclismo."
                    : nombre.contains("mochila") ? "Mochila deportiva con compartimento principal para tus implementos de entrenamiento."
                    : nombre.contains("tomatodo") ? "Botella reutilizable para mantener tu hidratación durante el día."
                    : nombre.contains("gorra") ? "Gorra liviana con visera para actividades y entrenamientos al aire libre."
                    : nombre.contains("guantes") ? "Guantes de entrenamiento con palma de agarre para ejercicios de fuerza."
                    : "Artículo deportivo para entrenamiento y uso recreativo.";
            p.setDescripcion(descripcion);
        }
        if (p.getMaterial() == null || p.getMaterial().isBlank()) {
            String material = nombre.contains("zapatillas") || nombre.contains("chimpunes") ? "Malla textil y suela sintética"
                    : nombre.contains("jogger") ? "Algodón, poliéster y elastano"
                    : nombre.contains("cortaviento") ? "Poliéster con acabado repelente al agua"
                    : nombre.contains("tomatodo") ? "Acero inoxidable y tapa plástica"
                    : nombre.contains("mochila") ? "Poliéster de alta densidad"
                    : nombre.contains("guantes") ? "Tejido elástico y palma sintética antideslizante"
                    : nombre.contains("medias") ? "Poliamida y elastano"
                    : "Poliéster deportivo de secado rápido";
            p.setMaterial(material);
        }
        if (p.getPublicoObjetivo() == null) p.setPublicoObjetivo(PublicoObjetivo.UNISEX);
        if (p.getTallas().isEmpty()) {
            p.setTallas(nombre.contains("tomatodo") || nombre.contains("mochila") || nombre.contains("gorra")
                    ? Set.of("Única") : nombre.contains("guantes") ? Set.of("S", "M", "L")
                    : nombre.contains("medias") ? Set.of("S/M", "L/XL") : Set.of("S", "M", "L", "XL"));
        }
        if (p.getColores().isEmpty()) {
            String color = nombre.contains("zapatillas") ? "Gris"
                    : nombre.contains("jogger") ? "Negro y rojo"
                    : nombre.contains("cortaviento") ? "Gris claro"
                    : nombre.contains("polo técnico") ? "Negro y blanco"
                    : nombre.contains("chimpunes") ? "Negro y azul"
                    : nombre.contains("camiseta") ? "Amarillo"
                    : nombre.contains("short oficial") ? "Negro"
                    : nombre.contains("medias") ? "Negro y azul"
                    : nombre.contains("mochila") ? "Negro"
                    : nombre.contains("tomatodo") ? "Turquesa"
                    : nombre.contains("gorra") ? "Azul marino"
                    : nombre.contains("guantes") ? "Negro" : "Un color";
            p.setColores(Set.of(color));
        }
        if (p.getImagenes().isEmpty() && p.getImagenSrc() != null) p.setImagenes(List.of(p.getImagenSrc()));
    }

    private void limpiarDescripcionesCatalogo() {
        for (Producto p : productoRepository.findAll()) {
            String descripcion = p.getDescripcion();
            if (descripcion == null || descripcion.isBlank()) continue;
            String limpia = descripcion
                    .replace(" Ficha y existencias de carácter demostrativo para el catálogo universitario.", "")
                    .replace(" Ficha comercial demostrativa del proyecto universitario.", "")
                    .replace(" Ficha comercial universitaria.", "")
                    .replace("deportiva demostrativa", "deportiva")
                    .trim();
            if (!limpia.equals(descripcion)) p.setDescripcion(limpia);
        }
    }
}
