package facade;

import dto.DevolucionComercialDTO;
import dto.ProductoInventarioDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.model.LazyDataModel;

@Named
@ViewScoped
public class DevolucionesProductoBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(DevolucionesProductoBean.class.getName());
    private String codigoOSerie;
    private String motivo;
    private String observaciones;
    private int productoSeleccionadoId;
    private List<ProductoInventarioDTO> resultados = List.of();
    private LazyDataModel<DevolucionComercialDTO> devoluciones = new SqlLazyDataModel<>() {
        private static final long serialVersionUID = 1L;
        @Override protected int countRows() throws SQLException { return new TechStoreFacade().contarDevolucionesComerciales(); }
        @Override protected List<DevolucionComercialDTO> loadRows(int first,int size,String sort,boolean asc) throws SQLException {
            return new TechStoreFacade().listarPaginaDevolucionesComerciales(first,size);
        }
    };
    private boolean busquedaRealizada;
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        recargarHistorial();
    }

    public void buscar() {
        busquedaRealizada = true;
        resultados = List.of();
        if (codigoOSerie == null || codigoOSerie.isBlank()) {
            FacesViewSupport.error("Escribe un código de producto o número de serie.");
            return;
        }
        try {
            resultados = new TechStoreFacade().buscarProductosPorCodigoOSerie(codigoOSerie.trim());
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo buscar el producto para devolución.", e);
            FacesViewSupport.error("No se pudo consultar el producto.");
        }
    }

    public void registrarDevolucion(int productoId) {
        try {
            if (codigoOSerie == null || codigoOSerie.isBlank()) {
                throw new IllegalArgumentException("Vuelve a buscar el producto antes de registrar la devolución.");
            }
            new TechStoreFacade().registrarDevolucionComercial(productoId, motivo, observaciones);
            motivo = null;
            observaciones = null;
            try {
                resultados = new TechStoreFacade().buscarProductosPorCodigoOSerie(codigoOSerie.trim());
                recargarHistorial();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "La devolución se registró, pero no se pudo actualizar la vista.", e);
                FacesViewSupport.advertencia("La devolución se registró; vuelve a cargar para actualizar los datos.");
            }
            FacesViewSupport.exitoGuardado("Devolución registrada; la unidad quedó fuera del stock vendible y pendiente de revisión.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la devolución comercial.", e);
            FacesViewSupport.error("No se pudo registrar la devolución. Verifica el estado de venta de la unidad.");
        }
    }

    public void prepararDevolucion(int productoId) {
        productoSeleccionadoId = productoId;
        motivo = null;
        observaciones = null;
        FacesViewSupport.dialogoListo();
    }

    public void guardarDevolucionSeleccionada() {
        registrarDevolucion(productoSeleccionadoId);
    }

    public void iniciarRevision(int devolucionId) {
        try {
            new TechStoreFacade().iniciarRevisionDevolucion(devolucionId, usuarioDeSesionId());
            recargarHistorial();
            FacesViewSupport.informacion("La unidad pasó a revisión técnica.");
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo iniciar la revisión de devolución.", e);
            FacesViewSupport.error("No se pudo iniciar la revisión de esta devolución.");
        }
    }

    public void resolverRevision(int devolucionId, String disposicion) {
        try {
            new TechStoreFacade().resolverRevisionDevolucion(
                    devolucionId, usuarioDeSesionId(), disposicion);
            recargarHistorial();
            FacesViewSupport.exitoGuardado("Resultado de revisión registrado correctamente.");
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la decisión de revisión.", e);
            FacesViewSupport.error("No se pudo guardar la decisión. Actualiza la lista e inténtalo de nuevo.");
        }
    }

    private int usuarioDeSesionId() {
        Map<String, Object> sesion = FacesContext.getCurrentInstance().getExternalContext().getSessionMap();
        Object id = sesion.get("usuarioId");
        if (id instanceof Number numero && numero.intValue() > 0) return numero.intValue();
        if (id instanceof String texto) {
            try {
                int numero = Integer.parseInt(texto);
                if (numero > 0) return numero;
            } catch (NumberFormatException ignored) { }
        }
        throw new IllegalArgumentException("No se pudo identificar al usuario revisor en la sesión.");
    }

    private void recargarHistorial() {
        try {
            devoluciones.setRowCount(new TechStoreFacade().contarDevolucionesComerciales());
            errorCarga = null;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el historial de devoluciones comerciales.", e);
            errorCarga = "No se pudo consultar el historial de devoluciones.";
            devoluciones.setRowCount(0);
        }
    }

    public boolean puedeRegistrar(ProductoInventarioDTO producto) {
        return producto != null && "VENDIDO".equals(producto.getEstadoComercial())
                && producto.getIdDetalleVentaVigente() != null;
    }

    public String etiquetaEstado(String estado) {
        if (estado == null) return "Sin estado";
        return switch (estado) {
            case "IDENTIFICACION_PENDIENTE" -> "Identificación pendiente";
            case "DISPONIBLE" -> "Disponible para venta";
            case "VENDIDO" -> "Vendido";
            case "DEVUELTO_PENDIENTE_REVISION" -> "Devuelto, pendiente de revisión";
            case "EN_REVISION" -> "En revisión";
            case "REPARACION" -> "En reparación";
            case "DEVUELTO_PROVEEDOR" -> "Devuelto al proveedor";
            case "RESERVADA" -> "Reservada";
            case "BAJA" -> "Baja comercial";
            default -> estado;
        };
    }

    public String getCodigoOSerie() { return codigoOSerie; }
    public void setCodigoOSerie(String codigoOSerie) { this.codigoOSerie = codigoOSerie; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public int getProductoSeleccionadoId() { return productoSeleccionadoId; }
    public void setProductoSeleccionadoId(int productoSeleccionadoId) { this.productoSeleccionadoId = productoSeleccionadoId; }
    public List<ProductoInventarioDTO> getResultados() { return resultados; }
    public LazyDataModel<DevolucionComercialDTO> getDevoluciones() { return devoluciones; }
    public boolean isBusquedaRealizada() { return busquedaRealizada; }
    public String getErrorCarga() { return errorCarga; }
}
