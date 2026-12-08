-- Migración mínima para estados y unicidad documental de clientes comerciales.
-- Estado conservador para las filas existentes; conserva historial y claves actuales.
ALTER TABLE clientes
    ADD COLUMN estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO' AFTER tipo_registro,
    ADD UNIQUE KEY uq_clientes_tipo_documento (tipo_registro, tipo_doc, num_doc);

ALTER TABLE usuarios
    ADD COLUMN estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO' AFTER id_rol;
