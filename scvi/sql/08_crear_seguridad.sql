-- Subsistema de Seguridad: perfiles y usuarios del SCVI.
-- Cada equipo agrega los perfiles de su subsistema (COMPRAS, VENTAS o INVENTARIO)
-- con un INSERT en este archivo o con POST /api/seguridad/perfiles.
-- Las contraseñas NO se insertan aquí: los usuarios se registran con
-- POST /api/seguridad/usuarios para que la contraseña se guarde cifrada (regla 28).
-- Autor: González de Santiago Zurisadai Equipo 1

CREATE TABLE Perfil (
    perfilId    BIGINT       NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(50)  NOT NULL,
    subsistema  VARCHAR(20)  NOT NULL,
    descripcion VARCHAR(255) NULL,
    CONSTRAINT pkPerfil PRIMARY KEY (perfilId),
    CONSTRAINT uqPerfilNombre UNIQUE (nombre),
    CONSTRAINT ckPerfilSubsistema CHECK (subsistema IN ('COMPRAS', 'VENTAS', 'INVENTARIO', 'SEGURIDAD'))
);

CREATE TABLE Usuario (
    usuarioId         BIGINT       NOT NULL AUTO_INCREMENT,
    nombreUsuario     VARCHAR(50)  NOT NULL,
    nombreCompleto    VARCHAR(150) NOT NULL,
    contrasenaCifrada VARCHAR(255) NOT NULL,
    perfilId          BIGINT       NOT NULL,
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    fechaRegistro     DATETIME     NOT NULL,
    CONSTRAINT pkUsuario PRIMARY KEY (usuarioId),
    CONSTRAINT uqUsuarioNombreUsuario UNIQUE (nombreUsuario),
    CONSTRAINT fkUsuarioPerfil FOREIGN KEY (perfilId) REFERENCES Perfil (perfilId)
);

-- Perfiles iniciales. Compras y Ventas agregan los suyos debajo.
INSERT INTO Perfil (nombre, subsistema, descripcion) VALUES
    ('ADMINISTRADOR', 'SEGURIDAD', 'Acceso a todos los subsistemas y alta de usuarios'),
    ('ADMINISTRADOR_INVENTARIO', 'INVENTARIO', 'Registra bodegas, almacenes, anaqueles y artículos'),
    ('ALMACENISTA', 'INVENTARIO', 'Registra recepciones, ajustes y conteos físicos');
