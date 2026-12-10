package servicio;

import datos.RepositorioDatos;
import modelo.ConceptoAnalisis;
import modelo.DatosReporte;
import modelo.FuenteInformacion;
import modelo.HallazgoCalidad;
import modelo.IndicadorAnual;
import modelo.Municipio;
import modelo.RegistroAlumbrado;
import modelo.ResumenMunicipio;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Motor de consulta, filtrado, cálculo de indicadores (Sección 6 del PDF)
 * y detección de faltantes o registros atípicos (RF-01 a RF-07, RF-11).
 * <p>
 * Los registros se relacionan con su municipio por el código DANE (no por el nombre),
 * y cada consulta agrupa los registros una sola vez antes de calcular.
 */
public class ServicioAnalisis {
    private final RepositorioDatos repositorio;

    public ServicioAnalisis(RepositorioDatos repositorio) {
        this.repositorio = repositorio;
    }

    public List<Municipio> getMunicipios() {
        return repositorio.obtenerMunicipios();
    }

    public Municipio buscarMunicipioPorNombre(String nombre) {
        if (nombre == null) return null;
        for (Municipio m : repositorio.obtenerMunicipios()) {
            if (m.getNombre().equalsIgnoreCase(nombre.trim())) {
                return m;
            }
        }
        return null;
    }

    public Municipio buscarMunicipioPorCodigo(String codigoDane) {
        if (codigoDane == null) return null;
        for (Municipio m : repositorio.obtenerMunicipios()) {
            if (m.getCodigoDane().equals(codigoDane.trim())) {
                return m;
            }
        }
        return null;
    }

    // ------------------------------------------------------------- consultas (RF-01 a RF-03, RF-07)

    /**
     * Filtra registros por municipio (null o "Todos" = todos), intervalo de años y texto libre.
     */
    public List<RegistroAlumbrado> filtrarRegistros(String nombreMunicipio, int anioInicio,
                                                    int anioFin, String busqueda) {
        String q = busqueda == null ? "" : busqueda.trim().toLowerCase(Locale.ROOT);
        boolean todos = nombreMunicipio == null || nombreMunicipio.isEmpty()
                || "Todos".equalsIgnoreCase(nombreMunicipio);
        Municipio mun = todos ? null : buscarMunicipioPorNombre(nombreMunicipio);
        return repositorio.obtenerRegistros().stream()
                .filter(r -> todos || pertenece(r, mun, nombreMunicipio))
                .filter(r -> r.getAnio() >= anioInicio && r.getAnio() <= anioFin)
                .filter(r -> q.isEmpty() || coincideBusqueda(r, q))
                .sorted(Comparator.comparingInt(RegistroAlumbrado::getAnio)
                        .thenComparing(RegistroAlumbrado::getMunicipio)
                        .thenComparing(RegistroAlumbrado::getIdRegistro))
                .collect(Collectors.toList());
    }

    /** Registros que sustentan el indicador de un municipio (o del grupo si es null) en una vigencia (RF-07). */
    public List<RegistroAlumbrado> obtenerRegistrosSustento(String nombreMunicipio, int anio) {
        return filtrarRegistros(nombreMunicipio, anio, anio, "");
    }

    private static boolean coincideBusqueda(RegistroAlumbrado r, String q) {
        return contiene(r.getIdRegistro(), q)
                || contiene(r.getMunicipio(), q)
                || contiene(r.getCodigoMunicipio(), q)
                || contiene(r.getEmpresa(), q)
                || contiene(r.getTipoUsuario(), q)
                || contiene(r.getEstadoCalidadTexto(), q)
                || contiene(r.getEstadoCalidad().getDescripcion(), q)
                || String.valueOf(r.getAnio()).contains(q);
    }

    private static boolean contiene(String texto, String q) {
        return texto != null && texto.toLowerCase(Locale.ROOT).contains(q);
    }

    /** Un registro pertenece al municipio si comparte el código DANE (o el nombre, si el municipio no existe). */
    private static boolean pertenece(RegistroAlumbrado r, Municipio m, String nombreRespaldo) {
        if (m != null) {
            return m.getCodigoDane().equals(r.getCodigoMunicipio());
        }
        return nombreRespaldo != null && r.getMunicipio().equalsIgnoreCase(nombreRespaldo);
    }

