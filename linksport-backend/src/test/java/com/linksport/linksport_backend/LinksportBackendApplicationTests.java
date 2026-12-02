package com.linksport.linksport_backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import com.linksport.linksport_backend.repository.ProductoRepository;
import com.linksport.linksport_backend.model.Deporte;
import com.linksport.linksport_backend.service.UsuarioService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LinksportBackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private UsuarioService usuarioService;

	@Test
	void contextLoads() {
	}

	@Test
	void inicioRenderizaCampanaYAccesosAlCatalogo() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("HECHO PARA")))
				.andExpect(content().string(containsString("En movimiento")))
				.andExpect(content().string(containsString("home-hero")));
	}

	@Test
	void catalogoTieneBusquedaFiltrosYGrilla() throws Exception {
		mockMvc.perform(get("/catalogo").param("deporte", "RUNNING"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Filtrar")))
				.andExpect(content().string(containsString("Transpirable")))
				.andExpect(content().string(containsString("resultados")));
	}

	@Test
	void cuentaYEquiposTienenPaginasIndependientes() throws Exception {
		mockMvc.perform(get("/mi-cuenta").with(user("cliente@linksport.com").roles("CLIENTE")))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Datos personales")));
		mockMvc.perform(get("/equipos"))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Arma tu pedido")));
	}

	@Test
	void inicializadorCargaSesentaProductosSinDuplicarlos() {
		assertEquals(60, productoRepository.count());
	}

	@Test
	void registroMuestraSelectorDeDeportes() throws Exception {
		mockMvc.perform(get("/registro"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("¿Qué deportes practicas?")))
				.andExpect(content().string(containsString("Ciclismo")));
	}

	@Test
	void preferenciasDeRunningMuestranRecomendaciones() throws Exception {
		usuarioService.actualizarDeportesPractica("cliente@linksport.com", java.util.Set.of(Deporte.RUNNING));
		mockMvc.perform(get("/").with(user("cliente@linksport.com").roles("CLIENTE")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Para tus deportes")));
	}

	@Test
	void clientePuedeAbrirPerfilDeportivo() throws Exception {
		mockMvc.perform(get("/mi-perfil").with(user("cliente@linksport.com").roles("CLIENTE")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Mis deportes")));
	}

	@Test
	void checkoutMuestraOpcionesDePedidoDeEquipo() throws Exception {
		mockMvc.perform(get("/checkout").with(user("cliente@linksport.com").roles("CLIENTE")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Registrar como pedido colectivo")))
				.andExpect(content().string(containsString("participantesEquipo")))
				.andExpect(content().string(containsString("Recojo en punto Link Sport")))
				.andExpect(content().string(containsString("Transferencia")))
				.andExpect(content().string(containsString("San Juan de Lurigancho")));
	}

	@Test
	void detalleDeProductoIncluyeGaleriaVariantesYPersonalizacion() throws Exception {
		mockMvc.perform(get("/productos/6"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Camiseta Oficial Linksport FC")))
				.andExpect(content().string(containsString("selector-variante")))
				.andExpect(content().string(containsString("personalizacion-nombre")))
				.andExpect(content().string(containsString("También te puede interesar")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("Ficha y existencias de carácter demostrativo"))));
	}

	@Test
	void vendedorNoPuedeGestionarProductosPeroSiInventario() throws Exception {
		mockMvc.perform(get("/admin/productos/nuevo").with(user("vendedor@linksport.com").roles("VENDEDOR")))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/admin/inventario").with(user("vendedor@linksport.com").roles("VENDEDOR")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/ventas").with(user("vendedor@linksport.com").roles("VENDEDOR")))
				.andExpect(status().isOk());
	}

	@Test
	void administradorPuedeAbrirReportesYAuditoria() throws Exception {
		mockMvc.perform(get("/admin/reportes").with(user("admin@linksport.com").roles("ADMIN")))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Valor de inventario")))
				.andExpect(content().string(containsString("Ventas brutas")))
				.andExpect(content().string(containsString("Ingresos netos")));
		mockMvc.perform(get("/admin/reportes/auditoria").with(user("admin@linksport.com").roles("ADMIN")))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Cambios de precios e inventario")));
	}

}
