package dao;

import conexion.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Proveedores;

/** Acceso JDBC a las fichas de proveedores, sin eliminarlas físicamente. */
public class ProveedoresDAO {
    private static final String CAMPOS = "id,tipo_doc,num_doc,nombre,persona_contacto,telefono,correo,direccion,observaciones,estado,fecha_creacion,fecha_actualizacion";

    public List<Proveedores> listarTodos() throws SQLException {
        List<Proveedores> lista = new ArrayList<>();
        String sql = "SELECT " + CAMPOS + " FROM proveedores ORDER BY nombre,id";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public int contar(String criterio, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM proveedores WHERE 1=1");
        List<Object> valores = new ArrayList<>();
        agregarFiltros(sql, valores, criterio, estado);
        try (Connection con = Conexion.getConexion(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            enlazar(ps, valores);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    public List<Proveedores> buscarPagina(String criterio, String estado, int first, int pageSize,
                                          String sortField, boolean ascending) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ").append(CAMPOS).append(" FROM proveedores WHERE 1=1");
        List<Object> valores = new ArrayList<>();
        agregarFiltros(sql, valores, criterio, estado);
        sql.append(" ORDER BY ").append(orden(sortField)).append(ascending ? " ASC" : " DESC")
                .append(",id ASC LIMIT ? OFFSET ?");
        valores.add(pageSize); valores.add(first);
        List<Proveedores> lista = new ArrayList<>();
        try (Connection con = Conexion.getConexion(); PreparedStatement ps = con.prepareStatement(sql.toString())) {
            enlazar(ps, valores);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) lista.add(mapear(rs)); }
        }
        return lista;
    }

    private void agregarFiltros(StringBuilder sql, List<Object> valores, String criterio, String estado) {
        if (criterio != null && !criterio.isBlank()) {
            String patron = "%" + criterio.trim() + "%";
            sql.append(" AND (nombre LIKE ? OR num_doc LIKE ? OR persona_contacto LIKE ?)");
            valores.add(patron); valores.add(patron); valores.add(patron);
        }
        if (estado != null && !estado.isBlank() && !"TODOS".equals(estado)) {
            sql.append(" AND estado=?"); valores.add(estado);
        }
    }

    private String orden(String field) {
        if (field == null) return "nombre";
        return switch (field) {
            case "numDoc" -> "num_doc";
            case "nombre" -> "nombre";
            case "personaContacto" -> "persona_contacto";
            case "telefono" -> "telefono";
            case "correo" -> "correo";
            case "direccion" -> "direccion";
            case "estado" -> "estado";
            default -> "nombre";
        };
    }

    private void enlazar(PreparedStatement ps, List<Object> valores) throws SQLException {
        for (int i=0;i<valores.size();i++) ps.setObject(i+1,valores.get(i));
    }

    public Proveedores obtenerPorId(int id) throws SQLException {
        String sql = "SELECT " + CAMPOS + " FROM proveedores WHERE id=?";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? mapear(rs) : null;
                }
            }
        }
    }

    public boolean guardar(Proveedores proveedor) throws SQLException {
        String sql = "INSERT INTO proveedores(tipo_doc,num_doc,nombre,persona_contacto,telefono,correo,direccion,observaciones,estado) "
                + "VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                enlazar(ps, proveedor);
                ps.setString(9, proveedor.getEstado());
                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean actualizar(Proveedores proveedor) throws SQLException {
        String sql = "UPDATE proveedores SET tipo_doc=?,num_doc=?,nombre=?,persona_contacto=?,telefono=?,correo=?,direccion=?,observaciones=?,estado=? "
                + "WHERE id=?";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                enlazar(ps, proveedor);
                ps.setString(9, proveedor.getEstado());
                ps.setInt(10, proveedor.getId());
                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean actualizarEstado(int id, String estado) throws SQLException {
        String sql = "UPDATE proveedores SET estado=? WHERE id=? AND estado<>?";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, estado);
                ps.setInt(2, id);
                ps.setString(3, estado);
                return ps.executeUpdate() == 1;
            }
        }
    }

    private Proveedores mapear(ResultSet rs) throws SQLException {
        Proveedores proveedor = new Proveedores();
        proveedor.setId(rs.getInt("id"));
        proveedor.setTipoDoc(rs.getString("tipo_doc"));
        proveedor.setNumDoc(rs.getString("num_doc"));
        proveedor.setNombre(rs.getString("nombre"));
        proveedor.setPersonaContacto(rs.getString("persona_contacto"));
        proveedor.setTelefono(rs.getString("telefono"));
        proveedor.setCorreo(rs.getString("correo"));
        proveedor.setDireccion(rs.getString("direccion"));
        proveedor.setObservaciones(rs.getString("observaciones"));
        proveedor.setEstado(rs.getString("estado"));
        proveedor.setFechaCreacion(rs.getTimestamp("fecha_creacion"));
        proveedor.setFechaActualizacion(rs.getTimestamp("fecha_actualizacion"));
        return proveedor;
    }

    private void enlazar(PreparedStatement ps, Proveedores proveedor) throws SQLException {
        ps.setString(1, proveedor.getTipoDoc());
        ps.setString(2, proveedor.getNumDoc());
        ps.setString(3, proveedor.getNombre());
        ps.setString(4, proveedor.getPersonaContacto());
        ps.setString(5, proveedor.getTelefono());
        ps.setString(6, proveedor.getCorreo());
        ps.setString(7, proveedor.getDireccion());
        ps.setString(8, proveedor.getObservaciones());
    }
}
