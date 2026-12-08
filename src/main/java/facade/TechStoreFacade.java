package facade;

import dao.ActivoDAO;
import dao.AsignacionDAO;
import dao.CategoriaDAO;
import dao.ClienteDAO;
import dao.DevolucionComercialDAO;
import dao.DashboardDAO;
import dao.MetodoPagoDAO;
import dao.ProductoDAO;
import dao.ProveedoresDAO;
import dao.CompraDAO;
import dao.TipoVinoDAO;
import dao.UsuarioDAO;
import dao.VentasDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import modelo.Activo;
import modelo.Asignacion;
import modelo.Categoria;
import modelo.Cliente;
import modelo.TipoVino;
import modelo.Usuario;
import modelo.MetodoPago;
import modelo.Proveedores;
import modelo.Compra;
import modelo.DetalleCompra;
import dto.ProductoInventarioDTO;
import dto.DashboardResumenDTO;
import dto.DevolucionComercialDTO;
import dto.VentaResumenDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import modelo.Producto;

/**
 * Fachada de los módulos de activos: mantiene a los controladores separados
 * de los DAO y ofrece a JSP/JSF y REST un punto de acceso común.
 */
public class TechStoreFacade {
    private static final Set<String> ESTADOS_ACTIVO = Set.of("OPERATIVO", "MANTENIMIENTO", "BAJA");
    private static final Set<String> ESTADOS_PROVEEDOR = Set.of("ACTIVO", "INACTIVO");
    private static final Set<String> DISPOSICIONES_DEVOLUCION = Set.of("DISPONIBLE", "REPARACION", "BAJA", "DEVUELTO_PROVEEDOR");
    private final ActivoDAO activos = new ActivoDAO();
    private final AsignacionDAO asignaciones = new AsignacionDAO();
    private final CategoriaDAO categorias = new CategoriaDAO();
    private final TipoVinoDAO marcas = new TipoVinoDAO();
    private final ClienteDAO empleados = new ClienteDAO();
    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final ProductoDAO productos = new ProductoDAO();
    private final ProveedoresDAO proveedores = new ProveedoresDAO();
    private final CompraDAO compras = new CompraDAO();
    private final MetodoPagoDAO metodosPago = new MetodoPagoDAO();
    private final VentasDAO ventas = new VentasDAO();
    private final DevolucionComercialDAO devoluciones = new DevolucionComercialDAO();
    private final DashboardDAO dashboard = new DashboardDAO();

    public List<Categoria> listarCategorias() throws SQLException { return categorias.listarActivas(); }
    public Categoria obtenerCategoria(int id) throws SQLException { return categorias.obtenerPorId(idPositivo(id)); }
    public boolean guardarCategoria(Categoria categoria) throws SQLException {
        validarCategoria(categoria);
        return categorias.guardar(categoria);
    }
    public boolean actualizarCategoria(Categoria categoria) throws SQLException {
        idPositivo(categoria == null ? 0 : categoria.getId());
        validarCategoria(categoria);
        return categorias.actualizar(categoria);
    }
    public boolean eliminarCategoria(int id) throws SQLException { return categorias.eliminar(idPositivo(id)); }

    public List<TipoVino> listarMarcas() throws SQLException { return marcas.listarTodos(); }
    public TipoVino obtenerMarca(int id) throws SQLException { return marcas.obtenerPorId(idPositivo(id)); }
    public boolean guardarMarca(TipoVino marca) throws SQLException {
        validarMarca(marca);
        return marcas.guardar(marca);
    }
    public boolean actualizarMarca(TipoVino marca) throws SQLException {
        validarMarca(marca);
        idPositivo(marca.getId());
        return marcas.actualizar(marca);
    }
    public boolean eliminarMarca(int id) throws SQLException { return marcas.eliminar(idPositivo(id)); }

