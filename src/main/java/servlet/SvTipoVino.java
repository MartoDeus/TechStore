package servlet;

import facade.TechStoreFacade;
import modelo.TipoVino;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/SvTipoVino")
public class SvTipoVino extends HttpServlet {
    private static final long serialVersionUID=1L; private static final Logger LOGGER=Logger.getLogger(SvTipoVino.class.getName());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        TechStoreFacade facade=new TechStoreFacade();try{
            if("editar".equals(req.getParameter("accion"))){TipoVino t=facade.obtenerMarca(positivo(req.getParameter("id")));if(t==null){redirigir(req,resp,"Marca no encontrada");return;}req.setAttribute("marcaEditar",t);}
            req.setAttribute("marcas",facade.listarMarcas());req.getRequestDispatcher("/WEB-INF/views/marcas.jsp").forward(req,resp);
        }catch(IllegalArgumentException e){redirigir(req,resp,"Identificador inválido");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al consultar marcas.",e);resp.sendError(500,"No se pudieron cargar las marcas.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        req.setCharacterEncoding("UTF-8");String accion=req.getParameter("accion");TechStoreFacade facade=new TechStoreFacade();try{
            boolean ok;if("eliminar".equals(accion))ok=facade.eliminarMarca(positivo(req.getParameter("id")));else{
                TipoVino t=new TipoVino();t.setNombre(requerido(req,"nombre",50));t.setDescripcion(opcional(req,"descripcion",2000));t.setOrigen(opcional(req,"origen",100));
                if("editar".equals(accion)){t.setId(positivo(req.getParameter("id")));ok=facade.actualizarMarca(t);}else if("guardar".equals(accion))ok=facade.guardarMarca(t);else throw new IllegalArgumentException();
            }redirigir(req,resp,ok?"Cambios guardados":"No se aplicaron cambios; la marca podría estar asociada a activos");
        }catch(IllegalArgumentException e){redirigir(req,resp,"Revisa los campos obligatorios y sus longitudes");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al guardar marca.",e);redirigir(req,resp,"No se pudo guardar; comprueba si la marca está asociada a activos");}
    }
    private int positivo(String s){try{int n=Integer.parseInt(s);if(n>0)return n;}catch(Exception ignored){}throw new IllegalArgumentException();}
    private String requerido(HttpServletRequest r,String k,int max){String v=r.getParameter(k);if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException();return v.trim();}
    private String opcional(HttpServletRequest r,String k,int max){String v=r.getParameter(k);if(v==null)return "";if(v.length()>max)throw new IllegalArgumentException();return v.trim();}
    private void redirigir(HttpServletRequest r,HttpServletResponse p,String m)throws IOException{p.sendRedirect(r.getContextPath()+"/SvTipoVino?mensaje="+URLEncoder.encode(m,StandardCharsets.UTF_8));}
}
