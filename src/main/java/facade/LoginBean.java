package facade;

import dao.UsuarioDAO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Usuario;

/** Pantalla JSF que conserva la validación de credenciales y atributos de sesión actuales. */
@Named
@RequestScoped
public class LoginBean {
    private static final Logger LOGGER = Logger.getLogger(LoginBean.class.getName());
    private String identificador;
    private String contrasena;

    public String ingresar() {
        if (identificador == null || identificador.isBlank() || contrasena == null || contrasena.isEmpty()) {
            mensajeError("Ingresa tu usuario y contraseña.");
            return null;
        }
        try {
            Usuario autenticado = new UsuarioDAO().buscarPorCredenciales(identificador.trim(), contrasena);
            if (autenticado == null) {
                mensajeError("Usuario o contraseña incorrectos.");
                return null;
            }
            HttpServletRequest request = (HttpServletRequest) FacesContext.getCurrentInstance()
                    .getExternalContext().getRequest();
            HttpSession anterior = request.getSession(false);
            if (anterior != null) anterior.invalidate();
            HttpSession sesion = request.getSession(true);
            sesion.setMaxInactiveInterval(30 * 60);
            sesion.setAttribute("usuarioId", autenticado.getId());
            sesion.setAttribute("usuario", autenticado.getEmail());
            sesion.setAttribute("nombre", autenticado.getNombre());
            sesion.setAttribute("rol", autenticado.getNombreRol());
            return "/panel.xhtml?faces-redirect=true";
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Falló el acceso a datos durante el inicio de sesión. SQLState: {0}", e.getSQLState());
            mensajeError("No se pudo acceder al servicio. Inténtalo más tarde.");
            return null;
        }
    }

    private void mensajeError(String detalle) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, detalle, null));
    }

    public String getIdentificador() { return identificador; }
    public void setIdentificador(String identificador) { this.identificador = identificador; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
}
