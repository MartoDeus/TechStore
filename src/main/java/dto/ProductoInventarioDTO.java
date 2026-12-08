package dto;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** Proyección de solo lectura del inventario comercial existente. */
public class ProductoInventarioDTO implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private String nombre;
    private String categoria;
    private String marca;
    private String codigoInventario;
    private String numeroSerie;
    private String variedad;
    private double precio;
    private int stock;
    private String estadoComercial;
    private Integer idDetalleVentaVigente;
    private int idCategoria;
    private int idMarca;
    private int existenciaFisica;
    private int sinIdentificar;
    private int enRevision;
    private int disponiblesVenta;
    private int vendidos;
    private int dadosDeBaja;
    private double precioMaximo;
    private String proveedorOrigen;
    private String numeroComprobanteCompra;
    private Timestamp fechaAdquisicion;
    private BigDecimal costoUnitarioCompra;
    private int idCompra;
    private boolean tieneMovimientos;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getIdTexto() { return Integer.toString(id); }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getCodigoInventario() { return codigoInventario; }
    public void setCodigoInventario(String codigoInventario) { this.codigoInventario = codigoInventario; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getVariedad() { return variedad; }
    public void setVariedad(String variedad) { this.variedad = variedad; }
    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public String getEstadoComercial() { return estadoComercial; }
    public void setEstadoComercial(String estadoComercial) { this.estadoComercial = estadoComercial; }
    public Integer getIdDetalleVentaVigente() { return idDetalleVentaVigente; }
    public void setIdDetalleVentaVigente(Integer idDetalleVentaVigente) { this.idDetalleVentaVigente = idDetalleVentaVigente; }
    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }
    public int getIdMarca() { return idMarca; }
    public void setIdMarca(int idMarca) { this.idMarca = idMarca; }
    public int getExistenciaFisica() { return existenciaFisica; }
    public void setExistenciaFisica(int existenciaFisica) { this.existenciaFisica = existenciaFisica; }
    public int getSinIdentificar() { return sinIdentificar; }
    public void setSinIdentificar(int sinIdentificar) { this.sinIdentificar = sinIdentificar; }
    public int getEnRevision() { return enRevision; }
    public void setEnRevision(int enRevision) { this.enRevision = enRevision; }
    public int getDisponiblesVenta() { return disponiblesVenta; }
    public void setDisponiblesVenta(int disponiblesVenta) { this.disponiblesVenta = disponiblesVenta; }
    public int getVendidos() { return vendidos; }
    public void setVendidos(int vendidos) { this.vendidos = vendidos; }
    public int getDadosDeBaja() { return dadosDeBaja; }
    public void setDadosDeBaja(int dadosDeBaja) { this.dadosDeBaja = dadosDeBaja; }
    public double getPrecioMaximo() { return precioMaximo; }
    public void setPrecioMaximo(double precioMaximo) { this.precioMaximo = precioMaximo; }
    public String getProveedorOrigen() { return proveedorOrigen; }
    public void setProveedorOrigen(String proveedorOrigen) { this.proveedorOrigen = proveedorOrigen; }
    public String getNumeroComprobanteCompra() { return numeroComprobanteCompra; }
    public void setNumeroComprobanteCompra(String numeroComprobanteCompra) { this.numeroComprobanteCompra = numeroComprobanteCompra; }
    public Timestamp getFechaAdquisicion() { return fechaAdquisicion; }
    public void setFechaAdquisicion(Timestamp fechaAdquisicion) { this.fechaAdquisicion = fechaAdquisicion; }
    public BigDecimal getCostoUnitarioCompra() { return costoUnitarioCompra; }
    public void setCostoUnitarioCompra(BigDecimal costoUnitarioCompra) { this.costoUnitarioCompra = costoUnitarioCompra; }
    public int getIdCompra() { return idCompra; }
    public void setIdCompra(int idCompra) { this.idCompra = idCompra; }
    public boolean isTieneMovimientos() { return tieneMovimientos; }
    public void setTieneMovimientos(boolean tieneMovimientos) { this.tieneMovimientos = tieneMovimientos; }
    public boolean isPuedeEditar() {
        return !tieneMovimientos && ("IDENTIFICACION_PENDIENTE".equals(estadoComercial)
                || "DISPONIBLE".equals(estadoComercial));
    }
    public String getRangoPrecios() {
        if (Double.compare(precio, precioMaximo) == 0) return String.format(java.util.Locale.ROOT, "S/ %.2f", precio);
        return String.format(java.util.Locale.ROOT, "S/ %.2f – S/ %.2f", precio, precioMaximo);
    }
    public String getEtiquetaVenta() {
        return nombre + " — Código: " + codigoInventario + " — Serie: " + numeroSerie
                + " — S/ " + String.format(java.util.Locale.ROOT, "%.2f", precio);
    }
}
