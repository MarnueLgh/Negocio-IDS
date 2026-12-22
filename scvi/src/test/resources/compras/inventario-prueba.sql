-- Datos de prueba de Inventario que usa Compras: dos artículos del proveedor de prueba y una bodega.
-- Los carga cada prueba de Compras dentro de su transacción (se deshacen con el rollback).
INSERT INTO Articulo (nombre, codigoBarras, marca, proveedor, unidadMedida, existencias, existenciasMinimas,
                      existenciasMaximas, precio, costo, tipo, activo)
VALUES ('Martillo', 'COM-A', 'Marca prueba', 'Ferretera del Centro', 'PIEZA', 2, 5, 100, 150.00, 80.00,
        'NO_PERECEDERO', TRUE),
       ('Pinzas', 'COM-B', 'Marca prueba', 'Ferretera del Centro', 'PIEZA', 50, 5, 100, 90.00, 40.00,
        'NO_PERECEDERO', TRUE);
INSERT INTO Bodega (nombre) VALUES ('Bodega de prueba compras');
