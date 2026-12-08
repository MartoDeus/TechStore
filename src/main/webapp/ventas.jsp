<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    String id = request.getParameter("id");
    String destino = request.getContextPath() + "/ventas.xhtml";
    if (id != null && id.matches("[1-9][0-9]*")) {
        destino += "?id=" + id;
    }
    response.sendRedirect(destino);
%>
