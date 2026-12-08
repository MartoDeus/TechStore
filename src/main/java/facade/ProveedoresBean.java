package facade;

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
import modelo.Proveedores;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.LazyDataModel;

@Named
@ViewScoped
public class ProveedoresBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ProveedoresBean.class.getName());
    private LazyDataModel<Proveedores> proveedores = new SqlLazyDataModel<>() {
        private static final long serialVersionUID = 1L;
        @Override protected int countRows() throws SQLException {
            return new TechStoreFacade().contarProveedores(busqueda, filtroEstado);
        }
        @Override protected List<Proveedores> loadRows(int first, int size, String sort, boolean asc) throws SQLException {
            return new TechStoreFacade().buscarProveedores(busqueda, filtroEstado, first, size, sort, asc);
        }
    };
    private int totalProveedores;
    private Proveedores proveedor = new Proveedores();
    private Proveedores proveedorDetalle;
    private Proveedores proveedorPendienteDesactivar;
    private String busqueda;
    private String filtroEstado = "TODOS";
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            TechStoreFacade f = new TechStoreFacade();
            totalProveedores = f.contarProveedores("", "TODOS");
            proveedores.setRowCount(f.contarProveedores(busqueda, filtroEstado));
            errorCarga = null;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los proveedores.", e);
            errorCarga = "No se pudieron consultar los proveedores.";
        }
    }

    private void actualizarListaTrasCambio(String mensajeAdvertencia) {
        try {
            TechStoreFacade f = new TechStoreFacade();
            totalProveedores = f.contarProveedores("", "TODOS");
            proveedores.setRowCount(f.contarProveedores(busqueda, filtroEstado));
            errorCarga = null;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "El cambio se guardó, pero no se pudo actualizar la lista de proveedores.", e);
            FacesViewSupport.advertencia(mensajeAdvertencia);
        }
        buscar();
    }

    public void prepararNuevo() {
        proveedor = new Proveedores();
        proveedor.setTipoDoc("RUC");
        proveedor.setEstado("ACTIVO");
        FacesViewSupport.dialogoListo();
    }

    public void limpiarFormulario() {
        proveedor = new Proveedores();
        proveedor.setTipoDoc("RUC");
        proveedor.setEstado("ACTIVO");
    }

    public void registrar() {
        if (isEditando()) {
            FacesViewSupport.error("El formulario de registro no puede modificar un proveedor existente.");
            return;
        }
        guardar();
    }

    public void prepararEdicion(int id) {
        try {
            proveedor = new TechStoreFacade().obtenerProveedor(id);
            if (proveedor == null) {
                proveedor = new Proveedores();
                FacesViewSupport.error("El proveedor solicitado ya no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el proveedor para editar.", e);
            FacesViewSupport.error("No se pudo cargar el proveedor para editar.");
        }
    }

    public void prepararDetalle(int id) {
        try {
            proveedorDetalle = new TechStoreFacade().obtenerProveedor(id);
            if (proveedorDetalle == null) {
                FacesViewSupport.error("El proveedor solicitado ya no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo consultar el detalle del proveedor.", e);
            FacesViewSupport.error("No se pudo consultar el proveedor.");
        }
    }

    public void guardar() {
        boolean editando = isEditando();
        try {
            boolean guardado = editando
                    ? new TechStoreFacade().actualizarProveedor(proveedor)
                    : new TechStoreFacade().guardarProveedor(proveedor);
            if (!guardado) {
                FacesViewSupport.error("El proveedor ya no existe o no se aplicaron cambios.");
                return;
            }
            proveedor = new Proveedores();
            actualizarListaTrasCambio("El proveedor se guardó, pero no se pudo actualizar la lista.");
            FacesViewSupport.exitoGuardado(editando
                    ? "Proveedor actualizado correctamente."
                    : "Proveedor registrado correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            if (esDocumentoDuplicado(e)) {
                FacesViewSupport.error("Ya existe un proveedor con ese RUC.");
            } else {
                LOGGER.log(Level.SEVERE, "No se pudo guardar el proveedor.", e);
                FacesViewSupport.error("No se pudo guardar el proveedor. Revisa los datos e inténtalo de nuevo.");
            }
        }
    }

    public void prepararDesactivacion(int id) {
        try {
            proveedorPendienteDesactivar = new TechStoreFacade().obtenerProveedor(id);
            if (proveedorPendienteDesactivar == null) {
                FacesViewSupport.error("El proveedor solicitado ya no existe.");
                return;
            }
            if (!"ACTIVO".equals(proveedorPendienteDesactivar.getEstado())) {
                FacesViewSupport.error("El proveedor ya está inactivo.");
                return;
            }
            PrimeFaces.current().ajax().addCallbackParam("confirmacionLista", true);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el proveedor antes de desactivarlo.", e);
            FacesViewSupport.error("No se pudo consultar el proveedor.");
        }
    }

    public void desactivar() {
        if (proveedorPendienteDesactivar == null || proveedorPendienteDesactivar.getId() <= 0) {
            FacesViewSupport.error("Selecciona un proveedor válido para desactivar.");
            return;
        }
        try {
            boolean cambiado = new TechStoreFacade().actualizarEstadoProveedor(
                    proveedorPendienteDesactivar.getId(), "INACTIVO");
            if (!cambiado) {
                FacesViewSupport.error("El proveedor ya cambió de estado o no existe.");
                return;
            }
            proveedorPendienteDesactivar = null;
            actualizarListaTrasCambio("El proveedor se desactivó, pero no se pudo actualizar la lista.");
            FacesViewSupport.exitoGuardado("Proveedor desactivado. Su ficha se conserva para futuras compras.");
            PrimeFaces.current().ajax().addCallbackParam("estadoCambiado", true);
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo desactivar el proveedor.", e);
            FacesViewSupport.error("No se pudo desactivar el proveedor.");
        }
    }

    public void activar(int id) {
        try {
            boolean cambiado = new TechStoreFacade().actualizarEstadoProveedor(id, "ACTIVO");
            if (!cambiado) {
                FacesViewSupport.error("El proveedor ya cambió de estado o no existe.");
                return;
            }
            actualizarListaTrasCambio("El proveedor se activó, pero no se pudo actualizar la lista.");
            FacesViewSupport.exitoGuardado("Proveedor activado correctamente.");
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo activar el proveedor.", e);
            FacesViewSupport.error("No se pudo activar el proveedor.");
        }
    }

    public void buscar() {
        UIComponent raiz = FacesContext.getCurrentInstance().getViewRoot();
        UIComponent componente = raiz.findComponent("proveedoresForm:tabla");
        if (componente instanceof DataTable tabla) tabla.setFirst(0);
        try { proveedores.setRowCount(new TechStoreFacade().contarProveedores(busqueda, filtroEstado)); }
        catch (SQLException e) { LOGGER.log(Level.SEVERE, "No se pudo contar los proveedores filtrados.", e); }
    }

    private boolean esDocumentoDuplicado(SQLException error) {
        for (SQLException actual = error; actual != null; actual = actual.getNextException()) {
            if (actual.getErrorCode() == 1062) return true;
        }
        return false;
    }

    public LazyDataModel<Proveedores> getProveedores() { return proveedores; }
    public LazyDataModel<Proveedores> getProveedoresFiltrados() { return proveedores; }
    public Proveedores getProveedor() { return proveedor; }
    public void setProveedor(Proveedores proveedor) { this.proveedor = proveedor; }
    public Proveedores getProveedorDetalle() { return proveedorDetalle; }
    public Proveedores getProveedorPendienteDesactivar() { return proveedorPendienteDesactivar; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public String getFiltroEstado() { return filtroEstado; }
    public void setFiltroEstado(String filtroEstado) { this.filtroEstado = filtroEstado; }
    public String getErrorCarga() { return errorCarga; }
    public boolean isEditando() { return proveedor != null && proveedor.getId() > 0; }
    public boolean isHayProveedores() { return totalProveedores > 0; }
    public boolean isMostrarPaginacion() { return proveedores.getRowCount() > 10; }
}
