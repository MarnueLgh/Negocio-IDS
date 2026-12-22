**Universidad Nacional Autónoma de México**
**Facultad de Contaduría y Administración**

**Sistema de Compra, Venta e Inventario**

## 1. Descripción del proyecto

Sistema desarrollado para gestionar de manera integrada las operaciones de compras, ventas e inventario, manteniendo la consistencia de la información entre los distintos subsistemas.

## 2. Objetivo

Desarrollar un sistema que permita organizar y gestionar las operaciones de compra, venta y control de inventario mediante una API REST y una base de datos centralizada.

## 3. Tecnologías utilizadas

* Java 25 y Spring Boot 4.1 (Web MVC, Data JPA, Validation, Actuator).
* MySQL 8 (H2 en memoria para pruebas).
* Log4j 2 para bitácoras.
* Maven Wrapper para la construcción.
* Git, GitHub y GitHub Actions (integración continua).
* Extreme Programming (XP) y Scrum como metodologías de desarrollo.

## 4. Subsistemas

El proyecto se organiza en tres subsistemas:

* **Compras:** gestión de las operaciones correspondientes a la adquisición de productos.
* **Ventas:** gestión de las operaciones relacionadas con la venta de productos.
* **Inventario:** control de existencias y movimientos de productos.

Los tres subsistemas deberán mantener la compatibilidad de sus estructuras y operaciones compartidas.

## 5. Requisitos previos

* JDK 21 o superior.
* MySQL 8.0 o superior.
* Git 2.40 o superior.
* No es necesario instalar Maven: el proyecto incluye el wrapper (`mvnw`).

## 6. Instalación y configuración

1. Clonar el repositorio.
2. Crear la base de datos y el usuario en MySQL:

   ```sql
   CREATE DATABASE scvi CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   CREATE USER 'user_scvi_app'@'localhost' IDENTIFIED BY '<tu_clave>';
   GRANT ALL PRIVILEGES ON scvi.* TO 'user_scvi_app'@'localhost';
   FLUSH PRIVILEGES;
   ```

3. Copiar `scvi/.env.example` como `scvi/.env` y escribir el usuario y la clave. El archivo `.env` no se versiona.

## 7. Ejecución

Todos los comandos se ejecutan desde la carpeta `scvi/`.

| Acción | Windows | Mac/Linux |
|---|---|---|
| Ejecutar la aplicación | `.\mvnw.cmd spring-boot:run` | `./mvnw spring-boot:run` |
| Correr las pruebas | `.\mvnw.cmd test` | `./mvnw test` |
| Compilar y verificar (igual que el CI) | `.\mvnw.cmd clean verify` | `./mvnw clean verify` |
| Generar el JAR | `.\mvnw.cmd package` | `./mvnw package` |

Para comprobar la conexión a la base de datos, abrir <http://localhost:8081/actuator/health> y verificar `"db": {"status": "UP"}`.

Las bitácoras se escriben en consola y en `scvi/logs/` (`scvi.log` y `scvi-error.log`).

## 8. Estructura del proyecto

```
scvi/
├── .env.example                      # Plantilla de credenciales (copiar como .env)
├── mvnw, mvnw.cmd                    # Maven Wrapper
├── pom.xml                           # Dependencias y construcción
├── sql/                              # Scripts de creación de tablas (ejecutar en orden)
└── src/
    ├── main/
    │   ├── java/mx/unam/fca/scvi/
    │   │   ├── ScviApplication.java          # Clase de arranque
    │   │   └── inventario/                   # Subsistema de Inventario
    │   │       ├── modelo/                   # Entidades, enums y DTOs
    │   │       ├── repositorio/              # Interfaces de Spring Data JPA
    │   │       ├── servicio/                 # Lógica de negocio y excepciones
    │   │       └── controlador/              # API REST
    │   └── resources/
    │       ├── application.properties        # Configuración común (BD, puerto 8081, Actuator)
    │       └── log4j2-spring.xml             # Configuración de bitácoras
    └── test/
        ├── java/mx/unam/fca/scvi/
        │   └── ScviApplicationTests.java     # Prueba de arranque del contexto
        └── resources/
            └── application-test.properties   # Perfil test: H2 en memoria
```

Las clases nuevas van en subpaquetes de `mx.unam.fca.scvi` (por ejemplo, `mx.unam.fca.scvi.inventario`); fuera de ese paquete Spring no las detecta.

## 9. Base de datos

