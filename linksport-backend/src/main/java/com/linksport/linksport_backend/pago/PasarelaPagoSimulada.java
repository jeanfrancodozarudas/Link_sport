package com.linksport.linksport_backend.pago;

import com.linksport.linksport_backend.dto.PagoRequest;
import com.linksport.linksport_backend.exception.ReglaNegocioException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PASARELA EN MODO DEMOSTRACIÓN (sandbox): valida los datos como lo haría una pasarela real
 * pero NO mueve dinero. Nunca guarda ni registra el número completo de tarjeta ni el CVV;
 * solo devuelve un detalle enmascarado (ej. "Visa ****1111").
 *
 * Casos de prueba:
 *  - Tarjetas:  4111 1111 1111 1111 (Visa, aprobada)   5555 5555 5555 4444 (Mastercard, aprobada)
 *               4000 0000 0000 0002 (rechazada por el banco)   cualquier número que falle Luhn = inválido
 *               Venc. futuro (ej. 12/30), CVV 3 dígitos (4 en American Express)
 *  - Yape / Plin: celular 9 dígitos que empiece con 9 + código de 6 dígitos (000000 = rechazado)
 *  - PayPal: cualquier correo válido (si empieza con "rechazado" -> rechazado)
 */
@Service
public class PasarelaPagoSimulada implements PasarelaPago {

    private static final Pattern VENCIMIENTO = Pattern.compile("^(0[1-9]|1[0-2])/(\\d{2})$");
    private static final Pattern CELULAR = Pattern.compile("^9\\d{8}$");
    private static final Pattern CODIGO = Pattern.compile("^\\d{6}$");
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Override
    public ResultadoPago procesar(PagoRequest pago, BigDecimal monto) {
        return switch (pago.metodo()) {
            case TARJETA_CREDITO, TARJETA_DEBITO -> pagarConTarjeta(pago);
            case YAPE, PLIN -> pagarConBilleteraMovil(pago);
            case PAYPAL -> pagarConPaypal(pago);
            case TRANSFERENCIA -> pagarConTransferencia(pago);
        };
    }

    // ------------------------------------------------------------------ tarjetas
    private ResultadoPago pagarConTarjeta(PagoRequest pago) {
        String titular = limpio(pago.titular());
        if (titular.length() < 3 || titular.length() > 60) {
            throw new ReglaNegocioException("titular", "Ingrese el nombre del titular tal como aparece en la tarjeta.");
        }

        String numero = soloDigitos(pago.numeroTarjeta());
        if (numero.length() < 13 || numero.length() > 19 || !cumpleLuhn(numero)) {
            throw new ReglaNegocioException("numeroTarjeta", "El número de tarjeta no es válido.");
        }

        Matcher m = VENCIMIENTO.matcher(limpio(pago.vencimiento()));
        if (!m.matches()) {
            throw new ReglaNegocioException("vencimiento", "Use el formato MM/AA (ejemplo: 08/29).");
        }
        YearMonth vence = YearMonth.of(2000 + Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
        if (vence.isBefore(YearMonth.now())) {
            throw new ReglaNegocioException("vencimiento", "La tarjeta está vencida.");
        }

        String marca = marca(numero);
        int largoCvv = marca.equals("American Express") ? 4 : 3;
        if (soloDigitos(pago.cvv()).length() != largoCvv) {
            throw new ReglaNegocioException("cvv", "El CVV debe tener " + largoCvv + " dígitos.");
        }

        if (numero.endsWith("0002")) {
            return ResultadoPago.rechazado("El banco emisor rechazó la tarjeta (fondos insuficientes). [simulación]");
        }
        String detalle = marca + " ****" + numero.substring(numero.length() - 4);
        return ResultadoPago.aprobado(nuevaReferencia(), detalle);
    }

    // ------------------------------------------------------------------ billeteras
    private ResultadoPago pagarConBilleteraMovil(PagoRequest pago) {
        String celular = soloDigitos(pago.identificadorBilletera());
        if (!CELULAR.matcher(celular).matches()) {
            throw new ReglaNegocioException("identificadorBilletera",
                    "Ingrese un celular válido de 9 dígitos que empiece con 9.");
        }
        String codigo = limpio(pago.codigoAprobacion());
        if (!CODIGO.matcher(codigo).matches()) {
            throw new ReglaNegocioException("codigoAprobacion", "El código de aprobación tiene 6 dígitos.");
        }
        if (codigo.equals("000000")) {
            return ResultadoPago.rechazado(
                    "El código de aprobación es incorrecto o venció. [simulación]");
        }
        String detalle = pago.metodo().getEtiqueta() + " ***" + celular.substring(6);
        return ResultadoPago.aprobado(nuevaReferencia(), detalle);
    }

    private ResultadoPago pagarConPaypal(PagoRequest pago) {
        String correo = limpio(pago.identificadorBilletera()).toLowerCase();
        if (!CORREO.matcher(correo).matches()) {
            throw new ReglaNegocioException("identificadorBilletera", "Ingrese el correo de su cuenta PayPal.");
        }
        if (correo.startsWith("rechazado")) {
            return ResultadoPago.rechazado("PayPal no autorizó el pago. [simulación]");
        }
        String[] partes = correo.split("@", 2);
        String detalle = "PayPal " + partes[0].charAt(0) + "***@" + partes[1];
        return ResultadoPago.aprobado(nuevaReferencia(), detalle);
    }

    private ResultadoPago pagarConTransferencia(PagoRequest pago) {
        String operacion = soloDigitos(pago.identificadorBilletera());
        if (!operacion.matches("\\d{6,20}"))
            throw new ReglaNegocioException("identificadorBilletera", "Ingresa un número de operación de 6 a 20 dígitos.");
        if (operacion.endsWith("000000")) return ResultadoPago.rechazado("No se pudo validar la operación bancaria. [simulación]");
        return ResultadoPago.pendiente(nuevaReferencia(), "Transferencia bancaria · operación ****" + operacion.substring(operacion.length()-4));
    }

    // ------------------------------------------------------------------ utilidades
    private static String limpio(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private static String soloDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    private static String nuevaReferencia() {
        return "SIM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private static String marca(String numero) {
        if (numero.startsWith("4")) {
            return "Visa";
        }
        if (numero.length() >= 2 && numero.charAt(0) == '5' && numero.charAt(1) >= '1' && numero.charAt(1) <= '5') {
            return "Mastercard";
        }
        if (numero.startsWith("34") || numero.startsWith("37")) {
            return "American Express";
        }
        return "Tarjeta";
    }

    /** Algoritmo de Luhn: detecta números de tarjeta mal digitados. */
    static boolean cumpleLuhn(String numero) {
        int suma = 0;
        boolean duplicar = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int d = numero.charAt(i) - '0';
            if (duplicar) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            suma += d;
            duplicar = !duplicar;
        }
        return suma % 10 == 0;
    }
}
