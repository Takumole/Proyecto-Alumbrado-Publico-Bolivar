package modelo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Paquete inmutable con todo lo que necesita un reporte (RF-10): filtros aplicados,
 * resumen por municipio, serie anual del grupo, series municipales, hallazgos de
 * calidad y fuente oficial. Lo arma {@code ServicioAnalisis} y lo consume
 * {@code ExportadorReportes}, así el exportador no recalcula nada.
 */
public final class DatosReporte {
    private final ConceptoAnalisis concepto;
    private final int anioInicio;
    private final int anioFin;
    private final List<ResumenMunicipio> resumenes;
    private final List<IndicadorAnual> serieGrupo;
    private final Map<String, List<IndicadorAnual>> seriesMunicipales;
    private final List<HallazgoCalidad> hallazgos;
    private final FuenteInformacion fuente;
    private final LocalDateTime fechaGeneracion;

    public DatosReporte(ConceptoAnalisis concepto, int anioInicio, int anioFin,
                        List<ResumenMunicipio> resumenes, List<IndicadorAnual> serieGrupo,
                        Map<String, List<IndicadorAnual>> seriesMunicipales,
                        List<HallazgoCalidad> hallazgos, FuenteInformacion fuente) {
        if (concepto == null) {
            throw new IllegalArgumentException("El concepto del reporte es obligatorio.");
        }
        if (anioInicio > anioFin) {
            throw new IllegalArgumentException("El año inicial no puede ser mayor que el final.");
        }
        this.concepto = concepto;
        this.anioInicio = anioInicio;
        this.anioFin = anioFin;
        this.resumenes = copiar(resumenes);
        this.serieGrupo = copiar(serieGrupo);
        Map<String, List<IndicadorAnual>> copia = new LinkedHashMap<>();
        if (seriesMunicipales != null) {
            for (Map.Entry<String, List<IndicadorAnual>> e : seriesMunicipales.entrySet()) {
                copia.put(e.getKey(), copiar(e.getValue()));
            }
        }
        this.seriesMunicipales = Collections.unmodifiableMap(copia);
        this.hallazgos = copiar(hallazgos);
        this.fuente = fuente;
        this.fechaGeneracion = LocalDateTime.now();
    }

    private static <T> List<T> copiar(List<T> origen) {
        return origen == null ? Collections.<T>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(origen));
    }

    /** Suma del total del período de todos los municipios incluidos. */
    public double getTotalGrupo() {
        double total = 0.0;
        for (ResumenMunicipio r : resumenes) {
            total += r.getTotalPeriodo();
        }
        return total;
    }

    public int contarAnomalias() {
        int n = 0;
        for (HallazgoCalidad h : hallazgos) {
            if (!h.esFaltante()) n++;
        }
        return n;
    }

    public int contarFaltantes() {
        return hallazgos.size() - contarAnomalias();
    }

    public ConceptoAnalisis getConcepto() { return concepto; }
    public int getAnioInicio() { return anioInicio; }
    public int getAnioFin() { return anioFin; }
    public List<ResumenMunicipio> getResumenes() { return resumenes; }
    public List<IndicadorAnual> getSerieGrupo() { return serieGrupo; }
    public Map<String, List<IndicadorAnual>> getSeriesMunicipales() { return seriesMunicipales; }
    public List<HallazgoCalidad> getHallazgos() { return hallazgos; }
    public FuenteInformacion getFuente() { return fuente; }
    public LocalDateTime getFechaGeneracion() { return fechaGeneracion; }
}
