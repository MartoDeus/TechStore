package servlet;

import dao.UsuarioDAO;
import modelo.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/SvValidarLogin")
public class SvValidarLogin extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(SvValidarLogin.class.getName());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String identificador = request.getParameter("usuario");
        String password = request.getParameter("contrasena");
        if (identificador == null || identificador.isBlank() || password == null || password.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/login.xhtml?error=1");
            return;
        }

        try {
            Usuario usuario = new UsuarioDAO().buscarPorCredenciales(identificador.trim(), password);
            if (usuario == null) {
                response.sendRedirect(request.getContextPath() + "/login.xhtml?error=1");
                return;
            }
            HttpSession anterior = request.getSession(false);
            if (anterior != null) anterior.invalidate();
            HttpSession sesion = request.getSession(true);
            sesion.setMaxInactiveInterval(30 * 60);
            sesion.setAttribute("usuarioId", usuario.getId());
            sesion.setAttribute("usuario", usuario.getEmail());
            sesion.setAttribute("nombre", usuario.getNombre());
            sesion.setAttribute("rol", usuario.getNombreRol());
            response.sendRedirect(request.getContextPath() + "/panel.xhtml");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Falló el acceso a datos durante el inicio de sesión. SQLState: {0}", e.getSQLState());
            response.sendRedirect(request.getContextPath() + "/login.xhtml?error=2");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("salir".equals(request.getParameter("accion"))) {
            HttpSession sesion = request.getSession(false);
            if (sesion != null) sesion.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login.xhtml");
    }
}
