package dto;

import java.math.BigDecimal;

/** Indicadores comerciales consultados directamente de la base de datos. */
public class DashboardResumenDTO {
    private long unidadesRegistradas;
    private long stockDisponible;
    private long clientesRegistrados;
    private long empleadosRegistrados;
    private long ventasRegistradas;
    private BigDecimal totalVendido = BigDecimal.ZERO;

    public long getUnidadesRegistradas() { return unidadesRegistradas; }
    public void setUnidadesRegistradas(long unidadesRegistradas) { this.unidadesRegistradas = unidadesRegistradas; }
    public long getStockDisponible() { return stockDisponible; }
    public void setStockDisponible(long stockDisponible) { this.stockDisponible = stockDisponible; }
    public long getClientesRegistrados() { return clientesRegistrados; }
    public void setClientesRegistrados(long clientesRegistrados) { this.clientesRegistrados = clientesRegistrados; }
    public long getEmpleadosRegistrados() { return empleadosRegistrados; }
    public void setEmpleadosRegistrados(long empleadosRegistrados) { this.empleadosRegistrados = empleadosRegistrados; }
    public long getVentasRegistradas() { return ventasRegistradas; }
    public void setVentasRegistradas(long ventasRegistradas) { this.ventasRegistradas = ventasRegistradas; }
    public BigDecimal getTotalVendido() { return totalVendido; }
    public void setTotalVendido(BigDecimal totalVendido) {
        this.totalVendido = totalVendido == null ? BigDecimal.ZERO : totalVendido;
    }
}
