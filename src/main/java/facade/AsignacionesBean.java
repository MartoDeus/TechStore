package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Activo;
import modelo.Asignacion;
import modelo.Cliente;

@Named
@RequestScoped
public class AsignacionesBean {
    private static final Logger LOGGER = Logger.getLogger(AsignacionesBean.class.getName());
    private static final Set<String> ESTADOS = Set.of("OPERATIVO", "MANTENIMIENTO", "BAJA");
    private final TechStoreFacade facade = new TechStoreFacade();
    private List<Activo> disponibles = List.of();
    private List<Cliente> empleados = List.of();
    private List<Asignacion> historial = List.of();
    private Integer activoId;
    private Integer empleadoId;
    private String condicionEntrega;
    private final Map<Integer, String> estadosDevolucion = new HashMap<>();
    private final Map<Integer, String> observacionesDevolucion = new HashMap<>();

    @PostConstruct
    public void cargar() {
        try {
            disponibles = facade.listarActivosDisponibles();
            empleados = facade.listarEmpleados();
            historial = facade.listarHistorialAsignaciones();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el historial de asignaciones.", e);
            FacesViewSupport.error("No se pudo cargar el módulo de asignaciones y devoluciones.");
        }
    }

    public void prepararAsignacion() {
        activoId = null;
        empleadoId = null;
        condicionEntrega = null;
        FacesViewSupport.dialogoListo();
    }

    public void asignar() {
        try {
            Object idSesion = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioId");
            if (!(idSesion instanceof Number responsable) || responsable.intValue() <= 0) {
                throw new IllegalStateException("La sesión expiró. Inicia sesión nuevamente.");
            }
            facade.asignarActivo(activoId, empleadoId, responsable.intValue(), textoOpcional(condicionEntrega));
            activoId = null;
            empleadoId = null;
            condicionEntrega = null;
            try {
                disponibles = facade.listarActivosDisponibles();
                historial = facade.listarHistorialAsignaciones();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "La asignación se guardó, pero no se pudo actualizar la vista.", e);
                FacesViewSupport.advertencia("La asignación se registró, pero no se pudo actualizar la lista.");
            }
            FacesViewSupport.exitoGuardado("Asignación registrada correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException | IllegalStateException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la asignación.", e);
            FacesViewSupport.error("No se pudo completar la asignación.");
        }
    }

    public String devolver(int asignacionId) {
        try {
            String estado = estadosDevolucion.get(asignacionId);
            if (!ESTADOS.contains(estado)) throw new IllegalArgumentException("Selecciona un estado válido para la devolución.");
            facade.devolverActivo(asignacionId, estado, textoOpcional(observacionesDevolucion.get(asignacionId)));
            return FacesViewSupport.redirigirConMensaje("asignaciones",
                    "Devolución registrada; el estado del activo se actualizó.", true);
        } catch (IllegalArgumentException | IllegalStateException e) {
            FacesViewSupport.error(e.getMessage());
            return null;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la devolución.", e);
            FacesViewSupport.error("No se pudo completar la devolución.");
            return null;
        }
    }

    private String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String limpio = valor.trim();
        if (limpio.length() > 255) throw new IllegalArgumentException("Las observaciones no pueden superar 255 caracteres.");
        return limpio;
    }

    public List<Activo> getDisponibles() { return disponibles; }
    public List<Cliente> getEmpleados() { return empleados; }
    public List<Asignacion> getHistorial() { return historial; }
    public Integer getActivoId() { return activoId; }
    public void setActivoId(Integer activoId) { this.activoId = activoId; }
    public Integer getEmpleadoId() { return empleadoId; }
    public void setEmpleadoId(Integer empleadoId) { this.empleadoId = empleadoId; }
    public String getCondicionEntrega() { return condicionEntrega; }
    public void setCondicionEntrega(String condicionEntrega) { this.condicionEntrega = condicionEntrega; }
    public Map<Integer, String> getEstadosDevolucion() { return estadosDevolucion; }
    public Map<Integer, String> getObservacionesDevolucion() { return observacionesDevolucion; }
    public String[] getEstados() { return new String[]{"OPERATIVO", "MANTENIMIENTO", "BAJA"}; }
}
