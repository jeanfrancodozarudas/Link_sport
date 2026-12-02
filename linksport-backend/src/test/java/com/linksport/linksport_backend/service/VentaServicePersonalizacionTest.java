package com.linksport.linksport_backend.service;

import com.linksport.linksport_backend.dto.PagoRequest;
import com.linksport.linksport_backend.dto.PedidoRequest;
import com.linksport.linksport_backend.dto.VentaResponse;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.Categoria;
import com.linksport.linksport_backend.model.MetodoPago;
import com.linksport.linksport_backend.model.Producto;
import com.linksport.linksport_backend.model.Usuario;
import com.linksport.linksport_backend.model.Venta;
import com.linksport.linksport_backend.model.VarianteProducto;
import com.linksport.linksport_backend.model.Cupon;
import com.linksport.linksport_backend.model.DetalleVenta;
import com.linksport.linksport_backend.model.EstadoPedido;
import com.linksport.linksport_backend.model.DistritoLima;
import com.linksport.linksport_backend.model.TipoEntrega;
import com.linksport.linksport_backend.pago.PasarelaPago;
import com.linksport.linksport_backend.pago.ResultadoPago;
import com.linksport.linksport_backend.repository.ProductoRepository;
import com.linksport.linksport_backend.repository.UsuarioRepository;
import com.linksport.linksport_backend.repository.VentaRepository;
import com.linksport.linksport_backend.repository.VarianteProductoRepository;
import com.linksport.linksport_backend.repository.SolicitudDevolucionRepository;
import com.linksport.linksport_backend.service.AvisoStockService;
import com.linksport.linksport_backend.repository.CuponRepository;
import com.linksport.linksport_backend.repository.ReembolsoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class VentaServicePersonalizacionTest {

    private final VentaRepository ventas = mock(VentaRepository.class);
    private final ProductoRepository productos = mock(ProductoRepository.class);
    private final VarianteProductoRepository variantes = mock(VarianteProductoRepository.class);
    private final SolicitudDevolucionRepository devoluciones = mock(SolicitudDevolucionRepository.class);
    private final AvisoStockService avisosStock = mock(AvisoStockService.class);
    private final CuponRepository cupones = mock(CuponRepository.class);
    private final ReembolsoRepository reembolsos = mock(ReembolsoRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasarelaPago pasarela = mock(PasarelaPago.class);
    private VentaService servicio;

    @BeforeEach
    void setUp() {
        servicio = new VentaService(ventas, productos, variantes, usuarios, pasarela, devoluciones, avisosStock, cupones, reembolsos);
        Usuario usuario = new Usuario("Cliente", "cliente@linksport.com", "hash", null);
        when(usuarios.findByCorreoIgnoreCase("cliente@linksport.com")).thenReturn(Optional.of(usuario));
    }

    @Test
    void rechazaPersonalizacionEnProductoNoPersonalizable() {
        Producto producto = producto(false);
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto));
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 1, "ANA", 7)),
                pago(), false, null, null);

        assertThrows(ReglaNegocioException.class, () -> servicio.registrar("cliente@linksport.com", pedido));
        assertEquals(10, producto.getStock());
    }

    @Test
    void cobraRecargoYGuardaDatosDelPedidoColectivo() {
        Producto producto = producto(true);
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto));
        when(pasarela.procesar(eq(pago()), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.aprobado("SIM-123", "Yape ****4321"));
        when(ventas.save(any(Venta.class))).thenAnswer(invocacion -> {
            Venta venta = invocacion.getArgument(0);
            venta.setId(50L);
            return venta;
        });
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 10, "ANA", 7)),
                pago(), true, "Halcones", 2);

        VentaResponse respuesta = servicio.registrar("cliente@linksport.com", pedido);

        assertTrue(respuesta.pedidoEquipo());
        assertEquals("Halcones", respuesta.nombreEquipo());
        assertEquals(2, respuesta.participantesEquipo());
        assertEquals("ANA", respuesta.lineas().getFirst().nombrePersonalizado());
        assertEquals(0, new BigDecimal("115.00").compareTo(respuesta.lineas().getFirst().precioUnitario()));
        assertEquals(0, producto.getStock());
    }

    @Test
    void rechazaPedidoDeEquipoConMenosUnidadesQueIntegrantes() {
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 2, null, null)),
                pago(), true, "Halcones", 3);

        assertThrows(ReglaNegocioException.class, () -> servicio.registrar("cliente@linksport.com", pedido));
    }

    @Test
    void bloqueaYDescuentaLaVarianteElegida() {
        Producto producto = producto(false);
        VarianteProducto variante = new VarianteProducto();
        variante.setId(77L); variante.setTalla("M"); variante.setColor("Negro");
        variante.setStock(2); variante.setProducto(producto); producto.getVariantes().add(variante);
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto));
        when(variantes.buscarParaActualizar(77L, 1L)).thenReturn(Optional.of(variante));
        when(pasarela.procesar(eq(pago()), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.aprobado("SIM-456", "Yape ****4321"));
        when(ventas.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 1, null, null, 77L)),
                pago(), false, null, null);

        VentaResponse respuesta = servicio.registrar("cliente@linksport.com", pedido);

        assertEquals(1, variante.getStock());
        assertEquals("M", respuesta.lineas().getFirst().talla());
        assertEquals("Negro", respuesta.lineas().getFirst().color());
    }

    @Test
    void aplicaCuponCondicionalYConsumeUsoSoloTrasPagoAprobado() {
        Producto producto = producto(false);
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto));
        Cupon cupon = new Cupon("AHORRO20", 20, new BigDecimal("90.00"), 10);
        when(cupones.buscarParaActualizar("AHORRO20")).thenReturn(Optional.of(cupon));
        when(pasarela.procesar(eq(pago()), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.aprobado("SIM-789", "Yape ****4321"));
        when(ventas.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 1, null, null)),
                pago(), false, null, null, "clave-demo", "AHORRO20");

        VentaResponse respuesta = servicio.registrar("cliente@linksport.com", pedido);

        assertEquals(0, new BigDecimal("80.00").compareTo(respuesta.total()));
        assertEquals(1, cupon.getUsos());
        verify(cupones).buscarParaActualizar("AHORRO20");
    }

    @Test
    void rechazaElSegundoUsoDelCuponDeBienvenidaPorElMismoCliente() {
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto(false)));
        when(cupones.buscarParaActualizar("BIENVENIDA10"))
                .thenReturn(Optional.of(new Cupon("BIENVENIDA10", 10, BigDecimal.ZERO, Integer.MAX_VALUE)));
        when(ventas.clienteYaUsoCupon("cliente@linksport.com", "BIENVENIDA10")).thenReturn(true);
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 1, null, null)),
                pago(), false, null, null, "bienvenida-repetida", "BIENVENIDA10");

        assertThrows(ReglaNegocioException.class, () -> servicio.registrar("cliente@linksport.com", pedido));
        verify(pasarela, org.mockito.Mockito.never()).procesar(any(), any());
    }

    @Test
    void elCuponDeEquipoRequiereUnPedidoColectivo() {
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto(false)));
        when(cupones.buscarParaActualizar("EQUIPO20"))
                .thenReturn(Optional.of(new Cupon("EQUIPO20", 20, new BigDecimal("500.00"), 100)));
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 6, null, null)),
                pago(), false, null, null, "equipo-individual", "EQUIPO20");

        assertThrows(ReglaNegocioException.class, () -> servicio.registrar("cliente@linksport.com", pedido));
        verify(pasarela, org.mockito.Mockito.never()).procesar(any(), any());
    }

    @Test
    void limiteIndividualTambienSeAplicaTrasCombinarLineasDuplicadas() {
        PedidoRequest pedido = new PedidoRequest(List.of(
                new PedidoRequest.ItemPedido(1L, 15, null, null),
                new PedidoRequest.ItemPedido(1L, 6, null, null)), pago(), false, null, null);

        assertThrows(ReglaNegocioException.class, () -> servicio.registrar("cliente@linksport.com", pedido));
    }

    @Test
    void calculaDeliveryDeLimaEnServidorYLoSumaAlTotal() {
        Producto producto = producto(false);
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(producto));
        when(pasarela.procesar(eq(pago()), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.aprobado("SIM-LIMA", "Yape ***321"));
        when(ventas.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        PedidoRequest pedido = new PedidoRequest(List.of(new PedidoRequest.ItemPedido(1L, 1, null, null)),
                pago(), false, null, null, "clave-lima", null, TipoEntrega.DELIVERY, DistritoLima.MIRAFLORES,
                "Av. Larco 123, Miraflores");

        VentaResponse respuesta = servicio.registrar("cliente@linksport.com", pedido);

        assertEquals(0, new BigDecimal("109.00").compareTo(respuesta.total()));
        assertEquals(0, BigDecimal.ZERO.compareTo(respuesta.descuento()));
        assertEquals(0, new BigDecimal("9.00").compareTo(respuesta.costoEnvio()));
        assertEquals("Miraflores", respuesta.distritoEntrega());
    }

    @Test
    void solicitudDevolucionGuardaElImporteNetoYLimitaUnidadesAlComprado() {
        Venta venta = new Venta();
        venta.setId(42L); venta.setUsuario(new Usuario("Cliente", "cliente@linksport.com", "hash", null));
        venta.setEstado(EstadoPedido.ENTREGADO); venta.setFechaEntrega(java.time.LocalDateTime.now());
        venta.setSubtotal(new BigDecimal("200.00")); venta.setDescuento(new BigDecimal("20.00"));
        DetalleVenta linea = new DetalleVenta(); linea.setId(9L); linea.setCantidad(2);
        linea.setPrecioUnitario(new BigDecimal("100.00")); linea.setDescuentoUnitario(new BigDecimal("10.00"));
        linea.setVenta(venta); linea.setProducto(producto(false)); venta.getDetalles().add(linea);
        when(ventas.buscarParaActualizar(42L)).thenReturn(Optional.of(venta));
        when(devoluciones.cantidadComprometida(9L)).thenReturn(0L);
        when(devoluciones.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        servicio.solicitarDevolucion(42L, 9L, 1, "Talla incorrecta", "DEVOLUCION", "cliente@linksport.com");

        org.mockito.ArgumentCaptor<com.linksport.linksport_backend.model.SolicitudDevolucion> solicitud =
                org.mockito.ArgumentCaptor.forClass(com.linksport.linksport_backend.model.SolicitudDevolucion.class);
        verify(devoluciones).save(solicitud.capture());
        assertEquals(0, new BigDecimal("90.00").compareTo(solicitud.getValue().getImporteReembolso()));
    }

    private Producto producto(boolean personalizable) {
        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Camiseta Demo");
        producto.setPrecio(new BigDecimal("100.00"));
        producto.setStock(10);
        producto.setPersonalizable(personalizable);
        Categoria categoria = new Categoria("Fútbol");
        categoria.setId(1L);
        producto.setCategoria(categoria);
        return producto;
    }

    private PagoRequest pago() {
        return new PagoRequest(MetodoPago.YAPE, null, null, null, null, "987654321", "123456");
    }
}
