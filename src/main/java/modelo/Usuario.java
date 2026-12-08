package modelo;

public class Usuario implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private int id;
    private String email;
    private String nombre;
    private String clave;
    private int idRol;
    private String nombreRol;
    private String estado = "ACTIVO";

    public Usuario() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public int getIdRol() { return idRol; }
    public void setIdRol(int idRol) { this.idRol = idRol; }

    public String getNombreRol() { return nombreRol; }
    public void setNombreRol(String nombreRol) { this.nombreRol = nombreRol; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    /** Alias mantenido por compatibilidad con el código previo. */
    public void setContraseña(String clave) { this.clave = clave; }

    /** Alias mantenido por compatibilidad con el código previo. */
    public String getContraseña() { return clave; }
}
