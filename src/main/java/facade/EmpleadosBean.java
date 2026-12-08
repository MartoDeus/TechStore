package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Cliente;

@Named
@RequestScoped
public class EmpleadosBean {
    private static final Logger LOGGER = Logger.getLogger(EmpleadosBean.class.getName());
    private final TechStoreFacade facade = new TechStoreFacade();
    private List<Cliente> empleados = List.of();
    private Cliente empleado = new Cliente();

    @PostConstruct
    public void cargar() {
        try {
            empleados = facade.listarEmpleados();
            Integer id = FacesViewSupport.idConsultaEnGet();
            if (id != null) {
                empleado = facade.obtenerEmpleado(id);
                if (empleado == null) FacesViewSupport.error("El empleado solicitado no existe.");
            }
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los empleados.", e);
            FacesViewSupport.error("No se pudieron cargar los empleados.");
        }
    }

    public void prepararNuevo() {
        empleado = new Cliente();
        FacesViewSupport.dialogoListo();
    }

    public void prepararEdicion(int id) {
        try {
            empleado = facade.obtenerEmpleado(id);
            if (empleado == null) {
                FacesViewSupport.error("El empleado solicitado no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el empleado para editar.", e);
            FacesViewSupport.error("No se pudo cargar el empleado para editar.");
        }
    }

    public void guardar() {
        try {
            boolean editando = empleado.getId() > 0;
            boolean guardado = editando ? facade.actualizarEmpleado(empleado) : facade.guardarEmpleado(empleado);
            if (!guardado) {
                FacesViewSupport.error("No se aplicaron cambios.");
                return;
            }
            empleado = new Cliente();
            try {
                empleados = facade.listarEmpleados();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "El empleado se guardó, pero no se pudo actualizar la lista.", e);
                FacesViewSupport.advertencia("El empleado se guardó, pero no se pudo actualizar la lista.");
            }
            FacesViewSupport.exitoGuardado("Empleado guardado correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error("Revisa los campos obligatorios y sus longitudes.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar el empleado.", e);
            FacesViewSupport.error("No se pudo guardar; comprueba si tiene asignaciones asociadas.");
        }
    }

    public void eliminar(int id) {
        try {
            boolean eliminado = facade.eliminarEmpleado(id);
            if (eliminado) {
                empleados = facade.listarEmpleados();
                FacesViewSupport.informacion("Empleado eliminado.");
            } else FacesViewSupport.error("No se eliminó: el empleado no existe o tiene actividad asociada.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el empleado.", e);
            if (e.getSQLState() != null && e.getSQLState().startsWith("23"))
                FacesViewSupport.error("No se puede eliminar este empleado porque tiene ventas o asignaciones históricas.");
            else FacesViewSupport.error("No se pudo eliminar el empleado.");
        }
    }

    public List<Cliente> getEmpleados() { return empleados; }
    public Cliente getEmpleado() { return empleado; }
    public void setEmpleado(Cliente empleado) { this.empleado = empleado; }
    public boolean isEditando() {
        return empleado != null && empleado.getId() > 0;
    }
}
