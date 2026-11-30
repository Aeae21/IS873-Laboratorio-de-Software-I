/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Other/SQLTemplate.sql to edit this template
 */
/**
 * Author:  diego
 * Created: 3 nov 2026
 */

-- Tables for Sprint 1 (entity relationship model from Nota 1).
-- "IF NOT EXISTS" keeps the data every time the program starts.

CREATE TABLE IF NOT EXISTS usuario (
    id              SERIAL PRIMARY KEY,
    cedula          VARCHAR(20)  NOT NULL UNIQUE,
    nombre_completo VARCHAR(100) NOT NULL,
    nombre_usuario  VARCHAR(50)  NOT NULL UNIQUE,
    correo          VARCHAR(100) NOT NULL UNIQUE,
    contrasena      VARCHAR(100) NOT NULL,          -- encrypted with BCrypt (RNF-01)
    rol             VARCHAR(20)  NOT NULL,          -- ADMINISTRADOR or VENDEDOR
    estado          VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO'
);

CREATE TABLE IF NOT EXISTS tipo_producto (
    id            SERIAL PRIMARY KEY,
    tipo_producto VARCHAR(50)  NOT NULL UNIQUE,
    descripcion   VARCHAR(200),
    estado        VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO'
);

CREATE TABLE IF NOT EXISTS producto (
    id               SERIAL PRIMARY KEY,
    sku              VARCHAR(20)  NOT NULL UNIQUE,
    producto         VARCHAR(100) NOT NULL,
    descripcion      VARCHAR(200),
    tipo_producto_id INTEGER      NOT NULL REFERENCES tipo_producto(id),
    precio_venta     INTEGER      NOT NULL CHECK (precio_venta > 0),
    existencias      INTEGER      NOT NULL DEFAULT 0 CHECK (existencias >= 0),   -- RNF-06
    estado           VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO'
);

-- Movements are registered in Sprint 2 (HU-07).
-- In Sprint 1 they are only read to show entries, exits and in process (HU-06).
-- venta_id and nota_debito_id are added in Sprint 2 and 3, when the VENTA and NOTA_DEBITO tables exist.
CREATE TABLE IF NOT EXISTS movimiento_inventario (
    id          SERIAL PRIMARY KEY,
    numero      VARCHAR(20)  NOT NULL UNIQUE,      -- MOV-000001
    producto_id INTEGER      NOT NULL REFERENCES producto(id),
    tipo        VARCHAR(10)  NOT NULL,              -- ENTRADA or SALIDA
    cantidad    INTEGER      NOT NULL CHECK (cantidad > 0),
    motivo      VARCHAR(100) NOT NULL,
    observacion VARCHAR(200),
    estado      VARCHAR(12)  NOT NULL,              -- EN PROCESO, CONFIRMADO or ANULADO
    origen      VARCHAR(12)  NOT NULL,              -- MANUAL, VENTA or NOTA DEBITO
    usuario_id  INTEGER      NOT NULL REFERENCES usuario(id),
    fecha       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==================== Sprint 2 ====================

-- HU-07: numbers of the movements that never repeat (MOV-000005, MOV-000006...).
-- MOV-000001 to MOV-000004 are in the test data, so the new movements start at 5.
CREATE SEQUENCE IF NOT EXISTS numero_movimiento START WITH 5;

-- HU-08: customers. The document can not repeat for the same type (CC, CE or NIT).
CREATE TABLE IF NOT EXISTS cliente (
    id               SERIAL PRIMARY KEY,
    tipo_documento   VARCHAR(3)   NOT NULL,          -- CC, CE or NIT
    numero_documento VARCHAR(20)  NOT NULL,
    nombre           VARCHAR(100) NOT NULL,          -- name or company name
    direccion        VARCHAR(150) NOT NULL,
    telefono         VARCHAR(20)  NOT NULL,
    celular          VARCHAR(20)  NOT NULL,
    correo           VARCHAR(100),                   -- optional
    estado           VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO',
    UNIQUE (tipo_documento, numero_documento)
);

-- HU-09: sales. The invoice of HU-10 is not another table, it is the same sale when it is issued (ER model)
CREATE TABLE IF NOT EXISTS venta (
    id             SERIAL PRIMARY KEY,
    numero_factura VARCHAR(20)  UNIQUE,              -- FAC-000001, only when the invoice is issued
    cliente_id     INTEGER      NOT NULL REFERENCES cliente(id),
    usuario_id     INTEGER      NOT NULL REFERENCES usuario(id),
    metodo_pago    VARCHAR(30),                      -- Efectivo, Transferencia or Efectivo y Transferencia
    estado_venta   VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE',   -- PENDIENTE or FACTURADA
    estado_factura VARCHAR(10),                                 -- EMITIDA, AJUSTADA or ANULADA
    total          BIGINT       NOT NULL DEFAULT 0,
    observaciones  VARCHAR(200),
    fecha_registro TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_factura  TIMESTAMP
);

-- Products of each sale. The price is saved here, so a new price does not change old invoices.
CREATE TABLE IF NOT EXISTS detalle_venta (
    id              SERIAL PRIMARY KEY,
    venta_id        INTEGER NOT NULL REFERENCES venta(id) ON DELETE CASCADE,
    producto_id     INTEGER NOT NULL REFERENCES producto(id),
    cantidad        INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario INTEGER NOT NULL,
    subtotal        BIGINT  NOT NULL
);

-- The automatic movement of a sale is linked to the sale (ER model).
-- nota_debito_id is not added because HU-12 (debit note) is Should and it was not done.
ALTER TABLE movimiento_inventario ADD COLUMN IF NOT EXISTS venta_id INTEGER REFERENCES venta(id);

-- HU-10: invoice numbers that never repeat (FAC-000001, FAC-000002...)
CREATE SEQUENCE IF NOT EXISTS numero_factura START WITH 1;
