package modelo;

/**
 * Registro histórico detallado de consumo y facturación de energía para
 * alumbrado público por municipio, vigencia, empresa prestadora y tipo de usuario.
 */
public class RegistroAlumbrado {
    private final String idRegistro;
    private final String codigoMunicipio;
    private final String municipio;
    private final String departamento;
    private final int anio;
    private final String codigoEmpresa;
    private final String empresa;
    private final String tipoUsuario;
    private final String estrato;
    private final double suscriptores;
    private final double consumoKwh;
    private final double facturacionConsumo;
    private final double facturacionTotal;
    private final String unidadConsumo;
    private final String unidadMoneda;
    private final String estadoCalidadTexto;
    private final EstadoCalidad estadoCalidad;
    private final TipoDato tipoDato;
    private final String idFuente;
    private final int filaOrigen;

    public RegistroAlumbrado(String idRegistro, String codigoMunicipio, String municipio,
                             String departamento, int anio, String codigoEmpresa, String empresa,
                             String tipoUsuario, String estrato, double suscriptores,
                             double consumoKwh, double facturacionConsumo, double facturacionTotal,
                             String unidadConsumo, String unidadMoneda, String estadoCalidadTexto,
                             TipoDato tipoDato, String idFuente, int filaOrigen) {
        this.idRegistro = idRegistro;
        this.codigoMunicipio = codigoMunicipio;
        this.municipio = municipio;
        this.departamento = departamento;
        this.anio = anio;
        this.codigoEmpresa = codigoEmpresa;
        this.empresa = empresa;
        this.tipoUsuario = tipoUsuario;
        this.estrato = estrato;
        this.suscriptores = suscriptores;
        this.consumoKwh = consumoKwh;
        this.facturacionConsumo = facturacionConsumo;
        this.facturacionTotal = facturacionTotal;
        this.unidadConsumo = unidadConsumo;
        this.unidadMoneda = unidadMoneda;
        this.estadoCalidadTexto = estadoCalidadTexto;
        this.estadoCalidad = EstadoCalidad.desdeCodigo(estadoCalidadTexto);
        this.tipoDato = tipoDato;
        this.idFuente = idFuente;
        this.filaOrigen = filaOrigen;
    }

    public double getValorPorConcepto(ConceptoAnalisis concepto) {
        switch (concepto) {
            case FACTURACION_CONSUMO: return facturacionConsumo;
            case CONSUMO_KWH: return consumoKwh;
            case FACTURACION_TOTAL:
            default: return facturacionTotal;
        }
    }

    public boolean tieneAnomalia() {
        return estadoCalidad != EstadoCalidad.VALIDO;
    }

    public String getIdRegistro() { return idRegistro; }
    public String getCodigoMunicipio() { return codigoMunicipio; }
    public String getMunicipio() { return municipio; }
    public String getDepartamento() { return departamento; }
    public int getAnio() { return anio; }
    public String getCodigoEmpresa() { return codigoEmpresa; }
    public String getEmpresa() { return empresa; }
    public String getTipoUsuario() { return tipoUsuario; }
    public String getEstrato() { return estrato; }
    public double getSuscriptores() { return suscriptores; }
    public double getConsumoKwh() { return consumoKwh; }
    public double getFacturacionConsumo() { return facturacionConsumo; }
    public double getFacturacionTotal() { return facturacionTotal; }
    public String getUnidadConsumo() { return unidadConsumo; }
    public String getUnidadMoneda() { return unidadMoneda; }
    public String getEstadoCalidadTexto() { return estadoCalidadTexto; }
    public EstadoCalidad getEstadoCalidad() { return estadoCalidad; }
    public TipoDato getTipoDato() { return tipoDato; }
    public String getIdFuente() { return idFuente; }
    public int getFilaOrigen() { return filaOrigen; }
}
