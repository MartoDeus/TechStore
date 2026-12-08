<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.sql.*" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/paleta.css">
    <style>
        body {
            padding: 30px;
            font-family: Arial, sans-serif;
            background-color: #f5f5f5;
            margin: 0;
        }
        h1 {
            color: var(--azul-principal);
            font-size: 24px;
            margin-bottom: 20px;
        }
        .btn-nuevo {
            background: var(--azul-principal);
            color: white;
            border: none;
            padding: 8px 15px;
            border-radius: 5px;
            cursor: pointer;
            margin-bottom: 20px;
            font-size: 14px;
        }
        .btn-editar {
            background: #28a745;
            color: white;
            border: none;
            padding: 6px 12px;
            border-radius: 4px;
            margin-right: 6px;
            cursor: pointer;
            text-decoration: none;
            display: inline-block;
        }
        .btn-eliminar {
            background: #dc3545;
            color: white;
            border: none;
            padding: 6px 12px;
            border-radius: 4px;
            cursor: pointer;
            text-decoration: none;
            display: inline-block;
        }
        .btn-eliminar:hover,
        .btn-eliminar:focus {
            background: #bb2d3b;
            color: #fff;
        }
        .btn-eliminar:focus-visible {
            outline: 3px solid #842029;
            outline-offset: 2px;
        }
        .mensaje-error {
            background: var(--azul-claro);
            color: var(--azul-principal);
            padding: 12px;
            border-radius: 5px;
            margin-bottom: 15px;
        }
    </style>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/tablas.css">
</head>
<body>
    <h1>Registro de Proveedores</h1>
    <button class="btn-nuevo">+ Nuevo Proveedor</button>

<%
    Connection con = null;
    PreparedStatement ps = null;
    ResultSet rs = null;
    try {
        con = conexion.Conexion.getConexion();
        String sql = "SELECT * FROM proveedores ORDER BY id ASC";
        ps = con.prepareStatement(sql);
        rs = ps.executeQuery();
%>
    <div class="tabla-scroll"><table class="tabla-estandar tabla-detallada">
        <thead><tr>
            <th style="width: 60px;">ID</th>
            <th>Empresa / Nombre</th>
            <th class="columna-telefono">Teléfono</th>
            <th>Dirección</th>
            <th class="columna-acciones">Acciones</th>
        </tr></thead>
    <tbody>
<%
        boolean hayDatos = false;
        while (rs.next()) {
            hayDatos = true;
%>
        <tr>
            <td><%= rs.getInt("id") %></td>
            <td><%= rs.getString("nombre") %></td>
            <td><%= rs.getString("telefono") %></td>
            <td><%= rs.getString("direccion") %></td>
            <td><div class="techstore-actions">
                <a href="#" class="btn-editar btn-accion">Editar</a>
                <a href="#" class="btn-eliminar btn-accion">Eliminar</a>
            </div></td>
        </tr>
<%
        }
        if (!hayDatos) {
%>
        <tr>
            <td colspan="5" style="text-align:center; padding:20px; color:#666;">
                No hay proveedores registrados.
            </td>
        </tr>
<%
        }
    } catch (Exception e) {
        out.println("<div class='mensaje-error'>✖︎ Error: " + e.getMessage() + "</div>");
    } finally {
        if (rs != null) try { rs.close(); } catch (Exception e) {}
        if (ps != null) try { ps.close(); } catch (Exception e) {}
        if (con != null) try { con.close(); } catch (Exception e) {}
    }
%>
    </tbody></table></div>
</body>
</html>
