-- Completa las fechas de auditoría en la tabla existente de proveedores.
-- Ejecutar solo después de comprobar el esquema don_licor_db y generar un respaldo verificable.
ALTER TABLE proveedores
    ADD COLUMN fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
