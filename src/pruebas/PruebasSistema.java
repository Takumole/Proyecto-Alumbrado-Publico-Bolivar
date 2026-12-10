package pruebas;

import app.App;
import datos.CsvRepositorio;
import datos.ResultadoImportacion;
import modelo.ConceptoAnalisis;
import modelo.DatosReporte;
import modelo.IndicadorAnual;
import modelo.RegistroAlumbrado;
import modelo.ResumenMunicipio;
import reportes.ExportadorReportes;
import servicio.ServicioAnalisis;
import servicio.ServicioAutenticacion;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Suite de pruebas unitarias y de integración (Fase 5 del proyecto).
 * Ejecutar en NetBeans con clic derecho -> Run File.
 * <p>
 * Se ejecuta con la configuración regional es-CO (como un Windows en español de Colombia)
 * para comprobar que los reportes no dependen del idioma del sistema.
 * Las pruebas P13 a P15 trabajan sobre copias temporales de data/ y no modifican los datos reales.
 */
public class PruebasSistema {
    private static int aprobadas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) throws Exception {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("es-CO"));
        try {
            ejecutar();
        } finally {
            Locale.setDefault(original);
        }
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    private static void ejecutar() throws Exception {
        System.out.println("=== EJECUCION DE PRUEBAS UNITARIAS Y DE INTEGRACION ===");
        System.out.println("Configuración regional de prueba: " + Locale.getDefault().toLanguageTag()
                + " | Java " + System.getProperty("java.version"));
        File dirDatos = App.localizarDirectorioDatos();
        byte[] registrosAntes = Files.readAllBytes(new File(dirDatos, "registros_alumbrado.csv").toPath());

        CsvRepositorio repo = new CsvRepositorio(dirDatos);
        ServicioAnalisis analisis = new ServicioAnalisis(repo);
        ServicioAutenticacion auth = new ServicioAutenticacion(repo);

        verificar("P01 - Carga de 7 municipios del Norte Bolivarense",
                repo.obtenerMunicipios().size() == 7);
        verificar("P02 - Carga de 110 registros reales del SUI (2015-2025)",
                repo.obtenerRegistros().size() == 110);

        List<IndicadorAnual> serieGrupo = analisis.calcularSerieGrupo(2015, 2025, ConceptoAnalisis.FACTURACION_TOTAL);
        double totalFact = serieGrupo.stream().mapToDouble(IndicadorAnual::getValor).sum();
        verificar("P03 - Suma exacta Facturación Total 2015-2025 ($193,502,609,027)",
                Math.abs(totalFact - 193502609027.0) < 1.0);

        List<IndicadorAnual> serieKwh = analisis.calcularSerieGrupo(2015, 2025, ConceptoAnalisis.CONSUMO_KWH);
        double totalKwh = serieKwh.stream().mapToDouble(IndicadorAnual::getValor).sum();
        verificar("P04 - Suma exacta Consumo Total 2015-2025 (369,489,515 kWh)",
                Math.abs(totalKwh - 369489515.0) < 1.0);

        verificar("P05 - Protección contra división por cero en variación porcentual",
                ServicioAnalisis.calcularVariacionPorcentual(500.0, 0.0) == null);
        verificar("P06 - Protección contra base negativa (refacturación 2016)",
                ServicioAnalisis.calcularVariacionPorcentual(475602890.0, -1032440580.0) == null);

        List<String> hallazgos = analisis.diagnosticarFaltantesYAnomalias(2015, 2025);
        verificar("P07 - Detección de 15 registros con observaciones de calidad",
                hallazgos.size() == 15);

        verificar("P08 - Control de acceso: rechazo de clave incorrecta",
                !auth.iniciarSesion("admin", "incorrecta"));
        verificar("P09 - Control de acceso: rol administrador válido",
                auth.iniciarSesion("admin", "admin2026") && auth.puedeModificarDatos());

        File carpeta = new File("reportes_generados");
        carpeta.mkdirs();
        DatosReporte datos = analisis.prepararDatosReporte(2015, 2025, ConceptoAnalisis.FACTURACION_TOTAL);
        ExportadorReportes exportador = new ExportadorReportes();

        File tmpPdf = new File(carpeta, "prueba_validacion.pdf");
        exportador.exportarPdf(tmpPdf, datos);
        String pdf = new String(Files.readAllBytes(tmpPdf.toPath()), StandardCharsets.ISO_8859_1);
        verificar("P10 - Exportación de informe PDF no vacío",
                tmpPdf.exists() && tmpPdf.length() > 500 && pdf.startsWith("%PDF-1.4") && pdf.trim().endsWith("%%EOF"));

        verificar("P11 - Exportación CSV y Excel (.xls) con números independientes del idioma",
                probarCsvYExcel(exportador, datos, carpeta));

        boolean camilo = auth.iniciarSesion("camilo", "grupo1") && "ANALISTA".equals(auth.getUsuarioActivo().getRol())
                && !auth.puedeModificarDatos();
        boolean alanis = auth.iniciarSesion("alanis", "grupo1") && "ANALISTA".equals(auth.getUsuarioActivo().getRol())
                && !auth.puedeModificarDatos();
        boolean falloCierra = !auth.iniciarSesion("alanis", "mala") && !auth.haySesionActiva();
        verificar("P12 - Control de acceso: camilo y alanis como ANALISTA sin permiso de modificación",
                camilo && alanis && falloCierra);

        boolean gestion = probarGestionEnCopia(dirDatos);
        byte[] registrosDespues = Files.readAllBytes(new File(dirDatos, "registros_alumbrado.csv").toPath());
        verificar("P13 - Gestión de datos: corrección, importación y duplicados con trazabilidad (copia temporal)",
                gestion && Arrays.equals(registrosAntes, registrosDespues));

        verificar("P14 - Vigencia faltante: se muestra «Sin dato» y N/D, nunca $0 ni -100 % (copia temporal)",
                probarFaltanteEnCopia(dirDatos));
        verificar("P15 - Importación: rechaza fuente no registrada, unidad distinta de kWh y moneda distinta de COP",
                probarValidacionImportacion(dirDatos));

        System.out.println("=======================================================");
        System.out.println("Resultado: " + aprobadas + " aprobadas, " + fallidas + " fallidas.");
    }

    /** P11: CSV con BOM, 7 filas y punto decimal; Excel con 4 hojas y celdas numéricas. */
    private static boolean probarCsvYExcel(ExportadorReportes exportador, DatosReporte datos, File carpeta) throws IOException {
        File csv = new File(carpeta, "prueba_validacion.csv");
        File xls = new File(carpeta, "prueba_validacion.xls");
        exportador.exportarCsv(csv, datos);
        exportador.exportarExcelXml(xls, datos);

        List<String> lineas = Files.readAllLines(csv.toPath(), StandardCharsets.UTF_8);
        boolean csvOk = lineas.size() == 8
                && lineas.get(0).startsWith("﻿codigo_dane,")
                && lineas.get(1).contains(",179367791364.00,")
                && lineas.get(1).contains("SUI-O3-2026-11-25");

        String x = new String(Files.readAllBytes(xls.toPath()), StandardCharsets.UTF_8);
        int hojas = x.split("<Worksheet ", -1).length - 1;
        boolean xlsOk = x.startsWith("<?xml") && hojas == 4
                && x.contains("<Data ss:Type=\"Number\">179367791364</Data>")
                && x.contains("ss:Name=\"Calidad de datos\"")
                && x.trim().endsWith("</Workbook>");
        if (!csvOk) System.out.println("       CSV inesperado: " + (lineas.isEmpty() ? "(vacío)" : lineas.get(1)));
        if (!xlsOk) System.out.println("       Excel inesperado (hojas=" + hojas + ")");
        return csvOk && xlsOk;
    }

    /**
     * P13: copia data/ a una carpeta temporal y prueba allí la corrección (con auditoría y sin
     * alterar las demás filas), la importación (filas válidas e inválidas) y el rechazo de duplicados.
     */
    private static boolean probarGestionEnCopia(File dirDatos) throws IOException {
        Path tmp = Files.createTempDirectory("alumbrado_prueba_");
        try {
            for (String n : new String[]{"municipios.csv", "fuentes.csv", "registros_alumbrado.csv", "usuarios.csv"}) {
                Files.copy(new File(dirDatos, n).toPath(), tmp.resolve(n), StandardCopyOption.REPLACE_EXISTING);
            }
            CsvRepositorio repo = new CsvRepositorio(tmp.toFile());
            List<String> lineasOriginales = Files.readAllLines(tmp.resolve("registros_alumbrado.csv"), StandardCharsets.UTF_8);

            // 1) Duplicado: mismo municipio, año, empresa y tipo de usuario que REG-0001, con otro ID.
            RegistroAlumbrado r1 = repo.buscarRegistroPorId("REG-0001");
            boolean duplicadoRechazado = false;
            try {
                repo.agregarRegistro(copiar(r1, "REG-9999", r1.getFacturacionTotal()), "admin");
            } catch (IllegalArgumentException ex) {
                duplicadoRechazado = ex.getMessage().contains("duplicado");
            }

            // 2) Corrección de REG-0002 (solo cambia esa línea; queda en el historial).
            RegistroAlumbrado r2 = repo.buscarRegistroPorId("REG-0002");
            repo.actualizarRegistro(copiar(r2, r2.getIdRegistro(), 7809999.0), "admin");
            List<String> lineasNuevas = Files.readAllLines(tmp.resolve("registros_alumbrado.csv"), StandardCharsets.UTF_8);
            int distintas = 0;
            for (int i = 0; i < lineasOriginales.size(); i++) {
                if (!lineasOriginales.get(i).equals(lineasNuevas.get(i))) distintas++;
            }
            List<String[]> historial = repo.obtenerHistorialCambios();
            boolean auditado = !historial.isEmpty() && "ACTUALIZAR".equals(historial.get(historial.size() - 1)[2])
                    && historial.get(historial.size() - 1)[4].contains("fact_total: 7809540.0 -> 7809999.0");
            repo.recargar();
            boolean persistido = repo.obtenerRegistros().size() == 110
                    && repo.buscarRegistroPorId("REG-0002").getFacturacionTotal() == 7809999.0;
            boolean correccionOk = distintas == 1 && lineasNuevas.size() == lineasOriginales.size() && auditado && persistido;

            // 3) Importación: 1 válida, 1 con año fuera de rango y 1 duplicada.
            Path csv = tmp.resolve("importar.csv");
            List<String> filas = new ArrayList<>();
            filas.add(lineasOriginales.get(0));
            filas.add(",13836,Turbaco,Bolívar,2025,9999,EMPRESA DE PRUEBA S.A.S.,Regulado,Alumbrado Publico,1.0,1500.0,600000.0,600000.0,kWh,COP,,OBSERVADO,SUI-O3-2026-11-25,0");
            filas.add(",13836,Turbaco,Bolívar,2030,9999,EMPRESA DE PRUEBA S.A.S.,Regulado,Alumbrado Publico,1.0,1500.0,600000.0,600000.0,kWh,COP,,OBSERVADO,SUI-O3-2026-11-25,0");
            filas.add(lineasOriginales.get(1).replaceFirst("^REG-0001", ""));
            Files.write(csv, filas, StandardCharsets.UTF_8);
            ResultadoImportacion res = repo.importarRegistros(csv.toFile(), "admin");
            RegistroAlumbrado importado = res.getImportados().isEmpty() ? null : res.getImportados().get(0);
            boolean importacionOk = res.getCantidadImportados() == 1 && res.getCantidadRechazados() == 2
                    && repo.obtenerRegistros().size() == 111
                    && importado != null && "REG-0111".equals(importado.getIdRegistro())
                    && "VALIDO".equals(importado.getEstadoCalidadTexto());

            if (!duplicadoRechazado) System.out.println("       No se rechazó el duplicado.");
            if (!correccionOk) System.out.println("       Corrección: líneas distintas=" + distintas + ", auditado=" + auditado + ", persistido=" + persistido);
            if (!importacionOk) System.out.println("       Importación: " + res.resumen().replace("\n", " | "));
            return duplicadoRechazado && correccionOk && importacionOk;
        } finally {
            borrarCarpeta(tmp);
        }
    }

    /** Copia data/ a una carpeta temporal y devuelve su ruta. */
    private static Path copiarDatos(File dirDatos) throws IOException {
        Path tmp = Files.createTempDirectory("alumbrado_prueba_");
        for (String n : new String[]{"municipios.csv", "fuentes.csv", "registros_alumbrado.csv", "usuarios.csv"}) {
            Files.copy(new File(dirDatos, n).toPath(), tmp.resolve(n), StandardCopyOption.REPLACE_EXISTING);
        }
        return tmp;
    }

    /**
     * P14: en una copia se quitan los registros de Turbana 2025. El sistema debe mostrar ese
     * año como faltante (valor null, «Sin dato»), sin variación ni participación, y la serie
     * del grupo de 2025 debe quedar marcada como incompleta, sin variación.
     */
    private static boolean probarFaltanteEnCopia(File dirDatos) throws IOException {
        Path tmp = copiarDatos(dirDatos);
        try {
            Path archivo = tmp.resolve("registros_alumbrado.csv");
            List<String> filas = new ArrayList<>();
            for (String l : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
                String[] c = CsvRepositorio.parsearLineaCsv(l);
                if (!(c.length > 4 && "13838".equals(c[1].trim()) && "2025".equals(c[4].trim()))) filas.add(l);
            }
            Files.write(archivo, filas, StandardCharsets.UTF_8);
            ServicioAnalisis s = new ServicioAnalisis(new CsvRepositorio(tmp.toFile()));
            ConceptoAnalisis c = ConceptoAnalisis.FACTURACION_TOTAL;

            ResumenMunicipio turbana = null;
            for (ResumenMunicipio r : s.calcularResumenesMunicipales(2015, 2025, c)) {
                if ("13838".equals(r.getMunicipio().getCodigoDane())) turbana = r;
            }
            boolean resumenOk = turbana != null && turbana.getValorFin() == null
                    && turbana.getVariacionAcumuladaPct() == null && turbana.getParticipacionFinPct() == null
                    && turbana.getVigenciasValidas() == 10;

            Map<String, Double> mapa2025 = s.obtenerValoresPorMunicipioEnAnio(2025, c);
            boolean mapaOk = mapa2025.containsKey("Turbana") && mapa2025.get("Turbana") == null;

            List<IndicadorAnual> grupo = s.calcularSerieGrupo(2015, 2025, c);
            IndicadorAnual g2025 = grupo.get(grupo.size() - 1);
            boolean grupoOk = !g2025.isCompleto() && g2025.getVariacionAnualPct() == null
                    && g2025.getNotaCalculo().contains("Turbana")
                    && ServicioAnalisis.variacionEntre(grupo.get(0), g2025) == null;

            boolean textoOk = "Sin dato".equals(servicio.Formateador.valor((Double) null, c));

            if (!resumenOk) System.out.println("       Resumen Turbana: fin=" + (turbana == null ? "?" : turbana.getValorFin())
                    + " var=" + (turbana == null ? "?" : turbana.getVariacionAcumuladaPct()));
            if (!mapaOk) System.out.println("       Mapa 2025 Turbana=" + mapa2025.get("Turbana"));
            if (!grupoOk) System.out.println("       Grupo 2025: " + g2025.getNotaCalculo() + " var=" + g2025.getVariacionAnualPct());
            return resumenOk && mapaOk && grupoOk && textoOk;
        } finally {
            borrarCarpeta(tmp);
        }
    }

    /**
     * P15: en una copia se importa un CSV con una fila válida y tres inválidas
     * (fuente inventada, unidad en litros y moneda en USD). Solo debe entrar la válida.
     */
    private static boolean probarValidacionImportacion(File dirDatos) throws IOException {
        Path tmp = copiarDatos(dirDatos);
        try {
            CsvRepositorio repo = new CsvRepositorio(tmp.toFile());
            String encabezado = Files.readAllLines(tmp.resolve("registros_alumbrado.csv"), StandardCharsets.UTF_8).get(0);
            String base = ",13838,Turbana,Bolívar,2025,9999,EMPRESA DE PRUEBA S.A.S.,%s,Alumbrado Publico,1.0,1500.0,600000.0,600000.0,%s,%s,,OBSERVADO,%s,0";
            List<String> filas = new ArrayList<>();
            filas.add(encabezado);
            filas.add(String.format(base, "Regulado", "kWh", "COP", "SUI-O3-2026-11-25"));
            filas.add(String.format(base, "No regulado", "kWh", "COP", "FUENTE-INVENTADA"));
            filas.add(String.format(base, "No regulado", "litros", "COP", "SUI-O3-2026-11-25"));
            filas.add(String.format(base, "No regulado", "kWh", "USD", "SUI-O3-2026-11-25"));
            Path csv = tmp.resolve("importar.csv");
            Files.write(csv, filas, StandardCharsets.UTF_8);
            ResultadoImportacion res = repo.importarRegistros(csv.toFile(), "admin");
            String motivos = res.resumen();
            boolean ok = res.getCantidadImportados() == 1 && res.getCantidadRechazados() == 3
                    && motivos.contains("FUENTE-INVENTADA") && motivos.contains("litros") && motivos.contains("USD");
            if (!ok) System.out.println("       Importación: " + motivos.replace("\n", " | "));
            return ok;
        } finally {
            borrarCarpeta(tmp);
        }
    }

    private static RegistroAlumbrado copiar(RegistroAlumbrado r, String nuevoId, double factTotal) {
        return new RegistroAlumbrado(nuevoId, r.getCodigoMunicipio(), r.getMunicipio(), r.getDepartamento(),
                r.getAnio(), r.getCodigoEmpresa(), r.getEmpresa(), r.getTipoUsuario(), r.getEstrato(),
                r.getSuscriptores(), r.getConsumoKwh(), r.getFacturacionConsumo(), factTotal,
                r.getUnidadConsumo(), r.getUnidadMoneda(), r.getEstadoCalidadTexto(), r.getTipoDato(),
                r.getIdFuente(), r.getFilaOrigen());
    }

    private static void borrarCarpeta(Path carpeta) {
        try (Stream<Path> rutas = Files.walk(carpeta)) {
            rutas.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignorada) {
            // Es una carpeta temporal: si no se puede borrar, el sistema la limpiará luego.
        }
    }

    private static void verificar(String nombre, boolean condicion) {
        if (condicion) {
            aprobadas++;
            System.out.println("[OK]   " + nombre);
        } else {
            fallidas++;
            System.out.println("[FAIL] " + nombre);
        }
    }
}
