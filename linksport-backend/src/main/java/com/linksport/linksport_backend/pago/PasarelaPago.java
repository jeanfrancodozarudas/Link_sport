package com.linksport.linksport_backend.pago;

import com.linksport.linksport_backend.dto.PagoRequest;

import java.math.BigDecimal;

/**
 * Contrato de la pasarela de pagos. VentaService solo conoce esta interfaz, así que para usar una
 * pasarela real (Culqi, Niubiz, Stripe, MercadoPago...) basta crear otra implementación
 * y quitar @Service de PasarelaPagoSimulada. El resto del sistema no cambia.
 */
public interface PasarelaPago {

    /**
     * Valida los datos del medio de pago y cobra el monto.
     *
     * @throws com.linksport.linksport_backend.exception.ReglaNegocioException si los datos son inválidos
     *         (con el nombre del campo para marcarlo en el formulario)
     * @return resultado aprobado (con referencia y detalle enmascarado) o rechazado (con motivo)
     */
    ResultadoPago procesar(PagoRequest pago, BigDecimal monto);
}
