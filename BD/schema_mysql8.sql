-- Esquema limpio de TechStore, compatible con MySQL 8.0.
-- Crear solamente en una instancia/esquema vacío. Este archivo no borra ni carga datos.
-- Configuración JDBC de la aplicación: ~/.config/donlicor/database.properties
-- Este DDL se reconstruyó a partir del esquema activo (2026-12-06) y de los DAO/modelos.

CREATE DATABASE don_licor_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
USE don_licor_db;

CREATE TABLE roles (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_roles_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE categorias (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  descripcion VARCHAR(255) DEFAULT NULL,
  tipo_registro ENUM('LEGACY','ACTIVO') NOT NULL DEFAULT 'LEGACY',
  PRIMARY KEY (id),
  KEY ix_categorias_tipo_nombre (tipo_registro,nombre)
) ENGINE=InnoDB;

CREATE TABLE cepas (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE marcas (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  descripcion TEXT DEFAULT NULL,
  origen VARCHAR(100) DEFAULT NULL,
  tipo_registro ENUM('TIPO_VINO','MARCA') NOT NULL DEFAULT 'TIPO_VINO',
  PRIMARY KEY (id),
  KEY ix_marcas_tipo_nombre (tipo_registro,nombre)
) ENGINE=InnoDB;

CREATE TABLE metodos_pago (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_metodos_pago_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE turnos (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  hora_inicio TIME DEFAULT NULL,
  hora_fin TIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_turnos_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE clientes (
  id INT NOT NULL AUTO_INCREMENT,
  tipo_doc VARCHAR(50) NOT NULL,
  razon_soc VARCHAR(120) NOT NULL,
  num_doc VARCHAR(20) NOT NULL,
  telefono VARCHAR(20) NOT NULL,
  direccion VARCHAR(50) NOT NULL,
  tipo_registro ENUM('CLIENTE','EMPLEADO') NOT NULL DEFAULT 'CLIENTE',
  PRIMARY KEY (id),
  KEY ix_clientes_tipo_nombre (tipo_registro,razon_soc),
  KEY ix_clientes_documento (tipo_doc,num_doc)
) ENGINE=InnoDB;

CREATE TABLE usuarios (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL,
  clave VARCHAR(255) NOT NULL,
  id_rol INT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_usuarios_email (email),
  KEY ix_usuarios_rol (id_rol),
  CONSTRAINT fk_usuarios_rol FOREIGN KEY (id_rol) REFERENCES roles(id)
) ENGINE=InnoDB;

CREATE TABLE proveedores (
  id INT NOT NULL AUTO_INCREMENT,
  tipo_doc ENUM('DNI','RUC','CE','Pasaporte') NOT NULL,
  num_doc VARCHAR(20) NOT NULL,
  nombre VARCHAR(120) NOT NULL,
  persona_contacto VARCHAR(120) DEFAULT NULL,
  telefono VARCHAR(20) DEFAULT NULL,
  correo VARCHAR(254) DEFAULT NULL,
  direccion VARCHAR(255) DEFAULT NULL,
  observaciones TEXT DEFAULT NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id),
  UNIQUE KEY uq_proveedores_num_doc (num_doc),
  KEY idx_proveedores_estado_nombre (estado,nombre)
) ENGINE=InnoDB;

CREATE TABLE productos (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(150) NOT NULL,
  categoria VARCHAR(100) DEFAULT NULL,
  precio DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  stock INT NOT NULL DEFAULT 0,
  idCepa INT DEFAULT NULL,
  tipo_registro ENUM('PRODUCTO','ACTIVO') NOT NULL DEFAULT 'PRODUCTO',
  codigo_inventario VARCHAR(50) DEFAULT NULL,
  numero_serie VARCHAR(100) DEFAULT NULL,
  modelo VARCHAR(100) DEFAULT NULL,
  id_categoria INT DEFAULT NULL,
  id_marca INT DEFAULT NULL,
  estado_operativo ENUM('OPERATIVO','MANTENIMIENTO','BAJA') NOT NULL DEFAULT 'OPERATIVO',
  estado_comercial ENUM('IDENTIFICACION_PENDIENTE','DISPONIBLE','RESERVADA','VENDIDO',
    'DEVUELTO_PENDIENTE_REVISION','EN_REVISION','REPARACION','BAJA','DEVUELTO_PROVEEDOR') DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_productos_codigo_inventario (codigo_inventario),
  UNIQUE KEY uq_productos_numero_serie (numero_serie),
  KEY fk_productos_categoria_activo (id_categoria),
  KEY fk_productos_marca (id_marca),
  KEY ix_productos_tipo_estado (tipo_registro,estado_comercial),
  KEY ix_productos_cepa (idCepa),
  CONSTRAINT fk_productos_categoria_activo FOREIGN KEY (id_categoria) REFERENCES categorias(id),
  CONSTRAINT fk_productos_marca FOREIGN KEY (id_marca) REFERENCES marcas(id),
  CONSTRAINT fk_productos_cepa FOREIGN KEY (idCepa) REFERENCES cepas(id),
  CONSTRAINT chk_productos_stock_no_negativo CHECK (stock >= 0),
  CONSTRAINT chk_productos_precio_no_negativo CHECK (precio >= 0)
) ENGINE=InnoDB;

CREATE TABLE ventas (
  id INT NOT NULL AUTO_INCREMENT,
  producto_id INT DEFAULT NULL,
  cantidad INT DEFAULT NULL,
  precio_unitario DECIMAL(10,2) DEFAULT NULL,
  subtotal DECIMAL(10,2) DEFAULT NULL,
  fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  usuario VARCHAR(100) DEFAULT NULL,
  nombre_cliente VARCHAR(255) DEFAULT NULL,
  dni_ruc VARCHAR(20) DEFAULT NULL,
  id_cliente INT DEFAULT NULL,
  igv DECIMAL(10,2) DEFAULT 0.18,
  total DECIMAL(10,2) DEFAULT NULL,
  monto_recibido DECIMAL(10,2) DEFAULT NULL,
  vuelto DECIMAL(10,2) DEFAULT NULL,
  estado_pago ENUM('PAGADO') DEFAULT NULL,
  id_metodo_pago INT DEFAULT NULL,
  tipo_comprobante VARCHAR(10) DEFAULT NULL,
  tipo_registro ENUM('VENTA','ASIGNACION') NOT NULL DEFAULT 'VENTA',
  activo_id INT DEFAULT NULL,
  empleado_id INT DEFAULT NULL,
  id_usuario_asigna INT DEFAULT NULL,
  fecha_devolucion DATETIME DEFAULT NULL,
  condicion_entrega VARCHAR(255) DEFAULT NULL,
  condicion_devolucion VARCHAR(255) DEFAULT NULL,
  activo_vigente_id INT GENERATED ALWAYS AS
    (CASE WHEN tipo_registro='ASIGNACION' AND fecha_devolucion IS NULL THEN activo_id ELSE NULL END) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uq_ventas_activo_vigente (activo_vigente_id),
  KEY ix_ventas_metodo_pago (id_metodo_pago),
  KEY ix_ventas_activo (activo_id),
  KEY ix_ventas_empleado (empleado_id),
  KEY ix_ventas_usuario_asigna (id_usuario_asigna),
  KEY ix_ventas_id_cliente (id_cliente),
  KEY ix_ventas_tipo_fecha (tipo_registro,fecha),
  CONSTRAINT fk_ventas_producto FOREIGN KEY (producto_id) REFERENCES productos(id),
  CONSTRAINT fk_ventas_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id),
  CONSTRAINT fk_ventas_metodo_pago FOREIGN KEY (id_metodo_pago) REFERENCES metodos_pago(id),
  CONSTRAINT fk_ventas_activo FOREIGN KEY (activo_id) REFERENCES productos(id),
  CONSTRAINT fk_ventas_empleado FOREIGN KEY (empleado_id) REFERENCES clientes(id),
  CONSTRAINT fk_ventas_usuario_asigna FOREIGN KEY (id_usuario_asigna) REFERENCES usuarios(id),
  CONSTRAINT chk_ventas_pago_completo CHECK (
    (estado_pago IS NULL AND monto_recibido IS NULL AND vuelto IS NULL)
    OR (estado_pago='PAGADO' AND id_cliente IS NOT NULL AND id_metodo_pago IS NOT NULL
      AND nombre_cliente IS NOT NULL AND TRIM(nombre_cliente)<>'' AND total IS NOT NULL
      AND monto_recibido IS NOT NULL AND vuelto IS NOT NULL AND monto_recibido>=total
      AND vuelto=(monto_recibido-total))
  )
) ENGINE=InnoDB;

CREATE TABLE detalle_venta (
  id INT NOT NULL AUTO_INCREMENT,
  id_venta INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  estado_vinculo ENUM('VIGENTE','DEVUELTO','ANULADO') DEFAULT NULL,
  unidad_vendida_vigente INT GENERATED ALWAYS AS
    (CASE WHEN estado_vinculo='VIGENTE' THEN id_producto ELSE NULL END) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uq_detalle_unidad_vigente (unidad_vendida_vigente),
  KEY ix_detalle_venta_id_venta (id_venta),
  KEY ix_detalle_venta_id_producto (id_producto),
  CONSTRAINT fk_detalle_venta_cabecera FOREIGN KEY (id_venta) REFERENCES ventas(id),
  CONSTRAINT fk_detalle_venta_producto FOREIGN KEY (id_producto) REFERENCES productos(id),
  CONSTRAINT chk_detalle_venta_cantidad_unidad CHECK (cantidad=1),
  CONSTRAINT chk_detalle_venta_importes CHECK (precio_unitario>=0 AND subtotal>=0)
) ENGINE=InnoDB;

CREATE TABLE devoluciones_comerciales (
  id INT NOT NULL AUTO_INCREMENT,
  id_detalle_venta INT NOT NULL,
  fecha_recepcion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  motivo VARCHAR(150) NOT NULL,
  observaciones TEXT DEFAULT NULL,
  resultado_revision ENUM('PENDIENTE','EN_REVISION','APROBADA','NO_APROBADA') NOT NULL DEFAULT 'PENDIENTE',
  disposicion ENUM('SIN_DECIDIR','DISPONIBLE','REPARACION','BAJA','DEVUELTO_PROVEEDOR') NOT NULL DEFAULT 'SIN_DECIDIR',
  fecha_revision DATETIME DEFAULT NULL,
  id_usuario_revision INT DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_devoluciones_detalle_venta (id_detalle_venta),
  KEY ix_devoluciones_resultado_fecha (resultado_revision,fecha_recepcion),
  KEY ix_devoluciones_usuario_revision (id_usuario_revision),
  CONSTRAINT fk_devoluciones_detalle_venta FOREIGN KEY (id_detalle_venta) REFERENCES detalle_venta(id),
  CONSTRAINT fk_devoluciones_usuario_revision FOREIGN KEY (id_usuario_revision) REFERENCES usuarios(id),
  CONSTRAINT chk_devoluciones_resultado_disposicion CHECK (
    ((resultado_revision IN ('PENDIENTE','EN_REVISION')) AND disposicion='SIN_DECIDIR')
    OR (resultado_revision='APROBADA' AND disposicion='DISPONIBLE')
    OR (resultado_revision='NO_APROBADA' AND disposicion IN ('REPARACION','BAJA','DEVUELTO_PROVEEDOR'))
  )
) ENGINE=InnoDB;

CREATE TABLE horario_empleados (
  id INT NOT NULL AUTO_INCREMENT,
  nombre_empleado VARCHAR(100) DEFAULT NULL,
  dia VARCHAR(20) NOT NULL,
  hora_entrada TIME DEFAULT NULL,
  hora_salida TIME DEFAULT NULL,
  id_turno INT DEFAULT NULL,
  id_usuario INT DEFAULT NULL,
  PRIMARY KEY (id),
  KEY ix_horario_turno (id_turno),
  KEY ix_horario_usuario (id_usuario),
  CONSTRAINT fk_horario_turno FOREIGN KEY (id_turno) REFERENCES turnos(id),
  CONSTRAINT fk_horario_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE proformas (
  id INT NOT NULL AUTO_INCREMENT,
  fecha_emision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_expiracion DATE NOT NULL,
  id_cliente INT NOT NULL,
  id_usuario INT NOT NULL,
  estado ENUM('Pendiente','Aceptada','Anulada') DEFAULT 'Pendiente',
  monto_total DECIMAL(10,2) DEFAULT 0.00,
  PRIMARY KEY (id),
  KEY ix_proformas_cliente (id_cliente),
  KEY ix_proformas_usuario (id_usuario),
  CONSTRAINT fk_proformas_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id),
  CONSTRAINT fk_proformas_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE proformas_detalle (
  id INT NOT NULL AUTO_INCREMENT,
  id_proforma INT NOT NULL,
  id_producto INT NOT NULL,
  cantidad INT NOT NULL DEFAULT 1,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_proformas_detalle_proforma (id_proforma),
  KEY ix_proformas_detalle_producto (id_producto),
  CONSTRAINT fk_proformas_detalle_proforma FOREIGN KEY (id_proforma) REFERENCES proformas(id) ON DELETE CASCADE,
  CONSTRAINT fk_proformas_detalle_producto FOREIGN KEY (id_producto) REFERENCES productos(id)
) ENGINE=InnoDB;

CREATE TABLE registro_ingresos (
  id INT NOT NULL AUTO_INCREMENT,
  nombre_empleado VARCHAR(100) NOT NULL,
  rol VARCHAR(50) DEFAULT NULL,
  fecha_ingreso DATE NOT NULL,
  hora_ingreso TIME NOT NULL,
  hora_salida TIME DEFAULT NULL,
  PRIMARY KEY (id),
  KEY ix_registro_ingresos_fecha (fecha_ingreso)
) ENGINE=InnoDB;
