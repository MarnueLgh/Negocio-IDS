-- V-07: surtido parcial en ventas directas e importe de ventas en el corte de caja.
-- Modifica tablas creadas en 05_crear_ventas_directas_caja.sql y conserva sus datos.
-- Ejecutar una sola vez sobre la base scvi, después de 06_crear_ventas_pedidos_facturacion.sql y antes de arrancar
-- la aplicación (ddl-auto=validate). No modifica tablas de otros subsistemas.
-- Autor: González Cruz Daniel, Equipo 3. Fecha: 08-12-2026.

-- cantidad es lo surtido y cobrado; cantidadPendiente es lo que faltó por existencias y no se cobró.
-- Un artículo agotado queda con cantidad 0 cuando la venta incluye otros artículos que sí se surten.
ALTER TABLE VentaDetalle
    ADD COLUMN cantidadPendiente INT NOT NULL DEFAULT 0 AFTER cantidad,
    DROP CHECK ckVentaDetalleCantidad,
    ADD CONSTRAINT ckVentaDetalleCantidad CHECK (cantidad >= 0 AND cantidadPendiente >= 0
        AND cantidad + cantidadPendiente > 0);

-- totalVentas es el número de ventas del corte; importeVentas es su importe en todas las formas de pago.
ALTER TABLE CorteCaja
    ADD COLUMN importeVentas DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER totalVentas,
    ADD CONSTRAINT ckCorteCajaImporteVentas CHECK (importeVentas >= 0);

-- Calcula el importe de los cortes cerrados antes de este cambio.
-- La condición sobre la llave primaria permite ejecutarlo con el modo seguro de MySQL Workbench.
UPDATE CorteCaja
SET importeVentas = (SELECT COALESCE(SUM(Venta.total), 0)
                     FROM Venta
                     WHERE Venta.corteCajaId = CorteCaja.corteCajaId AND Venta.estado = 'COMPLETADA')
WHERE corteCajaId > 0 AND estado = 'CERRADA';
