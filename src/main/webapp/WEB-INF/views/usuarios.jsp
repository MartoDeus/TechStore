<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="es"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0"><title>Usuarios · TechStore</title><link rel="stylesheet" href="${pageContext.request.contextPath}/webjars/bootstrap/5.3.8/css/bootstrap.min.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css?v=tablas-1"><link rel="stylesheet" href="${pageContext.request.contextPath}/css/tablas.css">
</head>
<body><main class="contenedor container-fluid py-4"><h1>Gestión de usuarios</h1>
<c:if test="${not empty param.mensaje}"><p class="mensaje alert alert-info"><c:out value="${param.mensaje}"/></p></c:if>
<section class="form-box card shadow-sm" style="display:block"><h2><c:choose><c:when test="${not empty usuarioEditar}">Editar usuario</c:when><c:otherwise>Crear usuario</c:otherwise></c:choose></h2>
<form class="techstore-form" action="${pageContext.request.contextPath}/SvUsuario" method="post">
  <input type="hidden" name="accion" value="${not empty usuarioEditar ? 'editar' : 'guardar'}">
  <c:if test="${not empty usuarioEditar}"><input type="hidden" name="id" value="${usuarioEditar.id}"></c:if>
  <label class="form-label" for="nombre">Nombre</label>
  <c:choose>
    <c:when test="${empty usuarioEditar}">
      <select id="nombre" name="empleadoId" required class="form-select">
        <option value="">${empty empleados ? 'No hay empleados registrados' : 'Selecciona un empleado'}</option>
        <c:forEach items="${empleados}" var="empleado">
          <option value="${empleado.id}"><c:out value="${empleado.razonSoc}"/> · <c:out value="${empleado.tipoDoc}"/> <c:out value="${empleado.numDoc}"/></option>
        </c:forEach>
      </select>
    </c:when>
    <c:otherwise>
      <input id="nombre" name="nombre" maxlength="100" required value="<c:out value='${usuarioEditar.nombre}'/>" class="form-control">
    </c:otherwise>
  </c:choose>
  <label class="form-label">Correo</label><input type="email" name="email" maxlength="100" required value="<c:out value='${usuarioEditar.email}'/>" class="form-control">
  <label class="form-label">Contraseña <c:if test="${not empty usuarioEditar}">(dejar vacía para conservarla)</c:if></label><input type="password" name="clave" maxlength="1000" autocomplete="new-password" class="form-control" <c:if test="${empty usuarioEditar}">required</c:if>>
  <label class="form-label">Rol</label><select name="id_rol" required class="form-select"><c:forEach items="${roles}" var="rol"><option value="${rol.key}" <c:if test="${not empty usuarioEditar and usuarioEditar.idRol == rol.key}">selected</c:if>><c:out value="${rol.value}"/></option></c:forEach></select>
  <button type="submit" class="btn btn-primary">Guardar</button><c:if test="${not empty usuarioEditar}"><a href="${pageContext.request.contextPath}/SvUsuario">Cancelar</a></c:if>
</form></section>
<h2>Usuarios registrados</h2><div class="table-responsive tabla-scroll"><table class="tabla-estandar tabla-detallada table table-striped table-hover align-middle"><thead><tr><th class="columna-id">ID</th><th>Nombre</th><th>Correo</th><th>Rol</th><th class="columna-acciones">Acciones</th></tr></thead><tbody>
<c:forEach items="${usuarios}" var="u"><tr><td>${u.id}</td><td><c:out value="${u.nombre}"/></td><td><c:out value="${u.email}"/></td><td><c:out value="${u.nombreRol}"/></td><td><div class="techstore-actions"><a class="btn btn-outline-primary btn-accion" href="${pageContext.request.contextPath}/SvUsuario?accion=editar&amp;id=${u.id}">Editar</a><form action="${pageContext.request.contextPath}/SvUsuario" method="post"><input type="hidden" name="accion" value="eliminar"><input type="hidden" name="id" value="${u.id}"><button type="submit" class="btn btn-danger btn-accion">Eliminar</button></form></div></td></tr></c:forEach>
<c:if test="${empty usuarios}"><tr><td colspan="5">No hay usuarios.</td></tr></c:if></tbody></table></div></main></body></html>
