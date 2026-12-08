package dao;

import conexion.Conexion;
import dto.DetalleVentaResumenDTO;
import dto.VentaResumenDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Registro transaccional y consulta de ventas comerciales por unidad física. */
public class VentasDAO {

    private static final String SELECT_VENTAS_COMERCIALES = "SELECT v.id,v.fecha,v.usuario,"
            + "COALESCE((SELECT SUM(d.cantidad) FROM detalle_venta d WHERE d.id_venta=v.id),v.cantidad,0) AS cantidad,"
            + "COALESCE((SELECT SUM(d.subtotal) FROM detalle_venta d WHERE d.id_venta=v.id),v.total) AS total,"
            + "COALESCE((SELECT GROUP_CONCAT(DISTINCT p.nombre ORDER BY p.nombre SEPARATOR ', ') "
            + "FROM detalle_venta d JOIN productos p ON p.id=d.id_producto WHERE d.id_venta=v.id),"
            + "(SELECT p.nombre FROM productos p WHERE p.id=v.producto_id),"
            + "'Venta histórica sin unidades identificadas') AS producto,"
            + "EXISTS(SELECT 1 FROM detalle_venta dx WHERE dx.id_venta=v.id) AS tiene_detalle,"
            + "v.nombre_cliente AS comprador,v.dni_ruc AS documento_comprador,mp.nombre AS metodo_pago,"
            + "v.monto_recibido,v.vuelto,v.estado_pago,v.precio_unitario "
            + "FROM ventas v LEFT JOIN metodos_pago mp ON mp.id=v.id_metodo_pago WHERE v.tipo_registro='VENTA' ";

