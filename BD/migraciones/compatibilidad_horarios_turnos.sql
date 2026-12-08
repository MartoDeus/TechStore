-- Migración pendiente de autorización. No ejecutar sobre la base activa sin respaldo y aprobación.
-- Compatibilidad de `horario_empleados` y `turnos` con HorarioEmpleadoDAO y TurnoDAO.
-- Preparada para la estructura observada en don_licor_db el 2026-12-06.
-- Ejecutar una sola vez; no inserta, actualiza ni elimina filas.

ALTER TABLE turnos
    MODIFY COLUMN id INT NOT NULL AUTO_INCREMENT,
    MODIFY COLUMN hora_inicio TIME NULL DEFAULT NULL,
    MODIFY COLUMN hora_fin TIME NULL DEFAULT NULL;

ALTER TABLE horario_empleados
    ADD COLUMN nombre_empleado VARCHAR(100) NULL DEFAULT NULL AFTER id_turno,
    ADD COLUMN hora_entrada TIME NULL DEFAULT NULL AFTER dia,
    ADD COLUMN hora_salida TIME NULL DEFAULT NULL AFTER hora_entrada,
    MODIFY COLUMN id_usuario INT NULL DEFAULT NULL;