    public List<Activo> listarActivos() throws SQLException { return activos.listarTodos(); }
    public Activo obtenerActivo(int id) throws SQLException { return activos.obtenerPorId(idPositivo(id)); }
    public boolean referenciasValidas(Activo activo) throws SQLException { validarActivo(activo); return activos.referenciasValidas(activo); }
    public boolean guardarActivo(Activo activo) throws SQLException { validarActivo(activo); return activos.guardar(activo); }
    public int guardarActivoConId(Activo activo) throws SQLException { validarActivo(activo); return activos.guardarConId(activo); }
    public boolean actualizarActivo(Activo activo) throws SQLException {
        validarActivo(activo);
        idPositivo(activo.getId());
        return activos.actualizar(activo);
    }
    public boolean eliminarActivo(int id) throws SQLException { return activos.eliminar(idPositivo(id)); }

    public List<Cliente> listarEmpleados() throws SQLException { return empleados.listarTodos(); }
    public Cliente obtenerEmpleado(int id) throws SQLException { return empleados.obtenerPorId(idPositivo(id)); }
    public boolean guardarEmpleado(Cliente empleado) throws SQLException { validarEmpleado(empleado); return empleados.guardar(empleado); }
    public boolean actualizarEmpleado(Cliente empleado) throws SQLException {
        validarEmpleado(empleado);
        idPositivo(empleado.getId());
        return empleados.actualizar(empleado);
    }
    public boolean eliminarEmpleado(int id) throws SQLException { return empleados.eliminar(idPositivo(id)); }
    public List<Cliente> listarClientesComerciales() throws SQLException { return empleados.listarClientesComerciales(); }
    public int[] resumirClientesComerciales() throws SQLException { return empleados.resumirClientesComerciales(); }
    public int contarClientesComerciales(String criterio,String estado) throws SQLException { return empleados.contarClientesComerciales(criterio,estado); }
    public List<Cliente> buscarClientesComerciales(String criterio,String estado,int first,int size,String sort,boolean asc) throws SQLException {
        return empleados.buscarClientesComerciales(criterio,estado,first,size,sort,asc);
    }
    public Cliente obtenerClienteComercial(int id) throws SQLException { return empleados.obtenerClienteComercial(idPositivo(id)); }
    public boolean actualizarClienteComercial(Cliente cliente) throws SQLException {
        validarClienteComercial(cliente); idPositivo(cliente.getId()); validarEstadoCliente(cliente.getEstado());
        return empleados.actualizarClienteComercial(cliente);
    }
    public boolean actualizarEstadoCliente(int id,String estado) throws SQLException { validarEstadoCliente(estado); return empleados.actualizarEstadoClienteComercial(idPositivo(id),estado); }
    public List<Cliente> listarClientesComercialesActivos() throws SQLException {
        return empleados.listarClientesComercialesActivos();
    }
    public boolean guardarClienteComercial(Cliente cliente) throws SQLException {
        validarClienteComercial(cliente);
        validarEstadoCliente(cliente.getEstado());
        return empleados.guardarClienteComercial(cliente);
    }

