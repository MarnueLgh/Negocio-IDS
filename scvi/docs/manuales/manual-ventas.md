# Manual del subsistema de Ventas (SCVI)

**Equipo 2:** Pérez Muñoz Diego (Diego_prmz), Álvarez Aguilar Saúl Antonio y Pérez Flores Roberto Carlos
**Fecha:** 17-12-2026
**Contacto en caso de fallos:** Diego_prmz

Documentos relacionados: [Manual de Compras](manual-compras.md) · [Reporte técnico](../reporte-tecnico-ventas-compras.md) · [Diagramas UML](../uml/README.md)

## Contenido

**Parte I. Manual de usuario**

1. [Qué hace Ventas](#1-qué-hace-ventas)
2. [Cómo usar la API](#2-cómo-usar-la-api)
3. [Catálogos: zonas, clientes, vendedores y cajeros](#3-catálogos-zonas-clientes-vendedores-y-cajeros)
4. [Venta directa en caja](#4-venta-directa-en-caja)
5. [Pedidos, facturas y cuentas por cobrar](#5-pedidos-facturas-y-cuentas-por-cobrar)
6. [Reportes](#6-reportes)
7. [Mensajes de error frecuentes](#7-mensajes-de-error-frecuentes)

**Parte II. Manual técnico**

8. [Requisitos e instalación](#8-requisitos-e-instalación)
9. [Base de datos](#9-base-de-datos)
10. [Configuración y ejecución](#10-configuración-y-ejecución)
11. [Estructura del código](#11-estructura-del-código)
12. [Integración con Inventario](#12-integración-con-inventario)
13. [Errores y respuestas HTTP](#13-errores-y-respuestas-http)
14. [Pruebas](#14-pruebas)
15. [Mantenimiento y solución de problemas](#15-mantenimiento-y-solución-de-problemas)

---

# Parte I. Manual de usuario

## 1. Qué hace Ventas

Ventas registra todo lo que sale del negocio hacia los clientes:

- **Catálogos:** zonas, clientes, vendedores y cajeros.
- **Venta directa:** el cajero abre su caja, cobra en mostrador, entrega ticket y al final hace el corte.
- **Pedidos:** un vendedor levanta un pedido para un cliente, se entrega (completo o en partes), se factura y queda una cuenta por cobrar.
- **Reportes:** comisiones, ventas por vendedor y zona, facturación, pedidos pendientes y cartera vencida.

Cada venta o entrega descuenta existencias en Inventario de forma automática.

## 2. Cómo usar la API

Ventas no tiene pantallas propias: se usa a través de su API REST con Postman, Insomnia, `curl` o cualquier cliente HTTP.

- **Dirección base:** `http://localhost:8081`
- **Formato:** JSON en el cuerpo, con el encabezado `Content-Type: application/json`.
- **Fechas:** `AAAA-MM-DD`, por ejemplo `2026-12-17`.
- **Importes:** números con punto decimal, por ejemplo `1250.50`.
- **Formas de pago:** `EFECTIVO`, `TARJETA` o `TRANSFERENCIA`.

Ejemplo con `curl`:

```bash
curl -X POST http://localhost:8081/api/zonas \
  -H "Content-Type: application/json" \
  -d '{"nombre": "Zona Sur", "activo": true}'
```

## 3. Catálogos: zonas, clientes, vendedores y cajeros

Primero se dan de alta las zonas, luego los vendedores y clientes de cada zona, y los cajeros.

### Zonas

| Acción | Método y ruta | Cuerpo |
| --- | --- | --- |
| Listar | `GET /api/zonas` | — |
| Consultar | `GET /api/zonas/{id}` | — |
| Registrar | `POST /api/zonas` | `{"nombre": "Zona Sur", "activo": true}` |
| Modificar | `PUT /api/zonas/{id}` | igual que registrar |
| Dar de baja | `DELETE /api/zonas/{id}` | — |
| Unir dos zonas | `POST /api/zonas/unir` | `{"zonaOrigenId": 2, "zonaDestinoId": 1}` |
| Dividir una zona | `POST /api/zonas/{id}/dividir` | `{"nuevoNombre": "Zona Sur 2", "clienteIds": [4, 7]}` |

Al **unir**, los clientes y vendedores de la zona origen pasan a la zona destino. Al **dividir**, los clientes indicados se mueven a una zona nueva. Una zona con clientes o vendedores no se puede dar de baja: primero se une a otra.

### Clientes

| Acción | Método y ruta |
| --- | --- |
| Listar (todos o por zona) | `GET /api/clientes` o `GET /api/clientes?zonaId=1` |
| Consultar | `GET /api/clientes/{id}` |
| Registrar | `POST /api/clientes` |
| Modificar | `PUT /api/clientes/{id}` |
| Dar de baja | `DELETE /api/clientes/{id}` |

```json
{
  "nombre": "Papelería La Esperanza",
  "rfc": "PES010203AB1",
  "domicilio": "Av. Universidad 3000, Coyoacán",
  "telefono": "5512345678",
  "telefonoAlterno": "5587654321",
  "contacto": "María López",
  "limiteCredito": 20000.00,
  "zonaId": 1
}
```

### Vendedores y cajeros

Tienen las mismas cinco acciones en `/api/vendedores` y `/api/cajeros`. El cuerpo es el mismo:

```json
{
  "nombre": "Juan Pérez",
  "telefono": "5511112222",
  "domicilio": "Calle 5 #12, Iztapalapa",
  "porcentajeComision": 3.5,
  "zonaId": 1,
  "activo": true
}
```

`porcentajeComision` y `zonaId` aplican a vendedores; para un cajero pueden ir vacíos.

## 4. Venta directa en caja

El orden es: **abrir caja → vender → (cancelar si hace falta) → cerrar caja**.

### 4.1 Abrir caja

`POST /api/cortes-caja`

```json
{ "cajeroId": 3, "cajaId": 1, "importeInicial": 500.00 }
```

Un cajero solo puede tener una caja abierta. La respuesta trae el `id` del corte, que se usa al cerrar.

### 4.2 Registrar una venta

`POST /api/ventas-directas`

```json
{
  "cajeroId": 3,
  "lineas": [
    { "codigo": "7501234567890", "cantidad": 2 },
    { "codigo": "7509876543210", "cantidad": 1 }
  ],
  "formaPago": "EFECTIVO",
  "importeRecibido": 500.00,
  "clienteId": null,
  "solicitaFactura": false
}
```

- `codigo` es el código de barras del artículo.
- El sistema calcula el total, el cambio y genera el **ticket**.
- Si el cliente pide factura, `solicitaFactura` va en `true` y `clienteId` es obligatorio.
- Si no hay existencias suficientes, la venta se rechaza y no se descuenta nada.

### 4.3 Consultar y cancelar

| Acción | Método y ruta |
| --- | --- |
| Consultar una venta (con su ticket) | `GET /api/ventas-directas/{id}` |
| Listar ventas de un periodo | `GET /api/ventas-directas?desde=2026-12-01&hasta=2026-12-17` |
| Cancelar | `POST /api/ventas-directas/{id}/cancelar` |

Al cancelar, las existencias regresan a Inventario. No se puede cancelar una venta de un corte ya cerrado.

### 4.4 Cerrar caja (corte)

`POST /api/cortes-caja/{id}/cerrar`

```json
{ "importeFisico": 3250.00 }
```

`importeFisico` es lo que el cajero contó en la caja. El sistema lo compara con lo que debería haber y registra la diferencia. Para consultar el corte: `GET /api/cortes-caja/{id}`.

## 5. Pedidos, facturas y cuentas por cobrar

El orden es: **pedido → entrega → factura → cuenta por cobrar → pagos**.

### 5.1 Levantar un pedido

`POST /api/pedidos`

```json
{
  "clienteId": 4,
  "vendedorId": 2,
  "diasCredito": 30,
  "fechaEntrega": "2026-12-22",
  "lineas": [
    { "codigo": "7501234567890", "cantidad": 50, "promesa": false },
    { "codigo": "7509876543210", "cantidad": 20, "promesa": true }
  ]
}
```

- `fechaEntrega` es obligatoria y no puede ser anterior a hoy.
- Si no hay existencias suficientes de un artículo, el pedido solo se acepta con `promesa: true` y una fecha de entrega futura.

### 5.2 Entregar, consultar y cancelar

| Acción | Método y ruta |
| --- | --- |
| Consultar | `GET /api/pedidos/{id}` |
| Entregar | `POST /api/pedidos/{id}/entregar` |
| Cancelar | `POST /api/pedidos/{id}/cancelar` |

**Entregar** surte lo que haya en existencia y descuenta Inventario; si falta algo, el pedido queda con entrega parcial y se vuelve a entregar después. Solo se cancelan pedidos pendientes sin entregas parciales.

### 5.3 Facturar

| Acción | Método y ruta | Cuerpo |
| --- | --- | --- |
| Facturar un pedido | `POST /api/facturas/pedidos/{pedidoId}` | `{"diasCredito": 30}` (opcional) |
| Consultar | `GET /api/facturas/{id}` | — |
| Listar de un periodo | `GET /api/facturas?desde=2026-12-01&hasta=2026-12-17` | — |
| Cancelar | `POST /api/facturas/{id}/cancelar` | — |
| Sustituir | `POST /api/facturas/{id}/sustituir` | `{"diasCredito": 15}` (opcional) |

Al facturar se genera automáticamente la **cuenta por cobrar** del cliente. **Sustituir** cancela la factura y emite una nueva ligada a la anterior.

### 5.4 Cobrar

| Acción | Método y ruta | Cuerpo |
| --- | --- | --- |
| Consultar cuenta | `GET /api/cuentas-por-cobrar/{id}` | — |
| Registrar pago | `POST /api/cuentas-por-cobrar/{id}/pagos` | `{"importe": 5000.00, "formaPago": "TRANSFERENCIA"}` |

Se aceptan pagos parciales; la cuenta queda pagada cuando el saldo llega a cero.

## 6. Reportes

Los que llevan periodo usan `?desde=AAAA-MM-DD&hasta=AAAA-MM-DD`.

| Reporte | Ruta |
| --- | --- |
| Comisiones de todos los vendedores | `GET /api/reportes/vendedores/comisiones` |
| Comisiones de un vendedor | `GET /api/reportes/vendedores/{id}/comisiones` |
| Ventas por vendedor | `GET /api/reportes/vendedores/ventas` |
| Clientes de un vendedor | `GET /api/reportes/vendedores/{id}/clientes` |
| Vendedores de un cliente | `GET /api/reportes/clientes/{id}/vendedores` |
| Vendedores por zona | `GET /api/reportes/zonas/vendedores?zonaId=1` (zona opcional) |
| Clientes por zona | `GET /api/reportes/zonas/clientes?zonaId=1` (zona opcional) |
| Pedidos pendientes | `GET /api/reportes/pedidos/pendientes` |
| Pedidos pendientes de un cliente | `GET /api/reportes/pedidos/pendientes/cliente/{id}` |
| Pedidos pendientes de un vendedor | `GET /api/reportes/pedidos/pendientes/vendedor/{id}` |
| Facturas del periodo | `GET /api/reportes/facturacion/periodo` |
| Facturación por cliente | `GET /api/reportes/facturacion/clientes` |
| Facturación por vendedor | `GET /api/reportes/facturacion/vendedores` |
| Facturación por producto | `GET /api/reportes/facturacion/productos` (`articuloId` opcional) |
| Ranking de artículos | `GET /api/reportes/facturacion/ranking-articulos` |
| Facturación por zona | `GET /api/reportes/facturacion/zonas` |
| Cuentas por cobrar de un cliente | `GET /api/reportes/cxc/cliente/{id}` |
| Cuentas por cobrar del periodo | `GET /api/reportes/cxc/periodo` |
| Cuentas vencidas | `GET /api/reportes/cxc/vencidas` |
| Ventas por caja | `GET /api/reportes/caja/ventas-directas` |
| Diferencias en cortes | `GET /api/reportes/caja/diferencias` (`soloConDiferencia=false` para ver todos) |

## 7. Mensajes de error frecuentes

| Mensaje | Qué hacer |
| --- | --- |
| "El cajero no tiene caja abierta: realice primero el inicio de caja" | Abrir caja (4.1) antes de vender |
| "El cajero ya tiene una caja abierta" | Cerrar la caja actual o seguir usándola |
| "Sin existencias de …" | Pedir a Inventario que registre la mercancía |
| "Para facturar se requieren los datos del cliente" | Enviar `clienteId` en la venta |
| "La fecha de entrega no puede ser anterior a hoy" | Corregir `fechaEntrega` |
| "Solo se cancelan pedidos pendientes" | El pedido ya se entregó o se canceló |
| "No se puede cancelar una venta de un corte ya realizado" | La caja ya se cerró; no se puede cancelar |
| "El cliente está dado de baja" | Reactivar al cliente o usar otro |

---

# Parte II. Manual técnico

## 8. Requisitos e instalación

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

3. Ejecutar los scripts de `scvi/sql/` en orden (sección 9).
4. Copiar `scvi/.env.example` como `scvi/.env` y llenar `SCVI_DB_USER` y `SCVI_DB_PASSWORD`. El `.env` no se versiona.

## 9. Base de datos

Hibernate usa `ddl-auto=validate`: no crea tablas, solo verifica que coincidan con las entidades. Los scripts se ejecutan a mano y en orden numérico:

```bash
cd scvi/sql
for f in $(ls *.sql | sort); do mysql -u user_scvi_app -p scvi < "$f"; done
```

Scripts de Ventas:

| Script | Tablas |
| --- | --- |
| `04_crear_ventas_zonas_empleados_clientes.sql` | `Zona`, `Empleado`, `Cliente`, `Comision` |
| `05_crear_ventas_directas_caja.sql` | `CorteCaja`, `Venta`, `VentaDetalle`, `Pago`, `Ticket` |
| `06_crear_ventas_pedidos_facturacion.sql` | `Pedido`, `DetallePedido`, `Factura`, `FacturaDetalle`, `CuentaPorCobrar`, `PagoCuentaPorCobrar` |

Dependen de `Articulo` (`01`), de Inventario. Tablas en `UpperCamelCase` y columnas en `lowerCamelCase`.

## 10. Configuración y ejecución

| Propiedad | Valor |
| --- | --- |
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/scvi?...` |
| `spring.datasource.username` / `password` | `${SCVI_DB_USER}` / `${SCVI_DB_PASSWORD}` |
| `spring.profiles.active` | `dev` (producción: `--spring.profiles.active=prod`) |
| `scvi.seguridad.rutas-protegidas` | `/api/inventario/` |

Las rutas de Ventas todavía no piden token. Para protegerlas, se agregan sus prefijos a `scvi.seguridad.rutas-protegidas` cuando Seguridad registre los perfiles.

Desde `scvi/`:

| Acción | Windows | Mac/Linux |
| --- | --- | --- |
| Ejecutar | `.\mvnw.cmd spring-boot:run` | `./mvnw spring-boot:run` |
| Pruebas | `.\mvnw.cmd test` | `./mvnw test` |
| Verificar como el CI | `.\mvnw.cmd clean verify` | `./mvnw clean verify` |

Verificación: <http://localhost:8081/actuator/health> debe dar `"status": "UP"`, y `curl http://localhost:8081/api/zonas` debe responder una lista.

Bitácoras: consola y `scvi/logs/` (`scvi.log`, `scvi-error.log`). `TrazabilidadFilter` asigna el encabezado `X-Trace-Id` a cada petición y registra método, ruta, estado y duración.

## 11. Estructura del código

Paquete `mx.unam.fca.scvi.ventas`:

| Paquete | Contenido |
| --- | --- |
| `model` | Entidades JPA y enums (`Venta`, `Pedido`, `Factura`, `CorteCaja`, `EstadoVenta`, `FormaPago`, …) |
| `dao` | Spring Data JPA y consultas de reportes |
| `service` | Reglas de negocio (`VentaDirectaService`, `CorteCajaService`, `PedidoService`, `FacturacionService`, `CuentaPorCobrarService`, `ComisionService`, …) |
| `controller` | API REST |
| `integracion` | `InventarioGateway` y `InventarioLocalGateway` |
| `evento` | `VentaDirectaRegistrada`, `VentaDirectaCancelada` (los escucha `FacturaVentaListener`) |
| `common` | `Reglas`, `Dinero`, `Consultas`, excepciones, `GlobalExceptionHandler`, `TrazabilidadFilter` |

Las entidades siguen el estilo del profesor: `@Entity` de Jakarta y Lombok `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@ToString`. Cada clase lleva autores, fecha de modificación y contacto.

## 12. Integración con Inventario

Ventas usa Inventario solo a través de `InventarioLocalGateway`, que implementa `InventarioGateway`:

| Operación | Cómo se hace |
| --- | --- |
| Buscar artículo por código | `ArticuloServicio.listarArticulos()` filtrado por código de barras y activo |
| Buscar artículo por id | `ArticuloServicio.obtenerArticulo` |
| Descontar existencias | `InventarioAPI.descontarExistencias` |
| Reponer existencias (cancelación) | SQL directo, porque `InventarioAPI` aún no tiene esta operación |

`descontarExistencias` limpia el contexto de JPA, así que en cada operación **Inventario se llama al final**, después de guardar los cambios propios. Las excepciones de Inventario se traducen: existencias insuficientes → 422 y artículo no encontrado → 404.

Pendiente con el Equipo 1: búsqueda por código y reponer existencias en `InventarioAPI`.

## 13. Errores y respuestas HTTP

`GlobalExceptionHandler` responde con este formato:

```json
{ "estado": 422, "error": "Unprocessable Entity", "mensaje": "Sin existencias de 7501234567890" }
```

| Código | Cuándo |
| --- | --- |
| 400 | JSON mal formado o falta un parámetro |
| 404 | No existe el registro |
| 405 | Método no permitido |
| 409 | Dato duplicado o referencia inválida |
| 422 | Regla de negocio no cumplida |

## 14. Pruebas

| Tipo | Dónde | Herramientas |
| --- | --- | --- |
| Unitarias | `src/test/java/.../ventas/integracion/InventarioLocalGatewayTest.java` | JUnit 5 y Mockito |
| Integración | `src/test/java/.../ventas/` (`PruebaIntegracion`, `service/`, `integracion/`) | Spring Boot Test con H2 |

El CI (`.github/workflows/ci.yml`) corre `./mvnw -B clean verify` en cada push y pull request.

## 15. Mantenimiento y solución de problemas

- **Tabla o columna nueva:** script nuevo con el siguiente número libre en `scvi/sql/` (no editar uno ya ejecutado), actualizar la entidad y el `README.md`.
- **Historia nueva:** servicio en `service`, prueba con Mockito y endpoint en `controller`.
- **Al modificar una clase:** actualizar `Fecha modificación` y conservar la línea de contacto.
- **Commits:** en español con `feat:`, `fix:`, `test:`, `docs:` o `chore:`; los pull requests se fusionan sin squash.

| Síntoma | Solución |
| --- | --- |
| `Schema-validation: missing table` | Ejecutar los scripts de `scvi/sql/` en orden |
| `Access denied for user` | Revisar `SCVI_DB_USER` y `SCVI_DB_PASSWORD` en `.env` |
| `Port 8081 already in use` | Detener la otra instancia o usar `--server.port=8082` |
| `/actuator/health` en `DOWN` | Iniciar MySQL |
| Un cambio no se guarda tras vender | Revisar que Inventario se llame al final (sección 12) |

Si el problema sigue, contactar a **Diego_prmz** con el mensaje de error y las últimas líneas de `scvi/logs/scvi-error.log`.
