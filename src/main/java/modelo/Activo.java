package modelo;

public class Activo {
    private int id;
    private String nombre;
    private String codigoInventario;
    private String numeroSerie;
    private String modelo;
    private Integer idCategoria;
    private String nombreCategoria;
    private Integer idMarca;
    private String nombreMarca;
    private String estadoOperativo;

    public int getId(){return id;} public void setId(int id){this.id=id;}
    public String getNombre(){return nombre;} public void setNombre(String nombre){this.nombre=nombre;}
    public String getCodigoInventario(){return codigoInventario;} public void setCodigoInventario(String codigoInventario){this.codigoInventario=codigoInventario;}
    public String getNumeroSerie(){return numeroSerie;} public void setNumeroSerie(String numeroSerie){this.numeroSerie=numeroSerie;}
    public String getModelo(){return modelo;} public void setModelo(String modelo){this.modelo=modelo;}
    public Integer getIdCategoria(){return idCategoria;} public void setIdCategoria(Integer idCategoria){this.idCategoria=idCategoria;}
    public String getNombreCategoria(){return nombreCategoria;} public void setNombreCategoria(String nombreCategoria){this.nombreCategoria=nombreCategoria;}
    public Integer getIdMarca(){return idMarca;} public void setIdMarca(Integer idMarca){this.idMarca=idMarca;}
    public String getNombreMarca(){return nombreMarca;} public void setNombreMarca(String nombreMarca){this.nombreMarca=nombreMarca;}
    public String getEstadoOperativo(){return estadoOperativo;} public void setEstadoOperativo(String estadoOperativo){this.estadoOperativo=estadoOperativo;}
}
