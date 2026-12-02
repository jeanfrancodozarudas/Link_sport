package com.linksport.linksport_backend.controller.web;

import com.linksport.linksport_backend.dto.ProductoForm;
import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.model.PublicoObjetivo;
import com.linksport.linksport_backend.model.NivelDeportista;
import com.linksport.linksport_backend.service.CategoriaService;
import com.linksport.linksport_backend.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/** CRUD de productos (solo ADMIN: protegido por /admin/** en SecurityConfig). */
@Controller
@RequestMapping("/admin/productos")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductoController {

    private final ProductoService productoService;
    private final CategoriaService categoriaService;

    public AdminProductoController(ProductoService productoService, CategoriaService categoriaService) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("productos", productoService.listarAdministracion());
        return "admin/productos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        ProductoForm form = new ProductoForm();
        form.setDeportes(Set.of(Deporte.RUNNING));
        form.setActividadesRecomendadas(Set.of(ActividadRecomendada.CARRERA));
        form.setTipoUso(TipoUso.ENTRENAMIENTO);
        form.setAjuste(Ajuste.REGULAR);
        form.setClimas(Set.of(Clima.TEMPLADO));
        form.setPublicoObjetivo(PublicoObjetivo.UNISEX);
        model.addAttribute("productoForm", form);
        model.addAttribute("categorias", categoriaService.listar());
        agregarOpciones(model);
        return "admin/productos/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("productoForm", productoService.obtenerParaEditar(id));
        model.addAttribute("categorias", categoriaService.listar());
        agregarOpciones(model);
        return "admin/productos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("productoForm") ProductoForm form, BindingResult result,
            Model model, RedirectAttributes flash) {

        if (!result.hasErrors()) {
            try {
                if (form.getId() == null) {
                    productoService.crear(form);
                } else {
                    productoService.actualizar(form.getId(), form);
                }
                flash.addFlashAttribute("mensajeExito", "Producto guardado correctamente.");
                return "redirect:/admin/productos";
            } catch (ReglaNegocioException e) {
                if (e.getCampo() != null) {
                    result.rejectValue(e.getCampo(), "regla", e.getMessage());
                } else {
                    result.reject("regla", e.getMessage());
                }
            } catch (RecursoNoEncontradoException e) {
                flash.addFlashAttribute("mensajeError", e.getMessage());
                return "redirect:/admin/productos";
            }
        }
        model.addAttribute("categorias", categoriaService.listar());
        agregarOpciones(model);
        return "admin/productos/form";
    }

    private void agregarOpciones(Model model) {
        model.addAttribute("deportes", Deporte.values());
        model.addAttribute("actividades", ActividadRecomendada.values());
        model.addAttribute("tiposUso", TipoUso.values());
        model.addAttribute("ajustes", Ajuste.values());
        model.addAttribute("climas", Clima.values());
        model.addAttribute("publicosObjetivo", PublicoObjetivo.values());
        model.addAttribute("nivelesDeportista", NivelDeportista.values());
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Long id, RedirectAttributes flash) {
        try {
            productoService.eliminar(id);
            flash.addFlashAttribute("mensajeExito", "Producto eliminado correctamente.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/admin/productos";
    }
}
