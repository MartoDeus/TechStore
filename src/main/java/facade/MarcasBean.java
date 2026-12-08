package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.TipoVino;

@Named
@RequestScoped
public class MarcasBean {
    private static final Logger LOGGER = Logger.getLogger(MarcasBean.class.getName());
    private final TechStoreFacade facade = new TechStoreFacade();
    private List<TipoVino> marcas = List.of();
    private TipoVino marca = new TipoVino();

    @PostConstruct
    public void cargar() {
        try {
            marcas = facade.listarMarcas();
            Integer id = FacesViewSupport.idConsultaEnGet();
            if (id != null) {
                marca = facade.obtenerMarca(id);
                if (marca == null) FacesViewSupport.error("La marca solicitada no existe.");
            }
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar las marcas.", e);
            FacesViewSupport.error("No se pudieron cargar las marcas.");
        }
    }

    public void prepararNuevo() {
        marca = new TipoVino();
        FacesViewSupport.dialogoListo();
    }

    public void prepararEdicion(int id) {
        try {
            marca = facade.obtenerMarca(id);
            if (marca == null) {
                FacesViewSupport.error("La marca solicitada no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la marca para editar.", e);
            FacesViewSupport.error("No se pudo cargar la marca para editar.");
        }
    }

    public void guardar() {
        try {
            boolean editando = marca.getId() > 0;
            boolean guardada = editando ? facade.actualizarMarca(marca) : facade.guardarMarca(marca);
            if (!guardada) {
                FacesViewSupport.error("No se aplicaron cambios.");
                return;
            }
            marca = new TipoVino();
            try {
                marcas = facade.listarMarcas();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "La marca se guardó, pero no se pudo actualizar la lista.", e);
                FacesViewSupport.advertencia("La marca se guardó, pero no se pudo actualizar la lista.");
            }
            FacesViewSupport.exitoGuardado("Marca guardada correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error("Revisa los campos de la marca y sus longitudes.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la marca.", e);
            FacesViewSupport.error("No se pudo guardar; comprueba si la marca está asociada a activos.");
        }
    }

    public void eliminar(int id) {
        try {
            boolean eliminada = facade.eliminarMarca(id);
            if (eliminada) {
                marcas = facade.listarMarcas();
                FacesViewSupport.informacion("Marca eliminada.");
            } else FacesViewSupport.error("No se eliminó: la marca no existe o está en uso.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar la marca.", e);
            if (e.getSQLState() != null && e.getSQLState().startsWith("23"))
                FacesViewSupport.error("No se puede eliminar esta marca porque hay productos o compras que la utilizan.");
            else FacesViewSupport.error("No se pudo eliminar la marca.");
        }
    }

    public List<TipoVino> getMarcas() { return marcas; }
    public TipoVino getMarca() { return marca; }
    public void setMarca(TipoVino marca) { this.marca = marca; }
    public boolean isEditando() {
        return marca != null && marca.getId() > 0;
    }
}
