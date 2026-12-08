package dao;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import conexion.Conexion;
import dto.ProductoInventarioDTO;
import dto.ProductoVentaGrupoDTO;
import dto.ResumenInventarioComercialDTO;
import modelo.Producto;

public class ProductoDAO {
    public static final String CONDICION_UNIDAD_VENDIBLE = "p.estado_comercial='DISPONIBLE' AND p.stock=1 "
            + "AND p.codigo_inventario IS NOT NULL AND TRIM(p.codigo_inventario)<>'' "
            + "AND p.numero_serie IS NOT NULL AND TRIM(p.numero_serie)<>'' AND p.precio>0";

    public List<String> sugerirNombresComerciales(String criterio) throws SQLException {
        List<String> nombres=new ArrayList<>();
        String sql="SELECT DISTINCT nombre FROM productos WHERE tipo_registro='PRODUCTO' AND LOWER(nombre) LIKE ? ORDER BY nombre LIMIT 20";
        try(Connection con=Conexion.getConexion()){
            if(con==null)throw new SQLException("No hay conexión disponible.");
            try(PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,"%"+(criterio==null?"":criterio.trim().toLowerCase(java.util.Locale.ROOT))+"%");try(ResultSet rs=ps.executeQuery()){while(rs.next())nombres.add(rs.getString(1));}}
        }
        return nombres;
    }

    /** Consulta exclusivamente los productos comerciales y no los activos tecnológicos. */
    public List<ProductoInventarioDTO> listarInventarioComercial() throws SQLException {
        List<ProductoInventarioDTO> lista = new ArrayList<>();
        String sql = "SELECT p.id,p.nombre,COALESCE(cat.nombre,p.categoria) AS categoria,p.precio,p.stock,"
                + "p.id_categoria,p.id_marca,cepa.nombre AS variedad,p.codigo_inventario,p.numero_serie,m.nombre AS marca,p.estado_comercial,"
                + "dc.costo_unitario,co.id AS id_compra,co.numero_comprobante,co.fecha_compra,pr.nombre AS proveedor_origen,"
                + "(EXISTS (SELECT 1 FROM detalle_venta dv WHERE dv.id_producto=p.id) OR "
                + "EXISTS (SELECT 1 FROM ventas vh WHERE vh.producto_id=p.id AND vh.tipo_registro='VENTA') OR "
                + "EXISTS (SELECT 1 FROM devoluciones_comerciales r JOIN detalle_venta dv2 ON dv2.id=r.id_detalle_venta WHERE dv2.id_producto=p.id)) AS tiene_movimientos "
                + "FROM productos p LEFT JOIN cepas cepa ON cepa.id=p.idCepa "
                + "LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "LEFT JOIN marcas m ON m.id=p.id_marca "
                + "LEFT JOIN detalle_compras dc ON dc.id=p.id_detalle_compra "
                + "LEFT JOIN compras co ON co.id=dc.id_compra "
                + "LEFT JOIN proveedores pr ON pr.id=co.id_proveedor "
                + "WHERE p.tipo_registro='PRODUCTO' ORDER BY p.nombre,p.id";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductoInventarioDTO producto = new ProductoInventarioDTO();
                    producto.setId(rs.getInt("id"));
                    producto.setNombre(rs.getString("nombre"));
                    producto.setCategoria(rs.getString("categoria"));
                    producto.setVariedad(rs.getString("variedad"));
                    producto.setMarca(rs.getString("marca"));
                    producto.setCodigoInventario(rs.getString("codigo_inventario"));
                    producto.setNumeroSerie(rs.getString("numero_serie"));
                    producto.setPrecio(rs.getDouble("precio"));
                    producto.setStock(rs.getInt("stock"));
                    producto.setEstadoComercial(rs.getString("estado_comercial"));
                    producto.setIdCategoria(rs.getInt("id_categoria"));
                    producto.setIdMarca(rs.getInt("id_marca"));
                    producto.setCostoUnitarioCompra(rs.getBigDecimal("costo_unitario"));
                    producto.setIdCompra(rs.getInt("id_compra"));
                    producto.setNumeroComprobanteCompra(rs.getString("numero_comprobante"));
                    producto.setFechaAdquisicion(rs.getTimestamp("fecha_compra"));
                    producto.setProveedorOrigen(rs.getString("proveedor_origen"));
                    producto.setTieneMovimientos(rs.getBoolean("tiene_movimientos"));
                    lista.add(producto);
                }
            }
        }
        return lista;
    }

    public int contarInventarioComercial(String criterio,String categoria,String marca,String estado) throws SQLException {
        FiltroInventario f=filtroInventario(criterio,categoria,marca,estado);
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement("SELECT COUNT(*) FROM productos p WHERE p.tipo_registro='PRODUCTO'"+f.where)){
            enlazar(ps,f.valores);try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getInt(1):0;}
        }
    }

    public List<ProductoInventarioDTO> listarInventarioComercial(String criterio,String categoria,String marca,String estado,
            int first,int pageSize,String sortField,boolean ascending) throws SQLException {
        FiltroInventario f=filtroInventario(criterio,categoria,marca,estado);
        String select="SELECT p.id,p.nombre,COALESCE(cat.nombre,p.categoria) AS categoria,p.precio,p.stock,p.id_categoria,p.id_marca,"
                +"cepa.nombre AS variedad,p.codigo_inventario,p.numero_serie,m.nombre AS marca,p.estado_comercial,dc.costo_unitario,"
                +"co.id AS id_compra,co.numero_comprobante,co.fecha_compra,pr.nombre AS proveedor_origen,"
                +"(EXISTS(SELECT 1 FROM detalle_venta dv WHERE dv.id_producto=p.id) OR EXISTS(SELECT 1 FROM ventas vh WHERE vh.producto_id=p.id AND vh.tipo_registro='VENTA') OR "
                +"EXISTS(SELECT 1 FROM devoluciones_comerciales r JOIN detalle_venta dv2 ON dv2.id=r.id_detalle_venta WHERE dv2.id_producto=p.id)) AS tiene_movimientos "
                +"FROM productos p LEFT JOIN cepas cepa ON cepa.id=p.idCepa LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                +"LEFT JOIN marcas m ON m.id=p.id_marca LEFT JOIN detalle_compras dc ON dc.id=p.id_detalle_compra "
                +"LEFT JOIN compras co ON co.id=dc.id_compra LEFT JOIN proveedores pr ON pr.id=co.id_proveedor WHERE p.tipo_registro='PRODUCTO'";
        String order=switch(sortField==null?"":sortField){case "codigoInventario"->"p.codigo_inventario";case "nombre"->"p.nombre";
            case "categoria"->"categoria";case "marca"->"m.nombre";case "numeroSerie"->"p.numero_serie";case "precio"->"p.precio";
            case "estadoComercial"->"p.estado_comercial";default->"p.nombre";};
        List<Object> valores=new ArrayList<>(f.valores);valores.add(pageSize);valores.add(first);
        List<ProductoInventarioDTO> resultado=new ArrayList<>();
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(select+f.where+" ORDER BY "+order+(ascending?" ASC":" DESC")+",p.id ASC LIMIT ? OFFSET ?")){
            enlazar(ps,valores);try(ResultSet rs=ps.executeQuery()){while(rs.next())resultado.add(mapearInventarioCompleto(rs));}
        }
        return resultado;
    }

    public ResumenInventarioComercialDTO resumirInventarioComercial() throws SQLException {
        String sql="SELECT COUNT(*) total,"
                +"COALESCE(SUM(estado_comercial='DISPONIBLE' AND stock=1 AND codigo_inventario IS NOT NULL AND TRIM(codigo_inventario)<>'' AND numero_serie IS NOT NULL AND TRIM(numero_serie)<>'' AND precio>0),0) disponibles,"
                +"COALESCE(SUM(estado_comercial='IDENTIFICACION_PENDIENTE'),0) pendientes,COALESCE(SUM(estado_comercial='VENDIDO'),0) vendidos,"
                +"COALESCE(SUM(estado_comercial IN ('EN_REVISION','DEVUELTO_PENDIENTE_REVISION')),0) revision,"
                +"COALESCE(SUM(estado_comercial IN ('BAJA','ANULADO','DEVUELTO_PROVEEDOR')),0) bajas FROM productos WHERE tipo_registro='PRODUCTO'";
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
            ResumenInventarioComercialDTO s=new ResumenInventarioComercialDTO();if(rs.next()){s.setTotal(rs.getLong("total"));s.setDisponibles(rs.getLong("disponibles"));s.setPendientes(rs.getLong("pendientes"));s.setVendidos(rs.getLong("vendidos"));s.setRevision(rs.getLong("revision"));s.setBajas(rs.getLong("bajas"));}return s;
        }
    }

    private FiltroInventario filtroInventario(String criterio,String categoria,String marca,String estado){
        StringBuilder where=new StringBuilder();List<Object> valores=new ArrayList<>();
        if(criterio!=null&&!criterio.isBlank()){String p="%"+criterio.trim()+"%";where.append(" AND (LOWER(p.nombre) LIKE LOWER(?) OR LOWER(COALESCE(p.codigo_inventario,'')) LIKE LOWER(?) OR LOWER(COALESCE(p.numero_serie,'')) LIKE LOWER(?))");valores.add(p);valores.add(p);valores.add(p);}
        int cat=enteroFiltro(categoria),mar=enteroFiltro(marca);
        if(cat>0){where.append(" AND p.id_categoria=?");valores.add(cat);}if(mar>0){where.append(" AND p.id_marca=?");valores.add(mar);}
        if(estado!=null&&!estado.isBlank()&&!"TODOS".equals(estado)){where.append(" AND p.estado_comercial=?");valores.add(estado);}
        return new FiltroInventario(where.toString(),valores);
    }
    private int enteroFiltro(String valor){try{return valor==null?0:Math.max(0,Integer.parseInt(valor));}catch(NumberFormatException e){return 0;}}
    private void enlazar(PreparedStatement ps,List<Object> valores)throws SQLException{for(int i=0;i<valores.size();i++)ps.setObject(i+1,valores.get(i));}
    private record FiltroInventario(String where,List<Object> valores){}

    private ProductoInventarioDTO mapearInventarioCompleto(ResultSet rs)throws SQLException{
        ProductoInventarioDTO p=new ProductoInventarioDTO();p.setId(rs.getInt("id"));p.setNombre(rs.getString("nombre"));p.setCategoria(rs.getString("categoria"));
        p.setVariedad(rs.getString("variedad"));p.setMarca(rs.getString("marca"));p.setCodigoInventario(rs.getString("codigo_inventario"));p.setNumeroSerie(rs.getString("numero_serie"));
        p.setPrecio(rs.getDouble("precio"));p.setStock(rs.getInt("stock"));p.setEstadoComercial(rs.getString("estado_comercial"));p.setIdCategoria(rs.getInt("id_categoria"));p.setIdMarca(rs.getInt("id_marca"));
        p.setCostoUnitarioCompra(rs.getBigDecimal("costo_unitario"));p.setIdCompra(rs.getInt("id_compra"));p.setNumeroComprobanteCompra(rs.getString("numero_comprobante"));p.setFechaAdquisicion(rs.getTimestamp("fecha_compra"));
        p.setProveedorOrigen(rs.getString("proveedor_origen"));p.setTieneMovimientos(rs.getBoolean("tiene_movimientos"));return p;
    }

    /** Existencia total agrupada por producto comercial, calculada solo en lectura. */
    public List<ProductoInventarioDTO> listarExistenciaAgrupadaComercial() throws SQLException {
        List<ProductoInventarioDTO> lista = new ArrayList<>();
        String sql = "SELECT MIN(p.id) AS id,p.nombre,p.id_categoria,p.id_marca,COALESCE(cat.nombre,p.categoria) AS categoria,"
                + "m.nombre AS marca,MIN(p.precio) AS precio,MAX(p.precio) AS precio_maximo,"
                + "SUM(CASE WHEN p.stock=1 AND p.estado_comercial NOT IN ('VENDIDO','BAJA','ANULADO','DEVUELTO_PROVEEDOR') THEN 1 ELSE 0 END) AS existencia_fisica,"
                + "SUM(CASE WHEN p.estado_comercial='IDENTIFICACION_PENDIENTE' AND p.stock=1 THEN 1 ELSE 0 END) AS sin_identificar,"
                + "SUM(CASE WHEN p.estado_comercial IN ('DEVUELTO_PENDIENTE_REVISION','EN_REVISION') AND p.stock=1 THEN 1 ELSE 0 END) AS en_revision,"
                + "SUM(CASE WHEN " + CONDICION_UNIDAD_VENDIBLE + " THEN 1 ELSE 0 END) AS disponibles_venta "
                + "FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "LEFT JOIN marcas m ON m.id=p.id_marca "
                + "WHERE p.tipo_registro='PRODUCTO' "
                + "GROUP BY p.nombre,p.id_categoria,p.categoria,p.id_marca,m.nombre "
                + "ORDER BY p.nombre,MIN(p.id)";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductoInventarioDTO producto = new ProductoInventarioDTO();
                    producto.setId(rs.getInt("id"));
                    producto.setIdCategoria(rs.getInt("id_categoria"));
                    producto.setIdMarca(rs.getInt("id_marca"));
                    producto.setNombre(rs.getString("nombre"));
                    producto.setCategoria(rs.getString("categoria"));
                    producto.setMarca(rs.getString("marca"));
                    producto.setPrecio(rs.getDouble("precio"));
                    producto.setPrecioMaximo(rs.getDouble("precio_maximo"));
                    producto.setExistenciaFisica(rs.getInt("existencia_fisica"));
                    producto.setSinIdentificar(rs.getInt("sin_identificar"));
                    producto.setEnRevision(rs.getInt("en_revision"));
                    producto.setDisponiblesVenta(rs.getInt("disponibles_venta"));
                    producto.setStock(rs.getInt("disponibles_venta"));
                    lista.add(producto);
                }
            }
        }
        return lista;
    }

    public int contarExistenciaAgrupada(String criterio,String categoria,String marca) throws SQLException {
        FiltroExistencia f=filtroExistencia(criterio,categoria,marca);
        String sql="SELECT COUNT(*) FROM (SELECT 1 FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria LEFT JOIN marcas m ON m.id=p.id_marca WHERE p.tipo_registro='PRODUCTO'"+f.where
                +" GROUP BY p.nombre,p.id_categoria,p.categoria,p.id_marca,m.nombre) grupos";
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql)){enlazar(ps,f.valores);try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getInt(1):0;}}
    }

    public List<ProductoInventarioDTO> listarExistenciaAgrupadaComercial(String criterio,String categoria,String marca,
            int first,int pageSize,String sortField,boolean ascending)throws SQLException{
        FiltroExistencia f=filtroExistencia(criterio,categoria,marca);
        String order=switch(sortField==null?"":sortField){case "categoria"->"categoria";case "marca"->"marca";default->"p.nombre";};
        String sql="SELECT MIN(p.id) AS id,p.nombre,p.id_categoria,p.id_marca,COALESCE(cat.nombre,p.categoria) AS categoria,m.nombre AS marca,MIN(p.precio) AS precio,MAX(p.precio) AS precio_maximo,"
                +"SUM(CASE WHEN p.stock=1 AND p.estado_comercial NOT IN ('VENDIDO','BAJA','ANULADO','DEVUELTO_PROVEEDOR') THEN 1 ELSE 0 END) AS existencia_fisica,"
                +"SUM(CASE WHEN p.estado_comercial='IDENTIFICACION_PENDIENTE' AND p.stock=1 THEN 1 ELSE 0 END) AS sin_identificar,"
                +"SUM(CASE WHEN p.estado_comercial IN ('DEVUELTO_PENDIENTE_REVISION','EN_REVISION') AND p.stock=1 THEN 1 ELSE 0 END) AS en_revision,"
                +"SUM(CASE WHEN "+CONDICION_UNIDAD_VENDIBLE+" THEN 1 ELSE 0 END) AS disponibles_venta "
                +"FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria LEFT JOIN marcas m ON m.id=p.id_marca "
                +"WHERE p.tipo_registro='PRODUCTO'"+f.where+" GROUP BY p.nombre,p.id_categoria,p.categoria,p.id_marca,m.nombre ORDER BY "+order+(ascending?" ASC":" DESC")+",MIN(p.id) LIMIT ? OFFSET ?";
        List<Object> valores=new ArrayList<>(f.valores);valores.add(pageSize);valores.add(first);List<ProductoInventarioDTO> lista=new ArrayList<>();
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql)){enlazar(ps,valores);try(ResultSet rs=ps.executeQuery()){while(rs.next()){
            ProductoInventarioDTO p=new ProductoInventarioDTO();p.setId(rs.getInt("id"));p.setIdCategoria(rs.getInt("id_categoria"));p.setIdMarca(rs.getInt("id_marca"));p.setNombre(rs.getString("nombre"));p.setCategoria(rs.getString("categoria"));p.setMarca(rs.getString("marca"));p.setPrecio(rs.getDouble("precio"));p.setPrecioMaximo(rs.getDouble("precio_maximo"));p.setExistenciaFisica(rs.getInt("existencia_fisica"));p.setSinIdentificar(rs.getInt("sin_identificar"));p.setEnRevision(rs.getInt("en_revision"));p.setDisponiblesVenta(rs.getInt("disponibles_venta"));p.setStock(rs.getInt("disponibles_venta"));lista.add(p);
        }}}
        return lista;
    }

    public dto.ResumenExistenciaComercialDTO resumirExistenciaComercial()throws SQLException{
        String sql="SELECT COALESCE(SUM(CASE WHEN stock=1 AND estado_comercial NOT IN ('VENDIDO','BAJA','ANULADO','DEVUELTO_PROVEEDOR') THEN 1 ELSE 0 END),0) fisica,"
                +"COALESCE(SUM(CASE WHEN "+CONDICION_UNIDAD_VENDIBLE.replace("p.","")+" THEN 1 ELSE 0 END),0) vendibles,"
                +"COALESCE(SUM(CASE WHEN estado_comercial='IDENTIFICACION_PENDIENTE' AND stock=1 THEN 1 ELSE 0 END),0) pendientes,"
                +"COALESCE(SUM(CASE WHEN estado_comercial IN ('DEVUELTO_PENDIENTE_REVISION','EN_REVISION') AND stock=1 THEN 1 ELSE 0 END),0) revision FROM productos WHERE tipo_registro='PRODUCTO'";
        try(Connection con=Conexion.getConexion();PreparedStatement ps=con.prepareStatement(sql);ResultSet rs=ps.executeQuery()){dto.ResumenExistenciaComercialDTO s=new dto.ResumenExistenciaComercialDTO();if(rs.next()){s.setExistenciaFisica(rs.getLong("fisica"));s.setDisponiblesVenta(rs.getLong("vendibles"));s.setPendientesIdentificacion(rs.getLong("pendientes"));s.setEnRevision(rs.getLong("revision"));}return s;}
    }

    private FiltroExistencia filtroExistencia(String criterio,String categoria,String marca){
        StringBuilder where=new StringBuilder();List<Object> valores=new ArrayList<>();
        if(criterio!=null&&!criterio.isBlank()){String p="%"+criterio.trim()+"%";where.append(" AND (LOWER(p.nombre) LIKE LOWER(?) OR LOWER(COALESCE(cat.nombre,p.categoria,'')) LIKE LOWER(?) OR LOWER(COALESCE(m.nombre,'')) LIKE LOWER(?))");valores.add(p);valores.add(p);valores.add(p);}
        int cat=enteroFiltro(categoria),mar=enteroFiltro(marca);if(cat>0){where.append(" AND p.id_categoria=?");valores.add(cat);}if(mar>0){where.append(" AND p.id_marca=?");valores.add(mar);}
        return new FiltroExistencia(where.toString(),valores);
    }
    private record FiltroExistencia(String where,List<Object> valores){}

    /** Busca productos comerciales por código o serie exactos; no consulta activos ni asignaciones. */
    public List<ProductoInventarioDTO> buscarPorCodigoOSerie(String codigoOSerie) throws SQLException {
        List<ProductoInventarioDTO> lista = new ArrayList<>();
        String sql = "SELECT p.id,p.nombre,COALESCE(cat.nombre,p.categoria) AS categoria,p.precio,p.stock,"
                + "p.codigo_inventario,p.numero_serie,m.nombre AS marca,p.estado_comercial,"
                + "CASE WHEN v.id IS NULL THEN NULL ELSE dv.id END AS id_detalle_venta_vigente "
                + "FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "LEFT JOIN marcas m ON m.id=p.id_marca "
                + "LEFT JOIN detalle_venta dv ON dv.id_producto=p.id AND dv.estado_vinculo='VIGENTE' "
                + "LEFT JOIN ventas v ON v.id=dv.id_venta AND v.tipo_registro='VENTA' "
                + "WHERE p.tipo_registro='PRODUCTO' AND (p.codigo_inventario=? OR p.numero_serie=?) "
                + "ORDER BY p.id DESC";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, codigoOSerie);
                ps.setString(2, codigoOSerie);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) lista.add(mapearInventario(rs, false));
                }
            }
        }
        return lista;
    }

    /** Unidades físicas identificadas y disponibles para una venta comercial. */
    public List<ProductoInventarioDTO> listarUnidadesDisponibles() throws SQLException {
        List<ProductoInventarioDTO> lista = new ArrayList<>();
        String sql = "SELECT p.id,p.nombre,COALESCE(cat.nombre,p.categoria) AS categoria,p.precio,p.stock,"
                + "p.codigo_inventario,p.numero_serie,m.nombre AS marca,p.estado_comercial,"
                + "NULL AS id_detalle_venta_vigente "
                + "FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "LEFT JOIN marcas m ON m.id=p.id_marca "
                + "WHERE p.tipo_registro='PRODUCTO' AND " + CONDICION_UNIDAD_VENDIBLE + " "
                + "ORDER BY p.nombre,p.codigo_inventario,p.id";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearInventario(rs, false));
            }
        }
        return lista;
    }

    /** Agrupa unidades equivalentes para elegir cantidades sin perder sus IDs físicos. */
    public List<ProductoVentaGrupoDTO> listarGruposVentaDisponibles() throws SQLException {
        List<ProductoVentaGrupoDTO> lista = new ArrayList<>();
        String sql = "SELECT MIN(p.id) AS id_referencia,p.nombre,p.modelo,"
                + "COALESCE(cat.nombre,p.categoria) AS categoria,m.nombre AS marca,p.precio,COUNT(*) AS disponibles "
                + "FROM productos p LEFT JOIN categorias cat ON cat.id=p.id_categoria "
                + "LEFT JOIN marcas m ON m.id=p.id_marca "
                + "WHERE p.tipo_registro='PRODUCTO' AND " + CONDICION_UNIDAD_VENDIBLE + " "
                + "GROUP BY p.nombre,p.modelo,p.id_categoria,p.id_marca,COALESCE(cat.nombre,p.categoria),m.nombre,p.precio "
                + "ORDER BY p.nombre,m.nombre,cat.nombre,p.modelo,p.precio,MIN(p.id)";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductoVentaGrupoDTO grupo = new ProductoVentaGrupoDTO();
                    grupo.setIdReferencia(rs.getInt("id_referencia"));
                    grupo.setNombre(rs.getString("nombre"));
                    grupo.setModelo(rs.getString("modelo"));
                    grupo.setCategoria(rs.getString("categoria"));
                    grupo.setMarca(rs.getString("marca"));
                    grupo.setPrecio(rs.getBigDecimal("precio"));
                    grupo.setDisponibles(rs.getInt("disponibles"));
                    lista.add(grupo);
                }
            }
        }
        return lista;
    }

    /** Actualiza campos comerciales de una unidad sin reabrir estados con historial de venta/devolución. */
    public boolean actualizarEquipoComercial(Producto p) throws SQLException {
        String sql = "UPDATE productos SET nombre=?,codigo_inventario=NULLIF(?,''),numero_serie=NULLIF(?,''),"
                + "id_categoria=?,id_marca=?,precio=?,estado_comercial=CASE "
                + "WHEN estado_comercial='IDENTIFICACION_PENDIENTE' AND NULLIF(?, '') IS NOT NULL "
                + "AND NULLIF(?, '') IS NOT NULL THEN 'DISPONIBLE' ELSE estado_comercial END "
                + "WHERE id=? AND tipo_registro='PRODUCTO' AND stock=1 "
                + "AND estado_comercial IN ('IDENTIFICACION_PENDIENTE','DISPONIBLE') "
                + "AND (estado_comercial='IDENTIFICACION_PENDIENTE' OR (NULLIF(?, '') IS NOT NULL AND NULLIF(?, '') IS NOT NULL)) "
                + "AND NOT EXISTS (SELECT 1 FROM detalle_venta dv WHERE dv.id_producto=productos.id) "
                + "AND NOT EXISTS (SELECT 1 FROM ventas vh WHERE vh.producto_id=productos.id AND vh.tipo_registro='VENTA') "
                + "AND NOT EXISTS (SELECT 1 FROM devoluciones_comerciales r JOIN detalle_venta dv2 ON dv2.id=r.id_detalle_venta WHERE dv2.id_producto=productos.id)";
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            if (!categoriaDeActivosExiste(con, p.getIdCategoria()) || !marcaExiste(con, p.getIdMarca())) return false;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, p.getNombre()); ps.setString(2, p.getCodigoInventario());
                ps.setString(3, p.getNumeroSerie()); ps.setInt(4, p.getIdCategoria());
                ps.setInt(5, p.getIdMarca()); ps.setBigDecimal(6, java.math.BigDecimal.valueOf(p.getPrecio()));
                ps.setString(7, p.getCodigoInventario()); ps.setString(8, p.getNumeroSerie()); ps.setInt(9, p.getId());
                ps.setString(10, p.getCodigoInventario()); ps.setString(11, p.getNumeroSerie());
                return ps.executeUpdate() == 1;
            }
        }
    }

    private ProductoInventarioDTO mapearInventario(ResultSet rs, boolean incluyeVariedad) throws SQLException {
        ProductoInventarioDTO producto = new ProductoInventarioDTO();
        producto.setId(rs.getInt("id"));
        producto.setNombre(rs.getString("nombre"));
        producto.setCategoria(rs.getString("categoria"));
        if (incluyeVariedad) producto.setVariedad(rs.getString("variedad"));
        producto.setMarca(rs.getString("marca"));
        producto.setCodigoInventario(rs.getString("codigo_inventario"));
        producto.setNumeroSerie(rs.getString("numero_serie"));
        producto.setPrecio(rs.getDouble("precio"));
        producto.setStock(rs.getInt("stock"));
        producto.setEstadoComercial(rs.getString("estado_comercial"));
        int detalle = rs.getInt("id_detalle_venta_vigente");
        producto.setIdDetalleVentaVigente(rs.wasNull() ? null : detalle);
        return producto;
    }

    private boolean categoriaDeActivosExiste(Connection con, Integer id) throws SQLException {
        return existeCatalogo(con, "SELECT 1 FROM categorias WHERE id=? AND tipo_registro='ACTIVO'", id);
    }

    private boolean marcaExiste(Connection con, Integer id) throws SQLException {
        return existeCatalogo(con, "SELECT 1 FROM marcas WHERE id=? AND tipo_registro='MARCA'", id);
    }

    private boolean existeCatalogo(Connection con, String sql, Integer id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
