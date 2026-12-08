package dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DetalleCompraHistorialDTO {
    private int id;
    private String producto;
    private String categoria;
    private String marca;
    private int cantidad;
    private BigDecimal costoUnitario;
    private BigDecimal precioVenta;
    private BigDecimal subtotal;
    private List<UnidadCompraDTO> unidades = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(BigDecimal costoUnitario) { this.costoUnitario = costoUnitario; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(BigDecimal precioVenta) { this.precioVenta = precioVenta; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public List<UnidadCompraDTO> getUnidades() { return unidades; }
    public void setUnidades(List<UnidadCompraDTO> unidades) { this.unidades = unidades; }
}
