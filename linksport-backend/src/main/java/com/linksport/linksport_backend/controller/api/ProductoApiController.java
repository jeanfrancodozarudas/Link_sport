package com.linksport.linksport_backend.controller.api;

import com.linksport.linksport_backend.dto.ProductoForm;
import com.linksport.linksport_backend.dto.ProductoResponse;
import com.linksport.linksport_backend.model.ActividadRecomendada;
import com.linksport.linksport_backend.model.Ajuste;
import com.linksport.linksport_backend.model.Clima;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.model.TipoUso;
import com.linksport.linksport_backend.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catálogo vía API. GET es público; POST/PUT/DELETE exigen JWT con rol ADMIN
 * (regla en SecurityConfig + @PreAuthorize en ProductoService).
 */
@RestController
@RequestMapping("/api/productos")
public class ProductoApiController {

    private final ProductoService productoService;

    public ProductoApiController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<ProductoResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Deporte deporte,
            @RequestParam(required = false) ActividadRecomendada actividad,
            @RequestParam(required = false) TipoUso tipoUso,
            @RequestParam(required = false) Ajuste ajuste,
            @RequestParam(required = false) Clima clima,
            @RequestParam(required = false) Boolean transpirable,
            @RequestParam(required = false) Boolean elastico,
            @RequestParam(required = false) Boolean compresivo,
            @RequestParam(required = false) Boolean impermeable) {
        return productoService.filtrar(q, deporte, actividad, tipoUso, ajuste, clima,
                transpirable, elastico, compresivo, impermeable);
    }

    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return productoService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoResponse crear(@Valid @RequestBody ProductoForm producto) {
        return productoService.crear(producto);
    }

    @PutMapping("/{id}")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoForm producto) {
        return productoService.actualizar(id, producto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}
