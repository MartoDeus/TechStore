package dto;

import modelo.Activo;

/** Representación JSON pública de un activo; no expone detalles internos de JDBC. */
public class ActivoDTO {
    private Integer id;
    private String nombre;
    private String codigoInventario;
    private String numeroSerie;
    private String modelo;
    private Integer idCategoria;
    private String nombreCategoria;
    private Integer idMarca;
    private String nombreMarca;
    private String estadoOperativo;

    public ActivoDTO() { }

    public static ActivoDTO desde(Activo activo) {
        ActivoDTO dto = new ActivoDTO();
        dto.id = activo.getId();
        dto.nombre = activo.getNombre();
        dto.codigoInventario = activo.getCodigoInventario();
        dto.numeroSerie = activo.getNumeroSerie();
        dto.modelo = activo.getModelo();
        dto.idCategoria = activo.getIdCategoria();
        dto.nombreCategoria = activo.getNombreCategoria();
        dto.idMarca = activo.getIdMarca();
        dto.nombreMarca = activo.getNombreMarca();
        dto.estadoOperativo = activo.getEstadoOperativo();
        return dto;
    }

    public Activo aModelo() {
        Activo activo = new Activo();
        if (id != null) activo.setId(id);
        activo.setNombre(nombre);
        activo.setCodigoInventario(codigoInventario);
        activo.setNumeroSerie(numeroSerie);
        activo.setModelo(modelo);
        activo.setIdCategoria(idCategoria);
        activo.setIdMarca(idMarca);
        activo.setEstadoOperativo(estadoOperativo);
        return activo;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCodigoInventario() { return codigoInventario; }
    public void setCodigoInventario(String codigoInventario) { this.codigoInventario = codigoInventario; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }
    public String getNombreCategoria() { return nombreCategoria; }
    public void setNombreCategoria(String nombreCategoria) { this.nombreCategoria = nombreCategoria; }
    public Integer getIdMarca() { return idMarca; }
    public void setIdMarca(Integer idMarca) { this.idMarca = idMarca; }
    public String getNombreMarca() { return nombreMarca; }
    public void setNombreMarca(String nombreMarca) { this.nombreMarca = nombreMarca; }
    public String getEstadoOperativo() { return estadoOperativo; }
    public void setEstadoOperativo(String estadoOperativo) { this.estadoOperativo = estadoOperativo; }
}
