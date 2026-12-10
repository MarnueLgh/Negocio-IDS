-- INV-02: almacenes de distribución. Es una tabla distinta de Bodega.
-- Ejecutar una sola vez sobre la base scvi, después de 08_crear_seguridad.sql y antes de arrancar
-- la aplicación (ddl-auto=validate). No depende de otras tablas.
-- La llave sigue la convención tablaId (almacenId) y la restricción única el prefijo uq.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

CREATE TABLE Almacen (
    almacenId BIGINT       NOT NULL AUTO_INCREMENT,
    nombre    VARCHAR(100) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    activo    BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pkAlmacen PRIMARY KEY (almacenId),
    CONSTRAINT uqAlmacenNombre UNIQUE (nombre)
);
