package facade;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.primefaces.PrimeFaces;

/** Utilidades pequeñas para conservar mensajes durante el patrón Post/Redirect/Get. */
public final class FacesViewSupport {
    private FacesViewSupport() { }

    public static Integer idConsultaEnGet() {
        Object request = FacesContext.getCurrentInstance().getExternalContext().getRequest();
        if (!(request instanceof HttpServletRequest httpRequest) || !"GET".equals(httpRequest.getMethod())) return null;
        String valor = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap().get("id");
        if (valor == null || valor.isBlank()) return null;
        try {
            int id = Integer.parseInt(valor);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("El identificador no es válido.");
    }

    public static boolean idPositivoEnPeticion(String componenteId) {
        Map<String, String> parametros = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap();
        for (Map.Entry<String, String> parametro : parametros.entrySet()) {
            if (parametro.getKey().equals(componenteId) || parametro.getKey().endsWith(":" + componenteId)) {
                try {
                    if (Integer.parseInt(parametro.getValue()) > 0) return true;
                } catch (NumberFormatException ignored) { }
            }
        }
        return false;
    }

    public static void error(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, mensaje, null));
    }

    public static void informacion(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, mensaje, null));
    }

    /** Envía el éxito de un guardado al growl exclusivo para evitar que lo rendericen otros avisos. */
    public static void exitoGuardado(String mensaje) {
        FacesContext.getCurrentInstance().addMessage("guardadoExitoso",
                new FacesMessage(FacesMessage.SEVERITY_INFO, mensaje, null));
    }

    public static void advertencia(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, mensaje, null));
    }

    public static void dialogoListo() {
        PrimeFaces.current().ajax().addCallbackParam("dialogReady", true);
    }

    public static void guardadoEnDialogo() {
        PrimeFaces.current().ajax().addCallbackParam("guardado", true);
    }

    public static String redirigirConMensaje(String vista, String mensaje, boolean exito) {
        FacesContext context = FacesContext.getCurrentInstance();
        context.addMessage(null, new FacesMessage(exito ? FacesMessage.SEVERITY_INFO
                : FacesMessage.SEVERITY_ERROR, mensaje, null));
        context.getExternalContext().getFlash().setKeepMessages(true);
        return "/" + vista + ".xhtml?faces-redirect=true";
    }
}
