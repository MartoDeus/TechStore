package seguridad;

import dao.UsuarioDAO;
import modelo.Usuario;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter("/*")
public class FiltroSesion implements Filter {

    @Override
    public void doFilter(jakarta.servlet.ServletRequest servletRequest,
                         jakarta.servlet.ServletResponse servletResponse,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String path = request.getRequestURI().substring(request.getContextPath().length());

        // La API requiere la misma sesión que la interfaz; devuelve JSON en vez de redirigir.
        if (path.equals("/api") || path.startsWith("/api/")) {
            HttpSession session = request.getSession(false);
            try {
                if (!validarSesionActiva(session)) { respuestaApi(response); return; }
            } catch (java.sql.SQLException e) {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No se pudo validar la sesión.");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        if (esPublico(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login.xhtml");
            return;
        }

        try {
            if (!validarSesionActiva(session)) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login.xhtml");
                return;
            }
        } catch (java.sql.SQLException e) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No se pudo validar la sesión.");
            return;
        }

        boolean gestionUsuarios = path.equals("/usuarios.jsp") || path.equals("/usuarios.xhtml") || path.equals("/SvUsuario");
        if (gestionUsuarios && !"Administrador".equals(session.getAttribute("rol"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean validarSesionActiva(HttpSession session) throws java.sql.SQLException {
        if (session == null || session.getAttribute("usuario") == null) return false;
        Object id=session.getAttribute("usuarioId");
        if (!(id instanceof Number numero) || numero.intValue()<=0) return false;
        Usuario usuario=new UsuarioDAO().usuarioActivoPorId(numero.intValue());
        if(usuario==null)return false;
        session.setAttribute("usuario",usuario.getEmail());
        session.setAttribute("nombre",usuario.getNombre());
        session.setAttribute("rol",usuario.getNombreRol());
        return true;
    }
    private void respuestaApi(HttpServletResponse response)throws IOException{
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");response.setHeader("Cache-Control","no-store");
        response.getWriter().write("{\"codigo\":401,\"mensaje\":\"Autenticación requerida\"}");
    }

    private boolean esPublico(String path) {
        return path.equals("/login.jsp") || path.equals("/login.xhtml") || path.equals("/index.jsp")
                || path.equals("/SvValidarLogin") || path.startsWith("/css/")
                || path.startsWith("/img/") || path.startsWith("/webjars/")
                || path.startsWith("/jakarta.faces.resource/") || path.equals("/favicon.ico");
    }
}
