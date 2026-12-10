-- INV-05: baja lógica de artículos. No se borra el registro; se guarda el motivo y la fecha.
-- Ejecutar una sola vez después de 12_completar_precio_costo.sql y antes de arrancar
-- la aplicación (ddl-auto=validate).
-- Autor: Islas López Isis Jezabel, Equipo 1. Fecha: 10-12-2026.

ALTER TABLE Articulo
    ADD COLUMN motivoBaja VARCHAR(255) NULL,
    ADD COLUMN fechaBaja  DATETIME     NULL;
