package datos;

import modelo.EstadoCalidad;
import modelo.FuenteInformacion;
import modelo.Municipio;
import modelo.RegistroAlumbrado;
import modelo.TipoDato;
import modelo.Usuario;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Implementación de persistencia sobre archivos CSV con validación de tipos,
 * detección de duplicados (RF-09) y trazabilidad de modificaciones (RF-08).
 * <p>
 * Las filas originales del SUI se conservan byte a byte: al corregir un registro
 * solo se reescribe la fila modificada y el resto del archivo queda igual.
 */
public class CsvRepositorio implements RepositorioDatos {
    private static final String ARCHIVO_REGISTROS = "registros_alumbrado.csv";
    private static final String ARCHIVO_HISTORIAL = "historial_cambios.csv";
    private static final int COLUMNAS_REGISTRO = 19;
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final File directorioDatos;
    private final List<Municipio> municipios = new ArrayList<>();
    private final List<FuenteInformacion> fuentes = new ArrayList<>();
    private final List<RegistroAlumbrado> registros = new ArrayList<>();
    private final List<Usuario> usuarios = new ArrayList<>();
    private final List<String> advertencias = new ArrayList<>();
    /** Línea original de cada registro (por ID), para reescribir el archivo sin alterar las demás filas. */
    private final Map<String, String> lineasOriginales = new HashMap<>();
    private String encabezadoRegistros = "";

    public CsvRepositorio(File directorioDatos) throws IOException {
        this.directorioDatos = directorioDatos;
        recargar();
    }

    @Override
    public final void recargar() throws IOException {
        municipios.clear();
        fuentes.clear();
        registros.clear();
        usuarios.clear();
        advertencias.clear();
        lineasOriginales.clear();

        cargarMunicipios();
        cargarFuentes();
        cargarUsuarios();
        cargarRegistros();
    }

    // ------------------------------------------------------------------ carga

    private void cargarMunicipios() throws IOException {
        int linea = 1;
        for (String[] cols : leerCsv(new File(directorioDatos, "municipios.csv"))) {
            linea++;
            if (cols.length < 6) {
                advertencias.add("municipios.csv línea " + linea + ": columnas incompletas, omitida.");
                continue;
            }
            try {
                municipios.add(new Municipio(cols[0].trim(), cols[1].trim(), cols[2].trim(), cols[3].trim(),
                        Double.parseDouble(cols[4].trim()), Double.parseDouble(cols[5].trim())));
            } catch (NumberFormatException ex) {
                advertencias.add("municipios.csv línea " + linea + ": coordenadas no numéricas, omitida.");
            }
        }
    }

    private void cargarFuentes() throws IOException {
        for (String[] cols : leerCsv(new File(directorioDatos, "fuentes.csv"))) {
            if (cols.length < 8) continue;
            fuentes.add(new FuenteInformacion(
                cols[0], cols[1], cols[2], cols[3],
                cols[4], cols[5], cols[6], cols[7]
            ));
        }
    }

    private void cargarUsuarios() throws IOException {
        File f = new File(directorioDatos, "usuarios.csv");
        if (!f.exists()) return;
        for (String[] cols : leerCsv(f)) {
            if (cols.length < 5) continue;
            usuarios.add(new Usuario(cols[0].trim(), cols[1], cols[2], cols[3].trim(), cols[4]));
        }
    }

