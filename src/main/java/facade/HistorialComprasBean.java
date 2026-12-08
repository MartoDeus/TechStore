package facade;

import dto.CompraHistorialDTO;
import dto.ResumenHistorialComprasDTO;
import dto.UnidadCompraDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Proveedores;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.LazyDataModel;

@Named @ViewScoped
public class HistorialComprasBean implements Serializable {
    private static final long serialVersionUID=1L;
    private static final Logger LOG=Logger.getLogger(HistorialComprasBean.class.getName());
    private transient TechStoreFacade facade=new TechStoreFacade();
    private TechStoreFacade facade(){if(facade==null)facade=new TechStoreFacade();return facade;}
    private LazyDataModel<CompraHistorialDTO> compras = new SqlLazyDataModel<>() {
        private static final long serialVersionUID = 1L;
        @Override protected int countRows() throws SQLException {
            return facade().contarHistorialCompras(desde,hasta,proveedorId,estado,criterio);
        }
        @Override protected List<CompraHistorialDTO> loadRows(int first,int size,String sort,boolean asc) throws SQLException {
            return facade().listarPaginaHistorialCompras(desde,hasta,proveedorId,estado,criterio,first,size,sort,asc);
        }
    };
    private ResumenHistorialComprasDTO resumen=new ResumenHistorialComprasDTO();
    private List<Proveedores> proveedores=List.of();
    private LocalDate desde;
    private LocalDate hasta;
    private Integer proveedorId;
    private String estado="TODOS";
    private String criterio="";
    private CompraHistorialDTO seleccionada;
    private List<UnidadCompraDTO> unidadesCompra = List.of();
    private List<UnidadCompraDTO> unidadesFiltradas = List.of();
    private String busquedaUnidad = "";
    private String estadoUnidad = "TODOS";
    private int compraIdAnular;
    private String motivoAnulacion;
    private String errorCarga;

    @PostConstruct public void init(){try{proveedores=facade().listarProveedores();cargar();}catch(SQLException e){LOG.log(Level.SEVERE,"No se pudo cargar historial de compras.",e);errorCarga="No se pudo cargar el historial de compras.";}}
    public void cargar(){try{compras.setRowCount(facade().contarHistorialCompras(desde,hasta,proveedorId,estado,criterio));resumen=facade().resumirHistorialCompras(desde,hasta,proveedorId,estado,criterio);errorCarga=null;reiniciarPagina();}catch(SQLException|IllegalArgumentException e){LOG.log(Level.WARNING,"No se pudo filtrar el historial de compras.",e);errorCarga=e.getMessage();compras.setRowCount(0);resumen=new ResumenHistorialComprasDTO();}}
    private void reiniciarPagina(){if(FacesContext.getCurrentInstance()!=null){var c=FacesContext.getCurrentInstance().getViewRoot().findComponent("historialForm:tabla");if(c instanceof DataTable t)t.setFirst(0);}}
    public void ver(int id){try{seleccionada=facade().obtenerDetalleCompra(id);if(seleccionada==null){unidadesCompra=List.of();unidadesFiltradas=List.of();FacesViewSupport.error("No se encontró la compra seleccionada.");}else{prepararUnidades();}}catch(SQLException e){LOG.log(Level.SEVERE,"No se pudo leer el detalle de la compra.",e);FacesViewSupport.error("No se pudo cargar el detalle de la compra.");}}
    private void prepararUnidades(){
        List<UnidadCompraDTO> unidades=new ArrayList<>();
        for(var detalle:seleccionada.getDetalles())for(UnidadCompraDTO unidad:detalle.getUnidades()){
            unidad.setProducto(detalle.getProducto());unidades.add(unidad);
        }
        unidadesCompra=List.copyOf(unidades);busquedaUnidad="";estadoUnidad="TODOS";unidadesFiltradas=unidadesCompra;
    }
    public void filtrarUnidades(){
        String texto=busquedaUnidad==null?"":busquedaUnidad.trim().toLowerCase(Locale.ROOT);
        String estado=estadoUnidad==null?"TODOS":estadoUnidad;
        unidadesFiltradas=unidadesCompra.stream()
                .filter(u->"TODOS".equals(estado)||estado.equals(u.getEstado()))
                .filter(u->texto.isEmpty()||contiene(u.getProducto(),texto)||contiene(u.getCodigoInventario(),texto)
                        ||contiene(u.getNumeroSerie(),texto)||String.valueOf(u.getId()).contains(texto))
                .toList();
        if(FacesContext.getCurrentInstance()!=null){var c=FacesContext.getCurrentInstance().getViewRoot().findComponent("historialForm:detalleCompraTabs:unidadesTabla");if(c instanceof DataTable t)t.setFirst(0);}
    }
    private boolean contiene(String valor,String criterio){return valor!=null&&valor.toLowerCase(Locale.ROOT).contains(criterio);}
    public List<UnidadCompraDTO> getUnidadesFiltradas(){return unidadesFiltradas;}
    public List<String> getEstadosUnidades(){return unidadesCompra.stream().map(UnidadCompraDTO::getEstado).filter(v->v!=null&&!v.isBlank()).distinct().sorted().toList();}
    public void prepararAnulacion(int id){compraIdAnular=id;motivoAnulacion="";}
    public void anular(){try{Object actor=FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioId");if(!(actor instanceof Number))throw new IllegalArgumentException("La sesión no tiene un usuario válido.");facade().anularCompra(compraIdAnular,motivoAnulacion,((Number)actor).intValue());FacesViewSupport.exitoGuardado("Compra anulada y unidades retiradas del stock vendible.");cargar();seleccionada=null;motivoAnulacion="";compraIdAnular=0;org.primefaces.PrimeFaces.current().ajax().addCallbackParam("anulada",true);}catch(IllegalArgumentException e){FacesViewSupport.error(e.getMessage());}catch(SQLException e){LOG.log(Level.SEVERE,"No se pudo anular la compra; la transacción fue revertida.",e);FacesViewSupport.error("No se pudo anular la compra. No se guardaron cambios parciales.");}}
    public int getTotalComprasValidas(){return resumen.getComprasVigentes();}
    public int getTotalEquiposValidos(){return resumen.getEquiposVigentes();}
    public java.math.BigDecimal getImporteValido(){return resumen.getImporteVigente();}
    public int getTotalAnuladas(){return resumen.getComprasAnuladas();}
    public LazyDataModel<CompraHistorialDTO> getCompras(){return compras;} public List<Proveedores> getProveedores(){return proveedores;}
    public int getCantidadResultados(){return compras.getRowCount();}
    public LocalDate getDesde(){return desde;} public void setDesde(LocalDate v){desde=v;} public LocalDate getHasta(){return hasta;} public void setHasta(LocalDate v){hasta=v;}
    public Integer getProveedorId(){return proveedorId;} public void setProveedorId(Integer v){proveedorId=v;} public String getEstado(){return estado;} public void setEstado(String v){estado=v;}
    public String getCriterio(){return criterio;} public void setCriterio(String v){criterio=v;} public CompraHistorialDTO getSeleccionada(){return seleccionada;}
    public String getBusquedaUnidad(){return busquedaUnidad;} public void setBusquedaUnidad(String v){busquedaUnidad=v;}
    public String getEstadoUnidad(){return estadoUnidad;} public void setEstadoUnidad(String v){estadoUnidad=v;}
    public int getCompraIdAnular(){return compraIdAnular;} public String getMotivoAnulacion(){return motivoAnulacion;} public void setMotivoAnulacion(String v){motivoAnulacion=v;}
    public String getErrorCarga(){return errorCarga;}
}
