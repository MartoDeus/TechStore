package facade;

import jakarta.faces.context.FacesContext;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;

/** PrimeFaces adapter for database-backed page and count queries. */
public abstract class SqlLazyDataModel<T> extends LazyDataModel<T> implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(SqlLazyDataModel.class.getName());

    protected SqlLazyDataModel() { }

    protected abstract int countRows() throws SQLException;
    protected abstract List<T> loadRows(int first, int pageSize, String sortField, boolean ascending) throws SQLException;

    @Override
    public int count(Map<String, FilterMeta> filters) {
        try {
            return countRows();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo contar los resultados para la tabla.", e);
            return 0;
        }
    }

    @Override
    public List<T> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filters) {
        String sortField = null;
        boolean ascending = false;
        if (sortBy != null) {
            for (SortMeta meta : sortBy.values()) {
                if (meta != null && meta.isActive() && meta.getField() != null) {
                    sortField = meta.getField();
                    ascending = meta.getOrder() == SortOrder.ASCENDING;
                    break;
                }
            }
        }
        try {
            return loadRows(Math.max(0, first), Math.max(1, pageSize), sortField, ascending);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la página de resultados.", e);
            return List.of();
        }
    }

    protected String currentText(String clientId) {
        if (FacesContext.getCurrentInstance() == null) return "";
        Object value = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap().get(clientId);
        return value == null ? "" : value.toString().trim();
    }
}
