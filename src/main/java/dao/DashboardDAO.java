package dao;

import conexion.Conexion;
import dto.DashboardResumenDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Consultas agregadas para el Dashboard comercial. */
public class DashboardDAO {
    private static final String SQL_RESUMEN = "SELECT "
            + "(SELECT COUNT(*) FROM productos WHERE tipo_registro='PRODUCTO') AS unidades_registradas,"
            + "(SELECT COUNT(*) FROM productos WHERE tipo_registro='PRODUCTO' "
            + "AND estado_comercial='DISPONIBLE' AND stock=1 "
            + "AND codigo_inventario IS NOT NULL AND TRIM(codigo_inventario)<>'' "
            + "AND numero_serie IS NOT NULL AND TRIM(numero_serie)<>'' AND precio>0) AS stock_disponible,"
            + "(SELECT COUNT(*) FROM clientes WHERE tipo_registro='CLIENTE') AS clientes_registrados,"
            + "(SELECT COUNT(*) FROM clientes WHERE tipo_registro='EMPLEADO') AS empleados_registrados,"
            + "(SELECT COUNT(*) FROM ventas WHERE tipo_registro='VENTA') AS ventas_registradas,"
            + "(SELECT COALESCE(SUM(total),0) FROM ventas WHERE tipo_registro='VENTA') AS total_vendido";

    public DashboardResumenDTO obtenerResumen() throws SQLException {
        try (Connection con = Conexion.getConexion()) {
            if (con == null) throw new SQLException("No hay conexión disponible.");
            try (PreparedStatement ps = con.prepareStatement(SQL_RESUMEN);
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("No se pudo consultar el resumen del Dashboard.");
                DashboardResumenDTO resumen = new DashboardResumenDTO();
                resumen.setUnidadesRegistradas(rs.getLong("unidades_registradas"));
                resumen.setStockDisponible(rs.getLong("stock_disponible"));
                resumen.setClientesRegistrados(rs.getLong("clientes_registrados"));
                resumen.setEmpleadosRegistrados(rs.getLong("empleados_registrados"));
                resumen.setVentasRegistradas(rs.getLong("ventas_registradas"));
                resumen.setTotalVendido(rs.getBigDecimal("total_vendido"));
                return resumen;
            }
        }
    }
}
