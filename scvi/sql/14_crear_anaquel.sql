-- INV-03: anaqueles (pasillo + estante) dentro de una bodega o de un almacén.
-- Una sola tabla con dos llaves opcionales: exactamente una debe tener valor.
-- Ejecutar una sola vez después de 13_baja_articulo.sql y antes de arrancar
-- la aplicación (ddl-auto=validate).
-- Autor: González de Santiago Zurisadai, Equipo 1. Fecha: 10-12-2026.

CREATE TABLE Anaquel (
    anaquelId BIGINT      NOT NULL AUTO_INCREMENT,
    pasillo   VARCHAR(20) NOT NULL,
    estante   VARCHAR(20) NOT NULL,
    bodegaId  BIGINT      NULL,
    almacenId BIGINT      NULL,
    activo    BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT pkAnaquel PRIMARY KEY (anaquelId),
    CONSTRAINT fkAnaquelBodega FOREIGN KEY (bodegaId) REFERENCES Bodega (bodegaId),
    CONSTRAINT fkAnaquelAlmacen FOREIGN KEY (almacenId) REFERENCES Almacen (almacenId),
    CONSTRAINT uqAnaquelBodega UNIQUE (bodegaId, pasillo, estante),
    CONSTRAINT uqAnaquelAlmacen UNIQUE (almacenId, pasillo, estante),
    CONSTRAINT ckAnaquelUbicacion CHECK ((bodegaId IS NULL) <> (almacenId IS NULL))
);
