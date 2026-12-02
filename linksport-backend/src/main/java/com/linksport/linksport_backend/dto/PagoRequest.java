package com.linksport.linksport_backend.dto;

import com.linksport.linksport_backend.model.MetodoPago;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos de pago enviados al confirmar la compra. Según el método se usan unos campos u otros:
 *  - TARJETA_CREDITO / TARJETA_DEBITO: titular, numeroTarjeta, vencimiento (MM/AA), cvv
 *  - YAPE / PLIN: identificadorBilletera (celular de 9 dígitos) y codigoAprobacion (6 dígitos)
 *  - PAYPAL: identificadorBilletera (correo de la cuenta)
 * La validación detallada por método la hace la pasarela (PasarelaPago).
 */
public record PagoRequest(
        @NotNull(message = "Seleccione un método de pago.")
        MetodoPago metodo,

        @Size(max = 60, message = "El titular es demasiado largo.")
        String titular,

        @Size(max = 25, message = "Número de tarjeta demasiado largo.")
        String numeroTarjeta,

        @Size(max = 5, message = "Use el formato MM/AA.")
        String vencimiento,

        @Size(max = 4, message = "CVV inválido.")
        String cvv,

        @Size(max = 100, message = "Dato de billetera demasiado largo.")
        String identificadorBilletera,

        @Size(max = 10, message = "Código demasiado largo.")
        String codigoAprobacion) {

    /** Evita que datos sensibles (tarjeta, CVV) aparezcan por accidente en logs. */
    @Override
    public String toString() {
        return "PagoRequest[metodo=" + metodo + ", datos sensibles ocultos]";
    }
}
