-- INV-11: ajustes de existencias de artículos por discrepancia en bodega.
-- Registra el movimiento auditable (fecha, encargado, motivo, artículo, bodega y cantidad).
-- Las existencias en Articulo se actualizan en la misma transacción que este registro.
-- Ejecutar después de 03_crear_recepcion.sql.
-- Autor: Islas López Isis Jezabel Equipo1

CREATE TABLE AjusteInventario (
    ajusteId               BIGINT       NOT NULL AUTO_INCREMENT,
    articuloId             BIGINT       NOT NULL,
    bodegaId               BIGINT       NOT NULL,
    tipo                   VARCHAR(15)  NOT NULL,
    cantidad               INT          NOT NULL,
    existenciasAnteriores  INT          NOT NULL,
    existenciasPosteriores INT          NOT NULL,
    fechaAjuste            DATE         NOT NULL,
    encargado              VARCHAR(100) NOT NULL,
    motivo                 VARCHAR(255) NOT NULL,
    ubicacion              VARCHAR(50)  NULL, -- Detalle opcional de pasillo/anaquel dentro de la bodega.
    fechaRegistro          DATETIME     NOT NULL,
    CONSTRAINT pkAjusteInventario PRIMARY KEY (ajusteId),
    CONSTRAINT fkAjusteArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT fkAjusteBodega FOREIGN KEY (bodegaId) REFERENCES Bodega (bodegaId),
    CONSTRAINT ckAjusteTipo CHECK (tipo IN ('INCREMENTO', 'DECREMENTO')),
    CONSTRAINT ckAjusteCantidad CHECK (cantidad > 0),
    CONSTRAINT ckAjusteExistenciasAnteriores CHECK (existenciasAnteriores >= 0),
    CONSTRAINT ckAjusteExistenciasPosteriores CHECK (existenciasPosteriores >= 0)
);
