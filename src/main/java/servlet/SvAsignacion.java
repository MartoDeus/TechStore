package servlet;

import facade.TechStoreFacade;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Controlador MVC para asignar activos y registrar sus devoluciones. */
@WebServlet("/SvAsignacion")
public class SvAsignacion extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(SvAsignacion.class.getName());
    private static final String MENSAJE = "asignacionMensaje";
    private static final String ERROR = "asignacionError";
    private static final Set<String> ESTADOS_DEVOLUCION = Set.of("OPERATIVO", "MANTENIMIENTO", "BAJA");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (!sesionValida(session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Inicia sesión nuevamente para continuar.");
            return;
        }

        Object mensaje = session.getAttribute(MENSAJE);
        Object error = session.getAttribute(ERROR);
        session.removeAttribute(MENSAJE);
        session.removeAttribute(ERROR);
        if (mensaje != null) request.setAttribute("mensaje", mensaje);
        request.setAttribute("esError", Boolean.TRUE.equals(error));

        try {
            TechStoreFacade facade = new TechStoreFacade();
            request.setAttribute("activosDisponibles", facade.listarActivosDisponibles());
            request.setAttribute("empleados", facade.listarEmpleados());
            request.setAttribute("historialAsignaciones", facade.listarHistorialAsignaciones());
            request.getRequestDispatcher("/WEB-INF/views/asignaciones.jsp").forward(request, response);
        } catch (SQLException e) {
            registrarError("consultar asignaciones", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No se pudo cargar el módulo de asignaciones.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (!sesionValida(session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Inicia sesión nuevamente para continuar.");
            return;
        }

        try {
            String accion = request.getParameter("accion");
            TechStoreFacade facade = new TechStoreFacade();
            if ("asignar".equals(accion)) {
                int activoId = positivo(request.getParameter("activoId"));
                int empleadoId = positivo(request.getParameter("empleadoId"));
                int responsableId = ((Number) session.getAttribute("usuarioId")).intValue();
                facade.asignarActivo(activoId, empleadoId, responsableId,
                        opcional(request.getParameter("condicionEntrega"), 255));
                flash(session, "Asignación registrada correctamente.", false);
            } else if ("devolver".equals(accion)) {
                String estado = request.getParameter("estadoDevolucion");
                if (!ESTADOS_DEVOLUCION.contains(estado)) {
                    throw new IllegalArgumentException("Selecciona un estado válido para el activo devuelto.");
                }
                facade.devolverActivo(positivo(request.getParameter("asignacionId")), estado,
                        opcional(request.getParameter("condicionDevolucion"), 255));
                flash(session, "Devolución registrada; la disponibilidad y el estado del activo se actualizaron.", false);
            } else {
                throw new IllegalArgumentException("La operación solicitada no es válida.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash(session, e.getMessage(), true);
        } catch (SQLException e) {
            registrarError("guardar una asignación o devolución", e);
            flash(session, "No se pudo completar la operación. Verifica los datos e inténtalo nuevamente.", true);
        }

        response.sendRedirect(request.getContextPath() + "/SvAsignacion");
    }

    private boolean sesionValida(HttpSession session) {
        if (session == null || session.getAttribute("usuario") == null) return false;
        Object usuarioId = session.getAttribute("usuarioId");
        return usuarioId instanceof Number && ((Number) usuarioId).intValue() > 0;
    }

    private int positivo(String valor) {
        try {
            int numero = Integer.parseInt(valor);
            if (numero > 0) return numero;
        } catch (NumberFormatException ignored) {
            // Se responde con un mensaje de validación, sin exponer detalles internos.
        }
        throw new IllegalArgumentException("Selecciona un activo, empleado o registro válido.");
    }

    private String opcional(String valor, int maximo) {
        if (valor == null || valor.isBlank()) return null;
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new IllegalArgumentException("Las observaciones no pueden superar " + maximo + " caracteres.");
        }
        return limpio;
    }

    private void flash(HttpSession session, String mensaje, boolean esError) {
        session.setAttribute(MENSAJE, mensaje);
        session.setAttribute(ERROR, esError);
    }

    private void registrarError(String operacion, SQLException e) {
        LOGGER.log(Level.SEVERE, "Error al {0}. SQLState={1}, código={2}",
                new Object[]{operacion, e.getSQLState(), e.getErrorCode()});
    }
}
