package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.MetodoPago;

@Named
@RequestScoped
public class ConfiguracionBean {
    private static final Logger LOGGER = Logger.getLogger(ConfiguracionBean.class.getName());
    private List<MetodoPago> metodosPago = List.of();
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            metodosPago = new TechStoreFacade().listarMetodosPago();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la consulta de métodos de pago.", e);
            errorCarga = "No se pudieron consultar los métodos de pago.";
        }
    }

    public List<MetodoPago> getMetodosPago() { return metodosPago; }
    public String getErrorCarga() { return errorCarga; }
}
