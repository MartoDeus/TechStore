package servlet;

import facade.TechStoreFacade;
import modelo.Categoria;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/SvCategoria")
public class SvCategoria extends HttpServlet {
    private static final long serialVersionUID=1L;
    private static final Logger LOGGER=Logger.getLogger(SvCategoria.class.getName());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws ServletException,IOException {
        TechStoreFacade facade=new TechStoreFacade();
        try {
            if("editar".equals(req.getParameter("accion"))) {
                int id=positivo(req.getParameter("id")); Categoria editar=facade.obtenerCategoria(id);
                if(editar==null){redirigir(req,resp,"Categoría no encontrada");return;} req.setAttribute("categoriaEditar",editar);
            }
            req.setAttribute("categorias",facade.listarCategorias()); req.getRequestDispatcher("/WEB-INF/views/categorias.jsp").forward(req,resp);
        } catch(IllegalArgumentException e){redirigir(req,resp,"Identificador inválido");}
        catch(SQLException e){LOGGER.log(Level.SEVERE,"Error de datos en categorías.",e);resp.sendError(500,"No se pudieron cargar las categorías.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8"); String accion=req.getParameter("accion"); TechStoreFacade facade=new TechStoreFacade();
        try {
            boolean ok;
            if("eliminar".equals(accion)) ok=facade.eliminarCategoria(positivo(req.getParameter("id")));
            else {
                String nombre=requerido(req,"nombre",100); String descripcion=req.getParameter("descripcion");
                if(descripcion!=null&&descripcion.length()>255)throw new IllegalArgumentException();
                Categoria c=new Categoria();c.setNombre(nombre);c.setDescripcion(descripcion==null?"":descripcion.trim());
                if("editar".equals(accion)){c.setId(positivo(req.getParameter("id")));ok=facade.actualizarCategoria(c);}
                else if("guardar".equals(accion))ok=facade.guardarCategoria(c);else throw new IllegalArgumentException();
            }
            redirigir(req,resp,ok?"Cambios guardados":"No se aplicaron cambios; revisa si la categoría está en uso");
        }catch(IllegalArgumentException e){redirigir(req,resp,"Revisa los campos obligatorios");}
        catch(SQLException e){LOGGER.log(Level.SEVERE,"Error de datos al guardar categoría.",e);redirigir(req,resp,"No se pudo guardar; la categoría podría estar vinculada a activos");}
    }
    private int positivo(String s){try{int n=Integer.parseInt(s);if(n>0)return n;}catch(Exception ignored){}throw new IllegalArgumentException();}
    private String requerido(HttpServletRequest r,String k,int max){String s=r.getParameter(k);if(s==null||s.isBlank()||s.length()>max)throw new IllegalArgumentException();return s.trim();}
    private void redirigir(HttpServletRequest r,HttpServletResponse p,String m)throws IOException{p.sendRedirect(r.getContextPath()+"/SvCategoria?mensaje="+URLEncoder.encode(m,StandardCharsets.UTF_8));}
}
