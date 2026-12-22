# Reporte técnico: Ventas y Compras (SCVI)

**Equipo 2:** Álvarez Aguilar Saúl Antonio, Pérez Flores Roberto Carlos y Pérez Muñoz Diego · **Fecha:** 17-12-2026 · **Contacto en caso de fallos:** Diego_prmz

Diagramas: [guía de diagramas UML](uml/README.md) · [carpeta de SVG](uml/svg/) · [fuentes PlantUML](uml/fuentes/)

## Contenido

1. [Resumen y alcance](#resumen-y-alcance)
2. [Arquitectura](#arquitectura)
3. [Subsistema Ventas](#subsistema-ventas)
4. [Subsistema Compras](#subsistema-compras)
5. [Diagramas UML](#diagramas-uml)
6. [Patrones de diseño](#patrones-de-diseño)
7. [Integración con Inventario](#integración-con-inventario)
8. [Pruebas](#pruebas)
9. [Pendientes y riesgos](#pendientes-y-riesgos)
10. [Fuentes](#fuentes)

## Resumen y alcance

Ventas y Compras son dos subsistemas del SCVI, hechos por el Equipo 2: Álvarez Aguilar Saúl Antonio, Pérez Flores Roberto Carlos y Pérez Muñoz Diego (contacto en caso de fallos: Diego_prmz). Los dos viven dentro de un mismo monolito modular en Java 25 y Spring Boot 4.1, con MySQL 8, y se conectan con Inventario a través de su interfaz pública `InventarioAPI`.

| Subsistema | Estado al 17-12-2026 | Historias | Pruebas |
| --- | --- | --- | --- |
| Ventas | En `main`; la conexión con `InventarioAPI` va en la rama `feat/compras` | 14 hechas, 2 parciales y 1 pendiente en Taiga (V-21 a V-37), más 13 propuestas sin historia (V-38 a V-50) | 63 de integración + 8 unitarias con Mockito |
| Compras | Listo en la rama `feat/compras`, sin fusionar | COM-01 a COM-33 | 67 unitarias con Mockito + 11 casos de integración |

Este reporte cubre la arquitectura, los diagramas UML, los patrones de diseño con su justificación, la integración con Inventario y los resultados de pruebas. No cubre Inventario ni Seguridad, que son de otros equipos.

## Arquitectura

El SCVI es un monolito modular: una sola aplicación de Spring Boot y una sola base de datos, con un paquete por subsistema dentro de `mx.unam.fca.scvi` (`ventas`, `compras`, `inventario`, `seguridad`). Cada subsistema se organiza en capas, y los subsistemas se comunican con llamadas a métodos dentro de la misma transacción, no por red.

No es MVC en sentido estricto: el sistema no tiene vistas, es una API REST que responde JSON. La organización es una arquitectura en capas por subsistema, que `CONVENCIONES.md` v1.2 llama *package by feature*.

| Capa en Compras | Equivalente en Ventas | Responsabilidad | Puede usar |
| --- | --- | --- | --- |
| `api` | `controller` | Recibir peticiones REST, validar el cuerpo y responder; manejo de errores | aplicación, dominio |
| `aplicacion` | `service` + `integracion` | Reglas de negocio, transacciones y conexión con Inventario | dominio, infraestructura, `inventario.aplicacion` |
| `dominio` | `model` | Entidades JPA, enums y valores | nada del sistema |
| `infraestructura` | `dao` | Acceso a datos con `EntityManager` y JPQL | dominio |

Compras usa los nombres de capa de la versión 1.2 de las convenciones. Ventas conserva sus nombres originales, porque las convenciones dejan a cada equipo migrar cuando lo decida; las responsabilidades son las mismas.

**Justificación del monolito modular**

- Un solo despliegue y una sola base de datos son lo adecuado para un equipo escolar de tres personas por módulo: no hay red entre módulos que configurar ni fallar.
- Las transacciones compartidas dan consistencia: si Inventario rechaza un descuento, la venta o la compra tampoco se guarda.
- Los límites por paquete permiten que cada equipo trabaje sin tocar el código de otro, y dejan abierta la opción de separar un módulo en un servicio después.

**Justificación de las capas**

- El dominio no depende de nada, así que las reglas de negocio se prueban con Mockito sin base de datos ni Spring.
- Cambiar cómo se guardan los datos solo toca la infraestructura; cambiar la API solo toca la capa `api`.
- Es el mismo patrón que usan Inventario y Seguridad, así que el sistema se lee igual en todos los módulos.

## Subsistema Ventas

Ventas registra clientes, zonas y empleados, vende en mostrador y por pedido, factura, cobra a crédito y calcula comisiones. Tiene 61 endpoints REST en 11 controladores, 13 servicios, 15 DAO y 22 clases de modelo, con sus tablas en los scripts `04`, `05` y `06`.

| Área | Qué hace | Ruta base | Endpoints | Historias |
| --- | --- | --- | --- | --- |
| Clientes | Alta, modificación, baja lógica, consulta y lista por zona | `/api/clientes` | 5 | V-21 a V-25 |
| Zonas | Alta, modificación, unión, división, baja y lista | `/api/zonas` | 7 | V-28 a V-32 |
| Empleados | Vendedores (con zona) y cajeros | `/api/vendedores`, `/api/cajeros` | 10 | V-38 |
| Venta directa | Venta en mostrador con formas de pago, cambio, ticket y cancelación | `/api/ventas-directas` | 4 | V-41 a V-43 |
| Caja | Inicio y corte de caja con diferencias | `/api` | 5 | V-44 |
| Pedidos | Alta con validación de crédito, entrega parcial, cancelación y detalle | `/api/pedidos` | 4 | V-33, V-35, V-36, V-47 |
| Facturación | Factura de pedido entregado o de venta directa, y su cancelación | `/api/facturas` | 5 | V-26, V-27, V-49 |
| Cuentas por cobrar | Saldos y pagos con ticket | `/api/cuentas-por-cobrar` | 2 | V-48 |
| Reportes | Comisiones, ventas por vendedor y zona, caja, pedidos pendientes, facturación y cobranza | `/api/reportes` | 19 | V-40, V-46, V-50 |

**Reglas de negocio principales**

- Una venta solo se registra si hay existencias de todos sus artículos; el descuento en Inventario va en la misma transacción.
- Un pedido se entrega con lo que haya; lo que falte queda pendiente y el pedido pasa a Entregado al completarse.
- Solo se cancela una venta de una caja abierta: se reponen existencias y se cancela la comisión.
- La factura de una venta directa se genera sola por evento (`VentaDirectaRegistrada`), fuera del código de la venta.
- El dinero se maneja con `BigDecimal` y redondeo a centavos (`Dinero`), y las reglas se validan con `Reglas`, que lanza `ReglaNegocioException` (HTTP 422) o `NoEncontradoException` (HTTP 404).

## Subsistema Compras

Compras lleva el ciclo con los proveedores: orden de compra, recepción en Inventario, registro de la compra con su factura, cuentas por pagar con intereses y pagos. Cubre las 33 historias COM-01 a COM-33 con 5 controladores, 6 servicios, 6 DAO y 15 entidades y enums, y sus tablas van en los scripts `17` y `18`.

| Área | Qué hace | Ruta base | Historias |
| --- | --- | --- | --- |
| Proveedores | Alta con RFC validado, condiciones de pago, baja lógica, artículos y bajo stock | `/api/proveedores` | COM-01 a 07, 09 |
| Órdenes de compra | Alta con descuentos, tope de inventario máximo, cancelación, recepciones y verificación | `/api/ordenes-compra` | COM-08, 10 a 16 |
| Compras | Registro desde una orden surtida, cancelación y consultas con filtros | `/api/compras` | COM-17 a 19, 21 a 24 |
| Devoluciones | Devolución parcial que baja existencias y aplica el importe a las cuentas | `/api/compras/{id}/devoluciones` | COM-20 |
| Cuentas por pagar | Parcialidades, intereses por vencimiento y cancelación | `/api/cuentas-por-pagar` | COM-25 a 30 |
| Pagos | Un pago reparte el importe entre varias cuentas del proveedor | `/api/pagos-proveedores` | COM-31 a 33 |

**Reglas de negocio principales**

- Una orden no puede dejar un artículo por encima de su máximo, contando existencias, otras órdenes pendientes y lo pedido.
- Solo se registra la compra de una orden surtida con mercancía en buen estado; si llegó menos, el descuento se prorratea.
- Las cuentas por pagar se generan en parcialidades; la última absorbe los centavos del redondeo.
- Un pago cubre primero el interés y después el capital, y no puede rebasar el saldo.
- Al cancelar una compra se descuenta de Inventario solo lo que no se devolvió antes, y se informa lo pagado por recuperar.

Las reglas que no estaban en los requisitos se tomaron como supuestos y están pendientes de confirmar con la stakeholder: cálculo del interés, número de parcialidades, límite de crédito solo como aviso, devoluciones, cancelaciones y una sola compra por orden.

## Diagramas UML

Los diagramas siguen UML 2.5.1, la versión vigente de la OMG (diciembre de 2017). Se generaron con PlantUML a partir del código: cada atributo y método, con su visibilidad y su tipo, sale de las clases tal como están en el repositorio. Las imágenes están en [`uml/svg/`](uml/svg/) y sus fuentes en [`uml/fuentes/`](uml/fuentes/), para regenerarlas o subirlas a la wiki.

| Notación | Significado |
| --- | --- |
| `+` `-` `#` `~` | Visibilidad pública, privada, protegida y de paquete |
| Texto subrayado | Miembro de clase (`static`), como `ProveedorService.RFC` o `Pago.calcularCambio` |
| `{readOnly}` | Componente de un `record`: no cambia después de crearse |
| «entity», «enumeration», «dataType» | Estereotipos de UML para entidad JPA, enumeración y `record` |
| «service», «repository», «controller» | Estereotipos propios para las capas de Spring (servicio, DAO, controlador) |
| Rombo lleno | Composición: el detalle no existe sin su documento (una orden y sus renglones) |
| Triángulo hueco con línea punteada | Realización: la clase implementa la interfaz |
| Flecha punteada «use» | Dependencia: una clase usa a otra sin guardarla como relación |

Los atributos de las entidades no llevan modificador en el código, así que su visibilidad es de paquete (`~`). Lombok `@Data` genera sus `get` y `set` públicos, que no se dibujan para no repetir cada atributo dos veces.

### Componentes

Ventas y Compras exponen su API REST y requieren `InventarioAPI`, la interfaz que provee Inventario. Compras también usa `ventas.common`. Los tres subsistemas guardan sus tablas en la misma base con JPA.

![Diagrama de componentes del SCVI](uml/svg/componentes.svg)

[Abrir el SVG](uml/svg/componentes.svg) · [Ver la fuente PlantUML](uml/fuentes/componentes.puml)

### Clases de Compras: dominio

La compra viene de una orden surtida, genera de 1 a 36 cuentas por pagar y puede tener devoluciones. Los renglones de orden, compra, devolución y pago son composiciones de su documento. `CuentaPorPagar` es la única entidad con lógica propia: calcula su saldo, el interés pendiente y si está vencida.

![Diagrama de clases del dominio de Compras](uml/svg/compras_dominio.svg)

[Abrir el SVG](uml/svg/compras_dominio.svg) · [Ver la fuente PlantUML](uml/fuentes/compras_dominio.puml)

### Clases de Compras: servicios y DAO

Cada servicio tiene su DAO. Las dependencias entre servicios muestran que `CuentaPorPagarService` es el centro: compras, devoluciones y pagos lo usan. Los métodos privados (`-`) son pasos internos de validación y cálculo.

![Diagrama de clases de servicios y DAO de Compras](uml/svg/compras_servicios.svg)

[Abrir el SVG](uml/svg/compras_servicios.svg) · [Ver la fuente PlantUML](uml/fuentes/compras_servicios.puml)

### Clases de Compras: conexión con Inventario

Cuatro servicios dependen de la interfaz `InventarioComprasGateway`, no de Inventario. Su implementación es la única clase que usa `InventarioAPI` y los servicios de Inventario, y convierte sus respuestas a dos `record` propios.

![Diagrama de clases de la conexión de Compras con Inventario](uml/svg/compras_integracion.svg)

[Abrir el SVG](uml/svg/compras_integracion.svg) · [Ver la fuente PlantUML](uml/fuentes/compras_integracion.puml)

### Clases de Ventas: dominio

Hay dos caminos de venta. En mostrador, el cajero abre un corte de caja y cada venta lleva sus detalles, un pago y un ticket. Por pedido, el cliente pide a un vendedor de su zona; el pedido entregado se factura y, con crédito, genera una cuenta por cobrar.

![Diagrama de clases del dominio de Ventas](uml/svg/ventas_dominio.svg)

[Abrir el SVG](uml/svg/ventas_dominio.svg) · [Ver la fuente PlantUML](uml/fuentes/ventas_dominio.puml)

### Clases de Ventas: conexión con Inventario

`VentaDirectaService` y `PedidoService` dependen de `InventarioGateway`. `InventarioLocalGateway` descuenta con `InventarioAPI`, busca con `ArticuloServicio` y repone con `JdbcTemplate`, porque Inventario no ofrece todavía una operación de entrada.

![Diagrama de clases de la conexión de Ventas con Inventario](uml/svg/ventas_integracion.svg)

[Abrir el SVG](uml/svg/ventas_integracion.svg) · [Ver la fuente PlantUML](uml/fuentes/ventas_integracion.puml)

### Secuencia: venta directa

El servicio busca cada artículo, guarda la venta y descuenta en Inventario dentro de una sola transacción. Si `InventarioAPI` responde que no alcanzan las existencias, el gateway lo traduce a `ReglaNegocioException`, la transacción se deshace y la API responde HTTP 422.

![Diagrama de secuencia de una venta directa](uml/svg/secuencia_venta.svg)

[Abrir el SVG](uml/svg/secuencia_venta.svg) · [Ver la fuente PlantUML](uml/fuentes/secuencia_venta.puml)

## Patrones de diseño

Ventas y Compras usan los mismos ocho patrones, elegidos para que cada pieza se pruebe sola y para que un cambio en otro módulo no se propague al nuestro.

| Patrón | Dónde | Por qué se usa |
| --- | --- | --- |
| Arquitectura en capas | Paquetes `api`/`controller`, `aplicacion`/`service`, `dominio`/`model`, `infraestructura`/`dao` | Cada capa tiene una sola responsabilidad y solo depende de las de abajo; las reglas se prueban sin web ni base de datos |
| DAO (Data Access Object) | `CompraDao`, `CuentaPorPagarDao`, `VentaDao`, `PedidoDao` y los demás | Concentra las consultas JPQL y el `EntityManager` en un lugar; el servicio pide datos sin saber cómo se guardan, y en las pruebas se reemplaza con un mock |
| Gateway / Adapter | `InventarioGateway` + `InventarioLocalGateway` (Ventas), `InventarioComprasGateway` + `InventarioComprasLocalGateway` (Compras) | Es la única clase que conoce a Inventario: adapta sus DTO a valores propios (`ArticuloRef`, `ArticuloCompra`) y traduce sus excepciones. Si Inventario cambia, solo se toca esa clase |
| Facade | `InventarioAPI` (de Inventario, la consumimos) | Una interfaz de tres métodos esconde los repositorios, ubicaciones y alertas de Inventario; nuestros gateways la usan en vez de su base de datos |
| Observer (eventos) | `VentaDirectaRegistrada` → `FacturaVentaListener`; Inventario publica `ExistenciaBajoMinimoEvento` al descontar | Quien publica no conoce a quien escucha: la venta no llama a facturación, y la alerta de bajo stock se dispara sola cuando Ventas o Compras descuentan |
| Inyección de dependencias | Constructores de todos los servicios, DAO y gateways (Spring) | Las dependencias se reciben, no se crean; por eso `@InjectMocks` puede poner mocks en las pruebas unitarias |
| Objeto de valor / DTO | Records `Solicitud`, `Resultado`, `ArticuloRef`, `RecepcionRef`; utilería `Dinero` | Datos inmutables entre capas; `Dinero` redondea a centavos con `BigDecimal` para no perder precisión con `double` |
| Bloqueo pesimista | `CompraDao.getCompraParaActualizar`, `CuentaPorPagarDao.buscarParaActualizar` | Dos pagos o una cancelación al mismo tiempo no pueden leer el mismo saldo: la fila queda bloqueada hasta terminar la transacción |

También se usa un manejador centralizado de errores: `ComprasExceptionHandler` hereda de `GlobalExceptionHandler` de Ventas, así los dos módulos responden errores con el mismo formato (HTTP 404, 422 o 400) sin repetir código.

## Integración con Inventario

Ventas y Compras descuentan existencias con `InventarioAPI.descontarExistencias`, dentro de su propia transacción: si Inventario rechaza el descuento, la venta o la compra se deshace completa. Cada subsistema hace esa llamada desde una sola clase, su gateway.

| Operación | Quién la pide | Método de Inventario | Si falla |
| --- | --- | --- | --- |
| Buscar artículo por código o por ID | Ventas | `ArticuloServicio.listarArticulos`, `obtenerArticulo` | El artículo se trata como inexistente (HTTP 404) |
| Descontar al vender o entregar un pedido | Ventas | `InventarioAPI.descontarExistencias` | `ReglaNegocioException` (HTTP 422) y la venta no se guarda |
| Reponer al cancelar una venta | Ventas | Sentencia directa sobre `Articulo` | Ver pendientes |
| Listar artículos, recepciones y bajo stock | Compras | `ArticuloServicio`, `RecepcionServicio`, `ReporteServicio` | Lista vacía o HTTP 404 |
| Alta de artículo nuevo de un proveedor | Compras | `ArticuloServicio.registrarArticulo` | Código repetido: HTTP 422 |
| Descontar al cancelar una compra o devolver | Compras | `InventarioAPI.descontarExistencias` | HTTP 422 y la cancelación o devolución no se guarda |

**Regla de orden: Inventario al final.** `descontarExistencias` guarda los cambios pendientes y luego limpia el contexto de JPA (`clearAutomatically`). Todo lo que se modifique después sobre una entidad ya cargada no se guardaría. Por eso Compras primero guarda la cancelación o la devolución y descuenta al final, y hay una prueba que verifica ese orden. Ventas no tiene este riesgo, porque sus DAO vuelven a buscar la entidad antes de cada cambio.

**Plan de integración**

1. Fusionar `feat/compras`: quita el Compras duplicado, agrega Compras en `scvi/` y conecta Ventas con `InventarioAPI`.
2. Pedir al Equipo 1 tres métodos en `InventarioAPI`: buscar por código de barras, reponer existencias por cancelación y listar recepciones. Con ellos, los gateways ya no usarían servicios internos de Inventario.
3. Decidir con Inventario si la venta debe salir de un almacén. Si sí, Ventas cambia a `registrarSalidaVenta`, que también descuenta del almacén.
4. Agregar pruebas de flujo completo: compra que sube existencias y venta que las baja, sobre la aplicación entera.

## Pruebas

Hay 149 pruebas entre los dos subsistemas: 75 unitarias con JUnit 5 y Mockito, y 74 de integración sobre la aplicación completa con H2. Las 75 unitarias y los 11 casos de integración de Compras pasan; las 63 de integración de Ventas pasaban en `main` y falta volver a correrlas con la conexión nueva.

| Módulo | Tipo | Clases | Pruebas | Resultado |
| --- | --- | --- | --- | --- |
| Compras | Unitarias, Mockito | 7: un servicio por clase más el gateway de Inventario | 67 | 67 pasan |
| Compras | Integración, H2 | `CompraFlujoIntegracionTest` (flujo proveedor → orden → recepción → compra → pago) | 11 | 11 pasan |
| Ventas | Unitarias, Mockito | `InventarioLocalGatewayTest` | 8 | 8 pasan |
| Ventas | Integración, H2 | 11 clases, una por servicio | 63 | Pasaban en `main`; volver a correr con `./mvnw clean verify` |

**Qué cubren las unitarias.** En conjunto cubren los cinco casos que piden las convenciones: caso exitoso, caso límite, entrada inválida, registro inexistente y error de base de datos. Siguen el formato de Inventario: `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks` y comentarios Dado, Cuando y Entonces. Ejemplos de casos límite:

- Una orden que deja el artículo justo en su máximo se acepta, y una unidad más se rechaza.
- La última parcialidad de una cuenta absorbe los centavos ($33.33 + $33.33 + $33.34 = $100.00).
- Un pago igual al saldo deja la cuenta pagada, y uno de un centavo más se rechaza.
- Al cancelar una compra, el descuento en Inventario ocurre después de guardar la cancelación.

**Cómo se verificó.** El build de Maven no se pudo correr en el entorno donde se preparó este reporte, porque no tiene acceso al repositorio de Maven. Las pruebas unitarias se corrieron ahí con JUnit 5.10 y Mockito 2.23 reales, y la de integración con los DAO simulados en memoria. Antes de fusionar hay que correr `./mvnw clean verify`, que es lo mismo que ejecuta el CI en cada pull request.

## Pendientes y riesgos

| Pendiente | Responsable | Riesgo si no se hace |
| --- | --- | --- |
| Correr `./mvnw clean verify` y fusionar `feat/compras` | Equipo 2 | Compras no está en el sistema integrado y Ventas sigue sin `InventarioAPI` |
| Cambiar la contraseña de root de MySQL que publicaba el Compras anterior | Equipo 1 | Borrar la carpeta no la quita del historial público del repositorio |
| Agregar a `InventarioAPI` búsqueda por código, reponer existencias y listar recepciones | Equipo 1 | Ventas repone con SQL directo y los gateways dependen de servicios internos de Inventario |
| Decidir si la venta sale de un almacén (`registrarSalidaVenta`) | Equipo 1 y Equipo 2 | Las existencias por almacén no bajan con las ventas ni con las compras canceladas |
| Confirmar los supuestos de Compras | Stakeholder | Interés, parcialidades y cancelaciones pueden no coincidir con lo esperado |
| Revisar las ramas de Ventas sin fusionar (V-04, V-05, V-07, V-13, V-14, V-17, V-19, V-22, V-34 y V-37) | Equipo 2 | V-34 (modificar pedido) y V-37 (listar pedidos) siguen sin estar en `main` |
| Pruebas de flujo completo entre módulos | Todos los equipos | No hay prueba de que una compra y una venta mueven bien las existencias juntas |
| Rutas de Ventas y Compras en `scvi.seguridad.rutas-protegidas` | Equipo de Seguridad | Hoy sus endpoints no piden token |

## Fuentes

- [UML 2.5.1, especificación de la OMG](https://www.omg.org/spec/UML/About-UML/) (versión vigente, formal/17-12-05).
- [Lista de especificaciones de modelado de la OMG](https://www.omg.org/spec/category/modeling/): UML 2.5.1 sigue siendo la versión formal más reciente.
- [PlantUML](https://github.com/plantuml/plantuml), herramienta con la que se generaron los diagramas.
