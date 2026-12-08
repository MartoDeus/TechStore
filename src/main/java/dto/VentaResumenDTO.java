package dto;

import java.sql.Timestamp;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Proyección de solo lectura de una venta comercial y su comprobante. */
public class VentaResumenDTO implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private String producto;
    private Timestamp fecha;
    private String usuario;
    private int cantidad;
    private double precioUnitario;
    private BigDecimal total;
    private String comprador;
    private String documentoComprador;
    private String metodoPago;
    private BigDecimal montoRecibido;
    private BigDecimal vuelto;
    private String estadoPago;
    private List<DetalleVentaResumenDTO> detalles = new ArrayList<>();
    private boolean ventaHistoricaSinUnidad;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public Timestamp getFecha() { return fecha; }
    public void setFecha(Timestamp fecha) { this.fecha = fecha; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getComprador() { return comprador; }
    public void setComprador(String comprador) { this.comprador = comprador; }
    public String getDocumentoComprador() { return documentoComprador; }
    public void setDocumentoComprador(String documentoComprador) { this.documentoComprador = documentoComprador; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public BigDecimal getMontoRecibido() { return montoRecibido; }
    public void setMontoRecibido(BigDecimal montoRecibido) { this.montoRecibido = montoRecibido; }
    public BigDecimal getVuelto() { return vuelto; }
    public void setVuelto(BigDecimal vuelto) { this.vuelto = vuelto; }
    public String getEstadoPago() { return estadoPago; }
    public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }
    public List<DetalleVentaResumenDTO> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleVentaResumenDTO> detalles) { this.detalles = detalles; }
    public boolean isVentaHistoricaSinUnidad() { return ventaHistoricaSinUnidad; }
    public void setVentaHistoricaSinUnidad(boolean ventaHistoricaSinUnidad) { this.ventaHistoricaSinUnidad = ventaHistoricaSinUnidad; }
}
