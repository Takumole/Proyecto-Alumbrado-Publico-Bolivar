package datos;

import modelo.RegistroAlumbrado;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resultado de una importación masiva de registros (RF-08 / RF-09):
 * qué registros entraron y qué filas se rechazaron y por qué.
 */
public class ResultadoImportacion {
    private final String nombreArchivo;
    private final List<RegistroAlumbrado> importados = new ArrayList<>();
    private final List<String> rechazos = new ArrayList<>();

    public ResultadoImportacion(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    void agregarImportado(RegistroAlumbrado r) {
        importados.add(r);
    }

    void agregarRechazo(int linea, String motivo) {
        rechazos.add("Línea " + linea + ": " + motivo.replace("\n", " | "));
    }

    public String getNombreArchivo() { return nombreArchivo; }
    public List<RegistroAlumbrado> getImportados() { return Collections.unmodifiableList(importados); }
    public List<String> getRechazos() { return Collections.unmodifiableList(rechazos); }
    public int getCantidadImportados() { return importados.size(); }
    public int getCantidadRechazados() { return rechazos.size(); }

    /** Texto breve para mostrar al usuario. */
    public String resumen() {
        StringBuilder sb = new StringBuilder();
        sb.append("Archivo: ").append(nombreArchivo).append('\n')
          .append("Registros importados: ").append(importados.size()).append('\n')
          .append("Filas rechazadas: ").append(rechazos.size());
        int max = Math.min(rechazos.size(), 12);
        for (int i = 0; i < max; i++) {
            sb.append("\n  • ").append(rechazos.get(i));
        }
        if (rechazos.size() > max) {
            sb.append("\n  … y ").append(rechazos.size() - max).append(" más.");
        }
        return sb.toString();
    }
}
