-- Ventas (V-05): permite que un vendedor atienda varias zonas.
-- Ejecutar una sola vez sobre la base scvi, después de 07_modificar_ventas_surtido_parcial_corte.sql y antes de
-- arrancar la aplicación (ddl-auto=validate). Conserva los datos y no modifica tablas de otros subsistemas.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

-- Todas las zonas de cada vendedor. Empleado.zonaId se conserva como zona principal y también se registra aquí.
CREATE TABLE VendedorZona (
    empleadoId BIGINT NOT NULL,
    zonaId     BIGINT NOT NULL,
    CONSTRAINT pkVendedorZona PRIMARY KEY (empleadoId, zonaId),
    CONSTRAINT fkVendedorZonaEmpleado FOREIGN KEY (empleadoId) REFERENCES Empleado (empleadoId),
    CONSTRAINT fkVendedorZonaZona FOREIGN KEY (zonaId) REFERENCES Zona (zonaId)
);

-- Cada vendedor existente, activo o dado de baja, conserva la zona que ya tenía.
INSERT INTO VendedorZona (empleadoId, zonaId)
SELECT empleadoId, zonaId
FROM Empleado
WHERE tipo = 'VENDEDOR';
