-- Amplía la tabla existente de proveedores para el módulo de gestión.
-- Destino auditado: don_licor_db (MySQL Community Server 26.7.0).
-- Precondición verificada antes de aplicar: la tabla proveedores no tiene filas.
-- No crea una tabla paralela ni modifica clientes, empleados, proformas o ventas.
ALTER TABLE proveedores
    MODIFY COLUMN id INT NOT NULL AUTO_INCREMENT,
    MODIFY COLUMN nombre VARCHAR(120) NOT NULL,
    MODIFY COLUMN telefono VARCHAR(20) NULL DEFAULT NULL,
    MODIFY COLUMN direccion VARCHAR(255) NULL DEFAULT NULL,
    ADD COLUMN tipo_doc ENUM('DNI','RUC','CE','Pasaporte') NOT NULL AFTER id,
    ADD COLUMN num_doc VARCHAR(20) NOT NULL AFTER tipo_doc,
    ADD COLUMN persona_contacto VARCHAR(120) NULL DEFAULT NULL AFTER nombre,
    ADD COLUMN correo VARCHAR(254) NULL DEFAULT NULL AFTER telefono,
    ADD COLUMN observaciones TEXT NULL AFTER direccion,
    ADD COLUMN estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO' AFTER observaciones,
    ADD UNIQUE KEY uq_proveedores_num_doc (num_doc),
    ADD KEY idx_proveedores_estado_nombre (estado, nombre);
