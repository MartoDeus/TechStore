-- Fase 5: historial y anulación transaccional de compras.
-- Ejecutar solo después de respaldar don_licor_db y comprobar el restore aislado.
-- Los campos de usuario admiten NULL para conservar compras históricas sin actor.
ALTER TABLE compras
    ADD COLUMN id_usuario_registro INT NULL AFTER fecha_registro,
    ADD COLUMN motivo_anulacion VARCHAR(500) NULL AFTER estado,
    ADD COLUMN fecha_anulacion DATETIME NULL AFTER motivo_anulacion,
    ADD COLUMN usuario_anulacion INT NULL AFTER fecha_anulacion,
    ADD KEY ix_compras_estado_fecha (estado,fecha_compra),
    ADD KEY ix_compras_usuario_registro (id_usuario_registro),
    ADD KEY ix_compras_usuario_anulacion (usuario_anulacion),
    ADD CONSTRAINT fk_compras_usuario_registro FOREIGN KEY (id_usuario_registro) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_compras_usuario_anulacion FOREIGN KEY (usuario_anulacion) REFERENCES usuarios(id),
    ADD CONSTRAINT chk_compras_anulacion_actor CHECK (
        (estado='REGISTRADA' AND motivo_anulacion IS NULL AND fecha_anulacion IS NULL AND usuario_anulacion IS NULL)
        OR (estado='ANULADA' AND motivo_anulacion IS NOT NULL AND TRIM(motivo_anulacion)<>''
            AND fecha_anulacion IS NOT NULL AND usuario_anulacion IS NOT NULL)
    );

-- Conserva los valores ENUM reales del esquema y agrega únicamente ANULADO.
SET @estado_productos_type = (
    SELECT COLUMN_TYPE FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='productos' AND COLUMN_NAME='estado_comercial'
);
SET @estado_productos_type = IF(
    @estado_productos_type IS NULL,
    NULL,
    IF(LOCATE("'ANULADO'", @estado_productos_type)>0,
       CONCAT('ALTER TABLE productos MODIFY estado_comercial ', @estado_productos_type, ' NULL'),
       CONCAT('ALTER TABLE productos MODIFY estado_comercial ',
              LEFT(@estado_productos_type, CHAR_LENGTH(@estado_productos_type)-1),
              ',''ANULADO'') NULL'))
);
PREPARE ts_estado_comercial_stmt FROM @estado_productos_type;
EXECUTE ts_estado_comercial_stmt;
DEALLOCATE PREPARE ts_estado_comercial_stmt;