    // ------------------------------------------------------------- indicadores (RF-04)

    /**
     * Calcula la variación porcentual segura evitando divisiones por cero o bases negativas.
     */
    public static Double calcularVariacionPorcentual(double valorActual, double valorAnterior) {
        if (valorAnterior <= 0.0) {
            return null;
        }
        return ((valorActual - valorAnterior) / valorAnterior) * 100.0;
    }

    /**
     * Variación entre dos indicadores. Es null (N/D) si alguno de los dos está incompleto
     * —una vigencia faltante no es un cero— o si la base es cero o negativa.
     */
    public static Double variacionEntre(IndicadorAnual inicial, IndicadorAnual fin) {
        if (inicial == null || fin == null || !inicial.isCompleto() || !fin.isCompleto()) {
            return null;
        }
        return calcularVariacionPorcentual(fin.getValor(), inicial.getValor());
    }

    /** Agrupa los registros por año para no recorrer la lista completa en cada vigencia. */
    private Map<Integer, List<RegistroAlumbrado>> agruparPorAnio(Collection<RegistroAlumbrado> regs) {
        Map<Integer, List<RegistroAlumbrado>> mapa = new HashMap<>();
        for (RegistroAlumbrado r : regs) {
            mapa.computeIfAbsent(r.getAnio(), k -> new ArrayList<>()).add(r);
        }
        return mapa;
    }

    /** Índice código DANE → año → registros. */
    private Map<String, Map<Integer, List<RegistroAlumbrado>>> indexarPorMunicipio() {
        Map<String, Map<Integer, List<RegistroAlumbrado>>> indice = new HashMap<>();
        for (RegistroAlumbrado r : repositorio.obtenerRegistros()) {
            indice.computeIfAbsent(r.getCodigoMunicipio(), k -> new HashMap<>())
                  .computeIfAbsent(r.getAnio(), k -> new ArrayList<>())
                  .add(r);
        }
        return indice;
    }

    private static double sumar(List<RegistroAlumbrado> regs, ConceptoAnalisis concepto) {
        double suma = 0.0;
        for (RegistroAlumbrado r : regs) {
            suma += r.getValorPorConcepto(concepto);
        }
        return suma;
    }

    private static int contarAnomalias(List<RegistroAlumbrado> regs) {
        int n = 0;
        for (RegistroAlumbrado r : regs) {
            if (r.tieneAnomalia()) n++;
        }
        return n;
    }

    /**
     * Serie anual consolidada para el grupo completo (todos los municipios).
     * <p>
     * Si a una vigencia le faltan municipios, su suma es parcial: se marca como incompleta,
     * se nombran los municipios sin dato y no se calcula la variación con ella, porque
     * compararía años con distinto número de municipios.
     */
    public List<IndicadorAnual> calcularSerieGrupo(int anioInicio, int anioFin, ConceptoAnalisis concepto) {
        Map<Integer, List<RegistroAlumbrado>> porAnio = agruparPorAnio(repositorio.obtenerRegistros());
        List<IndicadorAnual> serie = new ArrayList<>();
        IndicadorAnual anterior = null;
        for (int anio = anioInicio; anio <= anioFin; anio++) {
            List<RegistroAlumbrado> delAnio = porAnio.getOrDefault(anio, Collections.<RegistroAlumbrado>emptyList());
            double suma = sumar(delAnio, concepto);
            List<String> sinDato = municipiosSinDato(delAnio);
            boolean completo = sinDato.isEmpty();
            Double varPct = null;
            String nota;
            if (!completo) {
                nota = "Incompleto: sin datos de " + String.join(", ", sinDato) + "; variación no calculable";
            } else if (anterior == null) {
                nota = "Vigencia inicial del intervalo";
            } else if (!anterior.isCompleto()) {
                nota = "Variación no calculable: la vigencia anterior está incompleta";
            } else {
                varPct = calcularVariacionPorcentual(suma, anterior.getValor());
                nota = varPct == null ? "No calculable: base del año anterior <= 0" : "Cálculo normal";
            }
            IndicadorAnual ind = new IndicadorAnual("GRUPO1", "Norte Bolivarense", anio, suma,
                    varPct, 100.0, delAnio.size(), contarAnomalias(delAnio), nota, completo);
            serie.add(ind);
            anterior = ind;
        }
        return serie;
    }

