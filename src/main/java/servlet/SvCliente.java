package servlet;

import facade.TechStoreFacade;
import modelo.Cliente;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/SvCliente")
public class SvCliente extends HttpServlet {
    private static final long serialVersionUID=1L;
    private static final Logger LOGGER=Logger.getLogger(SvCliente.class.getName());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        TechStoreFacade facade=new TechStoreFacade();try{
            if("editar".equals(req.getParameter("accion"))){Cliente c=facade.obtenerEmpleado(positivo(req.getParameter("id")));if(c==null){redirigir(req,resp,"Empleado no encontrado");return;}req.setAttribute("empleadoEditar",c);}
            req.setAttribute("empleados",facade.listarEmpleados());req.getRequestDispatcher("/WEB-INF/views/clientes.jsp").forward(req,resp);
        }catch(IllegalArgumentException e){redirigir(req,resp,"Identificador inválido");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al consultar empleados.",e);resp.sendError(500,"No se pudieron cargar los empleados.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp)throws ServletException,IOException{
        req.setCharacterEncoding("UTF-8");TechStoreFacade facade=new TechStoreFacade();String accion=req.getParameter("accion");try{
            boolean ok;if("eliminar".equals(accion))ok=facade.eliminarEmpleado(positivo(req.getParameter("id")));else{
                Cliente c=new Cliente();c.setTipoDoc(requerido(req,"tipoDoc",50));c.setRazonSoc(requerido(req,"razonSoc",120));c.setNumDoc(requerido(req,"numDoc",20));c.setTelefono(opcional(req,"telefono",20));c.setDireccion(opcional(req,"direccion",50));
                if("editar".equals(accion)){c.setId(positivo(req.getParameter("id")));ok=facade.actualizarEmpleado(c);}else if("guardar".equals(accion))ok=facade.guardarEmpleado(c);else throw new IllegalArgumentException();
            }redirigir(req,resp,ok?"Cambios guardados":"No se aplicaron cambios; el empleado podría tener asignaciones asociadas");
        }catch(IllegalArgumentException e){redirigir(req,resp,"Revisa los campos obligatorios y sus longitudes");}catch(SQLException e){LOGGER.log(Level.SEVERE,"Error al guardar empleado.",e);redirigir(req,resp,"No se pudo guardar; comprueba si tiene asignaciones asociadas");}
    }
    private int positivo(String s){try{int n=Integer.parseInt(s);if(n>0)return n;}catch(Exception ignored){}throw new IllegalArgumentException();}
    private String requerido(HttpServletRequest r,String k,int max){String v=r.getParameter(k);if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException();return v.trim();}
    private String opcional(HttpServletRequest r,String k,int max){String v=r.getParameter(k);if(v==null)return "";if(v.length()>max)throw new IllegalArgumentException();return v.trim();}
    private void redirigir(HttpServletRequest r,HttpServletResponse p,String m)throws IOException{p.sendRedirect(r.getContextPath()+"/SvCliente?mensaje="+URLEncoder.encode(m,StandardCharsets.UTF_8));}
}
