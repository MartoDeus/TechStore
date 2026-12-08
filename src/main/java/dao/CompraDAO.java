package dao;

import conexion.Conexion;
import java.sql.*;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import dto.CompraHistorialDTO;
import dto.DetalleCompraHistorialDTO;
import dto.UnidadCompraDTO;
import dto.ResumenHistorialComprasDTO;
import modelo.Compra;
import modelo.DetalleCompra;

/** Persiste cabecera, detalles y una fila por equipo en una transacción. */
public class CompraDAO {
    public int registrar(Compra compra) throws SQLException { return registrar(compra, 0); }

    public int registrar(Compra compra, int usuarioId) throws SQLException {
        String cabecera="INSERT INTO compras(id_proveedor,fecha_compra,tipo_comprobante,numero_comprobante,observaciones,total_equipos,importe_total,id_usuario_registro) VALUES(?,?,?,?,?,?,?,?)";
        String detalle="INSERT INTO detalle_compras(id_compra,nombre_producto,id_categoria,id_marca,cantidad,costo_unitario,precio_venta,subtotal) VALUES(?,?,?,?,?,?,?,?)";
        String unidad="INSERT INTO productos(nombre,tipo_registro,id_categoria,id_marca,id_detalle_compra,stock,precio,estado_comercial) VALUES(?,'PRODUCTO',?,?,?,1,?,'IDENTIFICACION_PENDIENTE')";
        try(Connection c=Conexion.getConexion()) {
            if(c==null)throw new SQLException("No hay conexión disponible.");
            boolean anterior=c.getAutoCommit(); c.setAutoCommit(false);
            try {
                try(PreparedStatement p=c.prepareStatement("SELECT id FROM proveedores WHERE id=? AND estado='ACTIVO' FOR UPDATE")){
                    p.setInt(1,compra.getIdProveedor());try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Selecciona un proveedor activo.");}
                }
                try(PreparedStatement p=c.prepareStatement(cabecera,Statement.RETURN_GENERATED_KEYS)){
                    p.setInt(1,compra.getIdProveedor());p.setTimestamp(2,Timestamp.valueOf(compra.getFechaCompra()));p.setString(3,compra.getTipoComprobante());p.setString(4,compra.getNumeroComprobante());p.setString(5,compra.getObservaciones());p.setInt(6,compra.getTotalEquipos());p.setBigDecimal(7,compra.getImporteTotal());if(usuarioId>0)p.setInt(8,usuarioId);else p.setNull(8,Types.INTEGER);p.executeUpdate();
                    try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("No se obtuvo el identificador de compra.");compra.setId(r.getInt(1));}
                }
                for(DetalleCompra d:compra.getDetalles()){
                    validarCatalogos(c,d);
                    int detalleId;
                    try(PreparedStatement p=c.prepareStatement(detalle,Statement.RETURN_GENERATED_KEYS)){
                        p.setInt(1,compra.getId());p.setString(2,d.getNombreProducto());p.setInt(3,d.getIdCategoria());p.setInt(4,d.getIdMarca());p.setInt(5,d.getCantidad());p.setBigDecimal(6,d.getCostoUnitario());p.setBigDecimal(7,d.getPrecioVenta());p.setBigDecimal(8,d.getSubtotal());p.executeUpdate();
                        try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("No se obtuvo el detalle de compra.");detalleId=r.getInt(1);}
                    }
                    try(PreparedStatement p=c.prepareStatement(unidad)){
                        for(int i=0;i<d.getCantidad();i++){
                            p.setString(1,d.getNombreProducto());p.setInt(2,d.getIdCategoria());p.setInt(3,d.getIdMarca());p.setInt(4,detalleId);p.setBigDecimal(5,d.getPrecioVenta());
                            if(p.executeUpdate()!=1)throw new SQLException("No se pudo generar cada equipo de la compra.");
                        }
                    }
                }
                c.commit();return compra.getId();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(anterior);}
        }
    }

    public List<CompraHistorialDTO> listarHistorial(LocalDate desde, LocalDate hasta, Integer proveedorId,
                                                     String estado, String criterio) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT c.id,c.id_proveedor,p.nombre AS proveedor,p.num_doc AS ruc,")
                .append("c.fecha_compra,c.tipo_comprobante,c.numero_comprobante,c.observaciones,c.total_equipos,")
                .append("c.importe_total,c.estado,c.fecha_registro,c.motivo_anulacion,c.fecha_anulacion,")
                .append("ua.nombre AS usuario_anulacion,ur.nombre AS usuario_registro FROM compras c ")
                .append("JOIN proveedores p ON p.id=c.id_proveedor LEFT JOIN usuarios ua ON ua.id=c.usuario_anulacion ")
                .append("LEFT JOIN usuarios ur ON ur.id=c.id_usuario_registro WHERE 1=1");
        List<Object> valores = new ArrayList<>();
        if (desde != null) { sql.append(" AND c.fecha_compra>=?"); valores.add(Timestamp.valueOf(desde.atStartOfDay())); }
        if (hasta != null) { sql.append(" AND c.fecha_compra<?"); valores.add(Timestamp.valueOf(hasta.plusDays(1).atStartOfDay())); }
        if (proveedorId != null && proveedorId > 0) { sql.append(" AND c.id_proveedor=?"); valores.add(proveedorId); }
        if (estado != null && !estado.isBlank() && !"TODOS".equals(estado)) { sql.append(" AND c.estado=?"); valores.add(estado); }
        if (criterio != null && !criterio.isBlank()) {
            sql.append(" AND (CAST(c.id AS CHAR) LIKE ? OR p.num_doc LIKE ? OR p.nombre LIKE ? OR c.numero_comprobante LIKE ?)");
            String patron = "%" + criterio.trim() + "%";
            valores.add(patron); valores.add(patron); valores.add(patron); valores.add(patron);
        }
        sql.append(" ORDER BY c.fecha_compra DESC,c.id DESC");
        List<CompraHistorialDTO> resultado = new ArrayList<>();
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                for (int i=0;i<valores.size();i++) ps.setObject(i+1,valores.get(i));
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) resultado.add(mapCompra(rs)); }
            }
        }
        return resultado;
    }

    public int contarHistorial(LocalDate desde, LocalDate hasta, Integer proveedorId, String estado, String criterio) throws SQLException {
        ConsultaHistorial q = consultaHistorial(desde, hasta, proveedorId, estado, criterio);
        String sql = "SELECT COUNT(*) FROM compras c JOIN proveedores p ON p.id=c.id_proveedor WHERE 1=1" + q.where;
        try (Connection con=Conexion.getConexion(); PreparedStatement ps=con.prepareStatement(sql)) {
            enlazar(ps,q.valores); try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getInt(1):0;}
        }
    }

    public List<CompraHistorialDTO> listarHistorial(LocalDate desde, LocalDate hasta, Integer proveedorId,
            String estado, String criterio, int first, int pageSize, String sortField, boolean ascending) throws SQLException {
        ConsultaHistorial q=consultaHistorial(desde,hasta,proveedorId,estado,criterio);
        String select="SELECT c.id,c.id_proveedor,p.nombre AS proveedor,p.num_doc AS ruc,c.fecha_compra,c.tipo_comprobante,"
                +"c.numero_comprobante,c.observaciones,c.total_equipos,c.importe_total,c.estado,c.fecha_registro,"
                +"c.motivo_anulacion,c.fecha_anulacion,ua.nombre AS usuario_anulacion,ur.nombre AS usuario_registro "
                +"FROM compras c JOIN proveedores p ON p.id=c.id_proveedor LEFT JOIN usuarios ua ON ua.id=c.usuario_anulacion "
                +"LEFT JOIN usuarios ur ON ur.id=c.id_usuario_registro WHERE 1=1";
        List<Object> valores=new ArrayList<>(q.valores);
        String order=switch(sortField==null?"":sortField){
            case "id" -> "c.id"; case "fechaCompra" -> "c.fecha_compra"; case "proveedor" -> "p.nombre";
            case "rucProveedor" -> "p.num_doc"; case "numeroComprobante" -> "c.numero_comprobante";
            case "totalEquipos" -> "c.total_equipos"; case "importeTotal" -> "c.importe_total";
            case "estado" -> "c.estado"; default -> "c.fecha_compra";
        };
        valores.add(pageSize); valores.add(first);
        List<CompraHistorialDTO> resultado=new ArrayList<>();
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(select+q.where+" ORDER BY "+order+(ascending?" ASC":" DESC")+",c.id DESC LIMIT ? OFFSET ?")){
            enlazar(ps,valores);try(ResultSet rs=ps.executeQuery()){while(rs.next())resultado.add(mapCompra(rs));}
        }
        return resultado;
    }

    public ResumenHistorialComprasDTO resumirHistorial(LocalDate desde, LocalDate hasta, Integer proveedorId,
            String estado, String criterio) throws SQLException {
        ConsultaHistorial q=consultaHistorial(desde,hasta,proveedorId,estado,criterio);
        String sql="SELECT COALESCE(SUM(c.estado='REGISTRADA'),0) AS vigentes,"
                +"COALESCE(SUM(CASE WHEN c.estado='REGISTRADA' THEN c.total_equipos ELSE 0 END),0) AS equipos,"
                +"COALESCE(SUM(CASE WHEN c.estado='REGISTRADA' THEN c.importe_total ELSE 0 END),0) AS importe,"
                +"COALESCE(SUM(c.estado='ANULADA'),0) AS anuladas FROM compras c JOIN proveedores p ON p.id=c.id_proveedor WHERE 1=1"+q.where;
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql)){
            enlazar(ps,q.valores);try(ResultSet rs=ps.executeQuery()){ResumenHistorialComprasDTO s=new ResumenHistorialComprasDTO();if(rs.next()){s.setComprasVigentes(rs.getInt("vigentes"));s.setEquiposVigentes(rs.getInt("equipos"));s.setImporteVigente(rs.getBigDecimal("importe"));s.setComprasAnuladas(rs.getInt("anuladas"));}return s;}
        }
    }

    private ConsultaHistorial consultaHistorial(LocalDate desde, LocalDate hasta, Integer proveedorId, String estado, String criterio) {
        StringBuilder where=new StringBuilder();List<Object> valores=new ArrayList<>();
        if(desde!=null){where.append(" AND c.fecha_compra>=?");valores.add(Timestamp.valueOf(desde.atStartOfDay()));}
        if(hasta!=null){where.append(" AND c.fecha_compra<?");valores.add(Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));}
        if(proveedorId!=null&&proveedorId>0){where.append(" AND c.id_proveedor=?");valores.add(proveedorId);}
        if(estado!=null&&!estado.isBlank()&&!"TODOS".equals(estado)){where.append(" AND c.estado=?");valores.add(estado);}
        if(criterio!=null&&!criterio.isBlank()){where.append(" AND (CAST(c.id AS CHAR) LIKE ? OR p.num_doc LIKE ? OR p.nombre LIKE ? OR c.numero_comprobante LIKE ?)");String patron="%"+criterio.trim()+"%";for(int i=0;i<4;i++)valores.add(patron);}
        return new ConsultaHistorial(where.toString(),valores);
    }

    private void enlazar(PreparedStatement ps,List<Object> valores)throws SQLException{for(int i=0;i<valores.size();i++)ps.setObject(i+1,valores.get(i));}
    private record ConsultaHistorial(String where,List<Object> valores){}

    public CompraHistorialDTO obtenerHistorial(int compraId) throws SQLException {
        List<CompraHistorialDTO> encontrados = listarPorId(compraId);
        if (encontrados.isEmpty()) return null;
        CompraHistorialDTO compra = encontrados.get(0);
        String sql = "SELECT d.id,d.nombre_producto,d.cantidad,d.costo_unitario,d.precio_venta,d.subtotal,"
                + "ca.nombre AS categoria,ma.nombre AS marca,p.id AS id_producto,p.codigo_inventario,p.numero_serie,p.estado_comercial "
                + "FROM detalle_compras d JOIN categorias ca ON ca.id=d.id_categoria JOIN marcas ma ON ma.id=d.id_marca "
                + "LEFT JOIN productos p ON p.id_detalle_compra=d.id WHERE d.id_compra=? ORDER BY d.id,p.id";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1,compraId);
                try (ResultSet rs = ps.executeQuery()) {
                    DetalleCompraHistorialDTO detalle = null;
                    int detalleId = -1;
                    while (rs.next()) {
                        int actual = rs.getInt("id");
                        if (actual != detalleId) {
                            detalle = new DetalleCompraHistorialDTO(); detalle.setId(actual);
                            detalle.setProducto(rs.getString("nombre_producto")); detalle.setCategoria(rs.getString("categoria"));
                            detalle.setMarca(rs.getString("marca")); detalle.setCantidad(rs.getInt("cantidad"));
                            detalle.setCostoUnitario(rs.getBigDecimal("costo_unitario")); detalle.setPrecioVenta(rs.getBigDecimal("precio_venta"));
                            detalle.setSubtotal(rs.getBigDecimal("subtotal")); compra.getDetalles().add(detalle); detalleId=actual;
                        }
                        int unidadId=rs.getInt("id_producto");
                        if (!rs.wasNull()) {
                            UnidadCompraDTO unidad=new UnidadCompraDTO(); unidad.setId(unidadId);
                            unidad.setCodigoInventario(rs.getString("codigo_inventario")); unidad.setNumeroSerie(rs.getString("numero_serie"));
                            unidad.setEstado(rs.getString("estado_comercial")); detalle.getUnidades().add(unidad);
                        }
                    }
                }
            }
        }
        return compra;
    }

    private List<CompraHistorialDTO> listarPorId(int id) throws SQLException {
        return listarHistorial(null,null,null,"TODOS",String.valueOf(id)).stream().filter(c->c.getId()==id).toList();
    }

    public void anular(int compraId, String motivo, int usuarioId) throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            boolean autocommit=con.getAutoCommit();
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED); con.setAutoCommit(false);
            try {
                try (PreparedStatement ps=con.prepareStatement("SELECT estado,total_equipos FROM compras WHERE id=? FOR UPDATE")) {
                    ps.setInt(1,compraId);
                    try(ResultSet rs=ps.executeQuery()) {
                        if(!rs.next())throw new IllegalArgumentException("La compra ya no existe.");
                        if(!"REGISTRADA".equals(rs.getString("estado")))throw new IllegalArgumentException("La compra ya fue anulada.");
                    }
                }
                int unidades=0;
                String lock="SELECT p.id,p.estado_comercial FROM detalle_compras d JOIN productos p ON p.id_detalle_compra=d.id "
                        + "WHERE d.id_compra=? ORDER BY p.id FOR UPDATE";
                try(PreparedStatement ps=con.prepareStatement(lock)) {
                    ps.setInt(1,compraId);
                    try(ResultSet rs=ps.executeQuery()) { while(rs.next()) {
                        int productoId=rs.getInt("id"); String estadoProducto=rs.getString("estado_comercial"); unidades++;
                        if(!"IDENTIFICACION_PENDIENTE".equals(estadoProducto)&&!"DISPONIBLE".equals(estadoProducto))
                            throw new IllegalArgumentException("No se puede anular: una unidad ya fue vendida, devuelta o cambió de estado.");
                        if(tieneMovimientoComercial(con,productoId))
                            throw new IllegalArgumentException("No se puede anular: una unidad tiene una venta o devolución registrada.");
                    }}
                }
                try(PreparedStatement ps=con.prepareStatement("SELECT total_equipos FROM compras WHERE id=?")) {
                    ps.setInt(1,compraId); try(ResultSet rs=ps.executeQuery()) {
                        if(!rs.next()||rs.getInt(1)!=unidades)throw new IllegalArgumentException("No se puede anular: el detalle de unidades está incompleto.");
                    }
                }
                try(PreparedStatement ps=con.prepareStatement("UPDATE compras SET estado='ANULADA',motivo_anulacion=?,fecha_anulacion=CURRENT_TIMESTAMP,usuario_anulacion=? WHERE id=? AND estado='REGISTRADA'")) {
                    ps.setString(1,motivo); ps.setInt(2,usuarioId); ps.setInt(3,compraId);
                    if(ps.executeUpdate()!=1)throw new IllegalArgumentException("La compra cambió de estado y no pudo anularse.");
                }
                try(PreparedStatement ps=con.prepareStatement("UPDATE productos p JOIN detalle_compras d ON d.id=p.id_detalle_compra SET p.estado_comercial='ANULADO' WHERE d.id_compra=? AND p.estado_comercial IN ('IDENTIFICACION_PENDIENTE','DISPONIBLE')")) {
                    ps.setInt(1,compraId); if(ps.executeUpdate()!=unidades)throw new SQLException("No se pudieron marcar todas las unidades de la compra como anuladas.");
                }
                con.commit();
            } catch(SQLException|RuntimeException e) { con.rollback(); throw e; }
            finally { con.setAutoCommit(autocommit); }
        }
    }

    private boolean tieneMovimientoComercial(Connection con,int productoId)throws SQLException {
        String sql="SELECT 1 FROM ventas v WHERE v.producto_id=? OR v.activo_id=? "
                + "UNION ALL SELECT 1 FROM detalle_venta d WHERE d.id_producto=? LIMIT 1";
        try(PreparedStatement ps=con.prepareStatement(sql)){ps.setInt(1,productoId);ps.setInt(2,productoId);ps.setInt(3,productoId);try(ResultSet rs=ps.executeQuery()){return rs.next();}}
    }

    private CompraHistorialDTO mapCompra(ResultSet rs)throws SQLException {
        CompraHistorialDTO c=new CompraHistorialDTO(); c.setId(rs.getInt("id")); c.setIdProveedor(rs.getInt("id_proveedor"));
        c.setProveedor(rs.getString("proveedor")); c.setRucProveedor(rs.getString("ruc"));
        Timestamp t=rs.getTimestamp("fecha_compra"); if(t!=null)c.setFechaCompra(t.toLocalDateTime());
        c.setTipoComprobante(rs.getString("tipo_comprobante")); c.setNumeroComprobante(rs.getString("numero_comprobante"));
        c.setObservaciones(rs.getString("observaciones")); c.setTotalEquipos(rs.getInt("total_equipos")); c.setImporteTotal(rs.getBigDecimal("importe_total"));
        c.setEstado(rs.getString("estado")); t=rs.getTimestamp("fecha_registro");if(t!=null)c.setFechaRegistro(t.toLocalDateTime());
        c.setMotivoAnulacion(rs.getString("motivo_anulacion"));t=rs.getTimestamp("fecha_anulacion");if(t!=null)c.setFechaAnulacion(t.toLocalDateTime());
        c.setUsuarioAnulacion(rs.getString("usuario_anulacion")); c.setUsuarioRegistro(rs.getString("usuario_registro")); return c;
    }
    private void validarCatalogos(Connection c,DetalleCompra d)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("SELECT id FROM categorias WHERE id=? AND tipo_registro='ACTIVO' FOR SHARE")){p.setInt(1,d.getIdCategoria());try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("La categoría seleccionada ya no está activa.");}}
        try(PreparedStatement p=c.prepareStatement("SELECT id FROM marcas WHERE id=? AND tipo_registro='MARCA' FOR SHARE")){p.setInt(1,d.getIdMarca());try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("La marca seleccionada ya no está activa.");}}
    }
}
