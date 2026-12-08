<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Asignaciones y devoluciones · TechStore</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/webjars/bootstrap/5.3.8/css/bootstrap.min.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/css/estilos.css?v=tablas-1">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/tablas.css">
</head>
<body>
<main class="contenedor container-fluid py-4">
    <h1>Asignaciones y devoluciones</h1>

    <c:if test="${not empty mensaje}">
        <p class="${esError ? 'mensaje-error alert alert-danger' : 'mensaje-exito alert alert-success'}" role="status"><c:out value="${mensaje}"/></p>
    </c:if>

    <section class="form-box card shadow-sm">
        <h2>Asignar un activo</h2>
        <p>La persona responsable quedará registrada con tu sesión: <strong><c:out value="${sessionScope.nombre}"/></strong>.</p>
        <c:if test="${empty activosDisponibles}">
            <p>No hay activos operativos disponibles para asignar.</p>
        </c:if>
        <c:if test="${empty empleados}">
            <p>Primero registra al menos un empleado.</p>
        </c:if>
        <form class="techstore-form" action="${pageContext.request.contextPath}/SvAsignacion" method="post">
            <input type="hidden" name="accion" value="asignar">
            <label class="form-label" for="activoId">Activo disponible</label>
            <select id="activoId" name="activoId" required class="form-select">
                <option value="">Selecciona un activo</option>
                <c:forEach items="${activosDisponibles}" var="activo">
                    <option value="${activo.id}"><c:out value="${activo.codigoInventario}"/> · <c:out value="${activo.nombre}"/></option>
                </c:forEach>
            </select>
            <label class="form-label" for="empleadoId">Empleado</label>
            <select id="empleadoId" name="empleadoId" required class="form-select">
                <option value="">Selecciona un empleado</option>
                <c:forEach items="${empleados}" var="empleado">
                    <option value="${empleado.id}"><c:out value="${empleado.razonSoc}"/> · <c:out value="${empleado.tipoDoc}"/> <c:out value="${empleado.numDoc}"/></option>
                </c:forEach>
            </select>
            <label class="form-label" for="condicionEntrega">Observaciones de entrega (opcional)</label>
            <textarea id="condicionEntrega" name="condicionEntrega" maxlength="255" rows="3" class="form-control"></textarea>
            <c:choose>
                <c:when test="${empty activosDisponibles or empty empleados}"><button type="submit" disabled class="btn btn-primary">Registrar asignación</button></c:when>
                <c:otherwise><button type="submit" class="btn btn-primary">Registrar asignación</button></c:otherwise>
            </c:choose>
        </form>
    </section>

    <h2>Historial de asignaciones y devoluciones</h2>
    <div class="table-responsive tabla-scroll"><table class="tabla-estandar tabla-asignaciones table table-striped table-hover align-middle">
        <thead>
            <tr>
                <th>Activo</th><th>Empleado</th><th>Responsable</th><th>Fecha de asignación</th>
                <th>Fecha de devolución</th><th>Estado de la asignación</th><th>Estado operativo actual</th>
                <th>Condición / observaciones</th><th class="columna-formulario">Acción</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach items="${historialAsignaciones}" var="asignacion">
                <tr>
                    <td><c:out value="${asignacion.codigoActivo}"/> · <c:out value="${asignacion.nombreActivo}"/></td>
                    <td><c:out value="${asignacion.nombreEmpleado}"/><c:if test="${not empty asignacion.documentoEmpleado}"><br><c:out value="${asignacion.documentoEmpleado}"/></c:if></td>
                    <td><c:out value="${asignacion.responsable}"/></td>
                    <td><c:out value="${asignacion.fechaAsignacion}"/></td>
                    <td><c:out value="${asignacion.fechaDevolucion}"/></td>
                    <td><c:choose><c:when test="${asignacion.vigente}">ASIGNADO</c:when><c:otherwise>DEVUELTO</c:otherwise></c:choose></td>
                    <td><c:out value="${asignacion.estadoOperativo}"/></td>
                    <td>
                        <c:if test="${not empty asignacion.condicionEntrega}">Entrega: <c:out value="${asignacion.condicionEntrega}"/><br></c:if>
                        <c:if test="${not empty asignacion.condicionDevolucion}">Devolución: <c:out value="${asignacion.condicionDevolucion}"/></c:if>
                    </td>
                    <td>
                        <c:if test="${asignacion.vigente}">
                            <form class="techstore-form" action="${pageContext.request.contextPath}/SvAsignacion" method="post">
                                <input type="hidden" name="accion" value="devolver">
                                <input type="hidden" name="asignacionId" value="${asignacion.id}">
                                <label class="form-label" for="estado-${asignacion.id}">Estado tras devolución</label>
                                <select id="estado-${asignacion.id}" name="estadoDevolucion" required class="form-select">
                                    <option value="">Selecciona estado</option>
                                    <option value="OPERATIVO">OPERATIVO</option>
                                    <option value="MANTENIMIENTO">MANTENIMIENTO</option>
                                    <option value="BAJA">BAJA</option>
                                </select>
                                <label class="form-label" for="obs-${asignacion.id}">Observaciones</label>
                                <textarea id="obs-${asignacion.id}" name="condicionDevolucion" maxlength="255" rows="2" class="form-control"></textarea>
                                <button type="submit" class="btn btn-primary btn-accion">Registrar devolución</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty historialAsignaciones}">
                <tr><td colspan="9">Aún no hay asignaciones registradas.</td></tr>
            </c:if>
        </tbody>
    </table></div>
</main>
</body>
</html>
