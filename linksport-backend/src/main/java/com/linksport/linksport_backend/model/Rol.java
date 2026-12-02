package com.linksport.linksport_backend.model;

/**
 * Roles del sistema (Spring Security los convierte en ROLE_ADMIN, ROLE_VENDEDOR, ROLE_CLIENTE).
 *
 * ADMIN    -> gestión completa: productos (incluye eliminar), usuarios y ventas.
 * VENDEDOR -> vendedor de la tienda: crea/edita productos y stock y consulta las ventas.
 *             NO elimina productos ni gestiona usuarios.
 * CLIENTE  -> comprador: ve el catálogo, paga y consulta SUS pedidos.
 */
public enum Rol {
    ADMIN,
    VENDEDOR,
    CLIENTE
}
