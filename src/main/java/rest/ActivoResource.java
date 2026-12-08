package rest;

import facade.TechStoreFacade;
import dto.ActivoDTO;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.UriInfo;
import modelo.Activo;
import java.net.URI;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@Path("/activos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ActivoResource {
    private static final Logger LOGGER = Logger.getLogger(ActivoResource.class.getName());
    private static final Set<String> ESTADOS = Set.of("OPERATIVO", "MANTENIMIENTO", "BAJA");
    private final TechStoreFacade facade = new TechStoreFacade();

    @GET
    public Response listar() {
        try {
            List<ActivoDTO> activos = facade.listarActivos().stream().map(ActivoDTO::desde).toList();
            return Response.ok(activos).build();
        } catch (SQLException e) {
            return errorServidor("No se pudieron consultar los activos", e);
        }
    }

    @GET
    @Path("/{id}")
    public Response obtener(@PathParam("id") int id) {
        if (id <= 0) return error(Response.Status.BAD_REQUEST, "El id debe ser un entero positivo");
        try {
            Activo activo = facade.obtenerActivo(id);
            return activo == null ? error(Response.Status.NOT_FOUND, "Activo no encontrado")
                    : Response.ok(ActivoDTO.desde(activo)).build();
        } catch (SQLException e) {
            return errorServidor("No se pudo consultar el activo", e);
        }
    }

    @POST
    public Response crear(ActivoDTO dto, @Context UriInfo uriInfo) {
        if (!valido(dto, false)) return error(Response.Status.BAD_REQUEST, "Datos de activo inválidos o incompletos");
        try {
            Activo activo = dto.aModelo();
            int id = facade.guardarActivoConId(activo);
            if (id == 0) return error(Response.Status.BAD_REQUEST, "La categoría o marca indicada no existe");
            Activo creado = facade.obtenerActivo(id);
            if (creado == null) return error(Response.Status.INTERNAL_SERVER_ERROR, "El activo se guardó, pero no se pudo recuperar");
            URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(creado.getId())).build();
            return Response.created(location).entity(ActivoDTO.desde(creado)).build();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                return error(Response.Status.CONFLICT, "El código de inventario ya está registrado");
            }
            return errorServidor("No se pudo registrar el activo; verifica que el código de inventario no esté repetido", e);
        }
    }

    @PUT
    @Path("/{id}")
    public Response actualizar(@PathParam("id") int id, ActivoDTO dto) {
        if (id <= 0 || !valido(dto, true)) return error(Response.Status.BAD_REQUEST, "Id o datos de activo inválidos");
        dto.setId(id);
        try {
            Activo modelo = dto.aModelo();
            if (!facade.referenciasValidas(modelo)) return error(Response.Status.BAD_REQUEST, "La categoría o marca indicada no existe");
            if (facade.obtenerActivo(id) == null) return error(Response.Status.NOT_FOUND, "Activo no encontrado");
            if (!facade.actualizarActivo(modelo)) return error(Response.Status.CONFLICT, "No se pudo actualizar; el activo puede tener una asignación vigente");
            Activo actualizado = facade.obtenerActivo(id);
            return actualizado == null ? error(Response.Status.NOT_FOUND, "Activo no encontrado")
                    : Response.ok(ActivoDTO.desde(actualizado)).build();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                return error(Response.Status.CONFLICT, "El código de inventario ya está registrado");
            }
            return errorServidor("No se pudo actualizar el activo; verifica que el código de inventario no esté repetido", e);
        }
    }

    @DELETE
    @Path("/{id}")
    public Response eliminar(@PathParam("id") int id) {
        if (id <= 0) return error(Response.Status.BAD_REQUEST, "El id debe ser un entero positivo");
        try {
            if (facade.obtenerActivo(id) == null) return error(Response.Status.NOT_FOUND, "Activo no encontrado");
            if (!facade.eliminarActivo(id)) return error(Response.Status.CONFLICT, "No se pudo dar de baja; el activo puede no existir o tener una asignación vigente");
            return Response.noContent().build();
        } catch (SQLException e) {
            return errorServidor("No se pudo dar de baja el activo", e);
        }
    }

    private boolean valido(ActivoDTO dto, boolean actualizar) {
        return dto != null && (!actualizar || dto.getId() == null || dto.getId() > 0)
                && texto(dto.getNombre(), 150) && texto(dto.getCodigoInventario(), 50)
                && opcional(dto.getNumeroSerie(), 100) && opcional(dto.getModelo(), 100)
                && dto.getIdCategoria() != null && dto.getIdCategoria() > 0
                && (dto.getIdMarca() == null || dto.getIdMarca() > 0)
                && ESTADOS.contains(dto.getEstadoOperativo());
    }

    private boolean texto(String s, int max) { return s != null && !s.isBlank() && s.length() <= max; }
    private boolean opcional(String s, int max) { return s == null || s.length() <= max; }
    private Response error(Response.Status status, String mensaje) {
        return Response.status(status).entity(new ApiError(status.getStatusCode(), mensaje)).build();
    }
    private Response errorServidor(String mensaje, SQLException e) {
        LOGGER.log(Level.SEVERE, mensaje, e);
        return error(Response.Status.INTERNAL_SERVER_ERROR, mensaje);
    }

    public static class ApiError {
        private int codigo;
        private String mensaje;
        public ApiError() { }
        public ApiError(int codigo, String mensaje) { this.codigo = codigo; this.mensaje = mensaje; }
        public int getCodigo() { return codigo; }
        public String getMensaje() { return mensaje; }
    }
}
