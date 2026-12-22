-- Compras: proveedores, órdenes de compra y su liga con las recepciones de Inventario.
-- Ejecutar después de 06_crear_ventas_pedidos_facturacion.sql.
-- Autor: Pérez Muñoz Diego, Equipo 2. Fecha: 29-11-2026.

CREATE TABLE Proveedor (
    proveedorId    BIGINT        NOT NULL AUTO_INCREMENT,
    nombre         VARCHAR(100)  NOT NULL,
    domicilio      VARCHAR(200)  NOT NULL,
    telefono       VARCHAR(20)   NOT NULL,
    rfc            VARCHAR(13)   NOT NULL,
    contacto       VARCHAR(120)  NOT NULL,
    banco          VARCHAR(60)   NOT NULL,
    numeroCuenta   VARCHAR(20)   NOT NULL,
    limiteCredito  DECIMAL(12,2) NOT NULL DEFAULT 0,
    diasCredito    INT           NOT NULL DEFAULT 0,
    cobraIntereses BOOLEAN       NOT NULL DEFAULT FALSE,
    tasa           DECIMAL(5,2)  NOT NULL DEFAULT 0,
    numeroParcialidades INT      NOT NULL DEFAULT 1,
    activo         BOOLEAN       NOT NULL DEFAULT TRUE,
    fechaBaja      DATETIME      NULL,
    usuarioBajaId  BIGINT        NULL,
    CONSTRAINT pkProveedor PRIMARY KEY (proveedorId),
    CONSTRAINT uqProveedorNombre UNIQUE (nombre),
    CONSTRAINT uqProveedorRfc UNIQUE (rfc),
    CONSTRAINT ckProveedorCondiciones CHECK (limiteCredito >= 0 AND diasCredito >= 0 AND tasa >= 0 AND tasa <= 100
        AND numeroParcialidades >= 1)
);

CREATE TABLE OrdenCompra (
    ordenCompraId        BIGINT        NOT NULL AUTO_INCREMENT,
    fechaOrden           DATE          NOT NULL,
    proveedorId          BIGINT        NOT NULL,
    usuarioId            BIGINT        NOT NULL,
    total                DECIMAL(12,2) NOT NULL,
    estado               VARCHAR(10)   NOT NULL DEFAULT 'PENDIENTE',
    fechaCancelacion     DATETIME      NULL,
    usuarioCancelacionId BIGINT        NULL,
    motivoCancelacion    VARCHAR(200)  NULL,
    CONSTRAINT pkOrdenCompra PRIMARY KEY (ordenCompraId),
    CONSTRAINT fkOrdenCompraProveedor FOREIGN KEY (proveedorId) REFERENCES Proveedor (proveedorId),
    CONSTRAINT ckOrdenCompraEstado CHECK (estado IN ('PENDIENTE', 'SURTIDA', 'COMPRADA', 'CANCELADA'))
);

CREATE TABLE DetalleOrdenCompra (
    detalleOrdenCompraId BIGINT        NOT NULL AUTO_INCREMENT,
    ordenCompraId        BIGINT        NOT NULL,
    articuloId           BIGINT        NOT NULL,
    codigo               VARCHAR(50)   NOT NULL,
    descripcion          VARCHAR(120)  NOT NULL,
    cantidad             INT           NOT NULL,
    costoUnitario        DECIMAL(12,2) NOT NULL,
    descuento            DECIMAL(12,2) NOT NULL DEFAULT 0,
    tipoDescuento        VARCHAR(10)   NULL,
    importe              DECIMAL(12,2) NOT NULL,
    CONSTRAINT pkDetalleOrdenCompra PRIMARY KEY (detalleOrdenCompraId),
    CONSTRAINT fkDetalleOrdenCompraOrdenCompra FOREIGN KEY (ordenCompraId) REFERENCES OrdenCompra (ordenCompraId),
    CONSTRAINT fkDetalleOrdenCompraArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT uqDetalleOrdenCompraArticulo UNIQUE (ordenCompraId, articuloId),
    CONSTRAINT ckDetalleOrdenCompraMontos CHECK (cantidad > 0 AND costoUnitario >= 0 AND descuento >= 0 AND importe >= 0),
    CONSTRAINT ckDetalleOrdenCompraTipo CHECK (tipoDescuento IS NULL OR tipoDescuento IN ('CANTIDAD', 'OFERTA'))
);

CREATE TABLE RecepcionOrden (
    recepcionOrdenId BIGINT NOT NULL AUTO_INCREMENT,
    ordenCompraId    BIGINT NOT NULL,
    recepcionId      BIGINT NOT NULL,
    CONSTRAINT pkRecepcionOrden PRIMARY KEY (recepcionOrdenId),
    CONSTRAINT fkRecepcionOrdenOrdenCompra FOREIGN KEY (ordenCompraId) REFERENCES OrdenCompra (ordenCompraId),
    CONSTRAINT fkRecepcionOrdenRecepcion FOREIGN KEY (recepcionId) REFERENCES Recepcion (recepcionId),
    CONSTRAINT uqRecepcionOrdenRecepcion UNIQUE (recepcionId)
);
