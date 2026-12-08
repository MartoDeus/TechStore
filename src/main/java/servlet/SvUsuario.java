package servlet;

import dao.UsuarioDAO;
import facade.TechStoreFacade;
import modelo.Usuario;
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
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/SvUsuario")
public class SvUsuario extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(SvUsuario.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || !"Administrador".equals(session.getAttribute("rol"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN); return;
        }
        UsuarioDAO dao = new UsuarioDAO();
        try {
            String accion = request.getParameter("accion");
            if ("editar".equals(accion)) {
                int id = entero(request.getParameter("id"));
                Usuario editar = dao.obtenerPorId(id);
                if (editar == null) { redirigir(request, response, "Usuario no encontrado"); return; }
                request.setAttribute("usuarioEditar", editar);
            } else {
                request.setAttribute("empleados", new TechStoreFacade().listarEmpleados());
            }
            request.setAttribute("usuarios", dao.listarTodos());
            request.setAttribute("roles", dao.listarRoles());
            request.getRequestDispatcher("/WEB-INF/views/usuarios.jsp").forward(request, response);
        } catch (IllegalArgumentException e) {
            redirigir(request, response, "Identificador inválido");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error de acceso a datos en gestión de usuarios.", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "No se pudo cargar la gestión de usuarios.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || !"Administrador".equals(session.getAttribute("rol"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN); return;
        }
        String accion = request.getParameter("accion");
        try {
            UsuarioDAO dao = new UsuarioDAO();
            if ("eliminar".equals(accion)) {
                Object actor=session.getAttribute("usuarioId");
                int actorId=actor instanceof Number?((Number)actor).intValue():0;
                boolean cambiado=dao.cambiarEstado(entero(request.getParameter("id")),"INACTIVO",actorId);
                redirigir(request, response, cambiado ? "Cuenta desactivada" : "No se encontró el usuario");
                return;
            }
            if (!"guardar".equals(accion) && !"editar".equals(accion)) {
                redirigir(request, response, "Acción inválida");
                return;
            }
            Usuario u = new Usuario();
            String email = requerido(request, "email", 100);
            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException();
            u.setEmail(email);
            u.setIdRol(entero(request.getParameter("id_rol")));
            boolean ok;
            if ("guardar".equals(accion)) {
                String clave = passwordRequerida(request, "clave", 1000);
                ok = new TechStoreFacade().guardarUsuario(u, clave, entero(request.getParameter("empleadoId")));
            } else if ("editar".equals(accion)) {
                u.setNombre(requerido(request, "nombre", 100));
                u.setId(entero(request.getParameter("id")));
                ok = dao.actualizar(u, request.getParameter("clave"));
            } else {
                redirigir(request, response, "Acción inválida"); return;
            }
            redirigir(request, response, ok ? "Cambios guardados" : "No se aplicaron cambios");
        } catch (IllegalArgumentException e) {
            redirigir(request, response, "Revisa los campos obligatorios y sus valores");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error de acceso a datos en gestión de usuarios.", e);
            redirigir(request, response, "No se pudo guardar el usuario; revisa los datos");
        }
    }

    private String requerido(HttpServletRequest r, String nombre, int max) {
        String valor = r.getParameter(nombre);
        if (valor == null || valor.isBlank() || valor.length() > max) throw new IllegalArgumentException();
        return valor.trim();
    }
    private String passwordRequerida(HttpServletRequest r, String nombre, int max) {
        String valor = r.getParameter(nombre);
        if (valor == null || valor.isBlank() || valor.length() > max) throw new IllegalArgumentException();
        return valor;
    }
    private int entero(String valor) {
        try { int n = Integer.parseInt(valor); if (n <= 0) throw new NumberFormatException(); return n; }
        catch (RuntimeException e) { throw new IllegalArgumentException(); }
    }
    private void redirigir(HttpServletRequest r, HttpServletResponse p, String mensaje) throws IOException {
        p.sendRedirect(r.getContextPath()+"/SvUsuario?mensaje="+URLEncoder.encode(mensaje, StandardCharsets.UTF_8));
    }
}
