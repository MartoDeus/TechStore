package modelo;

import java.math.BigDecimal;

public class DetalleCompra {
    private int id;
    private int idCompra;
    private String nombreProducto;
    private int idCategoria;
    private int idMarca;
    private int cantidad;
    private BigDecimal costoUnitario = BigDecimal.ZERO;
    private BigDecimal precioVenta = BigDecimal.ZERO;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private String categoria;
    private String marca;
    public int getId(){return id;} public void setId(int v){id=v;}
    public int getIdCompra(){return idCompra;} public void setIdCompra(int v){idCompra=v;}
    public String getNombreProducto(){return nombreProducto;} public void setNombreProducto(String v){nombreProducto=v;}
    public int getIdCategoria(){return idCategoria;} public void setIdCategoria(int v){idCategoria=v;}
    public int getIdMarca(){return idMarca;} public void setIdMarca(int v){idMarca=v;}
    public int getCantidad(){return cantidad;} public void setCantidad(int v){cantidad=v;}
    public BigDecimal getCostoUnitario(){return costoUnitario;} public void setCostoUnitario(BigDecimal v){costoUnitario=v;}
    public BigDecimal getPrecioVenta(){return precioVenta;} public void setPrecioVenta(BigDecimal v){precioVenta=v;}
    public BigDecimal getSubtotal(){return subtotal;} public void setSubtotal(BigDecimal v){subtotal=v;}
    public String getCategoria(){return categoria;} public void setCategoria(String v){categoria=v;}
    public String getMarca(){return marca;} public void setMarca(String v){marca=v;}
}
