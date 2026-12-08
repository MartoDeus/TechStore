package dao;

import conexion.Conexion;
import modelo.Categoria;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoriaDAO {
    public List<Categoria> listarActivas() throws SQLException {
        List<Categoria> lista = new ArrayList<>();
        String sql = "SELECT id,nombre,descripcion FROM categorias WHERE tipo_registro='ACTIVO' ORDER BY nombre";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Categoria c = new Categoria(); c.setId(rs.getInt("id"));
                    c.setNombre(rs.getString("nombre")); c.setDescripcion(rs.getString("descripcion")); lista.add(c);
                }
            }
        }
        return lista;
    }
    public Categoria obtenerPorId(int id) throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement("SELECT id,nombre,descripcion FROM categorias WHERE id=? AND tipo_registro='ACTIVO'")) {
                ps.setInt(1,id); try (ResultSet rs=ps.executeQuery()) {
                    if (!rs.next()) return null;
                    Categoria c=new Categoria(); c.setId(rs.getInt("id")); c.setNombre(rs.getString("nombre")); c.setDescripcion(rs.getString("descripcion")); return c;
                }
            }
        }
    }
    public boolean guardar(Categoria c) throws SQLException {
        try (Connection con=Conexion.getConexion()) {
            if(con==null) throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("INSERT INTO categorias(nombre,descripcion,tipo_registro) VALUES(?,?,'ACTIVO')")) {
                ps.setString(1,c.getNombre()); ps.setString(2,c.getDescripcion()); return ps.executeUpdate()==1;
            }
        }
    }
    public boolean actualizar(Categoria c) throws SQLException {
        try(Connection con=Conexion.getConexion()) {
            if(con==null) throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("UPDATE categorias SET nombre=?,descripcion=? WHERE id=? AND tipo_registro='ACTIVO'")) {
                ps.setString(1,c.getNombre()); ps.setString(2,c.getDescripcion()); ps.setInt(3,c.getId()); return ps.executeUpdate()==1;
            }
        }
    }
    public boolean eliminar(int id) throws SQLException {
        try(Connection con=Conexion.getConexion()) {
            if(con==null) throw new SQLException("No hay conexión disponible.");
            boolean anterior=con.getAutoCommit(); con.setAutoCommit(false);
            try {
                try(PreparedStatement ps=con.prepareStatement("SELECT id FROM categorias WHERE id=? AND tipo_registro='ACTIVO' FOR UPDATE")) {
                    ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){if(!rs.next()){con.commit();return false;}}
                }
                try(PreparedStatement ps=con.prepareStatement("SELECT 1 FROM productos WHERE id_categoria=? UNION ALL SELECT 1 FROM detalle_compras WHERE id_categoria=? LIMIT 1")) {
                    ps.setInt(1,id); ps.setInt(2,id);
                    try(ResultSet rs=ps.executeQuery()){if(rs.next())throw new SQLException("La categoría está vinculada a productos o compras históricas.","23000");}
                }
                try(PreparedStatement ps=con.prepareStatement("DELETE FROM categorias WHERE id=? AND tipo_registro='ACTIVO'")) {
                    ps.setInt(1,id); boolean eliminado=ps.executeUpdate()==1; con.commit(); return eliminado;
                }
            } catch(SQLException|RuntimeException e){con.rollback();throw e;}
            finally {con.setAutoCommit(anterior);}
        }
    }
}
