package datos;

import modelo.FuenteInformacion;
import modelo.Municipio;
import modelo.RegistroAlumbrado;
import modelo.Usuario;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Contrato de acceso a datos del sistema de información (desacoplamiento POO).
 * Las operaciones de escritura (RF-08) validan los datos (RF-09) y dejan
 * constancia en el historial de cambios.
 */
public interface RepositorioDatos {
    List<Municipio> obtenerMunicipios();
    List<FuenteInformacion> obtenerFuentes();
    List<RegistroAlumbrado> obtenerRegistros();
    List<Usuario> obtenerUsuarios();
    List<String> obtenerAdvertenciasCarga();

    /** Agrega un registro nuevo (validado) y lo audita. */
    void agregarRegistro(RegistroAlumbrado registro, String usuarioAutor) throws IOException;

    /** Corrige un registro existente con el mismo ID, conservando la trazabilidad del cambio. */
    void actualizarRegistro(RegistroAlumbrado registroCorregido, String usuarioAutor) throws IOException;

    /** Importa registros desde un CSV con el mismo formato de registros_alumbrado.csv. */
    ResultadoImportacion importarRegistros(File archivoCsv, String usuarioAutor) throws IOException;

    /** Filas del historial de cambios: fecha_hora, usuario, accion, id_registro, detalle. */
    List<String[]> obtenerHistorialCambios() throws IOException;

    /** Siguiente ID libre con el formato REG-0000. */
    String generarSiguienteIdRegistro();

    /** Busca un registro por su ID; null si no existe. */
    RegistroAlumbrado buscarRegistroPorId(String idRegistro);

    void recargar() throws IOException;
}
