-- INV-02: almacenes de distribución. Es una tabla distinta de Bodega.
-- Ejecutar una sola vez sobre la base scvi, después de 09_modificar_ventas_cliente_vendedor.sql y antes de arrancar
-- la aplicación (ddl-auto=validate). No depende de otras tablas.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

-- idAlmacen es el nombre de columna que usa la entidad Almacen.
CREATE TABLE Almacen (
    idAlmacen BIGINT       NOT NULL AUTO_INCREMENT,
    nombre    VARCHAR(100) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    activo    BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pkAlmacen PRIMARY KEY (idAlmacen),
    CONSTRAINT ukAlmacenNombre UNIQUE (nombre)
);
