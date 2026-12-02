package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.dto.ProductoResponse;
import com.linksport.linksport_backend.dto.SuscripcionForm;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.NivelDeportista;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.service.UsuarioService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import com.linksport.linksport_backend.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Página principal pública de la tienda. */
@Controller
public class HomeController {

    private final ProductoService productoService;
    private final UsuarioService usuarioService;

    public HomeController(ProductoService productoService, UsuarioService usuarioService) {
        this.productoService = productoService;
        this.usuarioService = usuarioService;
    }

    @GetMapping({"/", "/catalogo"})
    public String inicio(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Deporte deporte,
            @RequestParam(required = false) ActividadRecomendada actividad,
            @RequestParam(required = false) TipoUso tipoUso,
            @RequestParam(required = false) Ajuste ajuste,
            @RequestParam(required = false) Clima clima,
            @RequestParam(required = false) Boolean transpirable,
            @RequestParam(required = false) Boolean elastico,
            @RequestParam(required = false) Boolean compresivo,
            @RequestParam(required = false) Boolean impermeable,
            @RequestParam(required = false) PublicoObjetivo publicoObjetivo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(defaultValue = "false") boolean ofertas,
            Authentication autenticacion,
            HttpServletRequest request,
            Model model) {
        List<ProductoResponse> todos = productoService.filtrar(q, deporte, actividad, tipoUso, ajuste, clima,
                transpirable, elastico, compresivo, impermeable);
        if (publicoObjetivo != null) todos = todos.stream()
                .filter(p -> p.publicoObjetivo() == publicoObjetivo || p.publicoObjetivo() == PublicoObjetivo.UNISEX).toList();
        if (categoria != null && !categoria.isBlank()) todos = todos.stream()
                .filter(p -> p.categoriaNombre().equalsIgnoreCase(categoria.trim())).toList();
        if (marca != null && !marca.isBlank()) todos = todos.stream()
                .filter(p -> p.marca() != null && p.marca().equalsIgnoreCase(marca.trim())).toList();
        if (ofertas) todos = todos.stream().filter(ProductoResponse::enOferta).toList();

        // Secciones dinámicas por nombre de categoría (ya no hay ids 1/2/3 "quemados" en el código)
        Map<String, List<ProductoResponse>> secciones = todos.stream()
                .collect(Collectors.groupingBy(ProductoResponse::categoriaNombre, LinkedHashMap::new,
                        Collectors.toList()));

        model.addAttribute("destacados", todos.stream().filter(ProductoResponse::destacado).limit(4).toList());
        model.addAttribute("productosCatalogo", todos);
        model.addAttribute("ofertas", todos.stream().filter(ProductoResponse::enOferta).limit(4).toList());
        model.addAttribute("categorias", productoService.listar().stream().map(ProductoResponse::categoriaNombre).distinct().sorted().toList());
        model.addAttribute("marcas", productoService.listar().stream().map(ProductoResponse::marca)
                .filter(m -> m != null && !m.isBlank()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList());
        model.addAttribute("coleccionPrincipiantes", todos.stream()
                .filter(p -> p.nivelDeportista() == NivelDeportista.PRINCIPIANTE).limit(4).toList());
        model.addAttribute("coleccionExperimentados", todos.stream()
                .filter(p -> p.nivelDeportista() == NivelDeportista.AVANZADO).limit(4).toList());
        boolean clienteAutenticado = autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
        model.addAttribute("recomendados", clienteAutenticado
                ? productoService.recomendar(usuarioService.obtenerDeportesPractica(autenticacion.getName()))
                : List.of());
        model.addAttribute("secciones", secciones);
        model.addAttribute("deportes", Deporte.values());
        model.addAttribute("actividades", ActividadRecomendada.values());
        model.addAttribute("tiposUso", TipoUso.values());
        model.addAttribute("ajustes", Ajuste.values());
        model.addAttribute("climas", Clima.values());
        model.addAttribute("filtroQ", q);
        model.addAttribute("filtroDeporte", deporte);
        model.addAttribute("filtroActividad", actividad);
        model.addAttribute("filtroTipoUso", tipoUso);
        model.addAttribute("filtroAjuste", ajuste);
        model.addAttribute("filtroClima", clima);
        model.addAttribute("filtroTranspirable", Boolean.TRUE.equals(transpirable));
        model.addAttribute("filtroElastico", Boolean.TRUE.equals(elastico));
        model.addAttribute("filtroCompresivo", Boolean.TRUE.equals(compresivo));
        model.addAttribute("filtroImpermeable", Boolean.TRUE.equals(impermeable));
        model.addAttribute("filtroPublico", publicoObjetivo);
        model.addAttribute("filtroCategoria", categoria);
        model.addAttribute("filtroMarca", marca);
        model.addAttribute("soloOfertas", ofertas);
        if (!model.containsAttribute("suscripcionForm")) {
            model.addAttribute("suscripcionForm", new SuscripcionForm());
        }
        return "/catalogo".equals(request.getRequestURI()) ? "catalogo" : "index";
    }
}