    private void cargarRegistros() throws IOException {
        File f = new File(directorioDatos, ARCHIVO_REGISTROS);
        List<String> lineas = leerLineas(f);
        encabezadoRegistros = lineas.isEmpty() ? "" : lineas.get(0);
        Set<String> clavesUnicas = new HashSet<>();
        for (int i = 1; i < lineas.size(); i++) {
            int numLinea = i + 1;
            String cruda = lineas.get(i);
            String[] cols = parsearLineaCsv(cruda);
            if (cols.length < COLUMNAS_REGISTRO) {
                advertencias.add("Línea " + numLinea + ": número de columnas incompleto, omitida.");
                continue;
            }
            try {
                RegistroAlumbrado reg = construirRegistro(cols, cols[15].trim());
                if (reg.getAnio() < ValidadorRegistros.ANIO_MINIMO || reg.getAnio() > ValidadorRegistros.ANIO_MAXIMO) {
                    advertencias.add("Línea " + numLinea + ": vigencia fuera de rango (2015-2025): " + reg.getAnio());
                    continue;
                }
                String claveDup = cols[1] + "|" + reg.getAnio() + "|" + cols[5] + "|" + cols[7] + "|" + cols[0];
                if (!clavesUnicas.add(claveDup)) {
                    advertencias.add("Línea " + numLinea + ": posible registro duplicado (" + cols[0] + ").");
                    continue;
                }
                registros.add(reg);
                lineasOriginales.put(reg.getIdRegistro().toUpperCase(), cruda);
            } catch (NumberFormatException ex) {
                advertencias.add("Línea " + numLinea + ": error de formato numérico (" + ex.getMessage() + ").");
            }
        }
    }

    /**
     * Convierte las 19 columnas del formato SUI en un registro.
     *
     * @param estadoCalidad código de calidad a usar (el del archivo al cargar, o uno recalculado al importar)
     * @throws NumberFormatException si alguna columna numérica no es válida
     */
    private RegistroAlumbrado construirRegistro(String[] cols, String estadoCalidad) {
        int anio = parsearEntero(cols[4], "anio");
        double susc = parsearDecimal(cols[9], "suscriptores");
        double kwh = parsearDecimal(cols[10], "consumo_kwh");
        double factCons = parsearDecimal(cols[11], "fact_consumo");
        double factTot = parsearDecimal(cols[12], "fact_total");
        int filaOrig = cols[18].trim().isEmpty() ? 0 : parsearEntero(cols[18], "fila_origen_xlsx");
        TipoDato td = "CALCULADO".equalsIgnoreCase(cols[16].trim()) ? TipoDato.CALCULADO : TipoDato.OBSERVADO;
        return new RegistroAlumbrado(
            cols[0].trim(), cols[1].trim(), cols[2].trim(), cols[3].trim(), anio,
            cols[5].trim(), cols[6].trim(), cols[7].trim(), cols[8].trim(),
            susc, kwh, factCons, factTot,
            cols[13].trim(), cols[14].trim(), estadoCalidad, td, cols[17].trim(), filaOrig
        );
    }

