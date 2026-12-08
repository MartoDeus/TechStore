package facade;

import dto.DashboardResumenDTO;
import dto.VentaResumenDTO;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named
@RequestScoped
public class DashboardBean {
    private static final Logger LOGGER = Logger.getLogger(DashboardBean.class.getName());
    private final TechStoreFacade facade = new TechStoreFacade();
    private DashboardResumenDTO resumen = new DashboardResumenDTO();
    private List<VentaResumenDTO> ventasRecientes = List.of();
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            resumen = facade.obtenerResumenDashboard();
            ventasRecientes = facade.listarVentasComercialesRecientes(5);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el resumen del Dashboard.", e);
            errorCarga = "No se pudo consultar el resumen. Vuelve a cargar la página.";
        }
    }

    public DashboardResumenDTO getResumen() { return resumen; }
    public List<VentaResumenDTO> getVentasRecientes() { return ventasRecientes; }
    public String getErrorCarga() { return errorCarga; }
}
