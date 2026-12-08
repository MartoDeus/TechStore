package dto;

public class UnidadCompraDTO {
    private int id;
    private String producto;
    private String codigoInventario;
    private String numeroSerie;
    private String estado;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getCodigoInventario() { return codigoInventario; }
    public void setCodigoInventario(String codigoInventario) { this.codigoInventario = codigoInventario; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
