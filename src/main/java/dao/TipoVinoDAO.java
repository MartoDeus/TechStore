package dao;

import conexion.Conexion;
import modelo.TipoVino;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Acceso al catálogo de marcas conservando su modelo interno heredado. */
public class TipoVinoDAO {
    public boolean guardar(TipoVino t)throws SQLException{
        String sql="INSERT INTO marcas(nombre,descripcion,origen,tipo_registro) VALUES(?,?,?,'MARCA')";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,t.getNombre());ps.setString(2,t.getDescripcion());ps.setString(3,t.getOrigen());return ps.executeUpdate()==1;}
        }
    }
    public List<TipoVino> listarTodos()throws SQLException{
        List<TipoVino> lista=new ArrayList<>();
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT id,nombre,descripcion,origen FROM marcas WHERE tipo_registro='MARCA' ORDER BY nombre");ResultSet rs=ps.executeQuery()){
                while(rs.next())lista.add(mapear(rs));
            }
        }return lista;
    }
    public TipoVino obtenerPorId(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT id,nombre,descripcion,origen FROM marcas WHERE id=? AND tipo_registro='MARCA'")){
                ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next()?mapear(rs):null;}
            }
        }
    }
    public boolean actualizar(TipoVino t)throws SQLException{
        String sql="UPDATE marcas SET nombre=?,descripcion=?,origen=? WHERE id=? AND tipo_registro='MARCA'";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,t.getNombre());ps.setString(2,t.getDescripcion());ps.setString(3,t.getOrigen());ps.setInt(4,t.getId());return ps.executeUpdate()==1;}
        }
    }
    public boolean eliminar(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            boolean anterior=con.getAutoCommit();con.setAutoCommit(false);
            try{
                try(PreparedStatement ps=con.prepareStatement("SELECT id FROM marcas WHERE id=? AND tipo_registro='MARCA' FOR UPDATE")){
                    ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(!rs.next()){con.commit();return false;}}
                }
                try(PreparedStatement ps=con.prepareStatement("SELECT 1 FROM productos WHERE id_marca=? UNION ALL SELECT 1 FROM detalle_compras WHERE id_marca=? LIMIT 1")){
                    ps.setInt(1,id);ps.setInt(2,id);try(ResultSet rs=ps.executeQuery()){if(rs.next())throw new SQLException("La marca está vinculada a productos o compras históricas.","23000");}
                }
                try(PreparedStatement ps=con.prepareStatement("DELETE FROM marcas WHERE id=? AND tipo_registro='MARCA'")){ps.setInt(1,id);boolean eliminada=ps.executeUpdate()==1;con.commit();return eliminada;}
            }catch(SQLException|RuntimeException e){con.rollback();throw e;}finally{con.setAutoCommit(anterior);}
        }
    }
    private TipoVino mapear(ResultSet rs)throws SQLException{TipoVino t=new TipoVino();t.setId(rs.getInt("id"));t.setNombre(rs.getString("nombre"));t.setDescripcion(rs.getString("descripcion"));t.setOrigen(rs.getString("origen"));return t;}
}
