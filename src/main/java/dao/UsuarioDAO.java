package dao;

import conexion.Conexion;
import modelo.Usuario;
import seguridad.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class UsuarioDAO {

    public Usuario buscarPorCredenciales(String identificador, String password) throws SQLException {
        String sql = "SELECT u.id, u.nombre, u.email, u.clave, u.id_rol, r.nombre AS nombre_rol "
                + "FROM usuarios u JOIN roles r ON r.id=u.id_rol "
                + "WHERE (u.email=? OR u.nombre=?) AND u.estado='ACTIVO' ORDER BY u.id LIMIT 1";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, identificador);
                ps.setString(2, identificador);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !PasswordUtil.verificar(rs.getString("clave"), password)) return null;
                    Usuario u = new Usuario();
                    u.setId(rs.getInt("id"));
                    u.setNombre(rs.getString("nombre"));
                    u.setEmail(rs.getString("email"));
                    u.setIdRol(rs.getInt("id_rol"));
                    u.setNombreRol(rs.getString("nombre_rol"));
                    u.setEstado("ACTIVO");
                    return u;
                }
            }
        }
    }

    public boolean guardar(Usuario u) throws SQLException {
        String sql = "INSERT INTO usuarios (nombre,email,clave,id_rol) VALUES (?,?,?,?)";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, u.getNombre());
                ps.setString(2, u.getEmail());
                ps.setString(3, PasswordUtil.hash(u.getClave()));
                ps.setInt(4, u.getIdRol());
                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean actualizar(Usuario u, String nuevaClave) throws SQLException {
        boolean cambiarClave = nuevaClave != null && !nuevaClave.isBlank();
        String sql = cambiarClave
                ? "UPDATE usuarios SET nombre=?,email=?,clave=?,id_rol=? WHERE id=?"
                : "UPDATE usuarios SET nombre=?,email=?,id_rol=? WHERE id=?";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean anterior=con.getAutoCommit();con.setAutoCommit(false);
            try {
                int rolActual;String estadoActual;
                try(PreparedStatement lock=con.prepareStatement("SELECT u.id_rol,u.estado FROM usuarios u WHERE u.id=? FOR UPDATE")){
                    lock.setInt(1,u.getId());try(ResultSet rs=lock.executeQuery()){if(!rs.next()){con.rollback();return false;}rolActual=rs.getInt(1);estadoActual=rs.getString(2);}
                }
                if("ACTIVO".equals(estadoActual)&&"Administrador".equals(nombreRol(con,rolActual))&&
                        !"Administrador".equals(nombreRol(con,u.getIdRol()))&&contarAdministradoresActivosBloqueados(con)<=1)
                    throw new SQLException("Debe permanecer al menos un administrador activo.","45000");
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, u.getNombre());
                ps.setString(2, u.getEmail());
                if (cambiarClave) {
                    ps.setString(3, PasswordUtil.hash(nuevaClave));
                    ps.setInt(4, u.getIdRol());
                    ps.setInt(5, u.getId());
                } else {
                    ps.setInt(3, u.getIdRol());
                    ps.setInt(4, u.getId());
                }
                    boolean ok=ps.executeUpdate()==1;con.commit();return ok;
                }
            }catch(SQLException|RuntimeException e){con.rollback();throw e;}finally{con.setAutoCommit(anterior);}
        }
    }

    public Usuario obtenerPorId(int id) throws SQLException {
        String sql = "SELECT u.id,u.nombre,u.email,u.id_rol,u.estado,r.nombre AS nombre_rol "
                + "FROM usuarios u JOIN roles r ON r.id=u.id_rol WHERE u.id=?";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    Usuario u = new Usuario();
                    u.setId(rs.getInt("id")); u.setNombre(rs.getString("nombre"));
                    u.setEmail(rs.getString("email")); u.setIdRol(rs.getInt("id_rol"));
                    u.setNombreRol(rs.getString("nombre_rol"));
                    u.setEstado(rs.getString("estado"));
                    return u;
                }
            }
        }
    }

    public List<Usuario> listarTodos() throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT u.id,u.nombre,u.email,u.id_rol,u.estado,r.nombre AS nombre_rol "
                + "FROM usuarios u JOIN roles r ON r.id=u.id_rol ORDER BY u.id DESC";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Usuario u = new Usuario();
                    u.setId(rs.getInt("id")); u.setNombre(rs.getString("nombre"));
                    u.setEmail(rs.getString("email")); u.setIdRol(rs.getInt("id_rol"));
                    u.setNombreRol(rs.getString("nombre_rol")); u.setEstado(rs.getString("estado")); lista.add(u);
                }
            }
        }
        return lista;
    }

    public int contar(String criterio,Integer rolId,String estado) throws SQLException {
        StringBuilder sql=new StringBuilder("SELECT COUNT(*) FROM usuarios u JOIN roles r ON r.id=u.id_rol WHERE 1=1");
        List<Object> a=filtros(sql,criterio,rolId,estado);
        try(Connection con=Conexion.getConexion()){if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql.toString())){enlazar(ps,a);try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1);}}}
    }
    public int[] resumen() throws SQLException {
        try(Connection con=Conexion.getConexion()){if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement("SELECT COUNT(*),SUM(estado='ACTIVO'),SUM(estado='INACTIVO') FROM usuarios");ResultSet rs=ps.executeQuery()){rs.next();return new int[]{rs.getInt(1),rs.getInt(2),rs.getInt(3)};}}
    }
    public List<Usuario> buscarPagina(String criterio,Integer rolId,String estado,int first,int size,String sort,boolean asc)throws SQLException {
        StringBuilder sql=new StringBuilder("SELECT u.id,u.nombre,u.email,u.id_rol,u.estado,r.nombre AS nombre_rol FROM usuarios u JOIN roles r ON r.id=u.id_rol WHERE 1=1");List<Object>a=filtros(sql,criterio,rolId,estado);
        String order=switch(sort==null?"":sort){case "nombre"->"u.nombre";case "email"->"u.email";case "nombreRol"->"r.nombre";case "estado"->"u.estado";default->"u.id";};sql.append(" ORDER BY ").append(order).append(asc?" ASC":" DESC").append(",u.id DESC LIMIT ? OFFSET ?");a.add(size);a.add(first);
        try(Connection con=Conexion.getConexion()){if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql.toString())){enlazar(ps,a);List<Usuario> out=new ArrayList<>();try(ResultSet rs=ps.executeQuery()){while(rs.next()){Usuario u=new Usuario();u.setId(rs.getInt("id"));u.setNombre(rs.getString("nombre"));u.setEmail(rs.getString("email"));u.setIdRol(rs.getInt("id_rol"));u.setNombreRol(rs.getString("nombre_rol"));u.setEstado(rs.getString("estado"));out.add(u);}}return out;}}
    }
    private List<Object> filtros(StringBuilder sql,String criterio,Integer rolId,String estado){List<Object>a=new ArrayList<>();if(criterio!=null&&!criterio.isBlank()){String p="%"+criterio.trim()+"%";sql.append(" AND (u.nombre LIKE ? OR u.email LIKE ?)");a.add(p);a.add(p);}if(rolId!=null&&rolId>0){sql.append(" AND u.id_rol=?");a.add(rolId);}if(estado!=null&&!estado.isBlank()&&!"TODOS".equals(estado)){sql.append(" AND u.estado=?");a.add(estado);}return a;}
    private void enlazar(PreparedStatement ps,List<Object>a)throws SQLException{for(int i=0;i<a.size();i++)ps.setObject(i+1,a.get(i));}
    public Usuario usuarioActivoPorId(int id)throws SQLException{return obtenerPorIdEstado(id,true);}
    private Usuario obtenerPorIdEstado(int id,boolean activo)throws SQLException{
        String sql="SELECT u.id,u.nombre,u.email,u.id_rol,u.estado,r.nombre AS nombre_rol FROM usuarios u JOIN roles r ON r.id=u.id_rol WHERE u.id=?"+(activo?" AND u.estado='ACTIVO'":"");
        try(Connection con=Conexion.getConexion()){if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql)){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(!rs.next())return null;Usuario u=new Usuario();u.setId(rs.getInt("id"));u.setNombre(rs.getString("nombre"));u.setEmail(rs.getString("email"));u.setIdRol(rs.getInt("id_rol"));u.setEstado(rs.getString("estado"));u.setNombreRol(rs.getString("nombre_rol"));return u;}}}
    }
    public boolean cambiarEstado(int id,String estado,int actorId)throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean anterior=con.getAutoCommit();con.setAutoCommit(false);
            try {
                int rol=0;String previo=null;
                try(PreparedStatement ps=con.prepareStatement("SELECT id_rol,estado FROM usuarios WHERE id=? FOR UPDATE")){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(!rs.next()){con.commit();return false;}rol=rs.getInt(1);previo=rs.getString(2);}}
                if("INACTIVO".equals(estado)&&"ACTIVO".equals(previo)){
                    if(actorId==id)throw new SQLException("No puedes desactivar tu propia cuenta durante la sesión.","45000");
                    if("Administrador".equals(nombreRol(con,rol))&&contarAdministradoresActivosBloqueados(con)<=1)throw new SQLException("Debe permanecer al menos un administrador activo.","45000");
                }
                try(PreparedStatement ps=con.prepareStatement("UPDATE usuarios SET estado=? WHERE id=? AND estado<>?")){ps.setString(1,estado);ps.setInt(2,id);ps.setString(3,estado);boolean ok=ps.executeUpdate()==1;con.commit();return ok;}
            }catch(SQLException|RuntimeException e){con.rollback();throw e;}finally{con.setAutoCommit(anterior);}
        }
    }
    private int contarAdministradoresActivosBloqueados(Connection con)throws SQLException{
        try(PreparedStatement ps=con.prepareStatement("SELECT u.id FROM usuarios u JOIN roles r ON r.id=u.id_rol WHERE u.estado='ACTIVO' AND r.nombre='Administrador' ORDER BY u.id FOR UPDATE");ResultSet rs=ps.executeQuery()){int n=0;while(rs.next())n++;return n;}
    }
    private String nombreRol(Connection con,int id)throws SQLException{try(PreparedStatement ps=con.prepareStatement("SELECT nombre FROM roles WHERE id=?")){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getString(1):"";}}}

    public Map<Integer, String> listarRoles() throws SQLException {
        Map<Integer, String> roles = new LinkedHashMap<>();
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement("SELECT id,nombre FROM roles ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) roles.put(rs.getInt("id"), rs.getString("nombre"));
            }
        }
        return roles;
    }
}
