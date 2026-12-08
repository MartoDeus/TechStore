package dao;

import conexion.Conexion;
import modelo.Cliente;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Reutiliza clientes como empleados y deja los clientes comerciales intactos. */
public class ClienteDAO {
    private static final String CAMPOS="id,tipo_doc,razon_soc,num_doc,telefono,direccion,estado";
    public List<Cliente> listarTodos() throws SQLException {
        List<Cliente> lista=new ArrayList<>();
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT "+CAMPOS+" FROM clientes WHERE tipo_registro='EMPLEADO' ORDER BY razon_soc");ResultSet rs=ps.executeQuery()){
                while(rs.next())lista.add(mapear(rs));
            }
        }return lista;
    }
    /** Consulta clientes comerciales sin mezclarlos con las filas de empleados. */
    public List<Cliente> listarClientesComerciales() throws SQLException {
        List<Cliente> lista = new ArrayList<>();
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT " + CAMPOS + " FROM clientes WHERE tipo_registro='CLIENTE' ORDER BY razon_soc,id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }
    public List<Cliente> listarClientesComercialesActivos() throws SQLException {
        List<Cliente> lista=new ArrayList<>();
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT "+CAMPOS+" FROM clientes WHERE tipo_registro='CLIENTE' AND estado='ACTIVO' ORDER BY razon_soc,id");ResultSet rs=ps.executeQuery()){while(rs.next())lista.add(mapear(rs));}
        }return lista;
    }
    public int[] resumirClientesComerciales() throws SQLException {
        try(Connection con=Conexion.getConexion()) {
            if(con==null) throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT COUNT(*),SUM(estado='ACTIVO'),SUM(estado='INACTIVO') FROM clientes WHERE tipo_registro='CLIENTE'");ResultSet rs=ps.executeQuery()){rs.next(); return new int[]{rs.getInt(1),rs.getInt(2),rs.getInt(3)};}
        }
    }
    public int contarClientesComerciales(String criterio,String estado) throws SQLException {
        StringBuilder sql=new StringBuilder("SELECT COUNT(*) FROM clientes WHERE tipo_registro='CLIENTE'");
        List<Object> args=filtrosCliente(sql,criterio,estado);
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql.toString())){enlazar(ps,args);try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1);}}
        }
    }
    public List<Cliente> buscarClientesComerciales(String criterio,String estado,int first,int size,String sort,boolean asc) throws SQLException {
        StringBuilder sql=new StringBuilder("SELECT ").append(CAMPOS).append(" FROM clientes WHERE tipo_registro='CLIENTE'");
        List<Object> args=filtrosCliente(sql,criterio,estado);
        String order=switch(sort==null?"":sort){case "tipoDoc"->"tipo_doc";case "numDoc"->"num_doc";case "razonSoc"->"razon_soc";case "telefono"->"telefono";case "direccion"->"direccion";case "estado"->"estado";default->"razon_soc";};
        sql.append(" ORDER BY ").append(order).append(asc?" ASC":" DESC").append(",id ASC LIMIT ? OFFSET ?");args.add(size);args.add(first);
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql.toString())){enlazar(ps,args);List<Cliente> out=new ArrayList<>();try(ResultSet rs=ps.executeQuery()){while(rs.next())out.add(mapear(rs));}return out;}
        }
    }
    private List<Object> filtrosCliente(StringBuilder sql,String criterio,String estado){
        List<Object> args=new ArrayList<>();if(criterio!=null&&!criterio.isBlank()){String p="%"+criterio.trim()+"%";sql.append(" AND (num_doc LIKE ? OR razon_soc LIKE ?)");args.add(p);args.add(p);}
        if(estado!=null&&!estado.isBlank()&&!"TODOS".equals(estado)){sql.append(" AND estado=?");args.add(estado);}return args;
    }
    private void enlazar(PreparedStatement ps,List<Object> args)throws SQLException{for(int i=0;i<args.size();i++)ps.setObject(i+1,args.get(i));}
    public Cliente obtenerClienteComercial(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement("SELECT "+CAMPOS+" FROM clientes WHERE id=? AND tipo_registro='CLIENTE'")){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next()?mapear(rs):null;}}
        }
    }
    public Cliente obtenerPorId(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement("SELECT "+CAMPOS+" FROM clientes WHERE id=? AND tipo_registro='EMPLEADO'")){
                ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){return rs.next()?mapear(rs):null;}
            }
        }
    }
    public boolean guardar(Cliente c)throws SQLException{
        String sql="INSERT INTO clientes(tipo_doc,razon_soc,num_doc,telefono,direccion,tipo_registro) VALUES(?,?,?,?,?,'EMPLEADO')";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){bind(ps,c);return ps.executeUpdate()==1;}
        }
    }
    /** Registra una persona comercial, sin convertirla en empleado. */
    public boolean guardarClienteComercial(Cliente cliente) throws SQLException {
        String sql="INSERT INTO clientes(tipo_doc,razon_soc,num_doc,telefono,direccion,tipo_registro,estado) VALUES(?,?,?,?,?,'CLIENTE',?)";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){
                bind(ps,cliente);ps.setString(6,estadoCliente(cliente.getEstado()));
                return ps.executeUpdate()==1;
            }
        }
    }
    public boolean actualizarClienteComercial(Cliente c)throws SQLException{
        String sql="UPDATE clientes SET tipo_doc=?,razon_soc=?,num_doc=?,telefono=?,direccion=?,estado=? WHERE id=? AND tipo_registro='CLIENTE'";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");try(PreparedStatement ps=con.prepareStatement(sql)){bind(ps,c);ps.setString(6,estadoCliente(c.getEstado()));ps.setInt(7,c.getId());return ps.executeUpdate()==1;}
        }
    }
    public boolean actualizarEstadoClienteComercial(int id,String estado)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");String s=estadoCliente(estado);try(PreparedStatement ps=con.prepareStatement("UPDATE clientes SET estado=? WHERE id=? AND tipo_registro='CLIENTE' AND estado<>?")){ps.setString(1,s);ps.setInt(2,id);ps.setString(3,s);return ps.executeUpdate()==1;}
        }
    }
    private String estadoCliente(String estado)throws SQLException{if(!"ACTIVO".equals(estado)&&!"INACTIVO".equals(estado))throw new SQLException("Estado de cliente inválido.");return estado;}
    public boolean actualizar(Cliente c)throws SQLException{
        String sql="UPDATE clientes SET tipo_doc=?,razon_soc=?,num_doc=?,telefono=?,direccion=? WHERE id=? AND tipo_registro='EMPLEADO'";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){bind(ps,c);ps.setInt(6,c.getId());return ps.executeUpdate()==1;}
        }
    }
    public boolean eliminar(int id)throws SQLException{
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            boolean anterior=con.getAutoCommit();con.setAutoCommit(false);
            try{
                try(PreparedStatement ps=con.prepareStatement("SELECT id FROM clientes WHERE id=? AND tipo_registro='EMPLEADO' FOR UPDATE")){
                    ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(!rs.next()){con.commit();return false;}}
                }
                try(PreparedStatement ps=con.prepareStatement("SELECT 1 FROM ventas WHERE empleado_id=? LIMIT 1")){
                    ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(rs.next())throw new SQLException("El empleado tiene ventas o asignaciones históricas vinculadas.","23000");}
                }
                try(PreparedStatement ps=con.prepareStatement("DELETE FROM clientes WHERE id=? AND tipo_registro='EMPLEADO'")){ps.setInt(1,id);boolean eliminado=ps.executeUpdate()==1;con.commit();return eliminado;}
            }catch(SQLException|RuntimeException e){con.rollback();throw e;}finally{con.setAutoCommit(anterior);}
        }
    }
    private Cliente mapear(ResultSet rs)throws SQLException{
        Cliente c=new Cliente();c.setId(rs.getInt("id"));c.setTipoDoc(rs.getString("tipo_doc"));c.setRazonSoc(rs.getString("razon_soc"));c.setNumDoc(rs.getString("num_doc"));c.setTelefono(rs.getString("telefono"));c.setDireccion(rs.getString("direccion"));c.setEstado(rs.getString("estado"));return c;
    }
    private void bind(PreparedStatement ps,Cliente c)throws SQLException{
        ps.setString(1,c.getTipoDoc());ps.setString(2,c.getRazonSoc());ps.setString(3,c.getNumDoc());ps.setString(4,c.getTelefono());ps.setString(5,c.getDireccion());
    }
}
