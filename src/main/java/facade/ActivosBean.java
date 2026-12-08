package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Activo;
import modelo.Categoria;
import modelo.TipoVino;

@Named
@RequestScoped
public class ActivosBean {
    private static final Logger LOGGER = Logger.getLogger(ActivosBean.class.getName());
    private static final List<String> ESTADOS = List.of("OPERATIVO", "MANTENIMIENTO", "BAJA");
    private final TechStoreFacade facade = new TechStoreFacade();
    private List<Activo> activos = List.of();
    private List<Categoria> categorias = List.of();
    private List<TipoVino> marcas = List.of();
    private Activo activo = new Activo();

    @PostConstruct
    public void cargar() {
        try {
            activos = facade.listarActivos();
            categorias = facade.listarCategorias();
            marcas = facade.listarMarcas();
            Integer id = FacesViewSupport.idConsultaEnGet();
            if (id != null) {
                activo = facade.obtenerActivo(id);
                if (activo == null) FacesViewSupport.error("El activo solicitado no existe.");
            } else {
                activo.setEstadoOperativo("OPERATIVO");
            }
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los activos.", e);
            FacesViewSupport.error("No se pudieron cargar los activos y sus catálogos.");
        }
    }

    public void prepararNuevo() {
        activo = new Activo();
        activo.setEstadoOperativo("OPERATIVO");
        FacesViewSupport.dialogoListo();
    }

    public void prepararEdicion(int id) {
        try {
            activo = facade.obtenerActivo(id);
            if (activo == null) {
                FacesViewSupport.error("El activo solicitado no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el activo para editar.", e);
            FacesViewSupport.error("No se pudo cargar el activo para editar.");
        }
    }

    public void guardar() {
        try {
            if (!ESTADOS.contains(activo.getEstadoOperativo())) throw new IllegalArgumentException();
            boolean editando = activo.getId() > 0;
            boolean guardado = editando ? facade.actualizarActivo(activo) : facade.guardarActivo(activo);
            if (!guardado) {
                FacesViewSupport.error("No se aplicaron cambios; revisa sus referencias.");
                return;
            }
            activo = new Activo();
            activo.setEstadoOperativo("OPERATIVO");
            try {
                activos = facade.listarActivos();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "El activo se guardó, pero no se pudo actualizar la lista.", e);
                FacesViewSupport.advertencia("El activo se guardó, pero no se pudo actualizar la lista.");
            }
            FacesViewSupport.exitoGuardado("Activo guardado correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error("Revisa los campos obligatorios, el estado y las longitudes.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar el activo.", e);
            FacesViewSupport.error("No se pudo guardar; verifica que el código de inventario sea único.");
        }
    }

    public String darDeBaja(int id) {
        try {
            boolean dadoDeBaja = facade.eliminarActivo(id);
            return FacesViewSupport.redirigirConMensaje("activos",
                    dadoDeBaja ? "Activo dado de baja; se conserva su historial."
                            : "No se pudo dar de baja; puede tener una asignación vigente.", dadoDeBaja);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo dar de baja el activo.", e);
            FacesViewSupport.error("No se pudo dar de baja el activo.");
            return null;
        }
    }

    public List<Activo> getActivos() { return activos; }
    public List<Categoria> getCategorias() { return categorias; }
    public List<TipoVino> getMarcas() { return marcas; }
    public Activo getActivo() { return activo; }
    public void setActivo(Activo activo) { this.activo = activo; }
    public List<String> getEstados() { return ESTADOS; }
    public boolean isEditando() {
        return activo != null && activo.getId() > 0;
    }
}