    /** Agrupa cantidades en la solicitud y selecciona físicamente las unidades bajo bloqueo. */
    public int registrarVenta(Map<Integer, Integer> cantidades, int clienteId, int metodoPagoId,
                              BigDecimal montoRecibidoSolicitado, String vendedor) throws SQLException {
        if (cantidades == null || cantidades.isEmpty()) {
            throw new IllegalArgumentException("Indica la cantidad de al menos un producto.");
        }
        if (clienteId <= 0 || metodoPagoId <= 0) {
            throw new IllegalArgumentException("Selecciona un cliente y un método de pago.");
        }
        if (vendedor == null || vendedor.isBlank() || vendedor.trim().length() > 100) {
            throw new IllegalArgumentException("No se pudo identificar al usuario de la sesión.");
        }

        Map<Integer, Integer> cantidadesLimpias = new TreeMap<>();
        for (Map.Entry<Integer, Integer> entrada : cantidades.entrySet()) {
            if (entrada.getKey() == null || entrada.getKey() <= 0
                    || (entrada.getValue() != null && entrada.getValue() < 0)) {
                throw new IllegalArgumentException("Revisa las cantidades ingresadas.");
            }
            int cantidad = entrada.getValue() == null ? 0 : entrada.getValue();
            if (cantidad > 0) cantidadesLimpias.put(entrada.getKey(), cantidad);
        }
        if (cantidadesLimpias.isEmpty()) {
            throw new IllegalArgumentException("Indica una cantidad positiva para vender.");
        }

        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean autocommit = con.getAutoCommit();
            int aislamiento = con.getTransactionIsolation();
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            con.setAutoCommit(false);
            try {
                ClienteSnapshot cliente = obtenerClienteComercial(con, clienteId);
                String nombreMetodo = obtenerMetodoPago(con, metodoPagoId);
                boolean esEfectivo = "EFECTIVO".equals(nombreMetodo.trim().toUpperCase(java.util.Locale.ROOT));

                List<UnidadVenta> unidades = new ArrayList<>();
                for (Map.Entry<Integer, Integer> seleccion : cantidadesLimpias.entrySet()) {
                    GrupoVenta grupo = obtenerGrupoReferencia(con, seleccion.getKey());
                    List<UnidadVenta> disponibles = bloquearUnidadesDelGrupo(con, grupo, seleccion.getValue());
                    if (disponibles.size() < seleccion.getValue()) {
                        throw new IllegalArgumentException("No hay suficientes unidades disponibles de "
                                + grupo.nombre() + ". Actualiza la pantalla e inténtalo de nuevo.");
                    }
                    unidades.addAll(disponibles);
                }

                BigDecimal total = unidades.stream().map(UnidadVenta::precio)
                        .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add).setScale(2, RoundingMode.UNNECESSARY);
                BigDecimal recibido;
                BigDecimal vuelto;
                if (esEfectivo) {
                    if (montoRecibidoSolicitado == null) {
                        throw new IllegalArgumentException("Indica el monto recibido en efectivo.");
                    }
                    try {
                        recibido = montoRecibidoSolicitado.setScale(2, RoundingMode.UNNECESSARY);
                    } catch (ArithmeticException e) {
                        throw new IllegalArgumentException("El monto recibido admite hasta dos decimales.");
                    }
                    if (recibido.signum() < 0 || recibido.compareTo(total) < 0) {
                        throw new IllegalArgumentException("El monto recibido debe ser igual o mayor al total.");
                    }
                    vuelto = recibido.subtract(total).setScale(2, RoundingMode.UNNECESSARY);
                } else {
                    recibido = total;
                    vuelto = BigDecimal.ZERO.setScale(2);
                }

                int ventaId = insertarCabecera(con, unidades.size(), total, recibido, vuelto,
                        cliente, metodoPagoId, vendedor.trim());
                for (UnidadVenta unidad : unidades) {
                    insertarDetalle(con, ventaId, unidad);
                    marcarVendida(con, unidad.id());
                }
                con.commit();
                return ventaId;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(autocommit);
                con.setTransactionIsolation(aislamiento);
            }
        }
    }

    private ClienteSnapshot obtenerClienteComercial(Connection con, int clienteId) throws SQLException {
        String sql = "SELECT razon_soc,num_doc FROM clientes WHERE id=? AND tipo_registro='CLIENTE' AND estado='ACTIVO'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("El cliente seleccionado no está registrado como cliente comercial.");
                String nombre = rs.getString("razon_soc");
                String documento = rs.getString("num_doc");
                if (nombre == null || nombre.isBlank()) throw new SQLException("El cliente no tiene un nombre válido.");
                return new ClienteSnapshot(clienteId, nombre.trim(), documento);
            }
        }
    }

    private String obtenerMetodoPago(Connection con, int metodoPagoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT nombre FROM metodos_pago WHERE id=?")) {
            ps.setInt(1, metodoPagoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("El método de pago seleccionado ya no está disponible.");
                String nombre = rs.getString("nombre");
                if (nombre == null || nombre.isBlank()) throw new SQLException("El método de pago no tiene un nombre válido.");
                return nombre;
            }
        }
    }

    private GrupoVenta obtenerGrupoReferencia(Connection con, int idReferencia) throws SQLException {
        String sql = "SELECT p.nombre,p.modelo,p.id_categoria,p.id_marca,p.precio,"
                + "COALESCE(cat.nombre,p.categoria) AS categoria FROM productos p "
                + "LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "WHERE p.id=? AND p.tipo_registro='PRODUCTO' FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReferencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("El producto seleccionado cambió. Actualiza la pantalla.");
                return new GrupoVenta(rs.getString("nombre"), rs.getString("modelo"), rs.getString("categoria"),
                        (Integer) rs.getObject("id_categoria"), (Integer) rs.getObject("id_marca"),
                        rs.getBigDecimal("precio"));
            }
        }
    }

    private List<UnidadVenta> bloquearUnidadesDelGrupo(Connection con, GrupoVenta grupo, int cantidad)
            throws SQLException {
        String sql = "SELECT p.id,p.precio FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "WHERE p.tipo_registro='PRODUCTO' "
                + "AND " + ProductoDAO.CONDICION_UNIDAD_VENDIBLE + " "
                + "AND p.nombre=? AND p.modelo <=> ? AND p.id_categoria <=> ? AND p.id_marca <=> ? "
                + "AND COALESCE(cat.nombre,p.categoria) <=> ? AND p.precio=? "
                + "ORDER BY p.id LIMIT ? FOR UPDATE";
        List<UnidadVenta> unidades = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, grupo.nombre());
            ps.setString(2, grupo.modelo());
            ps.setObject(3, grupo.idCategoria());
            ps.setObject(4, grupo.idMarca());
            ps.setString(5, grupo.categoria());
            ps.setBigDecimal(6, grupo.precio());
            ps.setInt(7, cantidad);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) unidades.add(new UnidadVenta(rs.getInt("id"), rs.getBigDecimal("precio")));
            }
        }
        return unidades;
    }

    private int insertarCabecera(Connection con, int cantidad, BigDecimal total, BigDecimal recibido,
                                 BigDecimal vuelto, ClienteSnapshot cliente, int metodoPagoId, String vendedor)
            throws SQLException {
        String sql = "INSERT INTO ventas(producto_id,cantidad,precio_unitario,subtotal,fecha,usuario,"
                + "nombre_cliente,dni_ruc,id_cliente,total,id_metodo_pago,monto_recibido,vuelto,estado_pago,tipo_registro) "
                + "VALUES(NULL,?,NULL,?,CURRENT_TIMESTAMP,?,?,?,?,?,?,?,?,'PAGADO','VENTA')";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cantidad);
            ps.setBigDecimal(2, total);
            ps.setString(3, vendedor);
            ps.setString(4, cliente.nombre());
            ps.setString(5, cliente.documento());
            ps.setInt(6, cliente.id());
            ps.setBigDecimal(7, total);
            ps.setInt(8, metodoPagoId);
            ps.setBigDecimal(9, recibido);
            ps.setBigDecimal(10, vuelto);
            if (ps.executeUpdate() != 1) throw new SQLException("No se pudo registrar la cabecera de venta.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("La venta se guardó sin devolver su identificador.");
                return keys.getInt(1);
            }
        }
    }

    private void insertarDetalle(Connection con, int ventaId, UnidadVenta unidad) throws SQLException {
        String sql = "INSERT INTO detalle_venta(id_venta,id_producto,cantidad,precio_unitario,subtotal,estado_vinculo) "
                + "VALUES(?,?,1,?,?,'VIGENTE')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            ps.setInt(2, unidad.id());
            ps.setBigDecimal(3, unidad.precio());
            ps.setBigDecimal(4, unidad.precio());
            if (ps.executeUpdate() != 1) throw new SQLException("No se pudo guardar la unidad en el detalle de venta.");
        }
    }

    private void marcarVendida(Connection con, int productoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE productos SET estado_comercial='VENDIDO' "
                + "WHERE id=? AND tipo_registro='PRODUCTO' AND estado_comercial='DISPONIBLE' AND stock=1")) {
            ps.setInt(1, productoId);
            if (ps.executeUpdate() != 1) throw new SQLException("La unidad dejó de estar disponible durante el registro.", "40001");
        }
    }

    public List<VentaResumenDTO> listarVentasComerciales() throws SQLException {
        List<VentaResumenDTO> lista = new ArrayList<>();
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(SELECT_VENTAS_COMERCIALES + "ORDER BY v.id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearVenta(rs));
            }
        }
        return lista;
    }

    public int contarVentasComerciales(String criterio) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ventas v WHERE v.tipo_registro='VENTA'");
        List<Object> valores = new ArrayList<>();
        agregarFiltroVentas(sql, valores, criterio);
        try (Connection con = Conexion.getConexion(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            enlazarValores(ps, valores);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    public List<VentaResumenDTO> listarVentasComerciales(String criterio, int first, int pageSize,
                                                          String sortField, boolean ascending) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_VENTAS_COMERCIALES);
        List<Object> valores = new ArrayList<>();
        agregarFiltroVentas(sql, valores, criterio);
        sql.append(" ORDER BY ").append(ordenVenta(sortField)).append(ascending ? " ASC" : " DESC")
                .append(",v.id DESC LIMIT ? OFFSET ?");
        valores.add(pageSize);
        valores.add(first);
        List<VentaResumenDTO> resultado = new ArrayList<>();
        try (Connection con = Conexion.getConexion(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            enlazarValores(ps, valores);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) resultado.add(mapearVenta(rs)); }
        }
        return resultado;
    }

    private void agregarFiltroVentas(StringBuilder sql, List<Object> valores, String criterio) {
        if (criterio != null && !criterio.isBlank()) {
            String patron = "%" + criterio.trim() + "%";
            sql.append(" AND (CAST(v.id AS CHAR) LIKE ? OR v.nombre_cliente LIKE ?)");
            valores.add(patron); valores.add(patron);
        }
    }

    private String ordenVenta(String campo) {
        if (campo == null) return "v.id";
        return switch (campo) {
            case "id" -> "v.id";
            case "fecha" -> "v.fecha";
            case "comprador" -> "v.nombre_cliente";
            case "total" -> "v.total";
            case "metodoPago" -> "mp.nombre";
            case "estadoPago" -> "v.estado_pago";
            default -> "v.id";
        };
    }

    private void enlazarValores(PreparedStatement ps, List<Object> valores) throws SQLException {
        for (int i = 0; i < valores.size(); i++) ps.setObject(i + 1, valores.get(i));
    }

    public List<VentaResumenDTO> listarVentasComercialesRecientes(int limite) throws SQLException {
        if (limite < 1 || limite > 100) throw new IllegalArgumentException("El límite de ventas debe estar entre 1 y 100.");
        List<VentaResumenDTO> lista = new ArrayList<>();
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(
                    SELECT_VENTAS_COMERCIALES + "ORDER BY v.fecha DESC,v.id DESC LIMIT ?")) {
                ps.setInt(1, limite);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) lista.add(mapearVenta(rs));
                }
            }
        }
        return lista;
    }

    public VentaResumenDTO obtenerVentaComercial(int id) throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(SELECT_VENTAS_COMERCIALES + "AND v.id=?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    VentaResumenDTO venta = mapearVenta(rs);
                    venta.setDetalles(listarDetalles(con, id));
                    return venta;
                }
            }
        }
    }

    private List<DetalleVentaResumenDTO> listarDetalles(Connection con, int ventaId) throws SQLException {
        List<DetalleVentaResumenDTO> detalles = new ArrayList<>();
        String sql = "SELECT d.id,d.cantidad,d.precio_unitario,d.subtotal,p.nombre,p.codigo_inventario,p.numero_serie "
                + "FROM detalle_venta d JOIN productos p ON p.id=d.id_producto "
                + "WHERE d.id_venta=? ORDER BY d.id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetalleVentaResumenDTO detalle = new DetalleVentaResumenDTO();
                    detalle.setId(rs.getInt("id"));
                    detalle.setProducto(rs.getString("nombre"));
                    detalle.setCodigo(rs.getString("codigo_inventario"));
                    detalle.setNumeroSerie(rs.getString("numero_serie"));
                    detalle.setCantidad(rs.getInt("cantidad"));
                    detalle.setPrecioUnitario(rs.getBigDecimal("precio_unitario"));
                    detalle.setSubtotal(rs.getBigDecimal("subtotal"));
                    detalles.add(detalle);
                }
            }
        }
        return detalles;
    }

    private VentaResumenDTO mapearVenta(ResultSet rs) throws SQLException {
        VentaResumenDTO venta = new VentaResumenDTO();
        venta.setId(rs.getInt("id"));
        venta.setProducto(rs.getString("producto"));
        Timestamp fecha = rs.getTimestamp("fecha");
        venta.setFecha(fecha);
        venta.setUsuario(rs.getString("usuario"));
        venta.setCantidad(rs.getInt("cantidad"));
        BigDecimal precioUnitario = rs.getBigDecimal("precio_unitario");
        venta.setPrecioUnitario(precioUnitario == null ? 0d : precioUnitario.doubleValue());
        venta.setTotal(rs.getBigDecimal("total"));
        venta.setComprador(rs.getString("comprador"));
        venta.setDocumentoComprador(rs.getString("documento_comprador"));
        venta.setMetodoPago(rs.getString("metodo_pago"));
        venta.setMontoRecibido(rs.getBigDecimal("monto_recibido"));
        venta.setVuelto(rs.getBigDecimal("vuelto"));
        venta.setEstadoPago(rs.getString("estado_pago"));
        venta.setVentaHistoricaSinUnidad(!rs.getBoolean("tiene_detalle"));
        return venta;
    }

    private record ClienteSnapshot(int id, String nombre, String documento) { }
    private record GrupoVenta(String nombre, String modelo, String categoria, Integer idCategoria, Integer idMarca,
                              BigDecimal precio) { }
    private record UnidadVenta(int id, BigDecimal precio) { }
}
