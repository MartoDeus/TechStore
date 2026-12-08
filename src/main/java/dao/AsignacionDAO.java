package dao;

import conexion.Conexion;
import modelo.Asignacion;
import modelo.Activo;
import modelo.Cliente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Persistencia transaccional de asignaciones y devoluciones de activos. */
public class AsignacionDAO {
    private static final Set<String> ESTADOS_DEVOLUCION = Set.of("OPERATIVO", "MANTENIMIENTO", "BAJA");

    public List<Activo> listarDisponibles() throws SQLException {
        String sql = "SELECT p.id,p.nombre,p.codigo_inventario,p.estado_operativo "
                + "FROM productos p WHERE p.tipo_registro='ACTIVO' AND p.estado_operativo='OPERATIVO' "
                + "AND NOT EXISTS (SELECT 1 FROM ventas v WHERE v.activo_vigente_id=p.id) "
                + "ORDER BY p.nombre,p.id";
        List<Activo> lista = new ArrayList<>();
        try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Activo activo = new Activo();
                activo.setId(rs.getInt("id"));
                activo.setNombre(rs.getString("nombre"));
                activo.setCodigoInventario(rs.getString("codigo_inventario"));
                activo.setEstadoOperativo(rs.getString("estado_operativo"));
                lista.add(activo);
            }
        }
        return lista;
    }

    public List<Cliente> listarEmpleados() throws SQLException {
        String sql = "SELECT id,tipo_doc,razon_soc,num_doc,telefono,direccion FROM clientes "
                + "WHERE tipo_registro='EMPLEADO' ORDER BY razon_soc,id";
        List<Cliente> lista = new ArrayList<>();
        try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Cliente empleado = new Cliente();
                empleado.setId(rs.getInt("id"));
                empleado.setTipoDoc(rs.getString("tipo_doc"));
                empleado.setRazonSoc(rs.getString("razon_soc"));
                empleado.setNumDoc(rs.getString("num_doc"));
                empleado.setTelefono(rs.getString("telefono"));
                empleado.setDireccion(rs.getString("direccion"));
                lista.add(empleado);
            }
        }
        return lista;
    }

    public List<Asignacion> listarHistorial() throws SQLException {
        String sql = "SELECT v.id,v.activo_id,p.codigo_inventario,p.nombre AS nombre_activo,p.estado_operativo, "
                + "v.empleado_id,c.razon_soc AS nombre_empleado,c.tipo_doc,c.num_doc,u.nombre AS responsable, "
                + "v.fecha AS fecha_asignacion,v.fecha_devolucion,v.condicion_entrega,v.condicion_devolucion "
                + "FROM ventas v LEFT JOIN productos p ON p.id=v.activo_id "
                + "LEFT JOIN clientes c ON c.id=v.empleado_id "
                + "LEFT JOIN usuarios u ON u.id=v.id_usuario_asigna "
                + "WHERE v.tipo_registro='ASIGNACION' ORDER BY v.fecha DESC,v.id DESC";
        List<Asignacion> lista = new ArrayList<>();
        try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Asignacion asignacion = new Asignacion();
                asignacion.setId(rs.getInt("id"));
                asignacion.setIdActivo(rs.getInt("activo_id"));
                asignacion.setCodigoActivo(rs.getString("codigo_inventario"));
                asignacion.setNombreActivo(rs.getString("nombre_activo"));
                asignacion.setEstadoOperativo(rs.getString("estado_operativo"));
                asignacion.setIdEmpleado(rs.getInt("empleado_id"));
                asignacion.setNombreEmpleado(rs.getString("nombre_empleado"));
                String tipoDoc = rs.getString("tipo_doc");
                String numDoc = rs.getString("num_doc");
                asignacion.setDocumentoEmpleado(tipoDoc == null && numDoc == null ? null
                        : ((tipoDoc == null ? "" : tipoDoc + " ") + (numDoc == null ? "" : numDoc)).trim());
                asignacion.setResponsable(rs.getString("responsable"));
                asignacion.setFechaAsignacion(rs.getTimestamp("fecha_asignacion"));
                asignacion.setFechaDevolucion(rs.getTimestamp("fecha_devolucion"));
                asignacion.setCondicionEntrega(rs.getString("condicion_entrega"));
                asignacion.setCondicionDevolucion(rs.getString("condicion_devolucion"));
                lista.add(asignacion);
            }
        }
        return lista;
    }

    public void asignar(int activoId, int empleadoId, int responsableId, String condicionEntrega) throws SQLException {
        try (Connection con = conectar()) {
            con.setAutoCommit(false);
            try {
                String estado = bloquearActivo(con, activoId);
                if (estado == null) throw new IllegalStateException("El activo seleccionado no existe.");
                if (!"OPERATIVO".equals(estado)) {
                    throw new IllegalStateException("Solo se pueden asignar activos en estado OPERATIVO.");
                }
                if (!existeEmpleado(con, empleadoId)) {
                    throw new IllegalStateException("El empleado seleccionado no existe o ya no está habilitado.");
                }
                if (tieneAsignacionVigente(con, activoId)) {
                    throw new IllegalStateException("El activo ya tiene una asignación vigente.");
                }

                String sql = "INSERT INTO ventas(tipo_registro,activo_id,empleado_id,id_usuario_asigna,condicion_entrega) "
                        + "VALUES('ASIGNACION',?,?,?,?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, activoId);
                    ps.setInt(2, empleadoId);
                    ps.setInt(3, responsableId);
                    setNullableText(ps, 4, condicionEntrega);
                    if (ps.executeUpdate() != 1) throw new SQLException("No se insertó la asignación.");
                }
                con.commit();
            } catch (IllegalStateException e) {
                rollback(con, e);
                throw e;
            } catch (SQLException e) {
                rollback(con, e);
                if (e.getErrorCode() == 1062) {
                    throw new IllegalStateException("El activo ya tiene una asignación vigente.", e);
                }
                throw e;
            } catch (RuntimeException e) {
                rollback(con, e);
                throw e;
            }
        }
    }

    public void devolver(int asignacionId, String estadoDevolucion, String condicionDevolucion) throws SQLException {
        if (!ESTADOS_DEVOLUCION.contains(estadoDevolucion)) {
            throw new IllegalArgumentException("Selecciona un estado válido para el activo devuelto.");
        }

        try (Connection con = conectar()) {
            con.setAutoCommit(false);
            try {
                Integer activoId = obtenerActivoDeAsignacion(con, asignacionId);
                if (activoId == null) {
                    throw new IllegalStateException("La asignación no existe o ya fue devuelta.");
                }
                String tipoActivo = bloquearActivo(con, activoId);
                if (tipoActivo == null) {
                    throw new IllegalStateException("El activo de esta asignación ya no está disponible.");
                }
                if (!asignacionVigente(con, asignacionId)) {
                    throw new IllegalStateException("La asignación no existe o ya fue devuelta.");
                }

                String cerrar = "UPDATE ventas SET fecha_devolucion=CURRENT_TIMESTAMP,condicion_devolucion=? "
                        + "WHERE id=? AND tipo_registro='ASIGNACION' AND fecha_devolucion IS NULL";
                try (PreparedStatement ps = con.prepareStatement(cerrar)) {
                    setNullableText(ps, 1, condicionDevolucion);
                    ps.setInt(2, asignacionId);
                    if (ps.executeUpdate() != 1) {
                        throw new IllegalStateException("La asignación no existe o ya fue devuelta.");
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE productos SET estado_operativo=? WHERE id=? AND tipo_registro='ACTIVO'")) {
                    ps.setString(1, estadoDevolucion);
                    ps.setInt(2, activoId);
                    if (ps.executeUpdate() != 1) throw new SQLException("No se actualizó el estado del activo.");
                }
                con.commit();
            } catch (IllegalStateException | IllegalArgumentException e) {
                rollback(con, e);
                throw e;
            } catch (SQLException e) {
                rollback(con, e);
                throw e;
            } catch (RuntimeException e) {
                rollback(con, e);
                throw e;
            }
        }
    }

    private Connection conectar() throws SQLException {
        Connection con = Conexion.getConexion();
        if (con == null) throw new SQLException("No hay conexión disponible.");
        return con;
    }

    private String bloquearActivo(Connection con, int activoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT estado_operativo FROM productos WHERE id=? AND tipo_registro='ACTIVO' FOR UPDATE")) {
            ps.setInt(1, activoId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private boolean existeEmpleado(Connection con, int empleadoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM clientes WHERE id=? AND tipo_registro='EMPLEADO'")) {
            ps.setInt(1, empleadoId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private boolean tieneAsignacionVigente(Connection con, int activoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM ventas WHERE activo_vigente_id=? FOR UPDATE")) {
            ps.setInt(1, activoId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private Integer obtenerActivoDeAsignacion(Connection con, int asignacionId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT activo_id FROM ventas WHERE id=? AND tipo_registro='ASIGNACION' AND fecha_devolucion IS NULL")) {
            ps.setInt(1, asignacionId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : null; }
        }
    }

    private boolean asignacionVigente(Connection con, int asignacionId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM ventas WHERE id=? AND tipo_registro='ASIGNACION' AND fecha_devolucion IS NULL FOR UPDATE")) {
            ps.setInt(1, asignacionId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private void setNullableText(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value.trim());
    }

    private void rollback(Connection con, Exception cause) {
        try { con.rollback(); }
        catch (SQLException rollbackError) { cause.addSuppressed(rollbackError); }
    }
}
