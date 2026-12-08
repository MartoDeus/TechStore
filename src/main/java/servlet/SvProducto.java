package servlet;

import facade.TechStoreFacade;
import modelo.Activo;
import modelo.Categoria;
import modelo.TipoVino;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Conserva la ruta histórica SvProducto y gestiona ahora productos tipo ACTIVO. */
@WebServlet("/SvProducto")
public class SvProducto extends HttpServlet {
    private static final long serialVersionUID=1L;private static final Logger LOGGER=Logger.getLogger(SvProducto.class.getName());
    private static final Set<String> ESTADOS=Set.of("OPERATIVO","MANTENIMIENTO","BAJA");
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        try{
            TechStoreFacade facade=new TechStoreFacade();
            if("editar".equals(req.getParameter("accion"))){Activo a=facade.obtenerActivo(positivo(req.getParameter("id")));if(a==null){redirigir(req,resp,"Activo no encontrado");return;}req.setAttribute("activoEditar",a);}
            cargarListas(req,facade);req.getRequestDispatcher("/WEB-INF/views/activos.jsp").forward(req,resp);
        }catch(IllegalArgumentException e){redirigir(req,resp,"Identificador inválido");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al cargar activos.",e);resp.sendError(500,"No se pudieron cargar los activos.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        req.setCharacterEncoding("UTF-8");String accion=req.getParameter("accion");try{
            TechStoreFacade facade=new TechStoreFacade();boolean ok;
            if("eliminar".equals(accion)){ok=facade.eliminarActivo(positivo(req.getParameter("id")));redirigir(req,resp,ok?"Activo dado de baja; se conserva su historial":"No se pudo dar de baja; puede tener una asignación vigente");return;}
            Activo a=new Activo();a.setNombre(requerido(req,"nombre",150));a.setCodigoInventario(requerido(req,"codigoInventario",50));a.setNumeroSerie(opcional(req,"numeroSerie",100));a.setModelo(opcional(req,"modelo",100));a.setIdCategoria(positivo(req.getParameter("idCategoria")));a.setIdMarca(opcionalId(req.getParameter("idMarca")));
            String estado=req.getParameter("estadoOperativo");if(estado==null||!ESTADOS.contains(estado))throw new IllegalArgumentException();a.setEstadoOperativo(estado);
            if("editar".equals(accion)){a.setId(positivo(req.getParameter("id")));ok=facade.actualizarActivo(a);}else if("guardar".equals(accion))ok=facade.guardarActivo(a);else throw new IllegalArgumentException();
            redirigir(req,resp,ok?"Activo guardado":"No se encontró el activo para actualizar");
        }catch(IllegalArgumentException e){redirigir(req,resp,"Revisa los campos obligatorios y sus valores");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al guardar activo.",e);redirigir(req,resp,"No se pudo guardar; revisa que el código de inventario sea único");}
    }
    private void cargarListas(HttpServletRequest r,TechStoreFacade facade)throws SQLException{r.setAttribute("activos",facade.listarActivos());r.setAttribute("categorias",facade.listarCategorias());r.setAttribute("marcas",facade.listarMarcas());}
    private int positivo(String s){try{int n=Integer.parseInt(s);if(n>0)return n;}catch(Exception ignored){}throw new IllegalArgumentException();}
    private Integer opcionalId(String s){if(s==null||s.isBlank())return null;return positivo(s);}
    private String requerido(HttpServletRequest r,String k,int m){String v=r.getParameter(k);if(v==null||v.isBlank()||v.length()>m)throw new IllegalArgumentException();return v.trim();}
    private String opcional(HttpServletRequest r,String k,int m){String v=r.getParameter(k);if(v==null)return "";if(v.length()>m)throw new IllegalArgumentException();return v.trim();}
    private void redirigir(HttpServletRequest r,HttpServletResponse p,String m)throws IOException{p.sendRedirect(r.getContextPath()+"/SvProducto?mensaje="+URLEncoder.encode(m,StandardCharsets.UTF_8));}
}
