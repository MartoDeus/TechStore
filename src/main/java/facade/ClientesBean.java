package facade;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Cliente;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.LazyDataModel;

@Named @ViewScoped
public class ClientesBean implements Serializable {
    private static final long serialVersionUID=1L;
    private static final Logger LOGGER=Logger.getLogger(ClientesBean.class.getName());
    private String busqueda="", filtroEstado="TODOS", errorCarga;
    private int total, activos, inactivos;
    private Cliente cliente=new Cliente(), detalle, pendienteEstado;
    private String estadoPendiente="INACTIVO";
    private LazyDataModel<Cliente> clientes=new SqlLazyDataModel<>() {
        private static final long serialVersionUID=1L;
        @Override protected int countRows()throws SQLException{return new TechStoreFacade().contarClientesComerciales(busqueda,filtroEstado);}
        @Override protected List<Cliente> loadRows(int first,int size,String sort,boolean asc)throws SQLException{return new TechStoreFacade().buscarClientesComerciales(busqueda,filtroEstado,first,size,sort,asc);}
    };
    @PostConstruct public void cargar(){refrescarConteos();}
    public void prepararNuevoCliente(){cliente=new Cliente();cliente.setEstado("ACTIVO");FacesViewSupport.dialogoListo();PrimeFaces.current().resetInputs("clienteDialogForm");}
    public void prepararEdicion(int id){try{cliente=new TechStoreFacade().obtenerClienteComercial(id);if(cliente==null){FacesViewSupport.error("El cliente solicitado no existe.");return;}FacesViewSupport.dialogoListo();}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cargar el cliente.",e);FacesViewSupport.error("No se pudo cargar el cliente.");}}
    public void ver(int id){try{detalle=new TechStoreFacade().obtenerClienteComercial(id);if(detalle==null)FacesViewSupport.error("El cliente solicitado no existe.");}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo consultar el cliente.",e);FacesViewSupport.error("No se pudo consultar el cliente.");}}
    public void registrarCliente(){guardar();}
    public void guardar(){try{
        TechStoreFacade f=new TechStoreFacade();boolean editando=cliente.getId()>0;
        boolean ok=editando?f.actualizarClienteComercial(cliente):f.guardarClienteComercial(cliente);
        if(!ok){FacesViewSupport.error("No se aplicaron cambios.");return;}
        cliente=new Cliente();cliente.setEstado("ACTIVO");refrescarConteos();reiniciarTabla();
        FacesViewSupport.exitoGuardado(editando?"Cliente actualizado correctamente.":"Cliente registrado correctamente.");FacesViewSupport.guardadoEnDialogo();
    }catch(IllegalArgumentException e){FacesViewSupport.error(e.getMessage());}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo guardar el cliente.",e);if("23000".equals(e.getSQLState()))FacesViewSupport.error("Ya existe un cliente con ese tipo y número de documento.");else FacesViewSupport.error("No se pudo guardar el cliente.");}}
    public void prepararCambioEstado(int id,String estado){try{pendienteEstado=new TechStoreFacade().obtenerClienteComercial(id);estadoPendiente="ACTIVO".equals(estado)?"ACTIVO":"INACTIVO";if(pendienteEstado==null)FacesViewSupport.error("El cliente solicitado no existe.");}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cargar el cliente.",e);FacesViewSupport.error("No se pudo cargar el cliente.");}}
    public void cambiarEstado(String estado){if(pendienteEstado==null){PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);return;}try{boolean ok=new TechStoreFacade().actualizarEstadoCliente(pendienteEstado.getId(),estado);pendienteEstado=null;if(ok){refrescarConteos();reiniciarTabla();FacesViewSupport.exitoGuardado("Estado del cliente actualizado.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",true);}else{FacesViewSupport.error("El estado del cliente no cambió.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);}}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cambiar el estado del cliente.",e);FacesViewSupport.error("No se pudo cambiar el estado del cliente.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);}}
    public void confirmarCambioEstado(){cambiarEstado(estadoPendiente);}
    public void buscar(){try{clientes.setRowCount(new TechStoreFacade().contarClientesComerciales(busqueda,filtroEstado));errorCarga=null;reiniciarTabla();}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo filtrar clientes.",e);errorCarga="No se pudieron consultar los clientes.";}}
    private void refrescarConteos(){try{int[] n=new TechStoreFacade().resumirClientesComerciales();total=n[0];activos=n[1];inactivos=n[2];clientes.setRowCount(new TechStoreFacade().contarClientesComerciales(busqueda,filtroEstado));errorCarga=null;}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudieron cargar los clientes.",e);errorCarga="No se pudieron consultar los clientes.";}}
    private void reiniciarTabla(){if(jakarta.faces.context.FacesContext.getCurrentInstance()!=null){var c=jakarta.faces.context.FacesContext.getCurrentInstance().getViewRoot().findComponent("clientesForm:tabla");if(c instanceof DataTable t)t.setFirst(0);}}
    public LazyDataModel<Cliente> getClientes(){return clientes;} public Cliente getClienteNuevo(){return cliente;} public void setClienteNuevo(Cliente c){cliente=c;}
    public Cliente getCliente(){return cliente;} public void setCliente(Cliente c){cliente=c;} public Cliente getDetalle(){return detalle;} public Cliente getPendienteEstado(){return pendienteEstado;}
    public String getEstadoPendiente(){return estadoPendiente;} public boolean isActivacionPendiente(){return "ACTIVO".equals(estadoPendiente);}
    public String getBusqueda(){return busqueda;} public void setBusqueda(String v){busqueda=v;} public String getFiltroEstado(){return filtroEstado;} public void setFiltroEstado(String v){filtroEstado=v;}
    public int getTotal(){return total;} public int getActivos(){return activos;} public int getInactivos(){return inactivos;} public String getErrorCarga(){return errorCarga;}
    public boolean isEditando(){return cliente!=null&&cliente.getId()>0;} public boolean isMostrarPaginacion(){return clientes.getRowCount()>10;}
}
