package modelo;

public class Producto {
    private int id;
    private String nombre;
    private int idCepa; // ✅ DEBE ESTAR AQUÍ
    private String categoria;
    private double precio;
    private int stock;
    private String codigoInventario;
    private String numeroSerie;
    private Integer idCategoria;
    private Integer idMarca;

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    // ✅ ESTOS DOS SON OBLIGATORIOS
    public int getIdCepa() { return idCepa; }
    public void setIdCepa(int idCepa) { this.idCepa = idCepa; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public String getCodigoInventario() { return codigoInventario; }
    public void setCodigoInventario(String codigoInventario) { this.codigoInventario = codigoInventario; }

    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }

    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }

    public Integer getIdMarca() { return idMarca; }
    public void setIdMarca(Integer idMarca) { this.idMarca = idMarca; }
}
