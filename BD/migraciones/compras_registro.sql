-- Cabecera/detalle de compras; cada unidad conserva FK al renglón que la generó.
ALTER TABLE productos
    ADD COLUMN id_detalle_compra INT NULL AFTER id_marca,
    ADD KEY ix_productos_detalle_compra (id_detalle_compra);

CREATE TABLE compras (
    id INT NOT NULL AUTO_INCREMENT,
    id_proveedor INT NOT NULL,
    fecha_compra DATETIME NOT NULL,
    tipo_comprobante VARCHAR(20) NOT NULL,
    numero_comprobante VARCHAR(40) NOT NULL,
    observaciones TEXT NULL,
    total_equipos INT NOT NULL,
    importe_total DECIMAL(12,2) NOT NULL,
    estado ENUM('REGISTRADA','ANULADA') NOT NULL DEFAULT 'REGISTRADA',
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_compras_comprobante (id_proveedor,tipo_comprobante,numero_comprobante),
    KEY ix_compras_fecha (fecha_compra),
    CONSTRAINT fk_compras_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedores(id),
    CONSTRAINT chk_compras_totales CHECK (total_equipos > 0 AND importe_total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE detalle_compras (
    id INT NOT NULL AUTO_INCREMENT,
    id_compra INT NOT NULL,
    nombre_producto VARCHAR(150) NOT NULL,
    id_categoria INT NOT NULL,
    id_marca INT NOT NULL,
    cantidad INT NOT NULL,
    costo_unitario DECIMAL(10,2) NOT NULL,
    precio_venta DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    KEY ix_detalle_compras_compra (id_compra),
    KEY ix_detalle_compras_categoria (id_categoria),
    KEY ix_detalle_compras_marca (id_marca),
    CONSTRAINT fk_detalle_compras_compra FOREIGN KEY (id_compra) REFERENCES compras(id),
    CONSTRAINT fk_detalle_compras_categoria FOREIGN KEY (id_categoria) REFERENCES categorias(id),
    CONSTRAINT fk_detalle_compras_marca FOREIGN KEY (id_marca) REFERENCES marcas(id),
    CONSTRAINT chk_detalle_compras_valores CHECK (cantidad > 0 AND costo_unitario >= 0 AND precio_venta > 0 AND subtotal >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE productos
    ADD CONSTRAINT fk_productos_detalle_compra FOREIGN KEY (id_detalle_compra) REFERENCES detalle_compras(id);
