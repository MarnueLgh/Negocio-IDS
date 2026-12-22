# Manual del subsistema de Compras (SCVI)

**Equipo 2:** Pérez Muñoz Diego (Diego_prmz), Álvarez Aguilar Saúl Antonio y Pérez Flores Roberto Carlos
**Fecha:** 17-12-2026
**Contacto en caso de fallos:** Diego_prmz

Documentos relacionados: [Manual de Ventas](manual-ventas.md) · [Reporte técnico](../reporte-tecnico-ventas-compras.md) · [Diagramas UML](../uml/README.md)

## Contenido

**Parte I. Manual de usuario**

1. [Qué hace Compras](#1-qué-hace-compras)
2. [Cómo usar la API](#2-cómo-usar-la-api)
3. [Proveedores](#3-proveedores)
4. [Órdenes de compra](#4-órdenes-de-compra)
5. [Recepción y verificación](#5-recepción-y-verificación)
6. [Compras](#6-compras)
7. [Devoluciones](#7-devoluciones)
8. [Cuentas por pagar](#8-cuentas-por-pagar)
9. [Pagos a proveedores](#9-pagos-a-proveedores)
10. [Mensajes de error frecuentes](#10-mensajes-de-error-frecuentes)

**Parte II. Manual técnico**

11. [Requisitos e instalación](#11-requisitos-e-instalación)
12. [Base de datos](#12-base-de-datos)
13. [Configuración y ejecución](#13-configuración-y-ejecución)
14. [Estructura del código](#14-estructura-del-código)
15. [Integración con Inventario](#15-integración-con-inventario)
16. [Errores y respuestas HTTP](#16-errores-y-respuestas-http)
17. [Pruebas](#17-pruebas)
18. [Mantenimiento y solución de problemas](#18-mantenimiento-y-solución-de-problemas)

---

# Parte I. Manual de usuario

## 1. Qué hace Compras

Compras cubre las historias COM-01 a COM-33: todo lo que entra al negocio desde los proveedores. El flujo completo es:

**proveedor → orden de compra → recepción en Inventario → compra (factura del proveedor) → cuentas por pagar → pagos**

Además permite devolver mercancía y cancelar órdenes, compras y cuentas. Nada se borra: las cancelaciones y bajas guardan fecha, usuario y motivo.

## 2. Cómo usar la API

Compras no tiene pantallas propias: se usa por su API REST con Postman, Insomnia, `curl` o cualquier cliente HTTP.

- **Dirección base:** `http://localhost:8081`
- **Formato:** JSON, con `Content-Type: application/json`.
- **Fechas:** `AAAA-MM-DD`. **Importes:** con punto decimal, por ejemplo `1250.50`.
- **`usuarioId`:** casi todas las operaciones piden el id del usuario que las hace, para dejar registro.

Ejemplo:

```bash
curl http://localhost:8081/api/proveedores
```

## 3. Proveedores

| Acción | Método y ruta |
| --- | --- |
| Listar proveedores vigentes | `GET /api/proveedores` |
| Buscar por nombre o parte del nombre | `GET /api/proveedores/buscar?nombre=papel` |
| Consultar ficha completa | `GET /api/proveedores/{id}` |
| Registrar | `POST /api/proveedores` |
| Modificar | `PUT /api/proveedores/{id}` |
| Dar de baja | `DELETE /api/proveedores/{id}?usuarioId=1` |
| Artículos del proveedor | `GET /api/proveedores/{id}/articulos` |
| Artículos con bajo stock | `GET /api/proveedores/bajo-stock` o `?proveedorId=3` |
| Dar de alta un artículo nuevo del proveedor | `POST /api/proveedores/{id}/articulos` |

Cuerpo para registrar o modificar:

```json
{
  "nombre": "Distribuidora del Centro",
  "domicilio": "Eje Central 120, Cuauhtémoc",
  "telefono": "5555123456",
  "rfc": "DCE980101AB2",
  "contacto": "Luis Ramírez",
  "banco": "BBVA",
  "numeroCuenta": "0123456789",
  "limiteCredito": 100000.00,
  "diasCredito": 30,
  "cobraIntereses": true,
  "tasa": 2.5,
  "numeroParcialidades": 3,
  "activo": true
}
```

Condiciones de pago:

- `diasCredito`: días entre cada parcialidad. Con `0`, la compra se paga en una sola cuenta.
- `numeroParcialidades`: en cuántas cuentas se divide cada compra (máximo 36).
- `cobraIntereses` y `tasa`: si el proveedor cobra interés por pago tardío y qué porcentaje.

La **baja** es lógica: el proveedor deja de aparecer para operar, pero su historial se sigue consultando.

Para dar de alta un artículo nuevo, el cuerpo es el mismo que usa Inventario (`nombre`, `descripcion`, `codigoBarras`, `marca`, `unidadMedida`, `existenciasMinimas`, `existenciasMaximas`, `precio`, `costo`, `tipo`, …). El artículo queda ligado al proveedor y ya se puede pedir en una orden.

## 4. Órdenes de compra

| Acción | Método y ruta |
| --- | --- |
| Ver la orden antes de guardarla | `POST /api/ordenes-compra/vista-previa` |
| Crear | `POST /api/ordenes-compra` |
| Consultar una orden | `GET /api/ordenes-compra/{id}` |
| Ver cambios antes de modificar | `POST /api/ordenes-compra/{id}/vista-previa` |
| Modificar | `PUT /api/ordenes-compra/{id}` |
| Cancelar | `POST /api/ordenes-compra/{id}/cancelar` |
| Consultar varias | `GET /api/ordenes-compra?proveedorId=3&estado=PENDIENTE` |

Cuerpo para crear (y para la vista previa):

```json
{
  "proveedorId": 3,
  "usuarioId": 1,
  "fechaOrden": "2026-12-17",
  "lineas": [
    { "articuloId": 10, "cantidad": 100, "costo": 12.50, "descuento": 50.00, "tipoDescuento": "CANTIDAD" },
    { "articuloId": 11, "cantidad": 40, "costo": 30.00, "descuento": 0, "tipoDescuento": null }
  ]
}
```

- `descuento` es un importe sobre la línea; `tipoDescuento` puede ser `CANTIDAD` u `OFERTA`.
- Si el total rebasa el límite de crédito del proveedor, la respuesta trae un **aviso** (`excedeLimiteCredito`), pero la orden se crea.
- No se puede pedir más de lo que cabe: existencias, más lo que ya viene en otras órdenes, más lo pedido no debe rebasar el máximo del artículo.
- Solo se modifica una orden que todavía no se surte; al modificar se ignoran proveedor y fecha.

Cancelar:

```json
{ "usuarioId": 1, "motivo": "El proveedor ya no surte el artículo" }
```

Filtros de la consulta (todos opcionales): `proveedorId`, `articuloId`, `estado` y `desde`/`hasta`.

Estados de una orden: `PENDIENTE` → `SURTIDA` → `COMPRADA`, o `CANCELADA`.

## 5. Recepción y verificación

La mercancía la recibe **Inventario**, que registra cada recepción. Después, en Compras:

1. Ligar las recepciones a la orden: `POST /api/ordenes-compra/{id}/recepciones`

   ```json
   { "recepcionIds": [25, 26] }
   ```

   La orden pasa a `SURTIDA`.

2. Comparar lo pedido contra lo recibido: `GET /api/ordenes-compra/{id}/verificacion`

   La respuesta muestra, por artículo, la cantidad solicitada, la recibida y la diferencia, y si ya se puede registrar la compra.

## 6. Compras

Una compra se registra a partir de una orden surtida, con el número de factura del proveedor. Una compra registrada no se edita: solo se cancela.

| Acción | Método y ruta |
| --- | --- |
| Ver la compra antes de registrarla | `GET /api/compras/ordenes/{ordenCompraId}/vista-previa` |
| Registrar | `POST /api/compras` |
| Consultar una compra | `GET /api/compras/{id}` |
| Cancelar | `POST /api/compras/{id}/cancelar` |
| Consultar varias | `GET /api/compras?desde=2026-12-01&hasta=2026-12-17` |

Registrar:

```json
{ "ordenCompraId": 7, "numeroFactura": "A-10234", "usuarioId": 1 }
```

- Se cobra lo **recibido**, no lo pedido. Si llegó menos, el descuento de la línea se ajusta en la misma proporción.
- Al registrar se generan las **cuentas por pagar** según las condiciones del proveedor.

Cancelar lleva el mismo cuerpo que cancelar una orden (`usuarioId` y `motivo`). Al cancelar:

- Se bajan de Inventario las existencias de esa compra.
- Se cancelan las cuentas por pagar abiertas.
- La respuesta indica cuánto ya se había pagado y hay que recuperar del proveedor (`importePagadoPorRecuperar`).

Filtros de la consulta: `desde` y `hasta` (obligatorios), y `proveedorId` o `proveedor` (nombre), `articuloId` y `estado` (`REGISTRADA` o `CANCELADA`). Los totales no suman las canceladas; esas aparecen aparte.

## 7. Devoluciones

| Acción | Método y ruta |
| --- | --- |
| Ver la devolución antes de registrarla | `POST /api/compras/{id}/devoluciones/vista-previa` |
| Registrar | `POST /api/compras/{id}/devoluciones` |

```json
{
  "usuarioId": 1,
  "motivo": "Piezas dañadas",
  "lineas": [ { "articuloId": 10, "cantidad": 5 } ]
}
```

La devolución baja existencias en Inventario y descuenta el importe de las cuentas por pagar, empezando por la última parcialidad. La compra original no cambia. No hay devoluciones sobre una compra cancelada.

## 8. Cuentas por pagar

Se generan solas al registrar una compra:

- La compra se divide en el número de parcialidades del proveedor. La parcialidad 1 vence a los `diasCredito` días, la 2 al doble, y así sucesivamente. La última absorbe los centavos para que la suma sea exacta.
- Si el proveedor cobra intereses, cada cuenta vencida genera interés **una sola vez**, que se suma a la siguiente cuenta abierta. *La fórmula es provisional (tasa sobre el capital pendiente) hasta confirmarla con la stakeholder.*

| Acción | Método y ruta |
| --- | --- |
| Consultar pendientes | `GET /api/cuentas-por-pagar` |
| Consultar una cuenta | `GET /api/cuentas-por-pagar/{id}` |
| Cancelar el saldo | `POST /api/cuentas-por-pagar/{id}/cancelar` |

Filtros opcionales: `proveedorId` o `proveedor`, y `desde`/`hasta` sobre la fecha límite. Las que tienen interés aparecen primero.

Al cancelar (`usuarioId` y `motivo`) solo se cancela el saldo; los pagos ya hechos se conservan.

Estados: `PENDIENTE`, `PARCIAL`, `PAGADA` y `CANCELADA`.

## 9. Pagos a proveedores

Un pago puede cubrir varias cuentas del mismo proveedor, completas o en parte.

| Acción | Método y ruta |
| --- | --- |
| Registrar | `POST /api/pagos-proveedores` |
| Consultar un pago | `GET /api/pagos-proveedores/{id}` |
| Consultar varios | `GET /api/pagos-proveedores?proveedorId=3&desde=2026-12-01&hasta=2026-12-17` |

```json
{
  "proveedorId": 3,
  "usuarioId": 1,
  "cuentas": [
    { "cuentaPorPagarId": 15, "monto": 1500.00 },
    { "cuentaPorPagarId": 16, "monto": 800.00 }
  ]
}
```

En cada cuenta se cubre primero el interés y luego el capital. La consulta pide `desde`, `hasta` y el proveedor, por `proveedorId` o por nombre (`proveedor`). Compras no genera pólizas contables; solo deja la información disponible.

## 10. Mensajes de error frecuentes

| Mensaje | Qué hacer |
| --- | --- |
| "El RFC no tiene un formato válido" | Revisar el RFC del proveedor |
| "El número de cuenta debe tener de 10 a 20 dígitos" | Corregir la cuenta bancaria |
| "El número de parcialidades no puede ser mayor a 36" | Bajar las parcialidades |
| "El proveedor … está dado de baja" | Usar otro proveedor o darlo de alta de nuevo |
| "La orden debe tener al menos un artículo" | Agregar líneas a la orden |
| "El artículo … es de otro proveedor" | Pedir el artículo a su proveedor |
| "Indique al menos una recepción" | Enviar `recepcionIds` |
| "Inventario no ha recibido mercancía en buen estado de esta orden" | Esperar a que Inventario registre la recepción |
| "La compra ya está cancelada" | No hay nada que cancelar |
| "No hay devoluciones sobre una compra cancelada" | La compra ya se canceló completa |
| "Seleccione el proveedor por ID o por nombre" | Al consultar pagos, indicar `proveedorId` o `proveedor` |

---

# Parte II. Manual técnico

## 11. Requisitos e instalación

| Herramienta | Versión |
| --- | --- |
| JDK | 25 |
| MySQL | 8.0 o superior |
| Git | 2.40 o superior |
| Maven | No hace falta: se usa el wrapper `mvnw` |

1. Clonar el repositorio: `git clone https://github.com/MarnueLgh/Negocio-IDS.git` y entrar a `Negocio-IDS/scvi`.
2. Crear la base y el usuario en MySQL:

   ```sql
   CREATE DATABASE scvi CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   CREATE USER 'user_scvi_app'@'localhost' IDENTIFIED BY '<tu_clave>';
   GRANT ALL PRIVILEGES ON scvi.* TO 'user_scvi_app'@'localhost';
   FLUSH PRIVILEGES;
   ```

3. Ejecutar los scripts de `scvi/sql/` en orden (sección 12).
4. Copiar `scvi/.env.example` como `scvi/.env` y llenar `SCVI_DB_USER` y `SCVI_DB_PASSWORD`. El `.env` no se versiona.

## 12. Base de datos

Hibernate usa `ddl-auto=validate`: no crea tablas, solo verifica que coincidan con las entidades. Los scripts se ejecutan a mano y en orden numérico:

```bash
cd scvi/sql
for f in $(ls *.sql | sort); do mysql -u user_scvi_app -p scvi < "$f"; done
```

Scripts de Compras:

| Script | Contenido |
| --- | --- |
| `17_crear_compras_proveedores_ordenes.sql` | Proveedores, órdenes de compra, sus detalles y su ligue con recepciones |
| `18_crear_compras_compras_pagos.sql` | Compras, devoluciones, cuentas por pagar, pagos y sus detalles |

Dependen de `Articulo` (`01`) y `Recepcion` (`03`) de Inventario, por eso van al final. Tablas en `UpperCamelCase` y columnas en `lowerCamelCase`.

## 13. Configuración y ejecución

| Propiedad | Valor |
| --- | --- |
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/scvi?...` |
| `spring.datasource.username` / `password` | `${SCVI_DB_USER}` / `${SCVI_DB_PASSWORD}` |
| `spring.profiles.active` | `dev` (producción: `--spring.profiles.active=prod`) |
| `scvi.seguridad.rutas-protegidas` | `/api/inventario/` |

Las rutas de Compras todavía no piden token. Para protegerlas, se agregan sus prefijos a `scvi.seguridad.rutas-protegidas` cuando Seguridad registre los perfiles.

Desde `scvi/`:

| Acción | Windows | Mac/Linux |
| --- | --- | --- |
| Ejecutar | `.\mvnw.cmd spring-boot:run` | `./mvnw spring-boot:run` |
| Pruebas | `.\mvnw.cmd test` | `./mvnw test` |
| Verificar como el CI | `.\mvnw.cmd clean verify` | `./mvnw clean verify` |

Verificación: <http://localhost:8081/actuator/health> debe dar `"status": "UP"`, y `curl http://localhost:8081/api/proveedores` debe responder una lista.

Bitácoras: consola y `scvi/logs/` (`scvi.log`, `scvi-error.log`).

## 14. Estructura del código

Paquete `mx.unam.fca.scvi.compras`, en las capas de `CONVENCIONES.md` v1.2:

| Capa | Contenido | Puede importar |
| --- | --- | --- |
| `dominio` | Entidades (`Proveedor`, `OrdenCompra`, `Compra`, `CuentaPorPagar`, `PagoProveedor`, `DevolucionCompra`, sus detalles), enums y repositorios | Nada de otras capas |
| `infraestructura` | Implementaciones de acceso a datos | `dominio` |
| `aplicacion` | `ProveedorService`, `OrdenCompraService`, `CompraService`, `DevolucionCompraService`, `CuentaPorPagarService`, `PagoProveedorService` e `InventarioComprasGateway` | `dominio`, `infraestructura`, `inventario.aplicacion`, `ventas.common` |
| `api` | Controladores REST y `ComprasExceptionHandler` | `aplicacion`, `dominio` |

Reutiliza de `ventas.common` las utilidades `Reglas`, `Dinero` y `Consultas`, y sus excepciones, para responder igual que Ventas.

Las entidades siguen el estilo del profesor: `@Entity` de Jakarta y Lombok `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@ToString`. Cada clase lleva autores, fecha de modificación y contacto.

## 15. Integración con Inventario

Compras usa Inventario solo por `InventarioComprasLocalGateway`, que implementa `InventarioComprasGateway`:

| Operación | Para qué |
| --- | --- |
| Consultar artículos y bajo stock | Artículos del proveedor, validar órdenes y máximos |
| Dar de alta un artículo | COM-09 |
| Leer recepciones | Ligar recepciones y verificar la orden |
| Descontar existencias | Cancelar una compra y registrar devoluciones |

`descontarExistencias` limpia el contexto de JPA. Por eso `CompraService.cancelar` y `DevolucionCompraService.registrar` **guardan primero** sus cambios y **llaman a Inventario al final**. Si se invierte el orden, el estado "cancelada" no se guarda. Las pruebas con `InOrder` vigilan esta regla.

Inventario guarda el proveedor del artículo como texto, así que la liga artículo-proveedor es por nombre.

Pendiente con el Equipo 1: un método en `InventarioAPI` para listar recepciones por orden.

## 16. Errores y respuestas HTTP

Mismo formato que Ventas:

```json
{ "estado": 422, "error": "Unprocessable Entity", "mensaje": "La compra ya está cancelada" }
```

| Código | Cuándo |
| --- | --- |
| 400 | JSON mal formado o falta un parámetro |
| 404 | No existe el proveedor, la orden, la compra o la cuenta |
| 405 | Método no permitido |
| 409 | Dato duplicado o referencia inválida |
| 422 | Regla de negocio no cumplida |

## 17. Pruebas

| Tipo | Dónde | Cuántas |
| --- | --- | --- |
| Unitarias (JUnit 5 y Mockito) | `src/test/java/.../compras/aplicacion/*Test.java` | 67 en 7 clases |
| Integración (Spring Boot Test con H2) | `src/test/java/.../compras/aplicacion/CompraFlujoIntegracionTest.java` | 11 casos del flujo: orden, recepción, compra, devolución, cancelación, intereses y pagos |

Datos de prueba: `src/test/resources/compras/inventario-prueba.sql`. El CI (`.github/workflows/ci.yml`) corre `./mvnw -B clean verify` en cada push y pull request.

## 18. Mantenimiento y solución de problemas

- **Tabla o columna nueva:** script nuevo con el siguiente número libre en `scvi/sql/` (no editar uno ya ejecutado), actualizar la entidad y el `README.md`.
- **Historia nueva:** servicio en `aplicacion`, prueba con Mockito y endpoint en `api`, respetando qué puede importar cada capa.
- **Fórmula de intereses:** cuando la stakeholder la confirme, solo cambia `CuentaPorPagarService.calcularInteres` y su prueba.
- **Al modificar una clase:** actualizar `Fecha modificación` y conservar la línea de contacto.
- **Commits:** en español con `feat:`, `fix:`, `test:`, `docs:` o `chore:`; los pull requests se fusionan sin squash.

| Síntoma | Solución |
| --- | --- |
| `Schema-validation: missing table` | Ejecutar los scripts `17` y `18` después de los de Inventario |
| `Access denied for user` | Revisar `SCVI_DB_USER` y `SCVI_DB_PASSWORD` en `.env` |
| `Port 8081 already in use` | Detener la otra instancia o usar `--server.port=8082` |
| La orden no pasa a `SURTIDA` | Inventario no ha registrado la recepción o no se ligó (sección 5) |
| La compra cancelada sigue como `REGISTRADA` | Revisar que Inventario se llame al final (sección 15) |

Si el problema sigue, contactar a **Diego_prmz** con el mensaje de error y las últimas líneas de `scvi/logs/scvi-error.log`.
