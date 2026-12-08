package facade;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Compra;
import modelo.DetalleCompra;
import modelo.Proveedores;
import modelo.Categoria;
import modelo.TipoVino;

@Named @ViewScoped
public class CompraBean implements Serializable {
    private static final long serialVersionUID=1L;
    private static final Logger LOG=Logger.getLogger(CompraBean.class.getName());
    private transient TechStoreFacade facade=new TechStoreFacade();
    private TechStoreFacade facade(){if(facade==null)facade=new TechStoreFacade();return facade;}
    private Compra compra=new Compra();
    private DetalleCompra borrador=new DetalleCompra();
    private List<Proveedores> proveedores=List.of();
    private List<Categoria> categorias=List.of();
    private List<TipoVino> marcas=List.of();
    private int indiceEdicion=-1;
    private String errorCarga;
    @PostConstruct public void cargar(){
        try { proveedores=facade().listarProveedores().stream().filter(p->"ACTIVO".equals(p.getEstado())).toList(); categorias=facade().listarCategorias(); marcas=facade().listarMarcas(); }
        catch(SQLException e){LOG.log(Level.SEVERE,"No se pudieron cargar catálogos de compra.",e);errorCarga="No se pudieron cargar proveedores, categorías o marcas.";}
    }
    public void agregarDetalle(){
        if(borrador.getNombreProducto()==null||borrador.getNombreProducto().isBlank()){FacesViewSupport.error("Escribe el nombre del producto.");return;}
        if(borrador.getIdCategoria()<=0){FacesViewSupport.error("Selecciona una categoría para el producto.");return;}
        if(borrador.getIdMarca()<=0){FacesViewSupport.error("Selecciona una marca para el producto.");return;}
        if(borrador.getCantidad()<1){FacesViewSupport.error("Indica una cantidad mayor que cero.");return;}
        if(borrador.getCostoUnitario()==null||borrador.getCostoUnitario().signum()<0){FacesViewSupport.error("Indica un costo unitario válido.");return;}
        if(borrador.getPrecioVenta()==null||borrador.getPrecioVenta().signum()<=0){FacesViewSupport.error("Indica un precio de venta mayor que cero.");return;}
        Categoria cat=categorias.stream().filter(c->c.getId()==borrador.getIdCategoria()).findFirst().orElse(null);
        TipoVino marca=marcas.stream().filter(m->m.getId()==borrador.getIdMarca()).findFirst().orElse(null);
        if(cat==null){FacesViewSupport.error("La categoría seleccionada ya no está disponible. Actualiza la pantalla y vuelve a elegirla.");return;}
        if(marca==null){FacesViewSupport.error("La marca seleccionada ya no está disponible. Actualiza la pantalla y vuelve a elegirla.");return;}
        borrador.setNombreProducto(borrador.getNombreProducto().trim());borrador.setCategoria(cat.getNombre());borrador.setMarca(marca.getNombre());
        borrador.setSubtotal(borrador.getCostoUnitario().multiply(BigDecimal.valueOf(borrador.getCantidad())).setScale(2,java.math.RoundingMode.HALF_UP));
        if(indiceEdicion>=0)compra.getDetalles().set(indiceEdicion,borrador);else compra.getDetalles().add(borrador);
        limpiarBorrador();
        FacesViewSupport.informacion("Producto agregado al detalle de compra.");
    }
    public void prepararEdicion(int i){if(i>=0&&i<compra.getDetalles().size()){indiceEdicion=i;borrador=copiar(compra.getDetalles().get(i));}}
    public void retirar(int i){if(i>=0&&i<compra.getDetalles().size()){compra.getDetalles().remove(i);if(indiceEdicion==i)limpiarBorrador();else if(indiceEdicion>i)indiceEdicion--;}}
    private DetalleCompra copiar(DetalleCompra x){DetalleCompra d=new DetalleCompra();d.setNombreProducto(x.getNombreProducto());d.setIdCategoria(x.getIdCategoria());d.setIdMarca(x.getIdMarca());d.setCantidad(x.getCantidad());d.setCostoUnitario(x.getCostoUnitario());d.setPrecioVenta(x.getPrecioVenta());d.setSubtotal(x.getSubtotal());d.setCategoria(x.getCategoria());d.setMarca(x.getMarca());return d;}
    public void limpiarBorrador(){borrador=new DetalleCompra();indiceEdicion=-1;}
    public List<String> completarProducto(String criterio){try{return facade().sugerirNombresProductos(criterio);}catch(SQLException e){LOG.log(Level.WARNING,"No se pudieron sugerir productos existentes.",e);return List.of();}}
    public void registrar(){if(compra.getDetalles()==null||compra.getDetalles().isEmpty()){FacesViewSupport.error("Debes agregar al menos un producto al detalle antes de registrar la compra.");return;}try{Object actor=jakarta.faces.context.FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioId");int usuarioId=actor instanceof Number?((Number)actor).intValue():0;facade().registrarCompra(compra,usuarioId);compra=new Compra();limpiarBorrador();FacesViewSupport.exitoGuardado("Compra registrada; los equipos quedaron pendientes de identificación.");}
        catch(IllegalArgumentException e){FacesViewSupport.error(e.getMessage());}
        catch(SQLException e){if(e.getErrorCode()==1062)FacesViewSupport.error("Ya existe una compra con ese comprobante para el proveedor.");else{LOG.log(Level.SEVERE,"No se pudo registrar la compra.",e);FacesViewSupport.error("No se pudo registrar la compra; no se guardaron cambios parciales.");}}}
    public void cancelar(){compra=new Compra();limpiarBorrador();}
    public String getRucProveedor(){return proveedores.stream().filter(p->p.getId()==compra.getIdProveedor()).map(Proveedores::getNumDoc).findFirst().orElse("");}
    public int getTotalEquipos(){return compra.getDetalles().stream().mapToInt(DetalleCompra::getCantidad).sum();}
    public BigDecimal getImporteTotal(){return compra.getDetalles().stream().map(DetalleCompra::getSubtotal).reduce(BigDecimal.ZERO,BigDecimal::add);}
    public BigDecimal getSubtotalBorrador(){return borrador.getCostoUnitario()==null?BigDecimal.ZERO:borrador.getCostoUnitario().multiply(BigDecimal.valueOf(Math.max(0,borrador.getCantidad()))).setScale(2,java.math.RoundingMode.HALF_UP);}
    public boolean isEditandoDetalle(){return indiceEdicion>=0;}
    public Compra getCompra(){return compra;} public void setCompra(Compra v){compra=v;}
    public DetalleCompra getBorrador(){return borrador;} public void setBorrador(DetalleCompra v){borrador=v;}
    public List<Proveedores> getProveedores(){return proveedores;} public List<Categoria> getCategorias(){return categorias;} public List<TipoVino> getMarcas(){return marcas;}
    public String getErrorCarga(){return errorCarga;}
}
