-- INV-10: inventario físico. Guarda el conteo, el stock del sistema en ese momento y la diferencia.
-- Ejecutar una sola vez después de 15_crear_traspaso.sql y antes de arrancar
-- la aplicación (ddl-auto=validate).
-- Autor: González de Santiago Zurisadai, Equipo 1. Fecha: 10-12-2026.

CREATE TABLE ConteoFisico (
    conteoFisicoId  BIGINT       NOT NULL AUTO_INCREMENT,
    articuloId      BIGINT       NOT NULL,
    bodegaId        BIGINT       NULL,
    almacenId       BIGINT       NULL,
    cantidadContada INT          NOT NULL,
    cantidadSistema INT          NOT NULL,
    diferencia      INT          NOT NULL,
    encargado       VARCHAR(100) NOT NULL,
    fechaConteo     DATE         NOT NULL,
    observaciones   VARCHAR(255) NULL,
    fechaRegistro   DATETIME     NOT NULL,
    CONSTRAINT pkConteoFisico PRIMARY KEY (conteoFisicoId),
    CONSTRAINT fkConteoFisicoArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT fkConteoFisicoBodega FOREIGN KEY (bodegaId) REFERENCES Bodega (bodegaId),
    CONSTRAINT fkConteoFisicoAlmacen FOREIGN KEY (almacenId) REFERENCES Almacen (almacenId),
    CONSTRAINT ckConteoFisicoUbicacion CHECK ((bodegaId IS NULL) <> (almacenId IS NULL)),
    CONSTRAINT ckConteoFisicoCantidad CHECK (cantidadContada >= 0 AND cantidadSistema >= 0)
);
