package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.dto.PedidoRequest;
import com.linksport.linksport_backend.dto.VentaResponse;
import com.linksport.linksport_backend.exception.RecursoNoEncontradoException;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.DetalleVenta;
import com.linksport.linksport_backend.model.Producto;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.model.Venta;
import com.linksport.linksport_backend.model.VarianteProducto;
import com.linksport.linksport_backend.model.EstadoPedido;
import com.linksport.linksport_backend.model.SolicitudDevolucion;
import com.linksport.linksport_backend.model.Cupon;
import com.linksport.linksport_backend.model.TipoEntrega;
import com.linksport.linksport_backend.model.DistritoLima;
import com.linksport.linksport_backend.pago.PasarelaPago;
import com.linksport.linksport_backend.pago.ResultadoPago;
import com.linksport.linksport_backend.repository.ProductoRepository;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import com.linksport.linksport_backend.repository.VentaRepository;
import com.linksport.linksport_backend.repository.VarianteProductoRepository;
import com.linksport.linksport_backend.repository.SolicitudDevolucionRepository;
import com.linksport.linksport_backend.repository.CuponRepository;
import com.linksport.linksport_backend.repository.ReembolsoRepository;
import com.linksport.linksport_backend.model.Reembolso;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class VentaService {

    public static final BigDecimal RECARGO_PERSONALIZACION = new BigDecimal("15.00");

    private final VentaRepository ventaRepository;
    private final VarianteProductoRepository varianteRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasarelaPago pasarelaPago;
    private final SolicitudDevolucionRepository devoluciones;
    private final AvisoStockService avisoStockService;
    private final CuponRepository cuponRepository;
    private final ReembolsoRepository reembolsos;

    public VentaService(VentaRepository ventaRepository, ProductoRepository productoRepository,
            VarianteProductoRepository varianteRepository, UsuarioRepository usuarioRepository, PasarelaPago pasarelaPago,
            SolicitudDevolucionRepository devoluciones, AvisoStockService avisoStockService,
            CuponRepository cuponRepository, ReembolsoRepository reembolsos) {
        this.ventaRepository = ventaRepository;
        this.varianteRepository = varianteRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pasarelaPago = pasarelaPago;
        this.devoluciones = devoluciones;
        this.avisoStockService = avisoStockService;
        this.cuponRepository = cuponRepository;
        this.reembolsos = reembolsos;
    }

    /**
     * Procesa una compra del usuario autenticado, TODO en una sola transacción:
     *  1) valida stock y bloquea los productos,
     *  2) calcula subtotal, descuento (por tener sesión iniciada) y total con precios de la BD,
     *  3) cobra con la pasarela de pagos,
     *  4) si el pago es aprobado guarda la venta y descuenta el stock.
     * Si algo falla (stock, datos de pago, pago rechazado) no se guarda nada.
     */
    @Transactional
    public VentaResponse registrar(String correoUsuario, PedidoRequest pedido) {
        if (pedido.claveIdempotencia() != null && !pedido.claveIdempotencia().isBlank()) {
            Venta previa = ventaRepository.buscarPorClaveIdempotencia(pedido.claveIdempotencia().trim()).orElse(null);
            if (previa != null) {
                if (!previa.getUsuario().getCorreo().equalsIgnoreCase(correoUsuario))
                    throw new ReglaNegocioException("La clave del pedido ya fue utilizada.");
                return VentaResponse.de(previa);
            }
        }
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));

        // Combina líneas iguales y mantiene orden de bloqueo por producto para evitar interbloqueos.
        Comparator<ClaveLinea> orden = Comparator.comparing(ClaveLinea::productoId)
                .thenComparing(ClaveLinea::varianteId, Comparator.nullsFirst(Long::compareTo))
                .thenComparing(ClaveLinea::nombrePersonalizado, Comparator.nullsFirst(String::compareTo))
                .thenComparing(ClaveLinea::numeroPersonalizado, Comparator.nullsFirst(Integer::compareTo));
        Map<ClaveLinea, Integer> cantidades = new TreeMap<>(orden);
        int unidadesTotales = 0;
        for (PedidoRequest.ItemPedido item : pedido.items()) {
            if (!pedido.pedidoEquipo() && item.cantidad() > 20) {
                throw new ReglaNegocioException("La cantidad máxima por producto en un pedido individual es 20.");
            }
            String nombre = normalizarNombre(item.nombrePersonalizado());
            Integer numero = item.numeroPersonalizado();
            if ((nombre == null) != (numero == null)) {
                throw new ReglaNegocioException("Para personalizar una camiseta, indica tanto el nombre como el número.");
            }
            unidadesTotales += item.cantidad();
            cantidades.merge(new ClaveLinea(item.productoId(), item.varianteId(), nombre, numero), item.cantidad(), Integer::sum);
        }
        if (!pedido.pedidoEquipo() && cantidades.values().stream().anyMatch(cantidad -> cantidad > 20)) {
            throw new ReglaNegocioException("La cantidad m\u00e1xima por producto en un pedido individual es 20.");
        }
        validarPedidoEquipo(pedido, unidadesTotales);

        Venta venta = new Venta();
        venta.setUsuario(usuario);
        if (pedido.claveIdempotencia() != null && !pedido.claveIdempotencia().isBlank())
            venta.setClaveIdempotencia(pedido.claveIdempotencia().trim());
        venta.setPedidoEquipo(pedido.pedidoEquipo());
        if (pedido.pedidoEquipo()) {
            venta.setNombreEquipo(pedido.nombreEquipo().trim());
            venta.setParticipantesEquipo(pedido.participantesEquipo());
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal subtotalPrendas = BigDecimal.ZERO;
        int unidadesPrendasElegibles = 0;

        for (Map.Entry<ClaveLinea, Integer> e : cantidades.entrySet()) {
            ClaveLinea clave = e.getKey();
            Producto p = productoRepository.buscarParaActualizar(clave.productoId())
                    .orElseThrow(() -> new ReglaNegocioException("El producto " + clave.productoId() + " ya no existe."));
            int cantidad = e.getValue();
            if (p.getStock() < cantidad) {
                throw new ReglaNegocioException("Stock insuficiente para \"" + p.getNombre()
                        + "\". Disponible: " + p.getStock() + ".");
            }
            if (clave.personalizada() && !p.isPersonalizable()) {
                throw new ReglaNegocioException("La prenda \"" + p.getNombre() + "\" no admite personalización.");
            }
            VarianteProducto variante = null;
            boolean tieneVariantes = p.getVariantes().stream().anyMatch(VarianteProducto::isActiva);
            if (tieneVariantes) {
                if (clave.varianteId() == null) {
                    throw new ReglaNegocioException("Selecciona talla y color para \"" + p.getNombre() + "\".");
                }
                variante = varianteRepository.buscarParaActualizar(clave.varianteId(), p.getId())
                        .orElseThrow(() -> new ReglaNegocioException("La talla o el color elegido ya no está disponible."));
                if (variante.getStock() < cantidad) {
                    throw new ReglaNegocioException("Stock insuficiente para talla " + variante.getTalla()
                            + " y color " + variante.getColor() + ". Disponible: " + variante.getStock() + ".");
                }
                variante.setStock(variante.getStock() - cantidad);
            } else if (clave.varianteId() != null) {
                throw new ReglaNegocioException("La variante elegida no corresponde a una talla/color activo.");
            }
            p.setStock(p.getStock() - cantidad);

            DetalleVenta d = new DetalleVenta();
            d.setVenta(venta);
            d.setProducto(p);
            d.setCantidad(cantidad);
            d.setNombrePersonalizado(clave.nombrePersonalizado());
            d.setNumeroPersonalizado(clave.numeroPersonalizado());
            if (variante != null) {
                d.setVariante(variante);
                d.setTallaVendida(variante.getTalla());
                d.setColorVendido(variante.getColor());
            }
            BigDecimal precioUnitario = p.getPrecio().add(clave.personalizada() ? RECARGO_PERSONALIZACION : BigDecimal.ZERO);
            d.setPrecioUnitario(precioUnitario);
            d.setCostoUnitario(p.getCostoAdquisicion());
            venta.getDetalles().add(d);

            subtotal = subtotal.add(precioUnitario.multiply(BigDecimal.valueOf(cantidad)));
            if (!Boolean.TRUE.equals(p.getEnOferta())) {
                subtotalPrendas = subtotalPrendas.add(p.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
                unidadesPrendasElegibles += cantidad;
            }
        }

        if (pedido.pedidoEquipo() && unidadesPrendasElegibles < 10)
            throw new ReglaNegocioException("Un pedido colectivo requiere al menos 10 prendas elegibles.");
        Cupon cupon = null;
        BigDecimal descuento;
        if (pedido.codigoCupon() != null && !pedido.codigoCupon().isBlank()) {
            String codigo = pedido.codigoCupon().trim().toUpperCase(java.util.Locale.ROOT);
            cupon = cuponRepository.buscarParaActualizar(codigo)
                    .orElseThrow(() -> new ReglaNegocioException("El cupón no existe o no está disponible."));
            if (!cupon.estaVigente(java.time.LocalDate.now())
                    || cupon.getUsos() + ventaRepository.usosPendientesCupon(cupon.getCodigo()) >= cupon.getMaximoUsos())
                throw new ReglaNegocioException("El cupón ya no está disponible.");
            if ("BIENVENIDA10".equals(cupon.getCodigo())
                    && (ventaRepository.clienteYaUsoCupon(correoUsuario, cupon.getCodigo())
                    || ventaRepository.clienteTieneCompraAprobada(correoUsuario))) {
                throw new ReglaNegocioException("El cup\u00f3n de bienvenida solo puede usarse una vez por cliente.");
            }
            if ("EQUIPO20".equals(cupon.getCodigo()) && !pedido.pedidoEquipo()) {
                throw new ReglaNegocioException("EQUIPO20 solo aplica a pedidos colectivos.");
            }
            if ("EQUIPO20".equals(cupon.getCodigo()) && unidadesPrendasElegibles < 10)
                throw new ReglaNegocioException("EQUIPO20 requiere al menos 10 prendas elegibles.");
            if (subtotalPrendas.compareTo(cupon.getCompraMinima()) < 0)
                throw new ReglaNegocioException("El cupón requiere una compra mínima de S/. " + cupon.getCompraMinima() + ".");
            if (subtotalPrendas.signum() <= 0)
                throw new ReglaNegocioException("El cupón no aplica a productos que ya están en oferta.");
            descuento = subtotalPrendas.multiply(BigDecimal.valueOf(cupon.getPorcentaje()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else descuento = BigDecimal.ZERO.setScale(2);
        if (descuento.signum() > 0 && subtotalPrendas.signum() > 0) {
            for (DetalleVenta linea : venta.getDetalles()) {
                if (!Boolean.TRUE.equals(linea.getProducto().getEnOferta())) {
                    BigDecimal descuentoLinea = descuento.multiply(linea.getProducto().getPrecio())
                            .divide(subtotalPrendas, 2, RoundingMode.HALF_UP);
                    linea.setDescuentoUnitario(descuentoLinea);
                }
            }
        }
        TipoEntrega tipoEntrega = pedido.tipoEntrega() == null ? TipoEntrega.RECOJO_TIENDA : pedido.tipoEntrega();
        BigDecimal costoEnvio = BigDecimal.ZERO;
        DistritoLima distrito = pedido.distrito();
        String direccion = pedido.direccionEntrega() == null ? null : pedido.direccionEntrega().trim();
        if (tipoEntrega == TipoEntrega.DELIVERY) {
            if (distrito == null) throw new ReglaNegocioException("Selecciona tu distrito de Lima Metropolitana.");
            if (direccion == null || direccion.length() < 8 || direccion.length() > 200)
                throw new ReglaNegocioException("Ingresa una dirección de entrega válida (8 a 200 caracteres).");
            if (subtotalPrendas.subtract(descuento).compareTo(new BigDecimal("250.00")) < 0) costoEnvio = distrito.getTarifa();
        } else {
            distrito = null;
            direccion = null;
        }
        BigDecimal total = subtotal.subtract(descuento).add(costoEnvio);

        // Cobro: si los datos son inválidos lanza ReglaNegocioException(campo, mensaje)
        ResultadoPago resultado = pasarelaPago.procesar(pedido.pago(), total);
        if (!resultado.aprobado() && !resultado.pendiente()) {
            throw new ReglaNegocioException(resultado.mensaje());
        }
        if (cupon != null && resultado.aprobado()) {
            cupon.setUsos(cupon.getUsos() + 1);
        }
        if (cupon != null) venta.setCodigoCupon(cupon.getCodigo());

        venta.setSubtotal(subtotal);
        venta.setDescuento(descuento);
        venta.setTotalPagar(total);
        venta.setTipoEntrega(tipoEntrega);
        venta.setDistritoEntrega(distrito);
        venta.setDireccionEntrega(direccion);
        venta.setCostoEnvio(costoEnvio);
        venta.setMetodoPago(pedido.pago().metodo());
        venta.setDetallePago(resultado.detalle());
        venta.setReferenciaPago(resultado.referencia());
        venta.setEstadoPago(resultado.pendiente() ? com.linksport.linksport_backend.model.EstadoPago.PENDIENTE
                : com.linksport.linksport_backend.model.EstadoPago.APROBADO);
        if (resultado.pendiente()) {
            venta.setEstado(EstadoPedido.PENDIENTE_PAGO);
            venta.setReservaHasta(java.time.LocalDateTime.now().plusMinutes(30));
        }
        if (tipoEntrega == TipoEntrega.RECOJO_TIENDA && resultado.aprobado()) {
            venta.setCodigoRecojo(java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(java.util.Locale.ROOT));
        }
        return VentaResponse.de(ventaRepository.save(venta));
    }

    private void validarPedidoEquipo(PedidoRequest pedido, int unidadesTotales) {
        if (pedido.pedidoEquipo()) {
            if (pedido.nombreEquipo() == null || pedido.nombreEquipo().isBlank()) {
                throw new ReglaNegocioException("Indica el nombre del equipo para registrar el pedido colectivo.");
            }
            if (pedido.participantesEquipo() == null || pedido.participantesEquipo() < 2
                    || pedido.participantesEquipo() > 100) {
                throw new ReglaNegocioException("Indica entre 2 y 100 integrantes para el pedido colectivo.");
            }
            if (unidadesTotales < pedido.participantesEquipo()) {
                throw new ReglaNegocioException("Agrega al menos una unidad por integrante del equipo.");
            }
        } else if ((pedido.nombreEquipo() != null && !pedido.nombreEquipo().isBlank())
                || pedido.participantesEquipo() != null) {
            throw new ReglaNegocioException("Activa el pedido colectivo para indicar los datos del equipo.");
        }
    }

    private String normalizarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) return null;
        String limpio = nombre.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2 || !limpio.matches("[\\p{L}\\p{N} .'-]{2,16}")) {
            throw new ReglaNegocioException("El nombre personalizado debe tener 2 a 16 letras o números.");
        }
        return limpio.toUpperCase(java.util.Locale.ROOT);
    }

    private record ClaveLinea(Long productoId, Long varianteId, String nombrePersonalizado, Integer numeroPersonalizado) {
        boolean personalizada() { return nombrePersonalizado != null && numeroPersonalizado != null; }
    }

    /** Pedidos del usuario autenticado (cada usuario solo ve los suyos). */
    public List<VentaResponse> listarDe(String correoUsuario) {
        return ventaRepository.listarPorCorreo(correoUsuario).stream().map(VentaResponse::de).toList();
    }

    @Transactional
    public void cancelar(Long ventaId, String correo) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (!venta.getUsuario().getCorreo().equalsIgnoreCase(correo)) throw new ReglaNegocioException("No puedes modificar este pedido.");
        if (venta.getEstado() != EstadoPedido.PENDIENTE_PAGO && venta.getEstado() != EstadoPedido.PENDIENTE_DESPACHO
                && venta.getEstado() != EstadoPedido.PREPARADO)
            throw new ReglaNegocioException("Solo se puede solicitar la cancelación antes del despacho o recojo.");
        if (venta.isPersonalizacionIniciada()) throw new ReglaNegocioException("No se puede cancelar: la personalización ya comenzó.");
        if (venta.getEstadoPago() == com.linksport.linksport_backend.model.EstadoPago.PENDIENTE) {
            reponer(venta);
            venta.setEstadoPago(com.linksport.linksport_backend.model.EstadoPago.RECHAZADO);
            venta.setReservaHasta(null);
            venta.setEstado(EstadoPedido.CANCELADO);
            return;
        }
        venta.setEstadoPrevioCancelacion(venta.getEstado());
        venta.setEstado(EstadoPedido.CANCELACION_SOLICITADA);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void resolverCancelacion(Long ventaId, boolean aprobar, String actor) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (venta.getEstado() != EstadoPedido.CANCELACION_SOLICITADA)
            throw new ReglaNegocioException("No hay una solicitud de cancelación pendiente.");
        if (!aprobar) {
            venta.setEstado(venta.getEstadoPrevioCancelacion() == null ? EstadoPedido.PENDIENTE_DESPACHO : venta.getEstadoPrevioCancelacion());
            venta.setEstadoPrevioCancelacion(null);
            return;
        }
        reponer(venta);
        if (venta.getEstadoPago() == com.linksport.linksport_backend.model.EstadoPago.APROBADO)
            registrarReembolso(venta, null, venta.getTotalPagar().subtract(venta.getMontoReembolsado()), actor);
        venta.setEstado(EstadoPedido.CANCELADO);
        venta.setEstadoPrevioCancelacion(null);
    }

    private void registrarReembolso(Venta venta, SolicitudDevolucion devolucion, BigDecimal monto, String actor) {
        if (monto.signum() <= 0 || venta.getMontoReembolsado().add(monto).compareTo(venta.getTotalPagar()) > 0)
            throw new ReglaNegocioException("El reembolso supera el importe realmente pagado.");
        reembolsos.save(new Reembolso(venta, devolucion, monto, actor));
        BigDecimal acumulado = venta.getMontoReembolsado().add(monto);
        venta.setMontoReembolsado(acumulado);
        venta.setEstadoPago(acumulado.compareTo(venta.getTotalPagar()) == 0
                ? com.linksport.linksport_backend.model.EstadoPago.REEMBOLSADO
                : com.linksport.linksport_backend.model.EstadoPago.REEMBOLSO_PARCIAL);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public void cambiarEstado(Long ventaId, EstadoPedido nuevo) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (venta.getEstadoPago() != com.linksport.linksport_backend.model.EstadoPago.APROBADO)
            throw new ReglaNegocioException("No se puede preparar ni despachar un pedido sin pago aprobado.");
        boolean valido = (venta.getEstado() == EstadoPedido.PENDIENTE_DESPACHO && nuevo == EstadoPedido.PREPARADO)
                || (venta.getEstado() == EstadoPedido.PREPARADO && nuevo == EstadoPedido.DESPACHADO
                    && venta.getTipoEntrega() == TipoEntrega.DELIVERY)
                || (venta.getEstado() == EstadoPedido.DESPACHADO && nuevo == EstadoPedido.ENTREGADO
                    && venta.getTipoEntrega() == TipoEntrega.DELIVERY);
        if (!valido) throw new ReglaNegocioException("La transición de estado no está permitida.");
        if (nuevo == EstadoPedido.PREPARADO && venta.getDetalles().stream().anyMatch(d -> d.getNombrePersonalizado() != null))
            venta.setPersonalizacionIniciada(true);
        if (nuevo == EstadoPedido.ENTREGADO) {
            venta.setFechaEntrega(java.time.LocalDateTime.now());
            venta.setResponsableEntrega(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName());
        }
        venta.setEstado(nuevo);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void confirmarPagoTransferencia(Long ventaId) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (venta.getEstadoPago() != com.linksport.linksport_backend.model.EstadoPago.PENDIENTE
                || venta.getReservaHasta() == null || venta.getReservaHasta().isBefore(java.time.LocalDateTime.now()))
            throw new ReglaNegocioException("La reserva venció o el pago ya fue procesado.");
        if (venta.getCodigoCupon() != null) {
            Cupon cupon = cuponRepository.buscarParaActualizar(venta.getCodigoCupon())
                    .orElseThrow(() -> new ReglaNegocioException("El cupón ya no está disponible."));
            if (cupon.getUsos() + ventaRepository.otrosUsosPendientesCupon(cupon.getCodigo(), venta.getId()) >= cupon.getMaximoUsos()
                    || ventaRepository.clienteUsoOtroPedidoCupon(venta.getUsuario().getCorreo(), cupon.getCodigo(), venta.getId()))
                throw new ReglaNegocioException("El cupón ya no está disponible para este pedido.");
            cupon.setUsos(cupon.getUsos() + 1);
        }
        venta.setEstadoPago(com.linksport.linksport_backend.model.EstadoPago.APROBADO);
        venta.setReservaHasta(null);
        venta.setEstado(EstadoPedido.PENDIENTE_DESPACHO);
        if (venta.getTipoEntrega() == TipoEntrega.RECOJO_TIENDA)
            venta.setCodigoRecojo(java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(java.util.Locale.ROOT));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public void confirmarRecojo(Long ventaId, String codigo, String responsable) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (venta.getEstadoPago() != com.linksport.linksport_backend.model.EstadoPago.APROBADO
                || venta.getEstado() != EstadoPedido.PREPARADO || venta.getTipoEntrega() != TipoEntrega.RECOJO_TIENDA)
            throw new ReglaNegocioException("El pedido no está pagado y listo para recojo.");
        if (venta.getCodigoRecojo() == null || codigo == null || !venta.getCodigoRecojo().equalsIgnoreCase(codigo.trim()))
            throw new ReglaNegocioException("El código de recojo no es válido.");
        venta.setCodigoRecojo(null);
        venta.setEstado(EstadoPedido.ENTREGADO);
        venta.setFechaEntrega(java.time.LocalDateTime.now());
        venta.setResponsableEntrega(responsable);
    }

    @Transactional
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 60000)
    public void expirarReservas() {
        for (Venta candidata : ventaRepository.reservasVencidas(com.linksport.linksport_backend.model.EstadoPago.PENDIENTE,
                java.time.LocalDateTime.now())) {
            Venta venta = ventaRepository.buscarParaActualizar(candidata.getId()).orElse(null);
            if (venta == null || venta.getEstadoPago() != com.linksport.linksport_backend.model.EstadoPago.PENDIENTE
                    || venta.getReservaHasta() == null || venta.getReservaHasta().isAfter(java.time.LocalDateTime.now())) continue;
            reponer(venta);
            venta.setEstadoPago(com.linksport.linksport_backend.model.EstadoPago.RECHAZADO);
            venta.setEstado(EstadoPedido.CANCELADO);
            venta.setReservaHasta(null);
        }
    }

    @Transactional
    public void solicitarDevolucion(Long ventaId, Long detalleId, int cantidad, String motivo, String tipo, String correo) {
        Venta venta = ventaRepository.buscarParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (!venta.getUsuario().getCorreo().equalsIgnoreCase(correo)) throw new ReglaNegocioException("No puedes modificar este pedido.");
        if (venta.getEstado() != EstadoPedido.ENTREGADO || venta.getFechaEntrega() == null) throw new ReglaNegocioException("Solo se aceptan solicitudes de pedidos entregados.");
        boolean defecto = "DEFECTO".equals(tipo);
        long dias = java.time.temporal.ChronoUnit.DAYS.between(venta.getFechaEntrega().toLocalDate(), java.time.LocalDate.now());
        long plazo = defecto ? 30 : 7;
        if (dias < 0 || dias > plazo) throw new ReglaNegocioException("El plazo para esta solicitud ya venció.");
        DetalleVenta detalle = venta.getDetalles().stream().filter(d -> d.getId().equals(detalleId)).findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("Línea del pedido no encontrada."));
        if (cantidad < 1 || devoluciones.cantidadComprometida(detalleId) + cantidad > detalle.getCantidad())
            throw new ReglaNegocioException("La cantidad supera las unidades disponibles para devolución.");
        if (detalle.getNombrePersonalizado() != null && !defecto)
            throw new ReglaNegocioException("Las prendas personalizadas solo admiten reclamos por defectos o errores de Link Sport.");
        if (motivo == null || motivo.isBlank() || motivo.length() > 500) throw new ReglaNegocioException("Indica un motivo de hasta 500 caracteres.");
        SolicitudDevolucion solicitud = new SolicitudDevolucion();
        solicitud.setVenta(venta); solicitud.setDetalle(detalle); solicitud.setCantidad(cantidad); solicitud.setMotivo(motivo.trim());
        solicitud.setTipo(defecto ? "DEFECTO" : "DEVOLUCION");
        BigDecimal netoUnitario = detalle.getPrecioUnitario().subtract(detalle.getDescuentoUnitario()).max(BigDecimal.ZERO);
        solicitud.setImporteReembolso(netoUnitario.multiply(BigDecimal.valueOf(cantidad)));
        devoluciones.save(solicitud);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public void inspeccionarDevolucion(Long id, boolean condicionesDeVenta, String actor) {
        SolicitudDevolucion solicitud = devoluciones.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada."));
        if (!"PENDIENTE".equals(solicitud.getEstado())) throw new ReglaNegocioException("La solicitud ya fue inspeccionada o resuelta.");
        solicitud.setInspeccionadoPor(actor);
        solicitud.setCondicionVenta(condicionesDeVenta ? "VENTA" : "NO_VENTA");
        solicitud.setEstado(condicionesDeVenta ? "INSPECCIONADA_APROBABLE" : "INSPECCIONADA_NO_APROBABLE");
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void resolverDevolucion(Long id, boolean aprobar) {
        SolicitudDevolucion solicitud = devoluciones.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada."));
        Venta venta = ventaRepository.buscarParaActualizar(solicitud.getVenta().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        if (!"INSPECCIONADA_APROBABLE".equals(solicitud.getEstado()) && !"INSPECCIONADA_NO_APROBABLE".equals(solicitud.getEstado()))
            throw new ReglaNegocioException("La solicitud debe recibirse e inspeccionarse antes de resolverla.");
        if (aprobar && !"INSPECCIONADA_APROBABLE".equals(solicitud.getEstado()))
            throw new ReglaNegocioException("Solo se reincorporan y reembolsan prendas aptas para la venta.");
        if (aprobar) {
            DetalleVenta detalle = solicitud.getDetalle();
            Producto producto = productoRepository.buscarParaActualizar(detalle.getProducto().getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado."));
            producto.setStock(producto.getStock() + solicitud.getCantidad());
            if (detalle.getVariante() != null) {
                VarianteProducto variante = varianteRepository.buscarParaActualizar(detalle.getVariante().getId(), producto.getId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("Variante no encontrada."));
                int antes = variante.getStock();
                variante.setStock(variante.getStock() + solicitud.getCantidad());
                if (antes == 0) avisoStockService.notificarDisponible(variante);
            }
            registrarReembolso(venta, solicitud, solicitud.getImporteReembolso(),
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName());
            solicitud.setEstado("APROBADA");
        } else solicitud.setEstado("RECHAZADA");
    }

    private void reponer(Venta venta) {
        for (DetalleVenta detalle : venta.getDetalles()) {
            Producto producto = productoRepository.buscarParaActualizar(detalle.getProducto().getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado."));
            producto.setStock(producto.getStock() + detalle.getCantidad());
            if (detalle.getVariante() != null) {
                VarianteProducto variante = varianteRepository.buscarParaActualizar(detalle.getVariante().getId(), producto.getId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("Variante no encontrada."));
                int antes = variante.getStock();
                variante.setStock(variante.getStock() + detalle.getCantidad());
                if (antes == 0) avisoStockService.notificarDisponible(variante);
            }
        }
    }

    /** Todas las ventas: ADMIN y VENDEDOR. */
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public List<VentaResponse> listarTodas() {
        return ventaRepository.listarTodas().stream().map(VentaResponse::de).toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public List<SolicitudDevolucion> devolucionesPendientes() { return devoluciones.pendientes(); }
}
