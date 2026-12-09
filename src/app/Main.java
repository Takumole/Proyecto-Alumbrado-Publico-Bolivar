package app;

import datos.CsvRepositorio;
import vista.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.File;

/**
 * Sistema de Información para el Análisis del Gasto del Alumbrado Público
 * en los Municipios del Norte Bolivarense (2015–2025) — Grupo 1.
 *
 * Autores:
 * - Leonardo Andrés Pájaro Cáceres (0222510033)
 * - Camilo Andrés Castilla Benavides (0222510049)
 * - Alanis Salcedo Mercado (0222510061)
 *
 * Área de formación: Programación Orientada a Objetos
 * Universidad de Cartagena — Facultad de Ingeniería
 * Docente: Juan Carlos García Ojeda
 * Fuente oficial: Sistema Único de Información (SUI) - Superservicios
 * https://sui.superservicios.gov.co/Reportes-del-Sector/Energia
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ex) {
            // No es grave: se usa el aspecto por defecto de Java (Metal).
            System.err.println("No se pudo aplicar el aspecto del sistema operativo: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            try {
                File dirDatos = localizarDirectorioDatos();
                CsvRepositorio repositorio = new CsvRepositorio(dirDatos);
                if (!repositorio.obtenerAdvertenciasCarga().isEmpty()) {
                    System.err.println("Advertencias de carga: " + repositorio.obtenerAdvertenciasCarga());
                }
                VentanaPrincipal ventana = new VentanaPrincipal(repositorio);
                ventana.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                    "No se pudo iniciar el sistema de información:\n" + ex.getMessage()
                        + "\n\nVerifique que la carpeta 'data' esté junto al proyecto (o junto al .jar).",
                    "Error de inicio", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * Busca la carpeta data en el directorio de trabajo (NetBeans) o en el directorio
     * padre (cuando se ejecuta el .jar desde dist/).
     */
    public static File localizarDirectorioDatos() {
        File local = new File("data");
        if (local.exists() && local.isDirectory()) {
            return local;
        }
        File padre = new File("../data");
        if (padre.exists() && padre.isDirectory()) {
            return padre;
        }
        return local;
    }
}
