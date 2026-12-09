package modelo;

/**
 * Metadatos de trazabilidad de la fuente oficial consultada (RF-12).
 */
public class FuenteInformacion {
    private final String idFuente;
    private final String nombreFuente;
    private final String entidad;
    private final String url;
    private final String reporteVista;
    private final String fechaConsulta;
    private final String periodo;
    private final String observaciones;

    public FuenteInformacion(String idFuente, String nombreFuente, String entidad,
                             String url, String reporteVista, String fechaConsulta,
                             String periodo, String observaciones) {
        this.idFuente = idFuente;
        this.nombreFuente = nombreFuente;
        this.entidad = entidad;
        this.url = url;
        this.reporteVista = reporteVista;
        this.fechaConsulta = fechaConsulta;
        this.periodo = periodo;
        this.observaciones = observaciones;
    }

    public String getIdFuente() { return idFuente; }
    public String getNombreFuente() { return nombreFuente; }
    public String getEntidad() { return entidad; }
    public String getUrl() { return url; }
    public String getReporteVista() { return reporteVista; }
    public String getFechaConsulta() { return fechaConsulta; }
    public String getPeriodo() { return periodo; }
    public String getObservaciones() { return observaciones; }
}
