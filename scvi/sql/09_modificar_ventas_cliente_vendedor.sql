-- Ventas (V-04): permite asignar un vendedor a cada cliente.
-- Ejecutar una sola vez sobre la base scvi, después de 08_crear_ventas_vendedor_zona.sql y antes de arrancar la
-- aplicación (ddl-auto=validate). Conserva los datos y no modifica tablas de otros subsistemas.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

-- Los clientes existentes quedan sin vendedor asignado (NULL) hasta que el gerente de ventas lo indique.
ALTER TABLE Cliente
    ADD COLUMN vendedorId BIGINT NULL,
    ADD CONSTRAINT fkClienteEmpleado FOREIGN KEY (vendedorId) REFERENCES Empleado (empleadoId);
