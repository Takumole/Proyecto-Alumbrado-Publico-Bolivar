package modelo;

/**
 * Consolidado de indicadores de un municipio en un intervalo de vigencias.
 */
public class ResumenMunicipio {
    private final Municipio municipio;
    private final int anioInicio;
    private final int anioFin;
    private final double valorInicio;
    private final double valorFin;
    private final double totalPeriodo;
    private final double promedioAnual;
    private final int vigenciasValidas;
    private final Double variacionAcumuladaPct;
    private final Double participacionFinPct;
    private final double valorMaximo;
    private final int anioMaximo;
    private final double valorMinimo;
    private final int anioMinimo;
    private final int registrosConAnomalia;

    public ResumenMunicipio(Municipio municipio, int anioInicio, int anioFin,
                            double valorInicio, double valorFin, double totalPeriodo,
                            double promedioAnual, int vigenciasValidas,
                            Double variacionAcumuladaPct, Double participacionFinPct,
                            double valorMaximo, int anioMaximo,
                            double valorMinimo, int anioMinimo, int registrosConAnomalia) {
        this.municipio = municipio;
        this.anioInicio = anioInicio;
        this.anioFin = anioFin;
        this.valorInicio = valorInicio;
        this.valorFin = valorFin;
        this.totalPeriodo = totalPeriodo;
        this.promedioAnual = promedioAnual;
        this.vigenciasValidas = vigenciasValidas;
        this.variacionAcumuladaPct = variacionAcumuladaPct;
        this.participacionFinPct = participacionFinPct;
        this.valorMaximo = valorMaximo;
        this.anioMaximo = anioMaximo;
        this.valorMinimo = valorMinimo;
        this.anioMinimo = anioMinimo;
        this.registrosConAnomalia = registrosConAnomalia;
    }

    public Municipio getMunicipio() { return municipio; }
    public int getAnioInicio() { return anioInicio; }
    public int getAnioFin() { return anioFin; }
    public double getValorInicio() { return valorInicio; }
    public double getValorFin() { return valorFin; }
    public double getTotalPeriodo() { return totalPeriodo; }
    public double getPromedioAnual() { return promedioAnual; }
    public int getVigenciasValidas() { return vigenciasValidas; }
    public Double getVariacionAcumuladaPct() { return variacionAcumuladaPct; }
    public Double getParticipacionFinPct() { return participacionFinPct; }
    public double getValorMaximo() { return valorMaximo; }
    public int getAnioMaximo() { return anioMaximo; }
    public double getValorMinimo() { return valorMinimo; }
    public int getAnioMinimo() { return anioMinimo; }
    public int getRegistrosConAnomalia() { return registrosConAnomalia; }
}
