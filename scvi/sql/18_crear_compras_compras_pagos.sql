-- Compras: compras, devoluciones, cuentas por pagar y pagos a proveedores.
-- Ejecutar después de 17_crear_compras_proveedores_ordenes.sql.
-- Autor: Pérez Muñoz Diego, Equipo 2. Fecha: 29-11-2026.

CREATE TABLE Compra (
    compraId             BIGINT        NOT NULL AUTO_INCREMENT,
    ordenCompraId        BIGINT        NOT NULL,
    proveedorId          BIGINT        NOT NULL,
    numeroFactura        VARCHAR(40)   NOT NULL,
    fechaOrden           DATE          NOT NULL,
    fechaRecepcion       DATE          NOT NULL,
    fechaCompra          DATE          NOT NULL,
    total                DECIMAL(12,2) NOT NULL,
    estado               VARCHAR(10)   NOT NULL DEFAULT 'REGISTRADA',
    usuarioId            BIGINT        NOT NULL,
    fechaCancelacion     DATETIME      NULL,
    usuarioCancelacionId BIGINT        NULL,
    motivoCancelacion    VARCHAR(200)  NULL,
    CONSTRAINT pkCompra PRIMARY KEY (compraId),
    CONSTRAINT fkCompraOrdenCompra FOREIGN KEY (ordenCompraId) REFERENCES OrdenCompra (ordenCompraId),
    CONSTRAINT fkCompraProveedor FOREIGN KEY (proveedorId) REFERENCES Proveedor (proveedorId),
    CONSTRAINT uqCompraOrdenCompra UNIQUE (ordenCompraId),
    CONSTRAINT uqCompraFactura UNIQUE (proveedorId, numeroFactura),
    CONSTRAINT ckCompraEstado CHECK (estado IN ('REGISTRADA', 'CANCELADA'))
);

CREATE TABLE DetalleCompra (
    detalleCompraId BIGINT        NOT NULL AUTO_INCREMENT,
    compraId        BIGINT        NOT NULL,
    articuloId      BIGINT        NOT NULL,
    codigo          VARCHAR(50)   NOT NULL,
    descripcion     VARCHAR(120)  NOT NULL,
    cantidad        INT           NOT NULL,
    costoUnitario   DECIMAL(12,2) NOT NULL,
    descuento       DECIMAL(12,2) NOT NULL DEFAULT 0,
    importe         DECIMAL(12,2) NOT NULL,
    CONSTRAINT pkDetalleCompra PRIMARY KEY (detalleCompraId),
    CONSTRAINT fkDetalleCompraCompra FOREIGN KEY (compraId) REFERENCES Compra (compraId),
    CONSTRAINT fkDetalleCompraArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT ckDetalleCompraMontos CHECK (cantidad > 0 AND costoUnitario >= 0 AND descuento >= 0 AND importe >= 0)
);

