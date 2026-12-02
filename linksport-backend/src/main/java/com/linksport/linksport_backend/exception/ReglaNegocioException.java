package com.linksport.linksport_backend.exception;

/**
 * Error de regla de negocio (correo duplicado, stock insuficiente, etc.).
 * Si 'campo' no es null, el controlador web lo muestra junto a ese campo del formulario.
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
