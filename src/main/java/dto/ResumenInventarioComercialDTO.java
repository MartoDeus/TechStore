package dto;

import java.io.Serializable;

public class ResumenInventarioComercialDTO implements Serializable {
    private static final long serialVersionUID=1L;
    private long total, disponibles, pendientes, vendidos, revision, bajas;
    public long getTotal(){return total;} public void setTotal(long v){total=v;}
    public long getDisponibles(){return disponibles;} public void setDisponibles(long v){disponibles=v;}
    public long getPendientes(){return pendientes;} public void setPendientes(long v){pendientes=v;}
    public long getVendidos(){return vendidos;} public void setVendidos(long v){vendidos=v;}
    public long getRevision(){return revision;} public void setRevision(long v){revision=v;}
    public long getBajas(){return bajas;} public void setBajas(long v){bajas=v;}
}