CREATE TABLE DevolucionCompra (
    devolucionCompraId BIGINT        NOT NULL AUTO_INCREMENT,
    compraId           BIGINT        NOT NULL,
    fechaDevolucion    DATETIME      NOT NULL,
    usuarioId          BIGINT        NOT NULL,
    motivo             VARCHAR(200)  NOT NULL,
    total              DECIMAL(12,2) NOT NULL,
    saldoAFavor        DECIMAL(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT pkDevolucionCompra PRIMARY KEY (devolucionCompraId),
    CONSTRAINT fkDevolucionCompraCompra FOREIGN KEY (compraId) REFERENCES Compra (compraId)
);

CREATE TABLE DetalleDevolucionCompra (
    detalleDevolucionCompraId BIGINT        NOT NULL AUTO_INCREMENT,
    devolucionCompraId        BIGINT        NOT NULL,
    articuloId                BIGINT        NOT NULL,
    cantidad                  INT           NOT NULL,
    costoUnitario             DECIMAL(12,2) NOT NULL,
    importe                   DECIMAL(12,2) NOT NULL,
    CONSTRAINT pkDetalleDevolucionCompra PRIMARY KEY (detalleDevolucionCompraId),
    CONSTRAINT fkDetalleDevolucionCompraDevolucionCompra FOREIGN KEY (devolucionCompraId)
        REFERENCES DevolucionCompra (devolucionCompraId),
    CONSTRAINT fkDetalleDevolucionCompraArticulo FOREIGN KEY (articuloId) REFERENCES Articulo (articuloId),
    CONSTRAINT ckDetalleDevolucionCompraCantidad CHECK (cantidad > 0)
);

CREATE TABLE CuentaPorPagar (
    cuentaPorPagarId     BIGINT        NOT NULL AUTO_INCREMENT,
    proveedorId          BIGINT        NOT NULL,
    compraId             BIGINT        NOT NULL,
    numeroParcialidad    INT           NOT NULL,
    totalParcialidades   INT           NOT NULL,
    fechaGeneracion      DATE          NOT NULL,
    fechaLimite          DATE          NOT NULL,
    montoOriginal        DECIMAL(12,2) NOT NULL,
    interesAcumulado     DECIMAL(12,2) NOT NULL DEFAULT 0,
    montoPagado          DECIMAL(12,2) NOT NULL DEFAULT 0,
    interesPagado        DECIMAL(12,2) NOT NULL DEFAULT 0,
    montoCancelado       DECIMAL(12,2) NOT NULL DEFAULT 0,
    estado               VARCHAR(10)   NOT NULL DEFAULT 'PENDIENTE',
    interesGenerado      BOOLEAN       NOT NULL DEFAULT FALSE,
    fechaCancelacion     DATETIME      NULL,
    usuarioCancelacionId BIGINT        NULL,
    motivoCancelacion    VARCHAR(200)  NULL,
    CONSTRAINT pkCuentaPorPagar PRIMARY KEY (cuentaPorPagarId),
    CONSTRAINT fkCuentaPorPagarProveedor FOREIGN KEY (proveedorId) REFERENCES Proveedor (proveedorId),
    CONSTRAINT fkCuentaPorPagarCompra FOREIGN KEY (compraId) REFERENCES Compra (compraId),
    CONSTRAINT uqCuentaPorPagarParcialidad UNIQUE (compraId, numeroParcialidad),
    CONSTRAINT ckCuentaPorPagarEstado CHECK (estado IN ('PENDIENTE', 'PARCIAL', 'PAGADA', 'CANCELADA'))
);

CREATE TABLE PagoProveedor (
    pagoProveedorId BIGINT        NOT NULL AUTO_INCREMENT,
    proveedorId     BIGINT        NOT NULL,
    fechaPago       DATE          NOT NULL,
    monto           DECIMAL(12,2) NOT NULL,
    usuarioId       BIGINT        NOT NULL,
    CONSTRAINT pkPagoProveedor PRIMARY KEY (pagoProveedorId),
    CONSTRAINT fkPagoProveedorProveedor FOREIGN KEY (proveedorId) REFERENCES Proveedor (proveedorId),
    CONSTRAINT ckPagoProveedorMonto CHECK (monto > 0)
);

CREATE TABLE DetallePagoProveedor (
    detallePagoProveedorId BIGINT        NOT NULL AUTO_INCREMENT,
    pagoProveedorId        BIGINT        NOT NULL,
    cuentaPorPagarId       BIGINT        NOT NULL,
    montoAplicado          DECIMAL(12,2) NOT NULL,
    aplicadoInteres        DECIMAL(12,2) NOT NULL DEFAULT 0,
    aplicadoCapital        DECIMAL(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT pkDetallePagoProveedor PRIMARY KEY (detallePagoProveedorId),
    CONSTRAINT fkDetallePagoProveedorPagoProveedor FOREIGN KEY (pagoProveedorId)
        REFERENCES PagoProveedor (pagoProveedorId),
    CONSTRAINT fkDetallePagoProveedorCuentaPorPagar FOREIGN KEY (cuentaPorPagarId)
        REFERENCES CuentaPorPagar (cuentaPorPagarId)
);
