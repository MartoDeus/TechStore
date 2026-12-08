package facade;

import dto.VentaResumenDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import dao.VentasDAO;
import org.primefaces.model.LazyDataModel;
import org.primefaces.PrimeFaces;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import org.primefaces.component.datatable.DataTable;

/** Historial paginado y consulta del comprobante, separado del registro de ventas. */
@Named
@ViewScoped
public class VentasBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(VentasBean.class.getName());
    private LazyDataModel<VentaResumenDTO> ventas;
    private VentaResumenDTO comprobante;
    private String busqueda;
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            ventas = new SqlLazyDataModel<>() {
                private static final long serialVersionUID = 1L;
                @Override protected int countRows() throws SQLException { return new VentasDAO().contarVentasComerciales(busqueda); }
                @Override protected List<VentaResumenDTO> loadRows(int first, int size, String sort, boolean asc) throws SQLException {
                    return new VentasDAO().listarVentasComerciales(busqueda, first, size, sort, asc);
                }
            };
            ventas.setRowCount(new VentasDAO().contarVentasComerciales(busqueda));
            errorCarga = null;
            Integer id = FacesViewSupport.idConsultaEnGet();
            if (id != null) {
                comprobante = new TechStoreFacade().obtenerVentaComercial(id);
                if (comprobante == null) errorCarga = "No existe una venta con ese identificador.";
            }
        } catch (IllegalArgumentException e) {
            errorCarga = e.getMessage();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el historial de ventas.", e);
            errorCarga = "No se pudieron consultar las ventas.";
        }
    }

    public void buscar() {
        if (ventas != null) {
            UIComponent c = FacesContext.getCurrentInstance().getViewRoot().findComponent("historialVentaForm:ventasTabla");
            if (c instanceof DataTable tabla) tabla.setFirst(0);
            try { ventas.setRowCount(new VentasDAO().contarVentasComerciales(busqueda)); }
            catch (SQLException e) { LOGGER.log(Level.SEVERE, "No se pudo contar ventas filtradas.", e); }
        }
    }

    public LazyDataModel<VentaResumenDTO> getVentas() { return ventas; }
    public LazyDataModel<VentaResumenDTO> getVentasFiltradas() { return ventas; }
    public VentaResumenDTO getComprobante() { return comprobante; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public String getErrorCarga() { return errorCarga; }
}
