package modelo;

import java.util.ArrayList;
import java.util.List;

/**
 * Resultado del diagnóstico de calidad (RF-11): indica qué municipio, qué vigencia
 * y qué variables presentan información incompleta, nula o atípica.
 * Es un objeto inmutable; se construye con los métodos de fábrica.
 */
public final class HallazgoCalidad {
    private final TipoHallazgo tipo;
    private final String codigoMunicipio;
    private final String municipio;
    private final int anio;
    private final String idRegistro;
    private final String empresa;
    private final String tipoUsuario;
    private final String variablesAfectadas;
    private final String descripcion;
    private final Double consumoKwh;
    private final Double facturacionTotal;

    private HallazgoCalidad(TipoHallazgo tipo, String codigoMunicipio, String municipio, int anio,
                            String idRegistro, String empresa, String tipoUsuario,
                            String variablesAfectadas, String descripcion,
                            Double consumoKwh, Double facturacionTotal) {
        this.tipo = tipo;
        this.codigoMunicipio = codigoMunicipio;
        this.municipio = municipio;
        this.anio = anio;
        this.idRegistro = idRegistro;
        this.empresa = empresa;
        this.tipoUsuario = tipoUsuario;
        this.variablesAfectadas = variablesAfectadas;
        this.descripcion = descripcion;
        this.consumoKwh = consumoKwh;
        this.facturacionTotal = facturacionTotal;
    }

    /** Hallazgo de una vigencia sin registros para un municipio. */
    public static HallazgoCalidad faltante(Municipio m, int anio) {
        return new HallazgoCalidad(TipoHallazgo.FALTANTE, m.getCodigoDane(), m.getNombre(), anio,
                null, null, null, "todas (sin registro)",
                m.getNombre() + " no tiene registros en " + anio, null, null);
    }

    /** Hallazgo construido a partir de un registro con observaciones de calidad. */
    public static HallazgoCalidad deRegistro(RegistroAlumbrado r) {
        return new HallazgoCalidad(TipoHallazgo.ANOMALIA, r.getCodigoMunicipio(), r.getMunicipio(),
                r.getAnio(), r.getIdRegistro(), r.getEmpresa(), r.getTipoUsuario(),
                detectarVariables(r), r.getEstadoCalidad().getDescripcion(),
                r.getConsumoKwh(), r.getFacturacionTotal());
    }

    /** Determina qué columnas del registro explican la observación de calidad. */
    private static String detectarVariables(RegistroAlumbrado r) {
        List<String> vars = new ArrayList<>();
        String tu = r.getTipoUsuario();
        if (tu == null || tu.trim().isEmpty() || EstadoCalidad.TIPO_USUARIO_SIN_DATO.equalsIgnoreCase(tu.trim())) {
            vars.add("tipo_usuario");
        }
        if (r.getConsumoKwh() <= 0.0) {
            vars.add("consumo_kwh");
        }
        if (r.getFacturacionTotal() <= 0.0) {
            vars.add("fact_total");
        }
        return vars.isEmpty() ? "estado_calidad" : String.join(", ", vars);
    }

    public TipoHallazgo getTipo() { return tipo; }
    public String getCodigoMunicipio() { return codigoMunicipio; }
    public String getMunicipio() { return municipio; }
    public int getAnio() { return anio; }
    public String getIdRegistro() { return idRegistro; }
    public String getEmpresa() { return empresa; }
    public String getTipoUsuario() { return tipoUsuario; }
    public String getVariablesAfectadas() { return variablesAfectadas; }
    public String getDescripcion() { return descripcion; }
    public Double getConsumoKwh() { return consumoKwh; }
    public Double getFacturacionTotal() { return facturacionTotal; }

    public boolean esFaltante() {
        return tipo == TipoHallazgo.FALTANTE;
    }

    @Override
    public String toString() {
        return tipo.getEtiqueta() + " " + municipio + " " + anio + ": " + descripcion;
    }
}
