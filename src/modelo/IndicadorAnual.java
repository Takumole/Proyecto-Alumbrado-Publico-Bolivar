package modelo;

/**
 * Representa los indicadores calculados por el sistema para un municipio (o grupo)
 * en una vigencia anual específica (TipoDato.CALCULADO).
 * <p>
 * Un indicador está <b>completo</b> cuando todos los datos que lo forman existen en la fuente.
 * Un indicador incompleto (vigencia sin registros) no es un cero: se muestra como «Sin dato»
 * y no se usa como base ni como valor final de una variación.
 */
public class IndicadorAnual {
    private final String codigoMunicipio;
    private final String municipio;
    private final int anio;
    private final double valor;
    private final Double variacionAnualPct;
    private final Double participacionPct;
    private final int cantidadRegistros;
    private final int cantidadAnomalias;
    private final String notaCalculo;
    private final boolean completo;
    private final TipoDato tipoDato = TipoDato.CALCULADO;

    /** Indicador municipal: está completo si la vigencia tiene al menos un registro. */
    public IndicadorAnual(String codigoMunicipio, String municipio, int anio, double valor,
                          Double variacionAnualPct, Double participacionPct,
                          int cantidadRegistros, int cantidadAnomalias, String notaCalculo) {
        this(codigoMunicipio, municipio, anio, valor, variacionAnualPct, participacionPct,
                cantidadRegistros, cantidadAnomalias, notaCalculo, cantidadRegistros > 0);
    }

    /** Indicador con completitud explícita (la serie del grupo exige datos de todos los municipios). */
    public IndicadorAnual(String codigoMunicipio, String municipio, int anio, double valor,
                          Double variacionAnualPct, Double participacionPct,
                          int cantidadRegistros, int cantidadAnomalias, String notaCalculo,
                          boolean completo) {
        this.codigoMunicipio = codigoMunicipio;
        this.municipio = municipio;
        this.anio = anio;
        this.valor = valor;
        this.variacionAnualPct = variacionAnualPct;
        this.participacionPct = participacionPct;
        this.cantidadRegistros = cantidadRegistros;
        this.cantidadAnomalias = cantidadAnomalias;
        this.notaCalculo = notaCalculo;
        this.completo = completo;
    }

    /** Valor para mostrar: null cuando la vigencia no tiene registros (faltante, no cero). */
    public Double getValorReportado() {
        return cantidadRegistros > 0 ? Double.valueOf(valor) : null;
    }

    public String getCodigoMunicipio() { return codigoMunicipio; }
    public String getMunicipio() { return municipio; }
    public int getAnio() { return anio; }
    public double getValor() { return valor; }
    public Double getVariacionAnualPct() { return variacionAnualPct; }
    public Double getParticipacionPct() { return participacionPct; }
    public int getCantidadRegistros() { return cantidadRegistros; }
    public int getCantidadAnomalias() { return cantidadAnomalias; }
    public String getNotaCalculo() { return notaCalculo; }
    public boolean isCompleto() { return completo; }
    public TipoDato getTipoDato() { return tipoDato; }
}
