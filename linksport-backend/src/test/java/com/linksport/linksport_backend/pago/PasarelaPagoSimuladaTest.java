package com.linksport.linksport_backend.pago;

import com.linksport.linksport_backend.dto.PagoRequest;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import com.linksport.linksport_backend.model.MetodoPago;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias de la pasarela simulada (sin base de datos ni Spring). */
class PasarelaPagoSimuladaTest {

    private final PasarelaPagoSimulada pasarela = new PasarelaPagoSimulada();
    private final BigDecimal monto = new BigDecimal("100.00");

    private PagoRequest tarjeta(MetodoPago metodo, String numero, String venc, String cvv) {
        return new PagoRequest(metodo, "JUAN PEREZ", numero, venc, cvv, null, null);
    }

    @Test
    void aprueba_visa_valida_y_enmascara_el_numero() {
        ResultadoPago r = pasarela.procesar(tarjeta(MetodoPago.TARJETA_CREDITO, "4111 1111 1111 1111", "12/40", "123"), monto);

        assertTrue(r.aprobado());
        assertEquals("Visa ****1111", r.detalle());
        assertTrue(r.referencia().startsWith("SIM-"));
    }

    @Test
    void acepta_tarjeta_de_debito_mastercard() {
        ResultadoPago r = pasarela.procesar(tarjeta(MetodoPago.TARJETA_DEBITO, "5555555555554444", "12/40", "123"), monto);

        assertTrue(r.aprobado());
        assertEquals("Mastercard ****4444", r.detalle());
    }

    @Test
    void rechaza_tarjeta_de_prueba_sin_fondos() {
        ResultadoPago r = pasarela.procesar(tarjeta(MetodoPago.TARJETA_CREDITO, "4000000000000002", "12/40", "123"), monto);

        assertFalse(r.aprobado());
    }

    @Test
    void numero_que_falla_luhn_es_dato_invalido() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pasarela.procesar(tarjeta(MetodoPago.TARJETA_CREDITO, "4111111111111112", "12/40", "123"), monto));

        assertEquals("numeroTarjeta", ex.getCampo());
    }

    @Test
    void tarjeta_vencida_es_dato_invalido() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pasarela.procesar(tarjeta(MetodoPago.TARJETA_CREDITO, "4111111111111111", "01/20", "123"), monto));

        assertEquals("vencimiento", ex.getCampo());
    }

    @Test
    void cvv_incorrecto_es_dato_invalido() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pasarela.procesar(tarjeta(MetodoPago.TARJETA_CREDITO, "4111111111111111", "12/40", "12"), monto));

        assertEquals("cvv", ex.getCampo());
    }

    @Test
    void yape_aprobado_y_rechazado() {
        PagoRequest ok = new PagoRequest(MetodoPago.YAPE, null, null, null, null, "987654321", "123456");
        PagoRequest mal = new PagoRequest(MetodoPago.PLIN, null, null, null, null, "987654321", "000000");

        assertTrue(pasarela.procesar(ok, monto).aprobado());
        assertEquals("Yape ***321", pasarela.procesar(ok, monto).detalle());
        assertFalse(pasarela.procesar(mal, monto).aprobado());
    }

    @Test
    void celular_invalido_en_billetera() {
        PagoRequest pago = new PagoRequest(MetodoPago.YAPE, null, null, null, null, "12345", "123456");

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> pasarela.procesar(pago, monto));
        assertEquals("identificadorBilletera", ex.getCampo());
    }

    @Test
    void paypal_valida_correo() {
        PagoRequest ok = new PagoRequest(MetodoPago.PAYPAL, null, null, null, null, "ana@correo.com", null);
        PagoRequest mal = new PagoRequest(MetodoPago.PAYPAL, null, null, null, null, "no-es-correo", null);

        assertTrue(pasarela.procesar(ok, monto).aprobado());
        assertThrows(ReglaNegocioException.class, () -> pasarela.procesar(mal, monto));
    }

    @Test
    void transferencia_bancaria_valida_numero_de_operacion() {
        PagoRequest ok = new PagoRequest(MetodoPago.TRANSFERENCIA, null, null, null, null, "123456789", null);
        PagoRequest mal = new PagoRequest(MetodoPago.TRANSFERENCIA, null, null, null, null, "12A", null);
        assertTrue(pasarela.procesar(ok, monto).pendiente());
        assertTrue(pasarela.procesar(ok, monto).detalle().contains("Transferencia bancaria"));
        assertThrows(ReglaNegocioException.class, () -> pasarela.procesar(mal, monto));
    }
}
