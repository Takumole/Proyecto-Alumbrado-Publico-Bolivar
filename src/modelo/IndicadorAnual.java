package modelo;

/**
 * Representa los indicadores calculados por el sistema para un municipio (o grupo)
 * en una vigencia anual específica (TipoDato.CALCULADO).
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
    private final TipoDato tipoDato = TipoDato.CALCULADO;

    public IndicadorAnual(String codigoMunicipio, String municipio, int anio, double valor,
                          Double variacionAnualPct, Double participacionPct,
                          int cantidadRegistros, int cantidadAnomalias, String notaCalculo) {
        this.codigoMunicipio = codigoMunicipio;
        this.municipio = municipio;
        this.anio = anio;
        this.valor = valor;
        this.variacionAnualPct = variacionAnualPct;
        this.participacionPct = participacionPct;
        this.cantidadRegistros = cantidadRegistros;
        this.cantidadAnomalias = cantidadAnomalias;
        this.notaCalculo = notaCalculo;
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
    public TipoDato getTipoDato() { return tipoDato; }
}
