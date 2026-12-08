package dao;

import conexion.Conexion;
import modelo.Activo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ActivoDAO {
    private static final String SELECT="SELECT p.id,p.nombre,p.codigo_inventario,p.numero_serie,p.modelo,p.id_categoria,c.nombre AS nombre_categoria,p.id_marca,m.nombre AS nombre_marca,p.estado_operativo FROM productos p LEFT JOIN categorias c ON c.id=p.id_categoria LEFT JOIN marcas m ON m.id=p.id_marca WHERE p.tipo_registro='ACTIVO' ";

    public List<Activo> listarTodos()throws SQLException{
        List<Activo> lista=new ArrayList<>();try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(SELECT+"ORDER BY p.id DESC");ResultSet rs=ps.executeQuery()){while(rs.next())lista.add(mapear(rs));}
        }return lista;
    }
    public Activo obtenerPorId(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(SELECT+"AND p.id=?")){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next()?mapear(rs):null;}}
        }
    }
    public boolean referenciasValidas(Activo activo)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            return categoriaActiva(con,activo.getIdCategoria())&&marcaValida(con,activo.getIdMarca());
        }
    }
    public boolean guardar(Activo a)throws SQLException{
        return guardarConId(a)>0;
    }
    public int guardarConId(Activo a)throws SQLException{
        String sql="INSERT INTO productos(nombre,tipo_registro,codigo_inventario,numero_serie,modelo,id_categoria,id_marca,estado_operativo) VALUES(?,'ACTIVO',?,?,?,?,?,?)";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            if(!categoriaActiva(con,a.getIdCategoria())||!marcaValida(con,a.getIdMarca()))return 0;
            try(PreparedStatement ps=con.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){ps.setString(1,a.getNombre());ps.setString(2,a.getCodigoInventario());ps.setString(3,a.getNumeroSerie());ps.setString(4,a.getModelo());ps.setInt(5,a.getIdCategoria());setNullableInt(ps,6,a.getIdMarca());ps.setString(7,a.getEstadoOperativo());if(ps.executeUpdate()!=1)return 0;try(ResultSet keys=ps.getGeneratedKeys()){return keys.next()?keys.getInt(1):0;}}
        }
    }
    public boolean actualizar(Activo a)throws SQLException{
        String sql="UPDATE productos SET nombre=?,codigo_inventario=?,numero_serie=?,modelo=?,id_categoria=?,id_marca=?,estado_operativo=? WHERE id=? AND tipo_registro='ACTIVO' AND (?<>'BAJA' OR NOT EXISTS (SELECT 1 FROM ventas v WHERE v.activo_vigente_id=?))";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            if(!categoriaActiva(con,a.getIdCategoria())||!marcaValida(con,a.getIdMarca()))return false;
            try(PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,a.getNombre());ps.setString(2,a.getCodigoInventario());ps.setString(3,a.getNumeroSerie());ps.setString(4,a.getModelo());ps.setInt(5,a.getIdCategoria());setNullableInt(ps,6,a.getIdMarca());ps.setString(7,a.getEstadoOperativo());ps.setInt(8,a.getId());ps.setString(9,a.getEstadoOperativo());ps.setInt(10,a.getId());return ps.executeUpdate()==1;}
        }
    }
    /** Baja lógica: conserva la fila y todo su historial de asignaciones. */
    public boolean eliminar(int id)throws SQLException{
        String sql="UPDATE productos SET estado_operativo='BAJA' WHERE id=? AND tipo_registro='ACTIVO' AND NOT EXISTS (SELECT 1 FROM ventas v WHERE v.activo_vigente_id=?)";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){ps.setInt(1,id);ps.setInt(2,id);return ps.executeUpdate()==1;}
        }
    }
    private void setNullableInt(PreparedStatement ps,int index,Integer value)throws SQLException{if(value==null)ps.setNull(index,Types.INTEGER);else ps.setInt(index,value);}
    private boolean categoriaActiva(Connection con,int id)throws SQLException{return existeTipo(con,"SELECT 1 FROM categorias WHERE id=? AND tipo_registro='ACTIVO'",id);}
    private boolean marcaValida(Connection con,Integer id)throws SQLException{return id==null||existeTipo(con,"SELECT 1 FROM marcas WHERE id=? AND tipo_registro='MARCA'",id);}
    private boolean existeTipo(Connection con,String sql,int id)throws SQLException{try(PreparedStatement ps=con.prepareStatement(sql)){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next();}}}
    private Activo mapear(ResultSet rs)throws SQLException{
        Activo a=new Activo();a.setId(rs.getInt("id"));a.setNombre(rs.getString("nombre"));a.setCodigoInventario(rs.getString("codigo_inventario"));a.setNumeroSerie(rs.getString("numero_serie"));a.setModelo(rs.getString("modelo"));int cat=rs.getInt("id_categoria");a.setIdCategoria(rs.wasNull()?null:cat);a.setNombreCategoria(rs.getString("nombre_categoria"));int marca=rs.getInt("id_marca");a.setIdMarca(rs.wasNull()?null:marca);a.setNombreMarca(rs.getString("nombre_marca"));a.setEstadoOperativo(rs.getString("estado_operativo"));return a;
    }
}
