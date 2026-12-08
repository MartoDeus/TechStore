package facade;

import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.model.SelectItem;
import jakarta.inject.Named;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Cliente;
import modelo.Usuario;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.PrimeFaces;
import org.primefaces.model.LazyDataModel;

@Named @ViewScoped
public class UsuariosBean implements Serializable {
    private static final long serialVersionUID=1L;
    private static final Logger LOGGER=Logger.getLogger(UsuariosBean.class.getName());
    private String busqueda="",filtroEstado="TODOS",errorCarga;
    private Integer filtroRol;
    private int total,activos,inactivos;
    private List<SelectItem> roles=List.of();
    private List<Cliente> empleados=List.of();
    private Usuario usuario=new Usuario(),detalle,pendienteEstado;
    private String estadoPendiente="INACTIVO";
    private Integer empleadoId;
    private String clave;
    private LazyDataModel<Usuario> usuarios=new SqlLazyDataModel<>(){
        private static final long serialVersionUID=1L;
        @Override protected int countRows()throws SQLException{return new TechStoreFacade().contarUsuarios(busqueda,filtroRol,filtroEstado);}
        @Override protected List<Usuario> loadRows(int first,int size,String sort,boolean asc)throws SQLException{return new TechStoreFacade().buscarUsuarios(busqueda,filtroRol,filtroEstado,first,size,sort,asc);}
    };
    @PostConstruct public void cargar(){try{cargarCatalogos();actualizarConteos();Integer id=FacesViewSupport.idConsultaEnGet();if(id!=null){usuario=new TechStoreFacade().obtenerUsuario(id);if(usuario==null)FacesViewSupport.error("El usuario solicitado no existe.");}}catch(IllegalArgumentException e){FacesViewSupport.error(e.getMessage());}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cargar la gestión de usuarios.",e);errorCarga="No se pudo cargar la gestión de usuarios.";}}
    private void cargarCatalogos()throws SQLException{TechStoreFacade f=new TechStoreFacade();List<SelectItem> r=new ArrayList<>();for(Map.Entry<Integer,String>x:f.listarRoles().entrySet())r.add(new SelectItem(x.getKey(),x.getValue()));roles=r;empleados=f.listarEmpleados();}
    public void prepararNuevo(){usuario=new Usuario();empleadoId=null;clave=null;FacesViewSupport.dialogoListo();}
    public void prepararEdicion(int id){try{usuario=new TechStoreFacade().obtenerUsuario(id);clave=null;if(usuario==null){FacesViewSupport.error("El usuario solicitado no existe.");return;}FacesViewSupport.dialogoListo();}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cargar el usuario para editar.",e);FacesViewSupport.error("No se pudo cargar el usuario para editar.");}}
    public void ver(int id){try{detalle=new TechStoreFacade().obtenerUsuario(id);if(detalle==null)FacesViewSupport.error("El usuario solicitado no existe.");}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo consultar el usuario.",e);FacesViewSupport.error("No se pudo consultar el usuario.");}}
    public void guardar(){try{TechStoreFacade f=new TechStoreFacade();boolean editando=usuario.getId()>0;boolean ok=editando?f.actualizarUsuario(usuario,clave):f.guardarUsuario(usuario,clave,empleadoId);if(!ok){FacesViewSupport.error("No se aplicaron cambios.");return;}usuario=new Usuario();clave=null;actualizarConteos();reiniciarTabla();FacesViewSupport.exitoGuardado("Cambios guardados.");FacesViewSupport.guardadoEnDialogo();}catch(IllegalArgumentException e){FacesViewSupport.error(e.getMessage());}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo guardar el usuario.",e);FacesViewSupport.error("No se pudo guardar el usuario; revisa los datos.");}}
    public void prepararCambioEstado(int id,String estado){try{pendienteEstado=new TechStoreFacade().obtenerUsuario(id);estadoPendiente="ACTIVO".equals(estado)?"ACTIVO":"INACTIVO";if(pendienteEstado==null)FacesViewSupport.error("El usuario solicitado no existe.");}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo cargar el usuario.",e);FacesViewSupport.error("No se pudo cargar el usuario.");}}
    public void confirmarCambioEstado(){cambiarEstado(estadoPendiente);}
    private void cambiarEstado(String estado){if(pendienteEstado==null){PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);return;}int id=pendienteEstado.getId();try{Object actor=FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioId");int actorId=actor instanceof Number?((Number)actor).intValue():0;boolean ok=new TechStoreFacade().cambiarEstadoUsuario(id,estado,actorId);pendienteEstado=null;if(ok){actualizarConteos();reiniciarTabla();FacesViewSupport.exitoGuardado("Estado de la cuenta actualizado.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",true);}else{FacesViewSupport.error("El estado de la cuenta no cambió.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);}}catch(SQLException e){LOGGER.log(Level.WARNING,"No se pudo cambiar el estado de la cuenta.",e);FacesViewSupport.error(e.getSQLState()!=null&&e.getSQLState().equals("45000")?e.getMessage():"No se pudo cambiar el estado de la cuenta.");PrimeFaces.current().ajax().addCallbackParam("estadoActualizado",false);}}
    public void buscar(){try{usuarios.setRowCount(new TechStoreFacade().contarUsuarios(busqueda,filtroRol,filtroEstado));errorCarga=null;reiniciarTabla();}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudo filtrar usuarios.",e);errorCarga="No se pudo cargar la gestión de usuarios.";}}
    private void actualizarConteos(){try{TechStoreFacade f=new TechStoreFacade();int[] n=f.resumirUsuarios();total=n[0];activos=n[1];inactivos=n[2];usuarios.setRowCount(f.contarUsuarios(busqueda,filtroRol,filtroEstado));errorCarga=null;}catch(SQLException e){LOGGER.log(Level.SEVERE,"No se pudieron cargar los usuarios.",e);errorCarga="No se pudo cargar la gestión de usuarios.";}}
    private void reiniciarTabla(){if(FacesContext.getCurrentInstance()!=null){var c=FacesContext.getCurrentInstance().getViewRoot().findComponent("usuariosTablaForm:tabla");if(c instanceof DataTable t)t.setFirst(0);}}
    public LazyDataModel<Usuario> getUsuarios(){return usuarios;} public List<SelectItem> getRoles(){return roles;} public List<Cliente> getEmpleados(){return empleados;}
    public Usuario getUsuario(){return usuario;} public void setUsuario(Usuario u){usuario=u;} public Usuario getDetalle(){return detalle;} public Usuario getPendienteEstado(){return pendienteEstado;}
    public String getEstadoPendiente(){return estadoPendiente;} public boolean isActivacionPendiente(){return "ACTIVO".equals(estadoPendiente);}
    public Integer getEmpleadoId(){return empleadoId;} public void setEmpleadoId(Integer v){empleadoId=v;} public String getClave(){return clave;} public void setClave(String v){clave=v;}
    public String getBusqueda(){return busqueda;} public void setBusqueda(String v){busqueda=v;} public Integer getFiltroRol(){return filtroRol;} public void setFiltroRol(Integer v){filtroRol=v;} public String getFiltroEstado(){return filtroEstado;} public void setFiltroEstado(String v){filtroEstado=v;}
    public int getTotal(){return total;} public int getActivos(){return activos;} public int getInactivos(){return inactivos;} public String getErrorCarga(){return errorCarga;} public boolean isEditando(){return usuario!=null&&usuario.getId()>0;} public boolean isMostrarPaginacion(){return usuarios.getRowCount()>10;}
}