    /** Nombres de los municipios del grupo que no tienen ningún registro en la lista dada. */
    private List<String> municipiosSinDato(List<RegistroAlumbrado> delAnio) {
        Set<String> conDato = new HashSet<>();
        for (RegistroAlumbrado r : delAnio) {
            conDato.add(r.getCodigoMunicipio());
        }
        List<String> faltan = new ArrayList<>();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            if (!conDato.contains(m.getCodigoDane())) {
                faltan.add(m.getNombre());
            }
        }
        return faltan;
    }

    private static Map<Integer, Double> totalesPorAnio(List<IndicadorAnual> serieGrupo) {
        Map<Integer, Double> totales = new TreeMap<>();
        for (IndicadorAnual ind : serieGrupo) {
            totales.put(ind.getAnio(), ind.getValor());
        }
        return totales;
    }

    /**
     * Serie anual para un municipio específico, incluyendo participación sobre el total del grupo.
     */
    public List<IndicadorAnual> calcularSerieMunicipio(String nombreMunicipio, int anioInicio,
                                                       int anioFin, ConceptoAnalisis concepto) {
        Map<Integer, Double> totalesGrupo = totalesPorAnio(calcularSerieGrupo(anioInicio, anioFin, concepto));
        Municipio mun = buscarMunicipioPorNombre(nombreMunicipio);
        Map<Integer, List<RegistroAlumbrado>> porAnio;
        if (mun != null) {
            porAnio = indexarPorMunicipio().getOrDefault(mun.getCodigoDane(), Collections.emptyMap());
        } else {
            porAnio = agruparPorAnio(repositorio.obtenerRegistros().stream()
                    .filter(r -> r.getMunicipio().equalsIgnoreCase(nombreMunicipio))
                    .collect(Collectors.toList()));
        }
        String cod = mun != null ? mun.getCodigoDane() : "";
        String nombre = mun != null ? mun.getNombre() : nombreMunicipio;
        return construirSerieMunicipal(cod, nombre, porAnio, anioInicio, anioFin, concepto, totalesGrupo);
    }

    private List<IndicadorAnual> construirSerieMunicipal(String codigo, String nombre,
                                                         Map<Integer, List<RegistroAlumbrado>> porAnio,
                                                         int anioInicio, int anioFin, ConceptoAnalisis concepto,
                                                         Map<Integer, Double> totalesGrupo) {
        List<IndicadorAnual> serie = new ArrayList<>();
        Double valorAnterior = null;
        for (int anio = anioInicio; anio <= anioFin; anio++) {
            List<RegistroAlumbrado> regs = porAnio.getOrDefault(anio, Collections.<RegistroAlumbrado>emptyList());
            double suma = sumar(regs, concepto);
            Double varPct = null;
            String nota = "Cálculo normal";
            if (regs.isEmpty()) {
                nota = "Sin registros reportados en la vigencia";
            } else if (valorAnterior != null) {
                varPct = calcularVariacionPorcentual(suma, valorAnterior);
                if (varPct == null) {
                    nota = "Variación no calculable: vigencia anterior <= 0 (posible refacturación)";
                }
            } else {
                nota = "Vigencia inicial del intervalo";
            }
            double totalG = totalesGrupo.getOrDefault(anio, 0.0);
            Double partPct = (!regs.isEmpty() && totalG > 0.0) ? (suma / totalG) * 100.0 : null;
            serie.add(new IndicadorAnual(codigo, nombre, anio, suma,
                    varPct, partPct, regs.size(), contarAnomalias(regs), nota));
            valorAnterior = regs.isEmpty() ? null : suma;
        }
        return serie;
    }

    /**
     * Series anuales de varios municipios a la vez (RF-06). La serie del grupo se calcula una sola vez.
     *
     * @param nombres municipios a incluir; null o vacío = los 7 municipios
     */
    public Map<String, List<IndicadorAnual>> calcularSeriesMunicipales(Collection<String> nombres, int anioInicio,
                                                                       int anioFin, ConceptoAnalisis concepto) {
        Map<Integer, Double> totalesGrupo = totalesPorAnio(calcularSerieGrupo(anioInicio, anioFin, concepto));
        Map<String, Map<Integer, List<RegistroAlumbrado>>> indice = indexarPorMunicipio();
        Map<String, List<IndicadorAnual>> resultado = new LinkedHashMap<>();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            if (nombres != null && !nombres.isEmpty() && !contieneIgnorandoMayusculas(nombres, m.getNombre())) {
                continue;
            }
            resultado.put(m.getNombre(), construirSerieMunicipal(m.getCodigoDane(), m.getNombre(),
                    indice.getOrDefault(m.getCodigoDane(), Collections.emptyMap()),
                    anioInicio, anioFin, concepto, totalesGrupo));
        }
        return resultado;
    }

    private static boolean contieneIgnorandoMayusculas(Collection<String> nombres, String buscado) {
        for (String n : nombres) {
            if (n != null && n.equalsIgnoreCase(buscado)) return true;
        }
        return false;
    }

    /**
     * Calcula el resumen consolidado de cada uno de los 7 municipios en el rango elegido.
     */
    public List<ResumenMunicipio> calcularResumenesMunicipales(int anioInicio, int anioFin, ConceptoAnalisis concepto) {
        Map<String, List<IndicadorAnual>> series = calcularSeriesMunicipales(null, anioInicio, anioFin, concepto);
        List<ResumenMunicipio> lista = new ArrayList<>();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            List<IndicadorAnual> serie = series.get(m.getNombre());
            if (serie == null || serie.isEmpty()) continue;
            lista.add(resumir(m, serie, anioInicio, anioFin));
        }
        return lista;
    }

    private ResumenMunicipio resumir(Municipio m, List<IndicadorAnual> serie, int anioInicio, int anioFin) {
        IndicadorAnual primero = serie.get(0);
        IndicadorAnual ultimo = serie.get(serie.size() - 1);
        Double valIni = primero.getValorReportado();
        Double valFin = ultimo.getValorReportado();
        double total = 0.0;
        int vigenciasValidas = 0;
        double maxVal = Double.NEGATIVE_INFINITY;
        int maxAnio = anioInicio;
        double minVal = Double.POSITIVE_INFINITY;
        int minAnio = anioInicio;
        int anomalias = 0;

        for (IndicadorAnual ind : serie) {
            if (ind.getCantidadRegistros() > 0) {
                total += ind.getValor();
                vigenciasValidas++;
                if (ind.getValor() > maxVal) {
                    maxVal = ind.getValor();
                    maxAnio = ind.getAnio();
                }
                if (ind.getValor() < minVal) {
                    minVal = ind.getValor();
                    minAnio = ind.getAnio();
                }
            }
            anomalias += ind.getCantidadAnomalias();
        }
        if (vigenciasValidas == 0) {
            maxVal = 0.0;
            minVal = 0.0;
        }

        double promedio = vigenciasValidas > 0 ? total / vigenciasValidas : 0.0;
        Double varAcum = variacionEntre(primero, ultimo);
        Double partFin = serie.get(serie.size() - 1).getParticipacionPct();

        return new ResumenMunicipio(
            m, anioInicio, anioFin, valIni, valFin, total, promedio, vigenciasValidas,
            varAcum, partFin, maxVal, maxAnio, minVal, minAnio, anomalias
        );
    }

    /**
     * Total del período por municipio (RF-06: comparar varios municipios en varias vigencias).
     *
     * @param nombres municipios a comparar; null o vacío = todos
     */
    public Map<String, Double> calcularTotalesPeriodoPorMunicipio(Collection<String> nombres, int anioInicio,
                                                                  int anioFin, ConceptoAnalisis concepto) {
        Map<String, Double> mapa = new LinkedHashMap<>();
        for (Map.Entry<String, List<IndicadorAnual>> e
                : calcularSeriesMunicipales(nombres, anioInicio, anioFin, concepto).entrySet()) {
            double total = 0.0;
            for (IndicadorAnual ind : e.getValue()) {
                total += ind.getValor();
            }
            mapa.put(e.getKey(), total);
        }
        return mapa;
    }

    /**
     * Mapa rápido nombreMunicipio -> valor total en un año dado (para barras y mapa territorial).
     * El valor es null cuando el municipio no tiene registros en ese año (faltante, no cero).
     */
    public Map<String, Double> obtenerValoresPorMunicipioEnAnio(int anio, ConceptoAnalisis concepto) {
        Map<String, Map<Integer, List<RegistroAlumbrado>>> indice = indexarPorMunicipio();
        Map<String, Double> mapa = new LinkedHashMap<>();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            List<RegistroAlumbrado> regs = indice.getOrDefault(m.getCodigoDane(), Collections.emptyMap())
                    .getOrDefault(anio, Collections.<RegistroAlumbrado>emptyList());
            mapa.put(m.getNombre(), regs.isEmpty() ? null : Double.valueOf(sumar(regs, concepto)));
        }
        return mapa;
    }

    // ------------------------------------------------------------- calidad (RF-11)

    /**
     * Identifica combinaciones (municipio, año) faltantes y registros con anomalías (RF-11),
     * indicando además qué variables están afectadas.
     */
    public List<HallazgoCalidad> obtenerHallazgos(int anioInicio, int anioFin) {
        List<HallazgoCalidad> hallazgos = new ArrayList<>();
        Map<String, Map<Integer, List<RegistroAlumbrado>>> indice = indexarPorMunicipio();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            Map<Integer, List<RegistroAlumbrado>> porAnio = indice.getOrDefault(m.getCodigoDane(), Collections.emptyMap());
            for (int a = anioInicio; a <= anioFin; a++) {
                if (porAnio.getOrDefault(a, Collections.<RegistroAlumbrado>emptyList()).isEmpty()) {
                    hallazgos.add(HallazgoCalidad.faltante(m, a));
                }
            }
        }
        for (RegistroAlumbrado r : repositorio.obtenerRegistros()) {
            if (r.getAnio() >= anioInicio && r.getAnio() <= anioFin && r.tieneAnomalia()) {
                hallazgos.add(HallazgoCalidad.deRegistro(r));
            }
        }
        return hallazgos;
    }

    /**
     * Versión en texto de {@link #obtenerHallazgos(int, int)}, una línea por hallazgo.
     */
    public List<String> diagnosticarFaltantesYAnomalias(int anioInicio, int anioFin) {
        List<String> lineas = new ArrayList<>();
        for (HallazgoCalidad h : obtenerHallazgos(anioInicio, anioFin)) {
            lineas.add(describirHallazgo(h));
        }
        return lineas;
    }

    public static String describirHallazgo(HallazgoCalidad h) {
        if (h.esFaltante()) {
            return "FALTANTE: " + h.getDescripcion();
        }
        return "ANOMALÍA [" + h.getIdRegistro() + "] " + h.getAnio() + " - " + h.getMunicipio()
                + " (" + h.getEmpresa() + " / " + h.getTipoUsuario() + "): " + h.getDescripcion()
                + " | Variables: " + h.getVariablesAfectadas()
                + " | Consumo=" + Formateador.kwh(h.getConsumoKwh())
                + ", Fact.Total=" + Formateador.moneda(h.getFacturacionTotal());
    }

    // ------------------------------------------------------------- reportes (RF-10)

    /** Reúne en un solo objeto todo lo que necesita un reporte del período seleccionado. */
    public DatosReporte prepararDatosReporte(int anioInicio, int anioFin, ConceptoAnalisis concepto) {
        List<FuenteInformacion> fuentes = repositorio.obtenerFuentes();
        Map<String, List<IndicadorAnual>> series = calcularSeriesMunicipales(null, anioInicio, anioFin, concepto);
        List<ResumenMunicipio> resumenes = new ArrayList<>();
        for (Municipio m : repositorio.obtenerMunicipios()) {
            List<IndicadorAnual> serie = series.get(m.getNombre());
            if (serie != null && !serie.isEmpty()) {
                resumenes.add(resumir(m, serie, anioInicio, anioFin));
            }
        }
        return new DatosReporte(concepto, anioInicio, anioFin, resumenes,
                calcularSerieGrupo(anioInicio, anioFin, concepto), series,
                obtenerHallazgos(anioInicio, anioFin), fuentes.isEmpty() ? null : fuentes.get(0));
    }

    // ------------------------------------------------------------- formato (se conserva por compatibilidad)

    /** Equivale a {@link Formateador#valor(double, ConceptoAnalisis)}. */
    public static String formatearValor(double valor, ConceptoAnalisis concepto) {
        return Formateador.valor(valor, concepto);
    }

    /** Equivale a {@link Formateador#porcentaje(Double)}. */
    public static String formatearPorcentaje(Double pct) {
        return Formateador.porcentaje(pct);
    }
}