El sistema utiliza MySQL para almacenar la información compartida entre los subsistemas.

* **Scripts de creación:** carpeta `scvi/sql/`, numerados en orden de ejecución. Se ejecutan a mano en MySQL antes de arrancar la aplicación, porque `ddl-auto=validate` solo comprueba que las tablas coincidan con las entidades.
  * `01_crear_articulo.sql`: tabla `Articulo` (INV-04; columna `activo` agregada en INV-07).
  * `02_crear_bodega.sql`: tabla `Bodega` con dos bodegas iniciales (INV-07).
  * `03_crear_recepcion.sql`: tabla `Recepcion` (INV-07).
  * `04_crear_ventas_zonas_empleados_clientes.sql`: tablas `Zona`, `Empleado`, `Cliente` y `Comision` (Ventas).
  * `05_crear_ventas_directas_caja.sql`: tablas `CorteCaja`, `Venta`, `VentaDetalle`, `Pago` y `Ticket` (Ventas).
  * `06_crear_ventas_pedidos_facturacion.sql`: tablas `Pedido`, `DetallePedido`, `Factura`, `FacturaDetalle`, `CuentaPorCobrar` y `PagoCuentaPorCobrar` (Ventas).
  * `07_modificar_ventas_surtido_parcial_corte.sql`: agrega `VentaDetalle.cantidadPendiente` y `CorteCaja.importeVentas` (V-07). Conserva los datos; se ejecuta una sola vez.
  * `07_crear_ajuste_inventario.sql`: tabla `AjusteInventario` (INV-11).
  * `08_crear_seguridad.sql`: tablas `Perfil` y `Usuario` (Seguridad).
  * `10_crear_almacen.sql`: tabla `Almacen` (INV-02).
  * `11_modificar_bodega_descripcion.sql`: columna `descripcion` en `Bodega` (INV-01).
  * `12_completar_precio_costo.sql`: columna `costoUnitario` en `Recepcion` y tabla `HistorialPrecioCosto` (INV-06 e INV-08).
  * `13_baja_articulo.sql`: columnas `motivoBaja` y `fechaBaja` en `Articulo` (INV-05).
  * `14_crear_anaquel.sql`: tabla `Anaquel` (INV-03).
  * `15_crear_traspaso.sql`: tablas `ExistenciaUbicacion` y `Traspaso`, con carga inicial desde `Recepcion` (INV-09).
  * `16_crear_conteo_fisico.sql`: tabla `ConteoFisico` (INV-10).
  * `17_crear_compras_proveedores_ordenes.sql`: tablas `Proveedor`, `OrdenCompra`, `DetalleOrdenCompra` y `RecepcionOrden` (Compras).
  * `18_crear_compras_compras_pagos.sql`: tablas `Compra`, `DetalleCompra`, `DevolucionCompra`, `DetalleDevolucionCompra`, `CuentaPorPagar`, `PagoProveedor` y `DetallePagoProveedor` (Compras).
