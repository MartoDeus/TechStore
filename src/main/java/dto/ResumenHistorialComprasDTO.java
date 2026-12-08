package dto;

import java.io.Serializable;
import java.math.BigDecimal;

public class ResumenHistorialComprasDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private int comprasVigentes;
    private int equiposVigentes;
    private BigDecimal importeVigente = BigDecimal.ZERO;
    private int comprasAnuladas;

    public int getComprasVigentes() { return comprasVigentes; }
    public void setComprasVigentes(int v) { comprasVigentes = v; }
    public int getEquiposVigentes() { return equiposVigentes; }
    public void setEquiposVigentes(int v) { equiposVigentes = v; }
    public BigDecimal getImporteVigente() { return importeVigente; }
    public void setImporteVigente(BigDecimal v) { importeVigente = v == null ? BigDecimal.ZERO : v; }
    public int getComprasAnuladas() { return comprasAnuladas; }
    public void setComprasAnuladas(int v) { comprasAnuladas = v; }
}
