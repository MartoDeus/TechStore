package facade;

import dto.ProductoVentaGrupoDTO;
import dto.VentaResumenDTO;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import modelo.Cliente;
import modelo.MetodoPago;

@Named
@ViewScoped
public class RegistrarVentaBean implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(RegistrarVentaBean.class.getName());

    private List<Cliente> clientes = List.of();
    private List<MetodoPago> metodosPago = List.of();
    private List<ProductoVentaGrupoDTO> productosDisponibles = List.of();
    /* PrimeFaces puede escribir el valor del inputNumber del mapa como String. */
    private Map<Integer, Object> cantidades = new LinkedHashMap<>();
    private Integer clienteId;
    private Integer metodoPagoId;
    private BigDecimal montoRecibido;
    private String busquedaProducto;
    private String errorCarga;
    private VentaResumenDTO comprobante;

    @PostConstruct
    public void cargar() {
        try {
            TechStoreFacade facade = new TechStoreFacade();
            clientes = facade.listarClientesComercialesActivos();
            metodosPago = facade.listarMetodosPago();
            productosDisponibles = facade.listarGruposVentaDisponibles();
            inicializarCantidades(Map.of());
            errorCarga = null;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los datos para registrar una venta.", e);
            errorCarga = "No se pudieron cargar clientes, métodos de pago o productos disponibles.";
        }
    }

    public void registrarVenta() {
        try {
            Object usuarioSesion = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuario");
            if (!(usuarioSesion instanceof String vendedor) || vendedor.isBlank()) {
                FacesViewSupport.error("La sesión expiró. Vuelve a ingresar para registrar la venta.");
                return;
            }
            if (clienteId == null || metodoPagoId == null) {
                throw new IllegalArgumentException("Selecciona el cliente y el método de pago.");
            }
            int ventaId = new TechStoreFacade().registrarVenta(cantidadesNormalizadas(), clienteId, metodoPagoId,
                    montoRecibido, vendedor);
            try {
                comprobante = new TechStoreFacade().obtenerVentaComercial(ventaId);
            } catch (Exception e) {
                comprobante = null;
                LOGGER.log(Level.WARNING, "La venta se registró, pero no se pudo cargar su comprobante.", e);
                FacesViewSupport.advertencia("La venta se registró; vuelve a cargar para consultar el comprobante.");
            }
            refrescarProductosDisponibles();
            montoRecibido = null;
            FacesViewSupport.exitoGuardado("Venta registrada correctamente.");
        } catch (IllegalArgumentException e) {
            FacesViewSupport.error(e.getMessage());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la venta comercial.", e);
            FacesViewSupport.error("No se registró la venta. Verifica la disponibilidad e inténtalo de nuevo.");
        }
    }

    private void refrescarProductosDisponibles() {
        try {
            productosDisponibles = new TechStoreFacade().listarGruposVentaDisponibles();
            inicializarCantidades(Map.of());
            errorCarga = null;
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "No se pudo actualizar la lista de productos disponibles.", e);
            errorCarga = "La venta quedó registrada, pero no se pudo actualizar el inventario visible.";
        }
    }

    private void inicializarCantidades(Map<Integer, Integer> valoresAnteriores) {
        Map<Integer, Object> nuevasCantidades = new LinkedHashMap<>();
        for (ProductoVentaGrupoDTO grupo : productosDisponibles) {
            int anterior = valoresAnteriores.getOrDefault(grupo.getIdReferencia(), 0);
            nuevasCantidades.put(grupo.getIdReferencia(), Math.min(Math.max(anterior, 0), grupo.getDisponibles()));
        }
        cantidades = nuevasCantidades;
    }

    public List<ProductoVentaGrupoDTO> getProductosFiltrados() {
        String termino = normalizar(busquedaProducto);
        if (termino.isEmpty()) return productosDisponibles;
        return productosDisponibles.stream().filter(grupo ->
                normalizar(grupo.getNombre()).contains(termino)
                || normalizar(grupo.getModelo()).contains(termino)
                || normalizar(grupo.getCategoria()).contains(termino)
                || normalizar(grupo.getMarca()).contains(termino)).toList();
    }

    public List<ProductoVentaGrupoDTO> getProductosSeleccionados() {
        return productosDisponibles.stream()
                .filter(grupo -> cantidadSeleccionada(grupo) > 0)
                .toList();
    }

    public int cantidadSeleccionada(ProductoVentaGrupoDTO grupo) {
        if (grupo == null) return 0;
        Integer cantidad = cantidadComoEntero(cantidades.get(grupo.getIdReferencia()));
        return cantidad == null ? 0 : cantidad;
    }

    public BigDecimal subtotalProducto(ProductoVentaGrupoDTO grupo) {
        if (grupo == null || grupo.getPrecio() == null) return BigDecimal.ZERO.setScale(2);
        return grupo.getPrecio().multiply(BigDecimal.valueOf(cantidadSeleccionada(grupo)))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public void agregarUnidad(int idReferencia) {
        ProductoVentaGrupoDTO grupo = buscarGrupo(idReferencia);
        if (grupo == null) return;
        int cantidad = cantidadSeleccionada(grupo);
        if (cantidad < grupo.getDisponibles()) {
            cantidades.put(idReferencia, cantidad + 1);
        }
    }

    public void quitarUnidad(int idReferencia) {
        ProductoVentaGrupoDTO grupo = buscarGrupo(idReferencia);
        if (grupo == null) return;
        cantidades.put(idReferencia, Math.max(0, cantidadSeleccionada(grupo) - 1));
    }

    private ProductoVentaGrupoDTO buscarGrupo(int idReferencia) {
        return productosDisponibles.stream()
                .filter(grupo -> grupo.getIdReferencia() == idReferencia)
                .findFirst().orElse(null);
    }

    public BigDecimal getTotalCalculado() {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (ProductoVentaGrupoDTO grupo : productosDisponibles) {
            Integer cantidad = cantidadComoEntero(cantidades.get(grupo.getIdReferencia()));
            if (cantidad != null && cantidad > 0 && grupo.getPrecio() != null) {
                total = total.add(grupo.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
            }
        }
        return total.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    public boolean isEfectivoSeleccionado() {
        if (metodoPagoId == null) return false;
        return metodosPago.stream().filter(metodo -> metodo.getId() == metodoPagoId)
                .map(MetodoPago::getNombre).anyMatch(nombre -> "EFECTIVO".equalsIgnoreCase(nombre == null ? "" : nombre.trim()));
    }

    public BigDecimal getVueltoCalculado() {
        if (!isEfectivoSeleccionado() || montoRecibido == null || montoRecibido.compareTo(getTotalCalculado()) < 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return montoRecibido.subtract(getTotalCalculado()).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** En pagos no efectivos, el importe recibido equivale al total de la venta. */
    public BigDecimal getMontoRecibidoParaVista() {
        if (isEfectivoSeleccionado()) return montoRecibido;
        return metodoPagoId == null ? null : getTotalCalculado();
    }

    public void setMontoRecibidoParaVista(BigDecimal monto) {
        if (isEfectivoSeleccionado()) this.montoRecibido = monto;
    }

    public boolean isConfirmarVentaDeshabilitado() {
        return clientes.isEmpty() || metodosPago.isEmpty() || productosDisponibles.isEmpty()
                || clienteId == null || metodoPagoId == null || !tieneCantidadesValidasSeleccionadas()
                || (isEfectivoSeleccionado() && (montoRecibido == null
                || montoRecibido.compareTo(getTotalCalculado()) < 0));
    }

    public String getMensajeConfirmacionDeshabilitada() {
        if (clientes.isEmpty()) return "No hay clientes comerciales disponibles.";
        if (clienteId == null) return "Selecciona un cliente.";
        if (metodosPago.isEmpty()) return "No hay métodos de pago disponibles.";
        if (metodoPagoId == null) return "Selecciona un método de pago.";
        if (productosDisponibles.isEmpty()) return "No hay unidades disponibles para vender.";
        if (!tieneCantidadesValidasSeleccionadas()) {
            return "Corrige las cantidades: deben ser enteras, estar dentro de lo disponible y al menos una debe ser mayor que cero.";
        }
        if (isEfectivoSeleccionado() && montoRecibido == null) {
            return "Indica el monto recibido en efectivo.";
        }
        if (isEfectivoSeleccionado() && montoRecibido.compareTo(getTotalCalculado()) < 0) {
            return "El monto recibido debe cubrir el total calculado.";
        }
        return "Completa los campos obligatorios antes de confirmar.";
    }

    private boolean tieneCantidadesValidasSeleccionadas() {
        boolean hayCantidadSeleccionada = false;
        for (ProductoVentaGrupoDTO grupo : productosDisponibles) {
            Integer valor = cantidadComoEntero(cantidades.get(grupo.getIdReferencia()));
            if (valor == null) return false;
            if (valor < 0 || valor > grupo.getDisponibles()) return false;
            hayCantidadSeleccionada |= valor > 0;
        }
        return hayCantidadSeleccionada;
    }

    private Integer cantidadComoEntero(Object valor) {
        if (valor == null || valor.toString().isBlank()) return 0;
        try {
            return new BigDecimal(valor.toString().trim()).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    private Map<Integer, Integer> cantidadesNormalizadas() {
        Map<Integer, Integer> normalizadas = new LinkedHashMap<>();
        for (Map.Entry<Integer, Object> entrada : cantidades.entrySet()) {
            Integer cantidad = cantidadComoEntero(entrada.getValue());
            if (cantidad == null) {
                throw new IllegalArgumentException("Las cantidades deben ser números enteros válidos.");
            }
            normalizadas.put(entrada.getKey(), cantidad);
        }
        return normalizadas;
    }

    private String normalizar(String valor) {
        if (valor == null) return "";
        return Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    public List<Cliente> getClientes() { return clientes; }
    public List<MetodoPago> getMetodosPago() { return metodosPago; }
    public List<ProductoVentaGrupoDTO> getProductosDisponibles() { return productosDisponibles; }
    public Map<Integer, Object> getCantidades() { return cantidades; }
    public void setCantidades(Map<Integer, Object> cantidades) {
        this.cantidades = cantidades == null ? new LinkedHashMap<>() : cantidades;
    }
    public Integer getClienteId() { return clienteId; }
    public void setClienteId(Integer clienteId) { this.clienteId = clienteId; }
    public Integer getMetodoPagoId() { return metodoPagoId; }
    public void setMetodoPagoId(Integer metodoPagoId) { this.metodoPagoId = metodoPagoId; }
    public BigDecimal getMontoRecibido() { return montoRecibido; }
    public void setMontoRecibido(BigDecimal montoRecibido) { this.montoRecibido = montoRecibido; }
    public String getBusquedaProducto() { return busquedaProducto; }
    public void setBusquedaProducto(String busquedaProducto) { this.busquedaProducto = busquedaProducto; }
    public String getErrorCarga() { return errorCarga; }
    public VentaResumenDTO getComprobante() { return comprobante; }
}
