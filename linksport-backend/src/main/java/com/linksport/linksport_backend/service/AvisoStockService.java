package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.AvisoStock;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.model.VarianteProducto;
import com.linksport.linksport_backend.repository.AvisoStockRepository;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import com.linksport.linksport_backend.repository.VarianteProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AvisoStockService {
    private final AvisoStockRepository avisoRepository;
    private final UsuarioRepository usuarioRepository;
    private final VarianteProductoRepository varianteRepository;

    public AvisoStockService(AvisoStockRepository avisoRepository, UsuarioRepository usuarioRepository,
            VarianteProductoRepository varianteRepository) {
        this.avisoRepository = avisoRepository;
        this.usuarioRepository = usuarioRepository;
        this.varianteRepository = varianteRepository;
    }

    @Transactional
    public void solicitar(String correo, Long varianteId) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
        VarianteProducto variante = varianteRepository.findById(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La variante ya no existe."));
        if (!variante.isActiva()) throw new ReglaNegocioException("Esta talla y color ya no se venden.");
        if (variante.getStock() > 0) throw new ReglaNegocioException("Esta combinación ya está disponible.");
        if (avisoRepository.findFirstByUsuarioIdAndVarianteIdAndFechaNotificacionIsNull(usuario.getId(), varianteId).isPresent()) return;
        AvisoStock aviso = new AvisoStock();
        aviso.setUsuario(usuario); aviso.setVariante(variante);
        avisoRepository.save(aviso);
    }

    @Transactional
    public void notificarDisponible(VarianteProducto variante) {
        if (variante.getId() == null || variante.getStock() <= 0) return;
        List<AvisoStock> pendientes = avisoRepository.findAllByVarianteIdAndFechaNotificacionIsNull(variante.getId());
        pendientes.forEach(a -> a.setFechaNotificacion(LocalDateTime.now()));
    }

    public List<AvisoStock> notificacionesDe(String correo) { return avisoRepository.notificacionesDe(correo); }
}
