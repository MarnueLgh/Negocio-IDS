-- INV-01: agrega una descripción opcional a las bodegas.
-- Ejecutar una sola vez sobre la base scvi, después de 10_crear_almacen.sql y antes de arrancar la aplicación
-- (ddl-auto=validate). La tabla Bodega ya existe desde 02_crear_bodega.sql; se conservan sus datos.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

ALTER TABLE Bodega
    ADD COLUMN descripcion VARCHAR(255) NULL;
