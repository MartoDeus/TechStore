package facade;

import dto.ProductoInventarioDTO;
import dto.ResumenInventarioComercialDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Categoria;
import modelo.Producto;
import modelo.TipoVino;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.LazyDataModel;

@Named
@ViewScoped
public class ProductosBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ProductosBean.class.getName());
    private LazyDataModel<ProductoInventarioDTO> productos = new SqlLazyDataModel<>() {
        private static final long serialVersionUID = 1L;
        @Override protected int countRows() throws SQLException {
            return new TechStoreFacade().contarProductosComerciales(busqueda,filtroCategoria,filtroMarca,filtroEstado);
        }
        @Override protected List<ProductoInventarioDTO> loadRows(int first,int size,String sort,boolean asc) throws SQLException {
            return new TechStoreFacade().listarPaginaProductosComerciales(busqueda,filtroCategoria,filtroMarca,filtroEstado,first,size,sort,asc);
        }
    };
    private ResumenInventarioComercialDTO resumen = new ResumenInventarioComercialDTO();
    private List<Categoria> categorias = List.of();
    private List<TipoVino> marcas = List.of();
    private String errorCarga;
    private boolean catalogosCargados;
    private String busqueda;
    private String filtroCategoria = "0";
    private String filtroMarca = "0";
    private String filtroEstado = "TODOS";
    private Producto equipoEdicion = new Producto();
    private ProductoInventarioDTO detalleSeleccionado;

    @PostConstruct
    public void cargar() {
        if (FacesContext.getCurrentInstance() != null && FacesContext.getCurrentInstance().getViewRoot() != null
                && "/activos.xhtml".equals(FacesContext.getCurrentInstance().getViewRoot().getViewId())) return;
        recargar();
    }

    private void recargar() {
        try {
            TechStoreFacade facade = new TechStoreFacade();
            productos.setRowCount(facade.contarProductosComerciales(busqueda,filtroCategoria,filtroMarca,filtroEstado));
            resumen = facade.resumirProductosComerciales();
            if (!catalogosCargados) {
                categorias = facade.listarCategorias();
                marcas = facade.listarMarcas();
                catalogosCargados = true;
            }
            errorCarga = null;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el inventario comercial.", e);
            errorCarga = "No se pudo consultar el inventario comercial.";
        }
    }

    public void buscar() {
        reiniciarPagina("gestionProductosForm:productosTabla");
        try { productos.setRowCount(new TechStoreFacade().contarProductosComerciales(busqueda,filtroCategoria,filtroMarca,filtroEstado)); }
        catch (SQLException e) { LOGGER.log(Level.SEVERE,"No se pudo contar el inventario filtrado.",e); }
    }
    private void reiniciarPagina(String clientId) {
        UIComponent c = FacesContext.getCurrentInstance().getViewRoot().findComponent(clientId);
        if (c instanceof DataTable t) t.setFirst(0);
    }

    public void ver(ProductoInventarioDTO producto) {
        detalleSeleccionado = producto;
        FacesViewSupport.dialogoListo();
    }

    public void prepararEdicion(ProductoInventarioDTO producto) {
        if (producto == null || !producto.isPuedeEditar()) {
            FacesViewSupport.error("Este equipo tiene ventas o devoluciones asociadas, o ya no se puede editar.");
            return;
        }
        equipoEdicion = new Producto();
        equipoEdicion.setId(producto.getId());
        equipoEdicion.setNombre(producto.getNombre());
        equipoEdicion.setCodigoInventario(producto.getCodigoInventario());
        equipoEdicion.setNumeroSerie(producto.getNumeroSerie());
        equipoEdicion.setIdCategoria(producto.getIdCategoria());
        equipoEdicion.setIdMarca(producto.getIdMarca());
        equipoEdicion.setPrecio(producto.getPrecio());
        FacesViewSupport.dialogoListo();
    }

    public void guardarEdicion() {
        try {
            if (!new TechStoreFacade().actualizarEquipoComercial(equipoEdicion)) {
                FacesViewSupport.error("El equipo ya no puede editarse o la categoría/marca dejó de estar activa.");
                return;
            }
            recargar();
            FacesViewSupport.exitoGuardado("Equipo actualizado correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "No se pudo actualizar el equipo comercial.", e);
            FacesViewSupport.error(esDuplicado(e)
                    ? "El código o número de serie ya pertenece a otro equipo."
                    : "No se pudo actualizar el equipo. Revisa sus datos e inténtalo de nuevo.");
        }
    }

    private boolean esDuplicado(SQLException e) {
        for (SQLException x = e; x != null; x = x.getNextException())
            if (x.getErrorCode() == 1062 || "23000".equals(x.getSQLState())) return true;
        return false;
    }

    public String etiquetaEstado(String estado) {
        if (estado == null) return "Sin estado";
        return switch (estado) {
            case "IDENTIFICACION_PENDIENTE" -> "Pendiente de identificación";
            case "DISPONIBLE" -> "Disponible para venta";
            case "VENDIDO" -> "Vendido";
            case "DEVUELTO_PENDIENTE_REVISION" -> "Devuelto, pendiente de revisión";
            case "EN_REVISION" -> "En revisión";
            case "REPARACION" -> "En reparación";
            case "DEVUELTO_PROVEEDOR" -> "Devuelto al proveedor";
            case "RESERVADA" -> "Reservado";
            case "BAJA" -> "Dado de baja";
            case "ANULADO" -> "Anulado";
            default -> estado;
        };
    }

    public long getTotalEquipos() { return resumen.getTotal(); }
    public long getDisponiblesVenta() { return resumen.getDisponibles(); }
    public long getPendientesIdentificacion() { return resumen.getPendientes(); }
    public long getVendidos() { return resumen.getVendidos(); }
    public long getEnRevision() { return resumen.getRevision(); }
    public long getDadosDeBaja() { return resumen.getBajas(); }

    public LazyDataModel<ProductoInventarioDTO> getProductos() { return productos; }
    public LazyDataModel<ProductoInventarioDTO> getProductosFiltrados() { return productos; }
    public List<Categoria> getCategorias() { return categorias; }
    public List<TipoVino> getMarcas() { return marcas; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public String getFiltroCategoria() { return filtroCategoria; }
    public void setFiltroCategoria(String filtroCategoria) { this.filtroCategoria = filtroCategoria; }
    public String getFiltroMarca() { return filtroMarca; }
    public void setFiltroMarca(String filtroMarca) { this.filtroMarca = filtroMarca; }
    public String getFiltroEstado() { return filtroEstado; }
    public void setFiltroEstado(String filtroEstado) { this.filtroEstado = filtroEstado; }
    public Producto getEquipoEdicion() { return equipoEdicion; }
    public ProductoInventarioDTO getDetalleSeleccionado() { return detalleSeleccionado; }
    public String getErrorCarga() { return errorCarga; }
}
