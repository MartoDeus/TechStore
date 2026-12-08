package dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** Grupo de unidades comerciales equivalentes para seleccionar cantidades en una venta. */
public class ProductoVentaGrupoDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private int idReferencia;
    private String nombre;
    private String modelo;
    private String categoria;
    private String marca;
    private BigDecimal precio;
    private int disponibles;

    public int getIdReferencia() { return idReferencia; }
    public void setIdReferencia(int idReferencia) { this.idReferencia = idReferencia; }
    public String getClave() { return Integer.toString(idReferencia); }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public int getDisponibles() { return disponibles; }
    public void setDisponibles(int disponibles) { this.disponibles = disponibles; }
}
