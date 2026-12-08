package dao;

import conexion.Conexion;
import dto.DevolucionComercialDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Flujo comercial de devoluciones; no incluye devoluciones de activos asignados. */
public class DevolucionComercialDAO {

    private static final String SELECT_HISTORIAL = "SELECT r.id,r.id_detalle_venta,d.id_venta,p.id AS id_producto,p.nombre,"
            + "p.codigo_inventario,p.numero_serie,p.estado_comercial,r.motivo,r.observaciones,"
            + "r.resultado_revision,r.disposicion,r.fecha_recepcion,r.fecha_revision,u.nombre AS usuario_revisor "
            + "FROM devoluciones_comerciales r JOIN detalle_venta d ON d.id=r.id_detalle_venta "
            + "JOIN ventas v ON v.id=d.id_venta AND v.tipo_registro='VENTA' "
            + "JOIN productos p ON p.id=d.id_producto LEFT JOIN usuarios u ON u.id=r.id_usuario_revision ";

    public int contarHistorial() throws SQLException {
        String sql="SELECT COUNT(*) FROM devoluciones_comerciales r JOIN detalle_venta d ON d.id=r.id_detalle_venta JOIN ventas v ON v.id=d.id_venta AND v.tipo_registro='VENTA' JOIN productos p ON p.id=d.id_producto";
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
            return rs.next()?rs.getInt(1):0;
        }
    }

    public List<DevolucionComercialDTO> listarHistorial(int first,int pageSize) throws SQLException {
        List<DevolucionComercialDTO> resultado=new ArrayList<>();
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(SELECT_HISTORIAL+"ORDER BY r.fecha_recepcion DESC,r.id DESC LIMIT ? OFFSET ?")){
            ps.setInt(1,pageSize);ps.setInt(2,first);try(ResultSet rs=ps.executeQuery()){while(rs.next())resultado.add(mapear(rs));}
        }
        return resultado;
    }

    public List<DevolucionComercialDTO> listarHistorial() throws SQLException {
        List<DevolucionComercialDTO> resultado = new ArrayList<>();
        String sql = SELECT_HISTORIAL + "ORDER BY r.fecha_recepcion DESC,r.id DESC";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultado.add(mapear(rs));
            }
        }
        return resultado;
    }

    public void registrarDevolucion(int productoId, String motivo, String observaciones) throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean autocommit = con.getAutoCommit();
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            con.setAutoCommit(false);
            try {
                int detalleId = bloquearVentaVigente(con, productoId);
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO devoluciones_comerciales "
                        + "(id_detalle_venta,motivo,observaciones) VALUES(?,?,?)")) {
                    ps.setInt(1, detalleId);
                    ps.setString(2, motivo);
                    ps.setString(3, observaciones);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE detalle_venta SET estado_vinculo='DEVUELTO' "
                        + "WHERE id=? AND estado_vinculo='VIGENTE'")) {
                    ps.setInt(1, detalleId);
                    if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La venta de esta unidad ya no está vigente.");
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE productos SET estado_comercial='DEVUELTO_PENDIENTE_REVISION' "
                        + "WHERE id=? AND tipo_registro='PRODUCTO' AND estado_comercial='VENDIDO'")) {
                    ps.setInt(1, productoId);
                    if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La unidad ya cambió de estado y no puede devolverse nuevamente.");
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                if (esDuplicado(e)) {
                    throw new IllegalArgumentException("Esta unidad ya tiene una devolución registrada.", e);
                }
                throw e;
            } finally {
                con.setAutoCommit(autocommit);
            }
        }
    }

    private int bloquearVentaVigente(Connection con, int productoId) throws SQLException {
        String sql = "SELECT d.id FROM productos p JOIN detalle_venta d ON d.id_producto=p.id "
                + "JOIN ventas v ON v.id=d.id_venta AND v.tipo_registro='VENTA' "
                + "WHERE p.id=? AND p.tipo_registro='PRODUCTO' AND p.estado_comercial='VENDIDO' "
                + "AND d.estado_vinculo='VIGENTE' FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Solo se pueden devolver unidades con una venta vigente.");
                int id = rs.getInt(1);
                if (rs.next()) throw new SQLException("La unidad tiene más de un vínculo de venta vigente.");
                return id;
            }
        }
    }

    public void iniciarRevision(int devolucionId, int usuarioId) throws SQLException {
        cambiarEstadoRevision(devolucionId, usuarioId, true, null);
    }

    public void resolverRevision(int devolucionId, int usuarioId, String disposicion) throws SQLException {
        cambiarEstadoRevision(devolucionId, usuarioId, false, disposicion);
    }

    private void cambiarEstadoRevision(int devolucionId, int usuarioId, boolean iniciar, String disposicion)
            throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean autocommit = con.getAutoCommit();
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            con.setAutoCommit(false);
            try {
                String sql = "SELECT r.id,r.id_detalle_venta,r.resultado_revision,d.id_producto,p.estado_comercial "
                        + "FROM devoluciones_comerciales r JOIN detalle_venta d ON d.id=r.id_detalle_venta "
                        + "JOIN productos p ON p.id=d.id_producto WHERE r.id=? FOR UPDATE";
                int detalleId;
                int productoId;
                String estadoRevision;
                String estadoComercial;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, devolucionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("No se encontró la devolución seleccionada.");
                        detalleId = rs.getInt("id_detalle_venta");
                        productoId = rs.getInt("id_producto");
                        estadoRevision = rs.getString("resultado_revision");
                        estadoComercial = rs.getString("estado_comercial");
                    }
                }

                if (iniciar) {
                    if (!"PENDIENTE".equals(estadoRevision)
                            || !"DEVUELTO_PENDIENTE_REVISION".equals(estadoComercial)) {
                        throw new IllegalArgumentException("La devolución ya fue iniciada o cambió de estado.");
                    }
                    try (PreparedStatement ps = con.prepareStatement("UPDATE devoluciones_comerciales SET "
                            + "resultado_revision='EN_REVISION',id_usuario_revision=? WHERE id=? AND resultado_revision='PENDIENTE'")) {
                        ps.setInt(1, usuarioId);
                        ps.setInt(2, devolucionId);
                        if (ps.executeUpdate() != 1) throw new IllegalArgumentException("No se pudo iniciar la revisión.");
                    }
                    try (PreparedStatement ps = con.prepareStatement("UPDATE productos SET estado_comercial='EN_REVISION' "
                            + "WHERE id=? AND estado_comercial='DEVUELTO_PENDIENTE_REVISION'")) {
                        ps.setInt(1, productoId);
                        if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La unidad ya cambió de estado.");
                    }
                } else {
                    if (!"EN_REVISION".equals(estadoRevision) || !"EN_REVISION".equals(estadoComercial)) {
                        throw new IllegalArgumentException("Inicia la revisión antes de registrar una decisión final.");
                    }
                    boolean aprobada = "DISPONIBLE".equals(disposicion);
                    String resultado = aprobada ? "APROBADA" : "NO_APROBADA";
                    try (PreparedStatement ps = con.prepareStatement("UPDATE devoluciones_comerciales SET "
                            + "resultado_revision=?,disposicion=?,fecha_revision=CURRENT_TIMESTAMP,id_usuario_revision=? "
                            + "WHERE id=? AND resultado_revision='EN_REVISION'")) {
                        ps.setString(1, resultado);
                        ps.setString(2, disposicion);
                        ps.setInt(3, usuarioId);
                        ps.setInt(4, devolucionId);
                        if (ps.executeUpdate() != 1) throw new IllegalArgumentException("No se pudo guardar la decisión de revisión.");
                    }
                    try (PreparedStatement ps = con.prepareStatement("UPDATE productos SET estado_comercial=? "
                            + "WHERE id=? AND estado_comercial='EN_REVISION'")) {
                        ps.setString(1, disposicion);
                        ps.setInt(2, productoId);
                        if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La unidad ya cambió de estado.");
                    }
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(autocommit);
            }
        }
    }

    private boolean esDuplicado(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql) {
                if (sql.getErrorCode() == 1062) return true;
                for (SQLException next = sql.getNextException(); next != null; next = next.getNextException()) {
                    if (next.getErrorCode() == 1062) return true;
                }
            }
        }
        return false;
    }

    private DevolucionComercialDTO mapear(ResultSet rs) throws SQLException {
        DevolucionComercialDTO dto = new DevolucionComercialDTO();
        dto.setId(rs.getInt("id"));
        dto.setIdDetalleVenta(rs.getInt("id_detalle_venta"));
        dto.setIdVenta(rs.getInt("id_venta"));
        dto.setIdProducto(rs.getInt("id_producto"));
        dto.setProducto(rs.getString("nombre"));
        dto.setCodigo(rs.getString("codigo_inventario"));
        dto.setNumeroSerie(rs.getString("numero_serie"));
        dto.setEstadoComercial(rs.getString("estado_comercial"));
        dto.setMotivo(rs.getString("motivo"));
        dto.setObservaciones(rs.getString("observaciones"));
        dto.setResultadoRevision(rs.getString("resultado_revision"));
        dto.setDisposicion(rs.getString("disposicion"));
        dto.setFechaRecepcion(rs.getTimestamp("fecha_recepcion"));
        dto.setFechaRevision(rs.getTimestamp("fecha_revision"));
        dto.setUsuarioRevisor(rs.getString("usuario_revisor"));
        return dto;
    }
}
