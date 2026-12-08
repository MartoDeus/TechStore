package facade;

import dto.ProductoInventarioDTO;
import dto.ResumenExistenciaComercialDTO;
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
import modelo.TipoVino;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.LazyDataModel;

@Named
@ViewScoped
public class ExistenciaProductosBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ExistenciaProductosBean.class.getName());
    private LazyDataModel<ProductoInventarioDTO> productos = new SqlLazyDataModel<>() {
        private static final long serialVersionUID = 1L;
        @Override protected int countRows() throws SQLException { return new TechStoreFacade().contarExistenciaAgrupada(busqueda,filtroCategoria,filtroMarca); }
        @Override protected List<ProductoInventarioDTO> loadRows(int first,int size,String sort,boolean asc) throws SQLException {
            return new TechStoreFacade().listarPaginaExistenciaAgrupada(busqueda,filtroCategoria,filtroMarca,first,size,sort,asc);
        }
    };
    private ResumenExistenciaComercialDTO resumen=new ResumenExistenciaComercialDTO();
    private List<Categoria> categorias = List.of();
    private List<TipoVino> marcas = List.of();
    private String busqueda;
    private String filtroCategoria = "0";
    private String filtroMarca = "0";
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            TechStoreFacade facade = new TechStoreFacade();
            productos.setRowCount(facade.contarExistenciaAgrupada(busqueda,filtroCategoria,filtroMarca));
            resumen=facade.resumirExistenciaComercial();
            categorias = facade.listarCategorias();
            marcas = facade.listarMarcas();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la existencia comercial agrupada.", e);
            errorCarga = "No se pudo consultar la existencia actual.";
        }
    }

    public void buscar() {
        UIComponent componente = FacesContext.getCurrentInstance().getViewRoot().findComponent("productosForm:productosTabla");
        if (componente instanceof DataTable tabla) tabla.setFirst(0);
        try { productos.setRowCount(new TechStoreFacade().contarExistenciaAgrupada(busqueda,filtroCategoria,filtroMarca)); }
        catch (SQLException e) { LOGGER.log(Level.SEVERE,"No se pudo contar la existencia filtrada.",e); }
    }
    public long getExistenciaFisica() { return resumen.getExistenciaFisica(); }
    public long getDisponiblesVenta() { return resumen.getDisponiblesVenta(); }
    public long getPendientesIdentificacion() { return resumen.getPendientesIdentificacion(); }
    public long getEnRevision() { return resumen.getEnRevision(); }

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
    public String getErrorCarga() { return errorCarga; }
}
