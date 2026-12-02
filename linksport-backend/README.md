# LinkSport — Tienda web de ropa deportiva

Spring Boot 4 · Spring Security · JWT · Spring Data JPA (PostgreSQL) · Thymeleaf · Bootstrap 5

## Requisitos
JDK 25, Maven (o `./mvnw`), PostgreSQL con una base vacía llamada `linksport_db`.

## Ejecutar
```bash
# 1) Base de datos LIMPIA (el esquema cambió: roles, BigDecimal, stock, pagos, suscripciones)
#    En psql:  DROP DATABASE IF EXISTS linksport_db;  CREATE DATABASE linksport_db;
# 2) Variables opcionales (por defecto: postgres/root en localhost)
#    DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET (mínimo 32 caracteres)
./mvnw spring-boot:run
```
Abrir http://localhost:8080

## Usuarios (los crea DataInitializer al primer arranque)
| Rol | Correo | Contraseña | Puede |
|---|---|---|---|
| ADMIN | admin@linksport.com | Admin123* | Todo: productos (incluye eliminar), usuarios, ventas y suscriptores |
| VENDEDOR | vendedor@linksport.com | Vendedor123* | Crear/editar productos y stock, ver ventas |
| CLIENTE | cliente@linksport.com | Cliente123* | Comprar (descuento por sesión) y ver sus pedidos |
| CLIENTE | juan@linksport.com | Juan1234* | Usuario de ejemplo original del proyecto |

## Pasarela de pagos (simulada, no mueve dinero)
Tarjeta de crédito, tarjeta de débito, Yape, Plin y PayPal.
Pruebas: Visa 4111 1111 1111 1111 (aprobada) · 4000 0000 0000 0002 (rechazada) · Yape/Plin 987654321 + código 123456.

## Pruebas
`./mvnw test` (H2 en memoria, no necesita PostgreSQL) y `pruebas_api.http` para la API con JWT.