    private static int parsearEntero(String texto, String campo) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException ex) {
            throw new NumberFormatException("'" + texto + "' no es un entero válido en " + campo);
        }
    }

    private static double parsearDecimal(String texto, String campo) {
        try {
            return Double.parseDouble(texto.trim());
        } catch (NumberFormatException ex) {
            throw new NumberFormatException("'" + texto + "' no es un número válido en " + campo
                    + " (use punto como separador decimal)");
        }
    }

    // --------------------------------------------------------------- escritura

    @Override
    public void agregarRegistro(RegistroAlumbrado r, String usuarioAutor) throws IOException {
        validador().verificar(r, registros, null);
        String linea = formatearFilaCsv(columnasDe(r));
        anexarLineas(Collections.singletonList(linea));
        registros.add(r);
        lineasOriginales.put(r.getIdRegistro().toUpperCase(), linea);
        registrarAuditoria(usuarioAutor, "AGREGAR", r.getIdRegistro(),
                r.getMunicipio() + " " + r.getAnio() + " (" + r.getEmpresa() + ", " + r.getTipoUsuario() + ")");
    }

    @Override
    public void actualizarRegistro(RegistroAlumbrado corregido, String usuarioAutor) throws IOException {
        RegistroAlumbrado anterior = buscarRegistroPorId(corregido.getIdRegistro());
        if (anterior == null) {
            throw new IllegalArgumentException("No existe el registro " + corregido.getIdRegistro() + ".");
        }
        validador().verificar(corregido, registros, anterior.getIdRegistro());
        String cambios = describirCambios(anterior, corregido);
        if (cambios.isEmpty()) {
            throw new IllegalArgumentException("No se detectaron cambios en el registro " + corregido.getIdRegistro() + ".");
        }

        int indice = registros.indexOf(anterior);
        String clave = anterior.getIdRegistro().toUpperCase();
        String lineaAnterior = lineasOriginales.get(clave);
        registros.set(indice, corregido);
        lineasOriginales.put(clave, formatearFilaCsv(columnasDe(corregido)));
        try {
            reescribirArchivoRegistros();
        } catch (IOException ex) {
            // Deshacer el cambio en memoria si no se pudo guardar en disco.
            registros.set(indice, anterior);
            lineasOriginales.put(clave, lineaAnterior);
            throw ex;
        }
        registrarAuditoria(usuarioAutor, "ACTUALIZAR", corregido.getIdRegistro(), cambios);
    }

    @Override
    public ResultadoImportacion importarRegistros(File archivoCsv, String usuarioAutor) throws IOException {
        ResultadoImportacion resultado = new ResultadoImportacion(archivoCsv.getName());
        List<String> lineas = leerLineas(archivoCsv);
        ValidadorRegistros validador = validador();
        List<RegistroAlumbrado> aceptados = new ArrayList<>();
        List<RegistroAlumbrado> universo = new ArrayList<>(registros);
        int siguienteNumero = siguienteNumeroId();

        for (int i = 1; i < lineas.size(); i++) {
            int numLinea = i + 1;
            String[] cols = parsearLineaCsv(lineas.get(i));
            if (cols.length < COLUMNAS_REGISTRO) {
                resultado.agregarRechazo(numLinea, "se esperaban " + COLUMNAS_REGISTRO + " columnas y hay " + cols.length + ".");
                continue;
            }
            if (cols[0].trim().isEmpty()) {
                cols[0] = String.format("REG-%04d", siguienteNumero);
            }
            if (cols[17].trim().isEmpty()) {
                resultado.agregarRechazo(numLinea, "falta id_fuente (cada dato debe conservar su fuente, RF-12).");
                continue;
            }
            try {
                double kwh = parsearDecimal(cols[10], "consumo_kwh");
                double factTot = parsearDecimal(cols[12], "fact_total");
                RegistroAlumbrado r = construirRegistro(cols, EstadoCalidad.clasificar(cols[7], kwh, factTot));
                List<String> errores = validador.validar(r, universo, null);
                if (!errores.isEmpty()) {
                    resultado.agregarRechazo(numLinea, String.join(" ", errores));
                    continue;
                }
                aceptados.add(r);
                universo.add(r);
                resultado.agregarImportado(r);
                if (r.getIdRegistro().equalsIgnoreCase(String.format("REG-%04d", siguienteNumero))) {
                    siguienteNumero++;
                } else {
                    siguienteNumero = Math.max(siguienteNumero, numeroDeId(r.getIdRegistro()) + 1);
                }
            } catch (NumberFormatException ex) {
                resultado.agregarRechazo(numLinea, ex.getMessage());
            }
        }

        if (!aceptados.isEmpty()) {
            List<String> nuevasLineas = new ArrayList<>();
            for (RegistroAlumbrado r : aceptados) {
                nuevasLineas.add(formatearFilaCsv(columnasDe(r)));
            }
            anexarLineas(nuevasLineas);
            for (int i = 0; i < aceptados.size(); i++) {
                RegistroAlumbrado r = aceptados.get(i);
                registros.add(r);
                lineasOriginales.put(r.getIdRegistro().toUpperCase(), nuevasLineas.get(i));
                registrarAuditoria(usuarioAutor, "IMPORTAR", r.getIdRegistro(),
                        archivoCsv.getName() + ": " + r.getMunicipio() + " " + r.getAnio() + " (" + r.getEmpresa() + ")");
            }
        }
        registrarAuditoria(usuarioAutor, "IMPORTAR_RESUMEN", "-",
                archivoCsv.getName() + ": " + resultado.getCantidadImportados() + " importados, "
                        + resultado.getCantidadRechazados() + " rechazados");
        return resultado;
    }

    private ValidadorRegistros validador() {
        return new ValidadorRegistros(municipios, fuentes);
    }

    private String describirCambios(RegistroAlumbrado a, RegistroAlumbrado b) {
        List<String> cambios = new ArrayList<>();
        compararTexto(cambios, "empresa", a.getEmpresa(), b.getEmpresa());
        compararTexto(cambios, "tipo_usuario", a.getTipoUsuario(), b.getTipoUsuario());
        compararNumero(cambios, "suscriptores", a.getSuscriptores(), b.getSuscriptores());
        compararNumero(cambios, "consumo_kwh", a.getConsumoKwh(), b.getConsumoKwh());
        compararNumero(cambios, "fact_consumo", a.getFacturacionConsumo(), b.getFacturacionConsumo());
        compararNumero(cambios, "fact_total", a.getFacturacionTotal(), b.getFacturacionTotal());
        compararTexto(cambios, "estado_calidad", a.getEstadoCalidadTexto(), b.getEstadoCalidadTexto());
        if (a.getAnio() != b.getAnio()) cambios.add("anio: " + a.getAnio() + " -> " + b.getAnio());
        compararTexto(cambios, "municipio", a.getMunicipio(), b.getMunicipio());
        return String.join("; ", cambios);
    }

    private static void compararTexto(List<String> cambios, String campo, String antes, String despues) {
        String x = antes == null ? "" : antes;
        String y = despues == null ? "" : despues;
        if (!x.equals(y)) cambios.add(campo + ": " + x + " -> " + y);
    }

    private static void compararNumero(List<String> cambios, String campo, double antes, double despues) {
        if (Double.compare(antes, despues) != 0) {
            cambios.add(campo + ": " + numeroPlano(antes) + " -> " + numeroPlano(despues));
        }
    }

    private String[] columnasDe(RegistroAlumbrado r) {
        return new String[]{
            r.getIdRegistro(), r.getCodigoMunicipio(), r.getMunicipio(), r.getDepartamento(),
            String.valueOf(r.getAnio()), r.getCodigoEmpresa(), r.getEmpresa(),
            r.getTipoUsuario(), r.getEstrato(), numeroPlano(r.getSuscriptores()),
            numeroPlano(r.getConsumoKwh()), numeroPlano(r.getFacturacionConsumo()),
            numeroPlano(r.getFacturacionTotal()), r.getUnidadConsumo(), r.getUnidadMoneda(),
            r.getEstadoCalidadTexto(), r.getTipoDato().name(), r.getIdFuente(),
            String.valueOf(r.getFilaOrigen())
        };
    }

    /** Número sin notación científica (evita escribir "9.577740087E9" en el CSV). */
    static String numeroPlano(double valor) {
        String s = BigDecimal.valueOf(valor).toPlainString();
        return s.contains(".") ? s : s + ".0";
    }

    private void anexarLineas(List<String> lineas) throws IOException {
        File f = new File(directorioDatos, ARCHIVO_REGISTROS);
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(f, true), StandardCharsets.UTF_8))) {
            for (String l : lineas) {
                bw.write(l);
                bw.newLine();
            }
        }
    }

    /** Reescribe el CSV en un archivo temporal y luego lo reemplaza, para no dejarlo a medias. */
    private void reescribirArchivoRegistros() throws IOException {
        File destino = new File(directorioDatos, ARCHIVO_REGISTROS);
        File temporal = new File(directorioDatos, ARCHIVO_REGISTROS + ".tmp");
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(temporal, false), StandardCharsets.UTF_8))) {
            bw.write(encabezadoRegistros);
            bw.newLine();
            for (RegistroAlumbrado r : registros) {
                String linea = lineasOriginales.get(r.getIdRegistro().toUpperCase());
                bw.write(linea != null ? linea : formatearFilaCsv(columnasDe(r)));
                bw.newLine();
            }
        }
        try {
            Files.move(temporal.toPath(), destino.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void registrarAuditoria(String usuario, String accion, String idReg, String detalle) throws IOException {
        File log = new File(directorioDatos, ARCHIVO_HISTORIAL);
        boolean nuevo = !log.exists();
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(log, true), StandardCharsets.UTF_8))) {
            if (nuevo) {
                bw.write("fecha_hora,usuario,accion,id_registro,detalle");
                bw.newLine();
            }
            String ts = LocalDateTime.now().format(FORMATO_FECHA_HORA);
            bw.write(formatearFilaCsv(new String[]{ts, usuario, accion, idReg, detalle}));
            bw.newLine();
        }
    }

    // --------------------------------------------------------------- consultas

    @Override
    public List<String[]> obtenerHistorialCambios() throws IOException {
        File log = new File(directorioDatos, ARCHIVO_HISTORIAL);
        if (!log.exists()) {
            return Collections.emptyList();
        }
        return leerCsv(log);
    }

    @Override
    public String generarSiguienteIdRegistro() {
        return String.format("REG-%04d", siguienteNumeroId());
    }

    private int siguienteNumeroId() {
        int max = 0;
        for (RegistroAlumbrado r : registros) {
            max = Math.max(max, numeroDeId(r.getIdRegistro()));
        }
        return max + 1;
    }

    private static int numeroDeId(String id) {
        String digitos = id == null ? "" : id.replaceAll("\\D", "");
        if (digitos.isEmpty() || digitos.length() > 9) return 0;
        return Integer.parseInt(digitos);
    }

    @Override
    public RegistroAlumbrado buscarRegistroPorId(String idRegistro) {
        if (idRegistro == null) return null;
        for (RegistroAlumbrado r : registros) {
            if (r.getIdRegistro().equalsIgnoreCase(idRegistro.trim())) {
                return r;
            }
        }
        return null;
    }

    // ------------------------------------------------------------ utilidades CSV

    private List<String> leerLineas(File archivo) throws IOException {
        if (!archivo.exists()) {
            throw new IOException("No se encontró el archivo de datos: " + archivo.getAbsolutePath());
        }
        List<String> lineas = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String linea;
            boolean primera = true;
            while ((linea = br.readLine()) != null) {
                if (primera) {
                    // Quitar la marca BOM que agregan Excel y el Bloc de notas.
                    if (!linea.isEmpty() && linea.charAt(0) == '﻿') linea = linea.substring(1);
                    primera = false;
                    lineas.add(linea);
                    continue;
                }
                if (!linea.trim().isEmpty()) {
                    lineas.add(linea);
                }
            }
        }
        return lineas;
    }

    /** Lee un CSV y devuelve sus filas ya separadas, sin el encabezado. */
    private List<String[]> leerCsv(File archivo) throws IOException {
        List<String> lineas = leerLineas(archivo);
        List<String[]> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            filas.add(parsearLineaCsv(lineas.get(i)));
        }
        return filas;
    }

    public static String[] parsearLineaCsv(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"') {
                if (enComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    enComillas = !enComillas;
                }
            } else if (c == ',' && !enComillas) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        campos.add(actual.toString());
        return campos.toArray(new String[0]);
    }

    public static String formatearFilaCsv(String[] campos) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) sb.append(',');
            String v = campos[i] == null ? "" : campos[i];
            if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
                sb.append('"').append(v.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(v);
            }
        }
        return sb.toString();
    }

    @Override public List<Municipio> obtenerMunicipios() { return Collections.unmodifiableList(municipios); }
    @Override public List<FuenteInformacion> obtenerFuentes() { return Collections.unmodifiableList(fuentes); }
    @Override public List<RegistroAlumbrado> obtenerRegistros() { return Collections.unmodifiableList(registros); }
    @Override public List<Usuario> obtenerUsuarios() { return Collections.unmodifiableList(usuarios); }
    @Override public List<String> obtenerAdvertenciasCarga() { return Collections.unmodifiableList(advertencias); }
}
