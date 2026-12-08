package facade;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Categoria;

@Named
@RequestScoped
public class CategoriasBean {
    private static final Logger LOGGER = Logger.getLogger(CategoriasBean.class.getName());
    private final TechStoreFacade facade = new TechStoreFacade();
    private List<Categoria> categorias = List.of();
    private Categoria categoria = new Categoria();
    private String errorCarga;

    @PostConstruct
    public void cargar() {
        try {
            categorias = facade.listarCategorias();
            Integer id = FacesViewSupport.idConsultaEnGet();
            if (id != null) {
                categoria = facade.obtenerCategoria(id);
                if (categoria == null) errorCarga = "La categoría solicitada no existe.";
            }
        } catch (IllegalArgumentException e) {
            errorCarga = e.getMessage();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar las categorías.", e);
            errorCarga = "No se pudieron cargar las categorías.";
        }
        if (errorCarga != null) FacesViewSupport.error(errorCarga);
    }

    public void prepararNuevo() {
        categoria = new Categoria();
        FacesViewSupport.dialogoListo();
    }

    public void prepararEdicion(int id) {
        try {
            categoria = facade.obtenerCategoria(id);
            if (categoria == null) {
                FacesViewSupport.error("La categoría solicitada no existe.");
                return;
            }
            FacesViewSupport.dialogoListo();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la categoría para editar.", e);
            FacesViewSupport.error("No se pudo cargar la categoría para editar.");
        }
    }

    public void guardar() {
        try {
            boolean editando = categoria.getId() > 0;
            boolean guardado = editando ? facade.actualizarCategoria(categoria) : facade.guardarCategoria(categoria);
            if (!guardado) {
                FacesViewSupport.error("No se aplicaron cambios.");
                return;
            }
            categoria = new Categoria();
            try {
                categorias = facade.listarCategorias();
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "La categoría se guardó, pero no se pudo actualizar la lista.", e);
                FacesViewSupport.advertencia("La categoría se guardó, pero no se pudo actualizar la lista.");
            }
            FacesViewSupport.exitoGuardado("Categoría guardada correctamente.");
            FacesViewSupport.guardadoEnDialogo();
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error("Revisa el nombre y la descripción de la categoría.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la categoría.", e);
            FacesViewSupport.error("No se pudo guardar la categoría; podría estar vinculada a activos.");
        }
    }

    public void eliminar(int id) {
        try {
            boolean eliminado = facade.eliminarCategoria(id);
            if (eliminado) {
                categorias = facade.listarCategorias();
                FacesViewSupport.informacion("Categoría eliminada.");
            } else {
                FacesViewSupport.error("No se eliminó: la categoría no existe o todavía está en uso.");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar la categoría.", e);
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                FacesViewSupport.error("No se puede eliminar esta categoría porque hay productos o compras que la utilizan.");
            } else {
                FacesViewSupport.error("No se pudo eliminar la categoría. Revisa los registros del servidor.");
            }
        }
    }

    public List<Categoria> getCategorias() { return categorias; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public boolean isEditando() {
        return categoria != null && categoria.getId() > 0;
    }
}
