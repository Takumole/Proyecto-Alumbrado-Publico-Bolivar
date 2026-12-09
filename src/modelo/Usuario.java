package modelo;

/**
 * Entidad Usuario para control de acceso en la gestión de datos (RF-08).
 */
public class Usuario {
    private final String username;
    private final String nombreCompleto;
    private final String codigoEstudiantil;
    private final String rol;
    private final String clave;

    public Usuario(String username, String nombreCompleto, String codigoEstudiantil,
                   String rol, String clave) {
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.codigoEstudiantil = codigoEstudiantil;
        this.rol = rol;
        this.clave = clave;
    }

    public String getUsername() { return username; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getCodigoEstudiantil() { return codigoEstudiantil; }
    public String getRol() { return rol; }
    public boolean validarClave(String intento) { return clave != null && clave.equals(intento); }
    public boolean esAdministrador() { return "ADMINISTRADOR".equalsIgnoreCase(rol); }
}
