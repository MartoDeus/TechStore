package dto;

import java.io.Serializable;
import java.sql.Timestamp;

/** Historial de una devolución comercial ligada a una unidad vendida. */
public class DevolucionComercialDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private int idDetalleVenta;
    private int idVenta;
    private int idProducto;
    private String producto;
    private String codigo;
    private String numeroSerie;
    private String motivo;
    private String observaciones;
    private String estadoComercial;
    private String resultadoRevision;
    private String disposicion;
    private String disposicionSeleccionada = "DISPONIBLE";
    private String usuarioRevisor;
    private Timestamp fechaRecepcion;
    private Timestamp fechaRevision;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getIdDetalleVenta() { return idDetalleVenta; }
    public void setIdDetalleVenta(int idDetalleVenta) { this.idDetalleVenta = idDetalleVenta; }
    public int getIdVenta() { return idVenta; }
    public void setIdVenta(int idVenta) { this.idVenta = idVenta; }
    public int getIdProducto() { return idProducto; }
    public void setIdProducto(int idProducto) { this.idProducto = idProducto; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public String getEstadoComercial() { return estadoComercial; }
    public void setEstadoComercial(String estadoComercial) { this.estadoComercial = estadoComercial; }
    public String getResultadoRevision() { return resultadoRevision; }
    public void setResultadoRevision(String resultadoRevision) { this.resultadoRevision = resultadoRevision; }
    public String getDisposicion() { return disposicion; }
    public void setDisposicion(String disposicion) { this.disposicion = disposicion; }
    public String getDisposicionSeleccionada() { return disposicionSeleccionada; }
    public void setDisposicionSeleccionada(String disposicionSeleccionada) { this.disposicionSeleccionada = disposicionSeleccionada; }
    public String getUsuarioRevisor() { return usuarioRevisor; }
    public void setUsuarioRevisor(String usuarioRevisor) { this.usuarioRevisor = usuarioRevisor; }
    public Timestamp getFechaRecepcion() { return fechaRecepcion; }
    public void setFechaRecepcion(Timestamp fechaRecepcion) { this.fechaRecepcion = fechaRecepcion; }
    public Timestamp getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(Timestamp fechaRevision) { this.fechaRevision = fechaRevision; }
}
