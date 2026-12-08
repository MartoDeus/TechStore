package dto;

import java.io.Serializable;

public class ResumenExistenciaComercialDTO implements Serializable {
    private static final long serialVersionUID=1L;
    private long existenciaFisica, disponiblesVenta, pendientesIdentificacion, enRevision;
    public long getExistenciaFisica(){return existenciaFisica;} public void setExistenciaFisica(long v){existenciaFisica=v;}
    public long getDisponiblesVenta(){return disponiblesVenta;} public void setDisponiblesVenta(long v){disponiblesVenta=v;}
    public long getPendientesIdentificacion(){return pendientesIdentificacion;} public void setPendientesIdentificacion(long v){pendientesIdentificacion=v;}
    public long getEnRevision(){return enRevision;} public void setEnRevision(long v){enRevision=v;}
}