* **Detalle de Inventario:** orden de ejecución, autores, tablas y relaciones en [Instalación y base de datos](https://docs.google.com/document/d/12lb8q0leO5vyI4ZvYudHyLStR4SaR7esVHpdVKAXnYs/edit) (Google Docs).

* **Tablas principales:**
  * `Articulo`: catálogo de artículos. Su llave `articuloId` es el "ID artículo" que usan las demás historias.
  * `Bodega`: bodegas donde se recibe la mercancía (`bodegaId`, `nombre`, `descripcion`).
  * `Recepcion`: llegadas de mercancía a una bodega.
  * `VendedorZona`: zonas que atiende cada vendedor (V-05). La crea `08_crear_ventas_vendedor_zona.sql`, que se ejecuta una sola vez, después del 07 y antes de arrancar la aplicación.
* **Relaciones:** `Recepcion` → `Articulo` (`fkRecepcionArticulo`) y `Recepcion` → `Bodega` (`fkRecepcionBodega`), ambas muchos a uno.

Hibernate usa `PhysicalNamingStrategyStandardImpl`, así que los nombres de tablas y columnas son idénticos a los de las entidades (regla 7). Sin esa configuración, `codigoBarras` se convertiría en `codigo_barras`.

### Listar pedidos generales (V-37)

* Muestra todos los pedidos, en cualquier estado, con `pedidoId`, `clienteId`, `cliente` (nombre), `fechaPedido`, `total` y `estado`.
* Se ordena por la fecha del pedido; los de la misma fecha, por su identificador.
* No requiere cambios en la base de datos.

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/pedidos?orden={sentido}` | 200 con los pedidos; 400 si `orden` no es `ASCENDENTE` ni `DESCENDENTE` (valor por defecto); 404 si no hay pedidos |

### Reglas de negocio de `Articulo` (INV-04)

* El código de barras es único (`uqArticuloCodigoBarras`); un duplicado responde HTTP 409.
* Un artículo `PERECEDERO` exige fecha de caducidad. En uno `NO_PERECEDERO` la fecha se descarta.
* Las existencias, el precio y el costo no pueden ser negativos, y las existencias mínimas no pueden superar a las máximas.
* `proveedor` es texto libre hasta que Compras cree la tabla `Proveedor`; entonces pasará a llave foránea.
* `precio` y `costo` usan `BigDecimal` en Java y `DECIMAL(12,2)` en MySQL, como recomienda el manual de JPA de la materia. Esto difiere de la regla 4.11 (Double), por lo que se propondrá el cambio a los demás equipos.

API (`/api/inventario/articulos`):

| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/inventario/articulos` | 201 con el artículo creado; 400 si los datos son inválidos; 409 si el código de barras ya existe |
| `GET` | `/api/inventario/articulos` | 200 con la lista de artículos |
| `GET` | `/api/inventario/articulos/{articuloId}` | 200 con el artículo; 404 si no existe |

### Cuentas por cobrar en un periodo (V-19)

* Incluye las cuentas generadas entre `desde` y `hasta` (ambos días incluidos) que aún tienen saldo; excluye las liquidadas y canceladas.
* `totalPendiente` suma el saldo que falta por cobrar hoy, ya descontados los abonos.
* La respuesta es un objeto con `desde`, `hasta`, `totalPendiente` y `cuentas`; antes era solo la lista de cuentas.
* No requiere cambios en la base de datos.

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/reportes/cxc/periodo?desde={AAAA-MM-DD}&hasta={AAAA-MM-DD}` | 200 con el total y las cuentas; 400 si falta una fecha o su formato es inválido; 404 si no hay cuentas con saldo; 422 si `hasta` es anterior a `desde` |

### Reglas de negocio de `Recepcion` (INV-07)

* Toda recepción exige artículo, bodega destino, cantidad mayor que cero, fecha de recepción (no futura), ubicación y estado.
* La mercancía entra siempre a una `Bodega`: `Recepcion` solo tiene llave foránea hacia `Bodega` y no hacia `Almacen`.
* El artículo debe existir (404) y estar activo (400). La bodega debe existir (404).
* Si el artículo es `PERECEDERO`, se exigen lote y fecha de caducidad posterior a la fecha de recepción (400). En uno `NO_PERECEDERO` ambos se descartan.
* `estado` es la condición de la mercancía: `BUENO` suma la cantidad a `Articulo.existencias`; `DANADO` queda registrado pero no suma.
* Guardar la recepción y sumar las existencias ocurren en una sola transacción. La suma se hace con un `UPDATE` atómico para que dos recepciones simultáneas no se pisen.
* Superar `existenciasMaximas` no bloquea la recepción, porque la mercancía ya está físicamente en la bodega: se registra una advertencia en la bitácora y la respuesta trae `excedeMaximo: true`. El tope corresponde a Compras, al generar la orden.
* `ubicacion` es texto libre (p. ej. "Pasillo 3, Anaquel B") hasta que exista la tabla `Anaquel`.
* El stock es global por artículo (`Articulo.existencias`); el stock por bodega se agregará con la historia de traspaso Bodega → Almacén.
* La API responde con `RecepcionRespuestaDto` y nunca expone la entidad `Recepcion`.

API (`/api/inventario/recepciones`):

| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/inventario/recepciones` | 201 con la recepción creada; 400 si los datos son inválidos, el artículo está inactivo o falta lote/caducidad de un perecedero; 404 si el artículo o la bodega no existen |
| `GET` | `/api/inventario/recepciones` | 200 con la lista de recepciones |

Ejemplo de cuerpo para `POST`:

```json
{
  "articuloId": 1,
  "bodegaId": 1,
  "cantidad": 20,
  "fechaRecepcion": "2026-11-09",
  "ubicacion": "Pasillo 3, Anaquel B",
  "estado": "BUENO",
  "lote": "L-2026-11",
  "fechaCaducidad": "2026-12-31"
}
```
### Modificar cliente (V-22)

* El cliente se busca por nombre o RFC, completo o parcial, sin distinguir mayúsculas de minúsculas.
* Solo se editan `telefono`, `contacto` y `limiteCredito`. Un campo omitido conserva su valor; un `contacto` en blanco se elimina.
* El teléfono no puede quedar vacío y el límite de crédito no puede ser negativo ni tener más de 2 decimales.
* Las ventas, pedidos, facturas y cuentas por cobrar ya registradas no cambian. El nuevo límite se aplica a los pedidos posteriores, aunque sea menor que el saldo pendiente.
* No requiere cambios en la base de datos.

API (`/api/clientes`):

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/clientes/buscar?criterio={texto}` | 200 con los clientes que coinciden; 400 si falta el parámetro; 404 si no hay coincidencias; 422 si está vacío |
| `PATCH` | `/api/clientes/{id}` | 200 con el cliente actualizado; 400 si el JSON es inválido; 404 si no existe; 422 si los datos no cumplen las reglas |

Ejemplo de cuerpo para `PATCH`:

```json
{
  "telefono": "5512345678",
  "contacto": "Ana López",
  "limiteCredito": 25000.00
}
```
### Resto de la API de Inventario

| Método | Ruta | HU | Respuesta |
|---|---|---|---|
| `POST`, `GET` | `/api/inventario/bodegas` | INV-01 | 409 si el nombre ya existe |
| `POST`, `GET` | `/api/inventario/almacenes` | INV-02 | 409 si el nombre ya existe |
| `POST`, `GET` | `/api/inventario/anaqueles` (`?bodegaId=` o `?almacenId=`) | INV-03 | 400 sin ubicación o con ambas; 404 si la ubicación no existe; 409 si el pasillo y estante ya existen ahí |
| `PATCH` | `/api/inventario/articulos/{id}/baja` | INV-05 | 400 si ya estaba dado de baja o falta el motivo |
| `PUT` | `/api/inventario/articulos/{id}/precio-costo` | INV-06 | 400 sin motivo |
| `GET` | `/api/inventario/articulos/{id}/historial-precio-costo` | INV-06, INV-08 | 404 si el artículo no existe |
| `POST`, `GET` | `/api/inventario/traspasos` | INV-09 | 400 si no hay existencias suficientes en el origen |
| `GET` | `/api/inventario/traspasos/existencias/{articuloId}` | INV-09 | Existencias por bodega y almacén |
| `POST`, `GET` | `/api/inventario/conteos` | INV-10 | Regresa stock físico, stock del sistema y diferencia |
| `POST`, `GET` | `/api/inventario/ajustes` | INV-11 | 400 si el decremento deja existencias negativas |
| `GET` | `/api/inventario/articulos/consulta?marca=&nombre=&proveedor=&articuloId=&diasCaducidad=` | INV-12 | Lista vacía si no hay coincidencias |
| `GET` | `/api/inventario/reportes/...` | INV-13 | Cinco reportes; `bajoStock` marca la alerta de INV-14 |

Ventas y Compras no llaman a estas rutas para mover existencias: usan la interfaz `InventarioAPI` (INV-15), que descuenta en la misma transacción de la venta.

Los cambios en la estructura de la base de datos deberán coordinarse entre los equipos involucrados.

### Modificar pedido (V-34)

* Solo se modifican pedidos en estado `PENDIENTE` de clientes activos.
* Se envía la lista completa de artículos: los que coinciden cambian de cantidad, los nuevos se agregan y los omitidos se quitan. No se admiten artículos repetidos ni un pedido vacío.
* Los artículos que ya estaban conservan el precio pactado; los nuevos toman el precio vigente.
* Con entregas parciales, no se puede quitar un artículo ya entregado ni bajar su cantidad de lo entregado. Si no queda nada por surtir, el pedido pasa a `ENTREGADO`.
* Al agregar o aumentar se validan las existencias, con la misma regla de promesa de entrega que al crear el pedido.
* Se recalculan subtotal, IVA y total. En pedidos a crédito, el saldo pendiente más el nuevo total no puede exceder el límite del cliente. Si algo falla, el pedido queda como estaba.
* No requiere cambios en la base de datos.

| Método | Ruta | Respuesta |
|---|---|---|
| `PUT` | `/api/pedidos/{id}/lineas` | 200 con el pedido y sus líneas; 400 si el JSON es inválido; 404 si el pedido o un artículo no existe; 422 si no se cumple una regla |

```json
{
  "lineas": [
    { "codigo": "ART-001", "cantidad": 3, "promesa": false },
    { "codigo": "ART-003", "cantidad": 10, "promesa": false }
  ]
}
```


### Facturación por cliente en un periodo (V-13)

* Devuelve `clienteId`, `cliente` (nombre), `desde`, `hasta`, `totalFacturado` (con IVA) y `facturas`, el detalle que compone ese total.
* Incluye las facturas emitidas de pedidos y ventas directas entre ambas fechas, incluidas; omite las canceladas.
* `GET /api/reportes/facturacion/clientes`, sin identificador, sigue mostrando el resumen de todos los clientes.
* No requiere cambios en la base de datos.

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/reportes/facturacion/clientes/{id}?desde={AAAA-MM-DD}&hasta={AAAA-MM-DD}` | 200 con el total y las facturas; 400 si falta una fecha o su formato es inválido; 404 si el cliente no existe o no tiene facturación en el periodo; 422 si `hasta` es anterior a `desde` |

## 10. Pruebas

Las funcionalidades deberán probarse antes de integrar cambios al proyecto compartido.

Se deberán verificar las operaciones principales, las validaciones, el acceso a la base de datos y la compatibilidad entre los subsistemas.

Las pruebas usan el perfil `test` con una base H2 en memoria, por lo que no requieren MySQL ni el archivo `.env`. Se ejecutan con `./mvnw test` (o `.\mvnw.cmd test` en Windows).

GitHub Actions ejecuta `./mvnw clean verify` en cada pull request hacia `main`; el PR no puede fusionarse si falla.

### Vendedores por zona (V-05)

* Un vendedor puede atender varias zonas activas. `zonaId` es su zona principal y `zonaIds` contiene todas, incluida la principal.
* `zonaIds` es opcional en `POST /api/vendedores` y `PUT /api/vendedores/{id}`. En `PUT`, la lista enviada reemplaza a la anterior; si se omite, se conservan las zonas.
* Si en `PUT` solo se envía un `zonaId` que el vendedor no atendía, sustituye a su zona principal.
* Un vendedor puede levantar pedidos de clientes de cualquiera de sus zonas.
* Al unir dos zonas, los vendedores de la zona origen pasan a la destino y conservan las demás. Al dividir una zona, la nueva se crea sin vendedores y se asignan con `PUT`.

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/reportes/zonas/vendedores?zonaId={id}` | 200 con los vendedores activos de la zona; 404 si la zona no existe o no tiene vendedores asignados |
| `GET` | `/api/reportes/zonas/vendedores` | 200 con los vendedores de todas las zonas; un vendedor aparece una vez por cada zona que atiende |

### Vendedor asignado a un cliente (V-04)

* Cada cliente puede tener un solo vendedor asignado, activo y que atienda la zona del cliente. Los clientes ya registrados empiezan sin vendedor.
* La respuesta contiene `clienteId`, `cliente` (nombre), `vendedorId`, `vendedor` (nombre) y `telefono` (del vendedor).
* Si el vendedor se da de baja o deja de atender la zona del cliente, la consulta responde 404 y pide asignar otro.
* La asignación es informativa: los pedidos los puede levantar cualquier vendedor de la zona del cliente.
* `GET /api/reportes/clientes/{id}/vendedores` sigue mostrando a todos los vendedores de la zona del cliente, útil para elegir a quién asignar.

| Método | Ruta | Respuesta |
|---|---|---|
| `GET` | `/api/clientes/{id}/vendedor` | 200 con el vendedor asignado; 404 si el cliente no existe, no tiene vendedor asignado o la asignación ya no es válida |
| `PUT` | `/api/clientes/{id}/vendedor` con `{"vendedorId": 1}` | 200 con el vendedor asignado; 404 si el cliente o el vendedor no existen; 422 si alguno está dado de baja, falta `vendedorId` o el vendedor no atiende la zona |
| `DELETE` | `/api/clientes/{id}/vendedor` | 204; 404 si el cliente no existe |

## 11. Control de versiones y colaboración

El proyecto utiliza Git y GitHub para gestionar el código fuente y coordinar el trabajo de los equipos.

Las modificaciones deberán desarrollarse y revisarse conforme a las convenciones establecidas para el proyecto.

## 12. Documentación

* **Facturación por vendedor en un periodo (V-14):** `GET /api/reportes/facturacion/vendedores/{id}?desde={AAAA-MM-DD}&hasta={AAAA-MM-DD}`.
  * Responde 200 con `vendedorId`, `vendedor` (nombre), `desde`, `hasta`, `totalFacturado` (con IVA) y `facturas`, el detalle que compone ese total.
  * Incluye las facturas emitidas entre ambas fechas, incluidas; omite las canceladas.
  * Responde 400 si falta una fecha o su formato es inválido, 404 si el vendedor no existe o no tiene facturación en el periodo, y 422 si `hasta` es anterior a `desde`.
  * El identificador debe ser de un vendedor, no de un cajero. El resumen general sigue en `GET /api/reportes/facturacion/vendedores`.
* **[Convenciones de desarrollo](CONVENCIONES.md):** contiene las reglas compartidas de programación, nomenclatura, documentación, base de datos, integración y control de versiones.
* **Facturación por zona en un periodo (V-17):** `GET /api/reportes/facturacion/zonas/{id}?desde={AAAA-MM-DD}&hasta={AAAA-MM-DD}`.
  * Responde 200 con `zonaId`, `zona` (nombre), `desde`, `hasta`, `totalFacturado` (con IVA) y `facturas`, el detalle que compone ese total.
  * Incluye las facturas emitidas entre ambas fechas, incluidas, a los clientes que hoy pertenecen a la zona; omite las canceladas.
  * Responde 400 si falta una fecha o su formato es inválido, 404 si la zona no existe o no tiene facturación en el periodo, y 422 si `hasta` es anterior a `desde`.
  * El resumen de todas las zonas sigue en `GET /api/reportes/facturacion/zonas`.

Documentación del subsistema de Inventario (Google Docs del Equipo 1):

* [Historias de usuario](https://docs.google.com/document/d/16C_n-RiCvVJERxsyQib9Jtfk3z6NY4zN7XilqcS9H5c/edit)
* [Definition of Done](https://docs.google.com/document/d/1e7tnpr92SZc21N6QFwxli-YG1cy7R7MGNL7C7_rLJwo/edit)
* [Instalación y base de datos](https://docs.google.com/document/d/12lb8q0leO5vyI4ZvYudHyLStR4SaR7esVHpdVKAXnYs/edit)
* [Reporte técnico](https://docs.google.com/document/d/1XaUfsUeDLsjcBRYPZcSATH8sKQ4pShC0kPbkbOUzmv8/edit)
* [Manual técnico](https://docs.google.com/document/d/1JEEeX9XjFcS3jwoCPgI1j5mH_d3is8mp-1ddnZd-itw/edit)
* [Manual de usuario](https://docs.google.com/document/d/165l2uZRAY09HDLYKr9aheot9EiQ67L845JrAHFxl6wQ/edit)


## 13. Problemas conocidos

[Registrar las limitaciones, errores pendientes o requisitos adicionales identificados durante el desarrollo.]

## 14. Caja de ventas directas (V-07)

* **Requiere** ejecutar `07_modificar_ventas_surtido_parcial_corte.sql`; sin ese script la aplicación no arranca, porque Hibernate valida las columnas.
* La caja se abre con un fondo inicial (puede ser cero) y con sus ventas en cero. Después de un corte se puede abrir otra vez, así que puede haber varios cortes al día.
* Si faltan existencias, se surte y cobra lo disponible (`cantidad`) y el resto queda en `cantidadPendiente`, sin cobro. Si no hay existencias de ningún artículo, la venta se rechaza (422).
* El inventario, la comisión, la factura y la cancelación consideran solo lo surtido. El ticket muestra lo pendiente.
* El corte registra cajero, fondo inicial, número de ventas (`totalVentas`), importe de ventas (`importeVentas`) y diferencia.
* El efectivo esperado es el fondo inicial más las ventas en efectivo. Las ventas con tarjeta o transferencia suman en `importeVentas`, pero no en el efectivo esperado.

| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/cortes-caja` | 201 con la caja abierta |
| `POST` | `/api/ventas-directas` | 201 con la venta, lo surtido y lo pendiente; 404 si un artículo no existe; 422 si no se cumple una regla |
| `POST` | `/api/cortes-caja/{id}/cerrar` | 200 con el corte; 404 si no existe; 422 si ya se hizo o el efectivo es inválido |


El objetivo final será que cualquier integrante pueda tomar el código de Compras, Ventas o Inventario y comprenderlo sin depender de la persona que originalmente lo escribió.

---

**Fin del documento**
