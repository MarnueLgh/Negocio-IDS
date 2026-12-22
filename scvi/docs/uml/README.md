# Diagramas UML de Ventas y Compras (SCVI)

**Subsistemas:** Ventas y Compras · **Equipo 2:** Álvarez Aguilar Saúl Antonio, Pérez Flores Roberto Carlos y Pérez Muñoz Diego · **Diagramas:** Diego_prmz · **Notación:** UML 2.5.1 (OMG) · **Fecha:** 17-12-2026

Contacto en caso de fallos: Diego_prmz

Reporte completo (arquitectura, patrones, integración y pruebas): [Reporte técnico de Ventas y Compras](../reporte-tecnico-ventas-compras.md)

Cada diagrama ocupa su propia página al imprimir o exportar a PDF. Los atributos, métodos, visibilidad y tipos salen del código de `scvi/src/main/java/mx/unam/fca/scvi` al 17-12-2026.

## Contenido

| # | Diagrama | Tipo UML | Imagen | Fuente |
| --- | --- | --- | --- | --- |
| 1 | [Componentes del SCVI](#1-componentes-del-scvi) | Componentes | [SVG](svg/componentes.svg) | [PlantUML](fuentes/componentes.puml) |
| 2 | [Compras · dominio](#2-compras--dominio) | Clases | [SVG](svg/compras_dominio.svg) | [PlantUML](fuentes/compras_dominio.puml) |
| 3 | [Compras · servicios y DAO](#3-compras--servicios-y-dao) | Clases | [SVG](svg/compras_servicios.svg) | [PlantUML](fuentes/compras_servicios.puml) |
| 4 | [Compras · conexión con Inventario](#4-compras--conexión-con-inventario) | Clases | [SVG](svg/compras_integracion.svg) | [PlantUML](fuentes/compras_integracion.puml) |
| 5 | [Ventas · dominio](#5-ventas--dominio) | Clases | [SVG](svg/ventas_dominio.svg) | [PlantUML](fuentes/ventas_dominio.puml) |
| 6 | [Ventas · conexión con Inventario](#6-ventas--conexión-con-inventario) | Clases | [SVG](svg/ventas_integracion.svg) | [PlantUML](fuentes/ventas_integracion.puml) |
| 7 | [Secuencia de una venta directa](#7-secuencia-de-una-venta-directa) | Secuencia | [SVG](svg/secuencia_venta.svg) | [PlantUML](fuentes/secuencia_venta.puml) |

## Cómo leer los diagramas

| Notación | Significado |
| --- | --- |
| `+` `-` `#` `~` | Visibilidad pública, privada, protegida y de paquete |
| Texto subrayado | Miembro de clase (`static`) |
| `{readOnly}` | Componente de un `record`: no cambia después de crearse |
| «entity» (azul) | Entidad JPA |
| «enumeration» (morado) | Enumeración |
| «dataType» (verde) | `record` de Java usado como valor |
| «service» (naranja), «repository» (verde azulado) | Servicio y DAO de Spring |
| «interface» (amarillo) | Interfaz |
| Gris | Clase de Inventario, de otro equipo |
| Rombo lleno | Composición: el detalle no existe sin su documento |
| Triángulo hueco con línea punteada | Realización: la clase implementa la interfaz |
| Flecha punteada «use» | Dependencia: una clase usa a otra |

Los atributos de las entidades no llevan modificador en el código, así que su visibilidad es de paquete (`~`). Lombok `@Data` genera sus `get` y `set` públicos, que no se dibujan para no repetir cada atributo.

<div style="page-break-after: always;"></div>

## 1. Componentes del SCVI

Ventas y Compras exponen su API REST y requieren `InventarioAPI`, la interfaz que provee Inventario. Compras también usa `ventas.common` (Reglas, Dinero y errores). Los tres subsistemas guardan sus tablas en la misma base MySQL con JPA.

![Diagrama de componentes del SCVI](svg/componentes.svg)

[Abrir el SVG](svg/componentes.svg) · [Ver la fuente PlantUML](fuentes/componentes.puml)

<div style="page-break-after: always;"></div>

## 2. Compras · dominio

La compra viene de una orden surtida, genera de 1 a 36 cuentas por pagar y puede tener devoluciones. Los renglones de orden, compra, devolución y pago son composiciones de su documento. `CuentaPorPagar` es la única entidad con lógica propia: calcula su saldo, el interés pendiente y si está vencida.

![Diagrama de clases del dominio de Compras](svg/compras_dominio.svg)

[Abrir el SVG](svg/compras_dominio.svg) · [Ver la fuente PlantUML](fuentes/compras_dominio.puml)

<div style="page-break-after: always;"></div>

## 3. Compras · servicios y DAO

Cada servicio tiene su DAO. `CuentaPorPagarService` es el centro: compras, devoluciones y pagos lo usan. Los métodos privados (`-`) son pasos internos de validación y cálculo.

![Diagrama de clases de servicios y DAO de Compras](svg/compras_servicios.svg)

[Abrir el SVG](svg/compras_servicios.svg) · [Ver la fuente PlantUML](fuentes/compras_servicios.puml)

<div style="page-break-after: always;"></div>

## 4. Compras · conexión con Inventario

Cuatro servicios dependen de la interfaz `InventarioComprasGateway`, no de Inventario. Su implementación es la única clase que usa `InventarioAPI` y los servicios de Inventario, y convierte sus respuestas a dos `record` propios: `ArticuloCompra` y `RecepcionRef`.

![Diagrama de clases de la conexión de Compras con Inventario](svg/compras_integracion.svg)

[Abrir el SVG](svg/compras_integracion.svg) · [Ver la fuente PlantUML](fuentes/compras_integracion.puml)

<div style="page-break-after: always;"></div>

## 5. Ventas · dominio

Hay dos caminos de venta. En mostrador, el cajero abre un corte de caja y cada venta lleva sus detalles, un pago y un ticket. Por pedido, el cliente pide a un vendedor de su zona; el pedido entregado se factura y, con crédito, genera una cuenta por cobrar.

![Diagrama de clases del dominio de Ventas](svg/ventas_dominio.svg)

[Abrir el SVG](svg/ventas_dominio.svg) · [Ver la fuente PlantUML](fuentes/ventas_dominio.puml)

<div style="page-break-after: always;"></div>

## 6. Ventas · conexión con Inventario

`VentaDirectaService` y `PedidoService` dependen de `InventarioGateway`. `InventarioLocalGateway` descuenta con `InventarioAPI`, busca con `ArticuloServicio` y repone con `JdbcTemplate`, porque Inventario todavía no ofrece una operación de entrada.

![Diagrama de clases de la conexión de Ventas con Inventario](svg/ventas_integracion.svg)

[Abrir el SVG](svg/ventas_integracion.svg) · [Ver la fuente PlantUML](fuentes/ventas_integracion.puml)

<div style="page-break-after: always;"></div>

## 7. Secuencia de una venta directa

El servicio busca cada artículo, guarda la venta y descuenta en Inventario dentro de una sola transacción. Si `InventarioAPI` responde que no alcanzan las existencias, el gateway lo traduce a `ReglaNegocioException`, la transacción se deshace y la API responde HTTP 422.

![Diagrama de secuencia de una venta directa](svg/secuencia_venta.svg)

[Abrir el SVG](svg/secuencia_venta.svg) · [Ver la fuente PlantUML](fuentes/secuencia_venta.puml)

<div style="page-break-after: always;"></div>

## Regenerar los diagramas

Con Java y Graphviz instalados, desde `scvi/docs/uml`:

```bash
java -jar plantuml.jar -tsvg -o ../svg fuentes/*.puml
```

[PlantUML](https://github.com/plantuml/plantuml) se descarga de su repositorio. Las fuentes también se pueden pegar en el servidor en línea de PlantUML o en Kroki.
