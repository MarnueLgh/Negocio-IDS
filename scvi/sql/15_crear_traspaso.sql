-- INV-09: existencias por ubicación y traspasos de bodega o almacén a un almacén de distribución.
--   * ExistenciaUbicacion: unidades de cada artículo en cada bodega o almacén.
--   * Traspaso: registro auditable de cada movimiento entre ubicaciones.
-- Ejecutar una sola vez después de 14_crear_anaquel.sql y antes de arrancar
-- la aplicación (ddl-auto=validate).
-- Autor: González de Santiago Zurisadai, Equipo 1. Fecha: 10-12-2026.

CREATE TABLE ExistenciaUbicacion (
    existenciaUbicacionId BIGINT NOT NULL AUTO_INCREMENT,
    articuloId            BIGINT NOT NULL,
    bodegaId              BIGINT NULL,
    almacenId             BIGINT NULL,
    cantidad              INT    NOT NULL,
    CONSTRAINT pkExistenciaUbicacion PRIMARY KEY (existenciaUbicacionId),
    CONSTRAINT fkExistenciaUbicacionArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT fkExistenciaUbicacionBodega FOREIGN KEY (bodegaId) REFERENCES Bodega (bodegaId),
    CONSTRAINT fkExistenciaUbicacionAlmacen FOREIGN KEY (almacenId) REFERENCES Almacen (almacenId),
    CONSTRAINT uqExistenciaUbicacionBodega UNIQUE (articuloId, bodegaId),
    CONSTRAINT uqExistenciaUbicacionAlmacen UNIQUE (articuloId, almacenId),
    CONSTRAINT ckExistenciaUbicacionLugar CHECK ((bodegaId IS NULL) <> (almacenId IS NULL)),
    CONSTRAINT ckExistenciaUbicacionCantidad CHECK (cantidad >= 0)
);

CREATE TABLE Traspaso (
    traspasoId       BIGINT       NOT NULL AUTO_INCREMENT,
    articuloId       BIGINT       NOT NULL,
    bodegaOrigenId   BIGINT       NULL,
    almacenOrigenId  BIGINT       NULL,
    almacenDestinoId BIGINT       NOT NULL,
    cantidad         INT          NOT NULL,
    fechaTraspaso    DATE         NOT NULL,
    encargado        VARCHAR(100) NOT NULL,
    motivo           VARCHAR(255) NOT NULL,
    fechaRegistro    DATETIME     NOT NULL,
    CONSTRAINT pkTraspaso PRIMARY KEY (traspasoId),
    CONSTRAINT fkTraspasoArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT fkTraspasoBodegaOrigen FOREIGN KEY (bodegaOrigenId) REFERENCES Bodega (bodegaId),
    CONSTRAINT fkTraspasoAlmacenOrigen FOREIGN KEY (almacenOrigenId) REFERENCES Almacen (almacenId),
    CONSTRAINT fkTraspasoAlmacenDestino FOREIGN KEY (almacenDestinoId) REFERENCES Almacen (almacenId),
    CONSTRAINT ckTraspasoOrigen CHECK ((bodegaOrigenId IS NULL) <> (almacenOrigenId IS NULL)),
    CONSTRAINT ckTraspasoCantidad CHECK (cantidad > 0)
);

-- Carga inicial: la mercancía en buen estado ya recibida queda en la bodega que la recibió.
INSERT INTO ExistenciaUbicacion (articuloId, bodegaId, almacenId, cantidad)
SELECT articuloId, bodegaId, NULL, SUM(cantidad)
FROM Recepcion
WHERE estado = 'BUENO'
GROUP BY articuloId, bodegaId;
