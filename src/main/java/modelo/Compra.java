package modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

public class Compra {
    private int id;
    private int idProveedor;
    private LocalDateTime fechaCompra = LocalDateTime.now();
    private String tipoComprobante;
    private String numeroComprobante;
    private String observaciones;
    private int totalEquipos;
    private BigDecimal importeTotal = BigDecimal.ZERO;
    private List<DetalleCompra> detalles = new ArrayList<>();
    public int getId(){return id;} public void setId(int v){id=v;}
    public int getIdProveedor(){return idProveedor;} public void setIdProveedor(int v){idProveedor=v;}
    public LocalDateTime getFechaCompra(){return fechaCompra;} public void setFechaCompra(LocalDateTime v){fechaCompra=v;}
    public String getTipoComprobante(){return tipoComprobante;} public void setTipoComprobante(String v){tipoComprobante=v;}
    public String getNumeroComprobante(){return numeroComprobante;} public void setNumeroComprobante(String v){numeroComprobante=v;}
    public String getObservaciones(){return observaciones;} public void setObservaciones(String v){observaciones=v;}
    public int getTotalEquipos(){return totalEquipos;} public void setTotalEquipos(int v){totalEquipos=v;}
    public BigDecimal getImporteTotal(){return importeTotal;} public void setImporteTotal(BigDecimal v){importeTotal=v;}
    public List<DetalleCompra> getDetalles(){return detalles;} public void setDetalles(List<DetalleCompra> v){detalles=v;}
}
