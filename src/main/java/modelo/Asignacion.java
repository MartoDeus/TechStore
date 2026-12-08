package modelo;

import java.sql.Timestamp;

/** Vista de una asignación de activo, incluyendo su devolución si ya ocurrió. */
public class Asignacion {
    private int id;
    private int idActivo;
    private String codigoActivo;
    private String nombreActivo;
    private String estadoOperativo;
    private int idEmpleado;
    private String nombreEmpleado;
    private String documentoEmpleado;
    private String responsable;
    private Timestamp fechaAsignacion;
    private Timestamp fechaDevolucion;
    private String condicionEntrega;
    private String condicionDevolucion;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getIdActivo() { return idActivo; }
    public void setIdActivo(int idActivo) { this.idActivo = idActivo; }
    public String getCodigoActivo() { return codigoActivo; }
    public void setCodigoActivo(String codigoActivo) { this.codigoActivo = codigoActivo; }
    public String getNombreActivo() { return nombreActivo; }
    public void setNombreActivo(String nombreActivo) { this.nombreActivo = nombreActivo; }
    public String getEstadoOperativo() { return estadoOperativo; }
    public void setEstadoOperativo(String estadoOperativo) { this.estadoOperativo = estadoOperativo; }
    public int getIdEmpleado() { return idEmpleado; }
    public void setIdEmpleado(int idEmpleado) { this.idEmpleado = idEmpleado; }
    public String getNombreEmpleado() { return nombreEmpleado; }
    public void setNombreEmpleado(String nombreEmpleado) { this.nombreEmpleado = nombreEmpleado; }
    public String getDocumentoEmpleado() { return documentoEmpleado; }
    public void setDocumentoEmpleado(String documentoEmpleado) { this.documentoEmpleado = documentoEmpleado; }
    public String getResponsable() { return responsable; }
    public void setResponsable(String responsable) { this.responsable = responsable; }
    public Timestamp getFechaAsignacion() { return fechaAsignacion; }
    public void setFechaAsignacion(Timestamp fechaAsignacion) { this.fechaAsignacion = fechaAsignacion; }
    public Timestamp getFechaDevolucion() { return fechaDevolucion; }
    public void setFechaDevolucion(Timestamp fechaDevolucion) { this.fechaDevolucion = fechaDevolucion; }
    public String getCondicionEntrega() { return condicionEntrega; }
    public void setCondicionEntrega(String condicionEntrega) { this.condicionEntrega = condicionEntrega; }
    public String getCondicionDevolucion() { return condicionDevolucion; }
    public void setCondicionDevolucion(String condicionDevolucion) { this.condicionDevolucion = condicionDevolucion; }
    public boolean isVigente() { return fechaDevolucion == null; }
}
