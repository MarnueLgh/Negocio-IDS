-- INV-06 e INV-08: bitácora de cambios de precio y costo de los artículos.
--   * Recepcion.costoUnitario: costo de compra que llega con la mercancía (INV-08).
--   * HistorialPrecioCosto: cada cambio manual (MANUAL, INV-06) o por restock (RESTOCK, INV-08).
-- Ejecutar una sola vez después de 11_modificar_bodega_descripcion.sql y antes de arrancar
-- la aplicación (ddl-auto=validate).
-- Autor: González Saucedo Oscar, Equipo 1. Fecha: 10-12-2026.

ALTER TABLE Recepcion
    ADD COLUMN costoUnitario DECIMAL(12, 2) NULL; -- NULL en recepciones anteriores a INV-08.

CREATE TABLE HistorialPrecioCosto (
    historialPrecioCostoId BIGINT        NOT NULL AUTO_INCREMENT,
    articuloId             BIGINT        NOT NULL,
    recepcionId            BIGINT        NULL, -- Solo cuando el cambio viene de un restock.
    precioAnterior         DECIMAL(12,2) NOT NULL,
    precioNuevo            DECIMAL(12,2) NOT NULL,
    costoAnterior          DECIMAL(12,2) NOT NULL,
    costoNuevo             DECIMAL(12,2) NOT NULL,
    origen                 VARCHAR(10)   NOT NULL,
    motivo                 VARCHAR(255)  NOT NULL,
    fechaCambio            DATETIME      NOT NULL,
    CONSTRAINT pkHistorialPrecioCosto PRIMARY KEY (historialPrecioCostoId),
    CONSTRAINT fkHistorialPrecioCostoArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT fkHistorialPrecioCostoRecepcion FOREIGN KEY (recepcionId) REFERENCES Recepcion (recepcionId),
    CONSTRAINT ckHistorialPrecioCostoOrigen CHECK (origen IN ('MANUAL', 'RESTOCK'))
);

CREATE INDEX ixHistorialPrecioCostoArticuloFecha ON HistorialPrecioCosto (articuloId, fechaCambio);
