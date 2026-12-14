# Base de datos del subsistema de Inventario

Versión 1.1, 10-12-2026. Responsable: González de Santiago Zurisadai (Equipo 1).

SCVI usa una sola base MySQL llamada `scvi`, compartida por Compras, Ventas, Inventario y Seguridad. Cada subsistema crea sus tablas con scripts numerados en `scvi/sql/`. La aplicación arranca con `spring.jpa.hibernate.ddl-auto=validate`, así que Hibernate no crea tablas: solo revisa que coincidan con las entidades. Por eso los scripts deben correrse antes de iniciar la aplicación.

## 1. Orden de ejecución

| Script | Qué hace | HU | Autor |
|---|---|---|---|
| 01_crear_articulo.sql | Tabla `Articulo` | INV-04 | Olvera Ramírez Anuar Manuel (Eq. 3) |
| 02_crear_bodega.sql | Tabla `Bodega` con dos bodegas iniciales | INV-07 | Olvera Ramírez Anuar Manuel (Eq. 3) |
| 03_crear_recepcion.sql | Tabla `Recepcion` | INV-07 | Olvera Ramírez Anuar Manuel (Eq. 3) |
| 04 a 06 | Tablas de Ventas | - | Equipo de Ventas |
| 07_crear_ajuste_inventario.sql | Tabla `AjusteInventario` | INV-11 | Islas López Isis Jezabel (Eq. 1) |
| 08_crear_seguridad.sql | Tablas `Perfil` y `Usuario` | SEG-01, SEG-02 | González de Santiago Zurisadai (Eq. 1) |
| 09 | Reservado para Ventas | - | - |
| 10_crear_almacen.sql | Tabla `Almacen` | INV-02 | González Cruz Daniel (Eq. 3) |
| 11_modificar_bodega_descripcion.sql | Columna `Bodega.descripcion` | INV-01 | González Cruz Daniel (Eq. 3) |
| 12_completar_precio_costo.sql | Columna `Recepcion.costoUnitario` y tabla `HistorialPrecioCosto` | INV-06, INV-08 | González Saucedo Oscar (Eq. 1) |
| 13_baja_articulo.sql | Columnas `Articulo.motivoBaja` y `fechaBaja` | INV-05 | Islas López Isis Jezabel (Eq. 1) |
| 14_crear_anaquel.sql | Tabla `Anaquel` | INV-03 | González de Santiago Zurisadai (Eq. 1) |
| 15_crear_traspaso.sql | Tablas `ExistenciaUbicacion` y `Traspaso` | INV-09 | González de Santiago Zurisadai (Eq. 1) |
| 16_crear_conteo_fisico.sql | Tabla `ConteoFisico` | INV-10 | González de Santiago Zurisadai (Eq. 1) |

Los scripts de Compras están en `BDCompras/` y los mantiene su equipo.

Ejemplo desde la terminal (Linux o macOS), dentro de la carpeta `scvi`:

```bash
for f in sql/*.sql; do mysql -u "$SCVI_DB_USER" -p"$SCVI_DB_PASSWORD" scvi < "$f"; done
```

En Windows se puede abrir cada archivo en MySQL Workbench y ejecutarlo en el mismo orden. Los scripts 11, 12 y 13 usan `ALTER TABLE` y el 15 hace una carga inicial, por lo que solo se corren una vez.

## 2. Tablas de Inventario

| Tabla | Llave | Descripción |
|---|---|---|
| Articulo | articuloId | Catálogo de artículos con existencias, mínimos, máximos, precio y costo |
| Bodega | bodegaId | Lugar donde se recibe la mercancía |
| Almacen | almacenId | Almacén de distribución, distinto de Bodega |
| Recepcion | recepcionId | Llegada de mercancía a una bodega, con costo unitario |
| AjusteInventario | ajusteId | Ajuste por discrepancia (INCREMENTO o DECREMENTO) |
| HistorialPrecioCosto | historialPrecioCostoId | Bitácora de cambios de precio y costo (MANUAL o RESTOCK) |
| Anaquel | anaquelId | Pasillo y estante dentro de una bodega o un almacén |
| ExistenciaUbicacion | existenciaUbicacionId | Unidades de cada artículo en cada bodega o almacén |
| Traspaso | traspasoId | Movimiento de mercancía de una bodega o almacén a un almacén |
| ConteoFisico | conteoFisicoId | Conteo físico con stock del sistema y diferencia |

## 3. Relaciones

- `Recepcion` → `Articulo` y `Recepcion` → `Bodega`, muchos a uno. La mercancía siempre entra por una bodega.
- `AjusteInventario` → `Articulo` y `AjusteInventario` → `Bodega`, muchos a uno.
- `HistorialPrecioCosto` → `Articulo` (obligatoria) y → `Recepcion` (solo cuando el cambio viene de un restock).
- `Anaquel`, `ExistenciaUbicacion` y `ConteoFisico` → `Bodega` o `Almacen`: cada registro apunta exactamente a una de las dos (restricción `ck...Ubicacion`).
- `Traspaso` → `Articulo`, origen (`Bodega` o `Almacen`) y `Almacen` destino.
- `Articulo.existencias` es el total del artículo. `ExistenciaUbicacion` dice dónde está físicamente: las recepciones suman en su bodega y los traspasos mueven entre ubicaciones sin cambiar el total. Los ajustes (INV-11) y las ventas siguen actuando sobre el total.

El diagrama entidad-relación completo está en la carpeta de Drive del proyecto (modelo de base de datos unificado).

## 4. Reglas que se cuidan en la base

- Nombres de tablas y columnas en camelCase, igual que en las entidades. Se configuró `PhysicalNamingStrategyStandardImpl` para que Hibernate no los cambie a snake_case.
- Restricciones con prefijo: `pk` llave primaria, `fk` foránea, `uq` única, `ck` verificación, `ix` índice.
- Montos en `DECIMAL(12,2)` y `BigDecimal` en Java.
- Las existencias nunca son negativas (`ckArticuloExistencias`, `ckAjusteExistenciasPosteriores`).
- El código de barras de un artículo y el nombre de un almacén son únicos.

## 5. Pruebas

Las pruebas no necesitan MySQL. Usan el perfil `test` con H2 en memoria y `ddl-auto=create-drop` (`src/test/resources/application-test.properties`). Si una entidad cambia, hay que actualizar también su script; si no, la aplicación no arranca contra MySQL por la validación del esquema.
