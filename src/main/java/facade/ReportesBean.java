package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Activo;
import modelo.Asignacion;
import modelo.Cliente;
import dto.VentaResumenDTO;

@Named
@RequestScoped
public class ReportesBean {
    private static final Logger LOGGER = Logger.getLogger(ReportesBean.class.getName());
    private int activosOperativos;
    private int activosMantenimiento;
    private int activosBaja;
    private int empleados;
    private int asignacionesVigentes;
    private int devolucionesRegistradas;
    private int ventasRegistradas;
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            TechStoreFacade facade = new TechStoreFacade();
            List<Activo> activos = facade.listarActivos();
            List<Cliente> listaEmpleados = facade.listarEmpleados();
            List<Asignacion> movimientos = facade.listarHistorialAsignaciones();
            List<VentaResumenDTO> ventas = facade.listarVentasComerciales();
            activosOperativos = (int) activos.stream().filter(a -> "OPERATIVO".equals(a.getEstadoOperativo())).count();
            activosMantenimiento = (int) activos.stream().filter(a -> "MANTENIMIENTO".equals(a.getEstadoOperativo())).count();
            activosBaja = (int) activos.stream().filter(a -> "BAJA".equals(a.getEstadoOperativo())).count();
            empleados = listaEmpleados.size();
            asignacionesVigentes = (int) movimientos.stream().filter(Asignacion::isVigente).count();
            devolucionesRegistradas = (int) movimientos.stream().filter(m -> !m.isVigente()).count();
            ventasRegistradas = ventas.size();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el resumen de reportes.", e);
            errorCarga = "No se pudo consultar el resumen. Vuelve a cargar la página.";
        }
    }

    public int getActivosOperativos() { return activosOperativos; }
    public int getActivosMantenimiento() { return activosMantenimiento; }
    public int getActivosBaja() { return activosBaja; }
    public int getEmpleados() { return empleados; }
    public int getAsignacionesVigentes() { return asignacionesVigentes; }
    public int getDevolucionesRegistradas() { return devolucionesRegistradas; }
    public int getVentasRegistradas() { return ventasRegistradas; }
    public String getErrorCarga() { return errorCarga; }
}
