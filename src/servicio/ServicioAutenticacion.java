package servicio;

import datos.RepositorioDatos;
import modelo.Usuario;

/**
 * Controla la sesión del usuario para proteger operaciones de modificación (RF-08).
 */
public class ServicioAutenticacion {
    private final RepositorioDatos repositorio;
    private Usuario usuarioActivo;

    public ServicioAutenticacion(RepositorioDatos repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Inicia sesión. Un intento fallido cierra la sesión anterior, para que nadie
     * quede trabajando con los permisos de otro usuario.
     */
    public boolean iniciarSesion(String username, String clave) {
        usuarioActivo = null;
        if (username == null || clave == null) {
            return false;
        }
        for (Usuario u : repositorio.obtenerUsuarios()) {
            if (u.getUsername().equalsIgnoreCase(username.trim()) && u.validarClave(clave)) {
                this.usuarioActivo = u;
                return true;
            }
        }
        return false;
    }

    public void cerrarSesion() {
        this.usuarioActivo = null;
    }

    public Usuario getUsuarioActivo() {
        return usuarioActivo;
    }

    public boolean haySesionActiva() {
        return usuarioActivo != null;
    }

    public boolean puedeModificarDatos() {
        return usuarioActivo != null && usuarioActivo.esAdministrador();
    }

    /** Texto para la barra de estado de la interfaz. */
    public String describirSesion() {
        if (usuarioActivo == null) {
            return "Sin sesión: solo consulta";
        }
        return usuarioActivo.getNombreCompleto() + " [" + usuarioActivo.getRol() + "]"
                + (puedeModificarDatos() ? " · puede modificar datos" : " · solo consulta");
    }
}