    /** Catálogo comercial de solo lectura, separado de los activos tecnológicos. */
    public List<ProductoInventarioDTO> listarProductosComerciales() throws SQLException {
        return productos.listarInventarioComercial();
    }
    public int contarProductosComerciales(String criterio,String categoria,String marca,String estado) throws SQLException {
        return productos.contarInventarioComercial(criterio,categoria,marca,estado);
    }
    public List<ProductoInventarioDTO> listarPaginaProductosComerciales(String criterio,String categoria,String marca,String estado,
            int first,int pageSize,String sortField,boolean ascending) throws SQLException {
        return productos.listarInventarioComercial(criterio,categoria,marca,estado,first,pageSize,sortField,ascending);
    }
    public dto.ResumenInventarioComercialDTO resumirProductosComerciales() throws SQLException {
        return productos.resumirInventarioComercial();
    }
    public List<String> sugerirNombresProductos(String criterio) throws SQLException { return productos.sugerirNombresComerciales(criterio); }
    public List<ProductoInventarioDTO> listarExistenciaAgrupadaComercial() throws SQLException {
        return productos.listarExistenciaAgrupadaComercial();
    }
    public int contarExistenciaAgrupada(String criterio,String categoria,String marca) throws SQLException {
        return productos.contarExistenciaAgrupada(criterio,categoria,marca);
    }
    public List<ProductoInventarioDTO> listarPaginaExistenciaAgrupada(String criterio,String categoria,String marca,
            int first,int pageSize,String sortField,boolean ascending)throws SQLException {
        return productos.listarExistenciaAgrupadaComercial(criterio,categoria,marca,first,pageSize,sortField,ascending);
    }
    public dto.ResumenExistenciaComercialDTO resumirExistenciaComercial()throws SQLException {
        return productos.resumirExistenciaComercial();
    }
    public List<ProductoInventarioDTO> listarUnidadesDisponibles() throws SQLException {
        return productos.listarUnidadesDisponibles();
    }
    public List<dto.ProductoVentaGrupoDTO> listarGruposVentaDisponibles() throws SQLException {
        return productos.listarGruposVentaDisponibles();
    }
    public boolean actualizarEquipoComercial(Producto producto) throws SQLException {
        if (producto == null) throw new IllegalArgumentException("El equipo es obligatorio.");
        idPositivo(producto.getId());
        producto.setNombre(requerido(producto.getNombre(), 150, "Nombre"));
        producto.setCodigoInventario(opcionalNormalizado(producto.getCodigoInventario(), 50, "Código"));
        producto.setNumeroSerie(opcionalNormalizado(producto.getNumeroSerie(), 100, "Número de serie"));
        if (producto.getCodigoInventario().isEmpty() != producto.getNumeroSerie().isEmpty()) {
            throw new IllegalArgumentException("Completa el código y el número de serie juntos.");
        }
        idPositivo(producto.getIdCategoria() == null ? 0 : producto.getIdCategoria());
        idPositivo(producto.getIdMarca() == null ? 0 : producto.getIdMarca());
        if (!Double.isFinite(producto.getPrecio())) throw new IllegalArgumentException("El precio debe ser válido.");
        BigDecimal precio;
        try { precio = BigDecimal.valueOf(producto.getPrecio()).setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("El precio admite hasta dos decimales."); }
        if (precio.signum() <= 0 || precio.compareTo(new BigDecimal("99999999.99")) > 0)
            throw new IllegalArgumentException("El precio debe ser mayor que cero y caber en el importe permitido.");
        producto.setPrecio(precio.doubleValue());
        return productos.actualizarEquipoComercial(producto);
    }
    public List<ProductoInventarioDTO> buscarProductosPorCodigoOSerie(String criterio) throws SQLException {
        return productos.buscarPorCodigoOSerie(requerido(criterio, 100, "Código o número de serie"));
    }
    public List<Proveedores> listarProveedores() throws SQLException { return proveedores.listarTodos(); }
    public int contarProveedores(String criterio, String estado) throws SQLException { return proveedores.contar(criterio, estado); }
    public List<Proveedores> buscarProveedores(String criterio, String estado, int first, int pageSize,
                                                 String sortField, boolean ascending) throws SQLException {
        return proveedores.buscarPagina(criterio, estado, first, pageSize, sortField, ascending);
    }
    public Proveedores obtenerProveedor(int id) throws SQLException { return proveedores.obtenerPorId(idPositivo(id)); }
    public boolean guardarProveedor(Proveedores proveedor) throws SQLException {
        validarProveedor(proveedor, false);
        return proveedores.guardar(proveedor);
    }
    public boolean actualizarProveedor(Proveedores proveedor) throws SQLException {
        validarProveedor(proveedor, true);
        idPositivo(proveedor.getId());
        return proveedores.actualizar(proveedor);
    }
    public boolean actualizarEstadoProveedor(int id, String estado) throws SQLException {
        int proveedorId = idPositivo(id);
        if (!ESTADOS_PROVEEDOR.contains(estado)) throw new IllegalArgumentException("El estado del proveedor no es válido.");
        return proveedores.actualizarEstado(proveedorId, estado);
    }
    public int registrarCompra(Compra compra) throws SQLException {
        return registrarCompra(compra, 0);
    }
    public int registrarCompra(Compra compra, int usuarioId) throws SQLException {
        if (compra == null || compra.getIdProveedor() <= 0 || compra.getFechaCompra() == null)
            throw new IllegalArgumentException("Completa los datos de la compra.");
        compra.setTipoComprobante(requerido(compra.getTipoComprobante(), 20, "Tipo de comprobante"));
        compra.setNumeroComprobante(requerido(compra.getNumeroComprobante(), 40, "Número de comprobante"));
        compra.setObservaciones(opcionalNormalizado(compra.getObservaciones(), 2000, "Observaciones"));
        if (compra.getDetalles() == null || compra.getDetalles().isEmpty())
            throw new IllegalArgumentException("Agrega al menos un producto a la compra.");
        int unidades = 0;
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (DetalleCompra d : compra.getDetalles()) {
            d.setNombreProducto(requerido(d.getNombreProducto(), 150, "Producto"));
            if (d.getCantidad() <= 0 || d.getIdCategoria() <= 0 || d.getIdMarca() <= 0)
                throw new IllegalArgumentException("Revisa cantidad, categoría y marca de cada producto.");
            validarImporteCompra(d.getCostoUnitario(), "Costo unitario", true);
            validarImporteCompra(d.getPrecioVenta(), "Precio de venta", false);
            d.setCostoUnitario(d.getCostoUnitario().setScale(2, RoundingMode.UNNECESSARY));
            d.setPrecioVenta(d.getPrecioVenta().setScale(2, RoundingMode.UNNECESSARY));
            d.setSubtotal(d.getCostoUnitario().multiply(java.math.BigDecimal.valueOf(d.getCantidad())).setScale(2));
            unidades = Math.addExact(unidades, d.getCantidad()); total = total.add(d.getSubtotal());
        }
        compra.setTotalEquipos(unidades); compra.setImporteTotal(total.setScale(2));
        if (usuarioId < 0) throw new IllegalArgumentException("El usuario de sesión no es válido.");
        return compras.registrar(compra, usuarioId);
    }
    public List<dto.CompraHistorialDTO> listarHistorialCompras(java.time.LocalDate desde, java.time.LocalDate hasta,
            Integer proveedorId, String estado, String criterio) throws SQLException {
        if (desde != null && hasta != null && desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        if (proveedorId != null && proveedorId < 0) throw new IllegalArgumentException("El proveedor no es válido.");
        if (estado != null && !estado.isBlank() && !Set.of("TODOS","REGISTRADA","ANULADA").contains(estado))
            throw new IllegalArgumentException("El estado de compra no es válido.");
        String q=criterio==null?"":criterio.trim(); if(q.length()>100)q=q.substring(0,100);
        return compras.listarHistorial(desde,hasta,proveedorId,estado,q);
    }
    public int contarHistorialCompras(java.time.LocalDate desde, java.time.LocalDate hasta, Integer proveedorId,
                                      String estado, String criterio) throws SQLException {
        return compras.contarHistorial(desde,hasta,proveedorId,estado,criterio);
    }
    public List<dto.CompraHistorialDTO> listarPaginaHistorialCompras(java.time.LocalDate desde, java.time.LocalDate hasta,
            Integer proveedorId, String estado, String criterio, int first, int pageSize, String sortField, boolean ascending) throws SQLException {
        return compras.listarHistorial(desde,hasta,proveedorId,estado,criterio,first,pageSize,sortField,ascending);
    }
    public dto.ResumenHistorialComprasDTO resumirHistorialCompras(java.time.LocalDate desde, java.time.LocalDate hasta,
            Integer proveedorId, String estado, String criterio) throws SQLException {
        return compras.resumirHistorial(desde,hasta,proveedorId,estado,criterio);
    }
    public dto.CompraHistorialDTO obtenerDetalleCompra(int compraId) throws SQLException {
        return compras.obtenerHistorial(idPositivo(compraId));
    }
    public void anularCompra(int compraId, String motivo, int usuarioId) throws SQLException {
        idPositivo(compraId); idPositivo(usuarioId);
        String razon=requerido(motivo,500,"Motivo de anulación");
        compras.anular(compraId,razon,usuarioId);
    }
    private void validarImporteCompra(java.math.BigDecimal v, String campo, boolean permiteCero) {
        if (v == null) throw new IllegalArgumentException("Indica " + campo.toLowerCase() + ".");
        try { v = v.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException(campo + " admite hasta dos decimales."); }
        if ((permiteCero ? v.signum() < 0 : v.signum() <= 0) || v.compareTo(new java.math.BigDecimal("99999999.99")) > 0)
            throw new IllegalArgumentException(campo + " está fuera del rango permitido.");
    }
    public List<MetodoPago> listarMetodosPago() throws SQLException { return metodosPago.listarTodos(); }
    public List<VentaResumenDTO> listarVentasComerciales() throws SQLException { return ventas.listarVentasComerciales(); }
    public List<VentaResumenDTO> listarVentasComercialesRecientes(int limite) throws SQLException {
        return ventas.listarVentasComercialesRecientes(limite);
    }
    public DashboardResumenDTO obtenerResumenDashboard() throws SQLException { return dashboard.obtenerResumen(); }
    public VentaResumenDTO obtenerVentaComercial(int id) throws SQLException {
        return ventas.obtenerVentaComercial(idPositivo(id));
    }
    public int registrarVenta(java.util.Map<Integer, Integer> cantidades, int clienteId, int metodoPagoId,
                              BigDecimal montoRecibido, String vendedor) throws SQLException {
        idPositivo(clienteId);
        idPositivo(metodoPagoId);
        if (cantidades == null || cantidades.isEmpty()) {
            throw new IllegalArgumentException("Indica la cantidad de al menos un producto.");
        }
        java.util.Map<Integer, Integer> limpias = new java.util.TreeMap<>();
        int totalUnidades = 0;
        for (var entrada : cantidades.entrySet()) {
            if (entrada.getKey() == null || (entrada.getValue() != null && entrada.getValue() < 0)) {
                throw new IllegalArgumentException("Revisa las cantidades ingresadas.");
            }
            int referencia = idPositivo(entrada.getKey());
            int cantidad = entrada.getValue() == null ? 0 : entrada.getValue();
            if (cantidad > 0) {
                limpias.put(referencia, cantidad);
                try {
                    totalUnidades = Math.addExact(totalUnidades, cantidad);
                } catch (ArithmeticException e) {
                    throw new IllegalArgumentException("La cantidad total excede el límite permitido.");
                }
            }
        }
        if (limpias.isEmpty() || totalUnidades <= 0) {
            throw new IllegalArgumentException("Indica una cantidad positiva para vender.");
        }
        return ventas.registrarVenta(limpias, clienteId, metodoPagoId, montoRecibido,
                requerido(vendedor, 100, "Usuario de sesión"));
    }
    public List<DevolucionComercialDTO> listarDevolucionesComerciales() throws SQLException {
        return devoluciones.listarHistorial();
    }
    public int contarDevolucionesComerciales() throws SQLException { return devoluciones.contarHistorial(); }
    public List<DevolucionComercialDTO> listarPaginaDevolucionesComerciales(int first,int pageSize) throws SQLException {
        return devoluciones.listarHistorial(first,pageSize);
    }
    public void registrarDevolucionComercial(int productoId, String motivo, String observaciones) throws SQLException {
        idPositivo(productoId);
        String motivoLimpio = requerido(motivo, 150, "Motivo de devolución");
        opcional(observaciones, 16000, "Observaciones");
        String notas = observaciones == null || observaciones.isBlank() ? null : observaciones.trim();
        devoluciones.registrarDevolucion(productoId, motivoLimpio, notas);
    }
    public void iniciarRevisionDevolucion(int devolucionId, int usuarioId) throws SQLException {
        devoluciones.iniciarRevision(idPositivo(devolucionId), idPositivo(usuarioId));
    }
    public void resolverRevisionDevolucion(int devolucionId, int usuarioId, String disposicion) throws SQLException {
        idPositivo(devolucionId);
        idPositivo(usuarioId);
        if (!DISPOSICIONES_DEVOLUCION.contains(disposicion)) {
            throw new IllegalArgumentException("Selecciona una disposición válida para la unidad.");
        }
        devoluciones.resolverRevision(devolucionId, usuarioId, disposicion);
    }

    public List<Usuario> listarUsuarios() throws SQLException { return usuarios.listarTodos(); }
    public int contarUsuarios(String criterio,Integer rolId,String estado) throws SQLException { return usuarios.contar(criterio,rolId,estado); }
    public int[] resumirUsuarios() throws SQLException { return usuarios.resumen(); }
    public List<Usuario> buscarUsuarios(String criterio,Integer rolId,String estado,int first,int size,String sort,boolean asc)throws SQLException {
        return usuarios.buscarPagina(criterio,rolId,estado,first,size,sort,asc);
    }
    public Usuario obtenerUsuario(int id) throws SQLException { return usuarios.obtenerPorId(idPositivo(id)); }
    public Usuario obtenerUsuarioActivo(int id) throws SQLException { return usuarios.usuarioActivoPorId(idPositivo(id)); }
    public java.util.Map<Integer, String> listarRoles() throws SQLException { return usuarios.listarRoles(); }
    public boolean guardarUsuario(Usuario usuario, String clave, Integer empleadoId) throws SQLException {
        Cliente empleado = empleadoId == null ? null : obtenerEmpleado(empleadoId);
        if (empleado == null) throw new IllegalArgumentException("Selecciona un empleado registrado.");
        usuario.setNombre(empleado.getRazonSoc());
        validarUsuario(usuario);
        if (clave == null || clave.isBlank() || clave.length() > 1000) {
            throw new IllegalArgumentException("La contraseña es obligatoria y no puede exceder 1000 caracteres.");
        }
        usuario.setClave(clave);
        return usuarios.guardar(usuario);
    }
    public boolean actualizarUsuario(Usuario usuario, String nuevaClave) throws SQLException {
        validarUsuario(usuario);
        idPositivo(usuario.getId());
        opcional(nuevaClave, 1000, "Contraseña");
        return usuarios.actualizar(usuario, nuevaClave);
    }
    public boolean cambiarEstadoUsuario(int id,String estado,int actorId)throws SQLException {
        if(!"ACTIVO".equals(estado)&&!"INACTIVO".equals(estado))throw new IllegalArgumentException("Estado de usuario no válido.");
        return usuarios.cambiarEstado(idPositivo(id),estado,actorId);
    }

    public List<Activo> listarActivosDisponibles() throws SQLException { return asignaciones.listarDisponibles(); }
    public List<Asignacion> listarHistorialAsignaciones() throws SQLException { return asignaciones.listarHistorial(); }
    public void asignarActivo(int activoId, int empleadoId, int responsableId, String observaciones) throws SQLException {
        idPositivo(activoId); idPositivo(empleadoId); idPositivo(responsableId);
        opcional(observaciones, 255, "Observaciones de entrega");
        asignaciones.asignar(activoId, empleadoId, responsableId, observaciones);
    }
    public void devolverActivo(int asignacionId, String estado, String observaciones) throws SQLException {
        idPositivo(asignacionId);
        if (!ESTADOS_ACTIVO.contains(estado)) throw new IllegalArgumentException("Estado de devolución inválido.");
        opcional(observaciones, 255, "Observaciones de devolución");
        asignaciones.devolver(asignacionId, estado, observaciones);
    }

    private void validarMarca(TipoVino marca) {
        if (marca == null) throw new IllegalArgumentException("La marca es obligatoria.");
        requerido(marca.getNombre(), 50, "Nombre de marca");
        opcional(marca.getDescripcion(), 2000, "Descripción");
        opcional(marca.getOrigen(), 100, "Origen");
    }

    private void validarCategoria(Categoria categoria) {
        if (categoria == null) throw new IllegalArgumentException("La categoría es obligatoria.");
        requerido(categoria.getNombre(), 100, "Nombre de categoría");
        opcional(categoria.getDescripcion(), 255, "Descripción");
    }

    private void validarActivo(Activo activo) {
        if (activo == null) throw new IllegalArgumentException("El activo es obligatorio.");
        requerido(activo.getNombre(), 150, "Nombre de activo");
        requerido(activo.getCodigoInventario(), 50, "Código de inventario");
        opcional(activo.getNumeroSerie(), 100, "Número de serie");
        opcional(activo.getModelo(), 100, "Modelo");
        idPositivo(activo.getIdCategoria() == null ? 0 : activo.getIdCategoria());
        if (activo.getIdMarca() != null) idPositivo(activo.getIdMarca());
        if (!ESTADOS_ACTIVO.contains(activo.getEstadoOperativo())) throw new IllegalArgumentException("Estado de activo inválido.");
    }

    private void validarEmpleado(Cliente empleado) {
        if (empleado == null) throw new IllegalArgumentException("El empleado es obligatorio.");
        requerido(empleado.getTipoDoc(), 50, "Tipo de documento");
        requerido(empleado.getRazonSoc(), 120, "Nombre de empleado");
        requerido(empleado.getNumDoc(), 20, "Número de documento");
        opcional(empleado.getTelefono(), 20, "Teléfono");
        opcional(empleado.getDireccion(), 50, "Dirección");
    }

    private void validarProveedor(Proveedores proveedor, boolean editando) {
        if (proveedor == null) throw new IllegalArgumentException("El proveedor es obligatorio.");
        if (editando) idPositivo(proveedor.getId());

        proveedor.setTipoDoc("RUC");
        proveedor.setNumDoc(requerido(proveedor.getNumDoc(), 11, "RUC"));
        if (!proveedor.getNumDoc().matches("[0-9]{11}")) {
            throw new IllegalArgumentException("El RUC debe tener exactamente 11 dígitos.");
        }
        proveedor.setNombre(requerido(proveedor.getNombre(), 120, "Razón social o nombre comercial"));
        proveedor.setPersonaContacto(opcionalNormalizado(proveedor.getPersonaContacto(), 120, "Persona de contacto"));
        proveedor.setTelefono(opcionalNormalizado(proveedor.getTelefono(), 20, "Teléfono"));
        proveedor.setCorreo(opcionalNormalizado(proveedor.getCorreo(), 254, "Correo"));
        if (proveedor.getCorreo() != null && !proveedor.getCorreo().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("El correo no tiene un formato válido.");
        }
        proveedor.setDireccion(opcionalNormalizado(proveedor.getDireccion(), 255, "Dirección"));
        proveedor.setObservaciones(opcionalNormalizado(proveedor.getObservaciones(), 2000, "Observaciones"));
        if (!ESTADOS_PROVEEDOR.contains(proveedor.getEstado())) {
            throw new IllegalArgumentException("El estado del proveedor no es válido.");
        }
    }

    private void validarClienteComercial(Cliente cliente) {
        if (cliente == null) throw new IllegalArgumentException("El cliente es obligatorio.");
        cliente.setTipoDoc(requerido(cliente.getTipoDoc(), 50, "Tipo de documento"));
        cliente.setRazonSoc(requerido(cliente.getRazonSoc(), 120, "Nombre o razón social"));
        cliente.setNumDoc(requerido(cliente.getNumDoc(), 20, "Número de documento"));
        opcional(cliente.getTelefono(), 20, "Teléfono");
        opcional(cliente.getDireccion(), 50, "Dirección");
    }

    private void validarEstadoCliente(String estado) {
        if (!"ACTIVO".equals(estado) && !"INACTIVO".equals(estado))
            throw new IllegalArgumentException("El estado del cliente no es válido.");
    }

    private void validarUsuario(Usuario usuario) {
        if (usuario == null) throw new IllegalArgumentException("El usuario es obligatorio.");
        requerido(usuario.getNombre(), 100, "Nombre");
        String email = requerido(usuario.getEmail(), 100, "Correo");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("El correo no tiene un formato válido.");
        }
        idPositivo(usuario.getIdRol());
    }

    private int idPositivo(int id) {
        if (id <= 0) throw new IllegalArgumentException("El identificador debe ser positivo.");
        return id;
    }

    private String requerido(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank() || valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " es obligatorio y no puede exceder " + maximo + " caracteres.");
        }
        return valor.trim();
    }

    private void opcional(String valor, int maximo, String campo) {
        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede exceder " + maximo + " caracteres.");
        }
    }

    private String opcionalNormalizado(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank()) return null;
        String limpio = valor.trim();
        opcional(limpio, maximo, campo);
        return limpio;
    }
}
