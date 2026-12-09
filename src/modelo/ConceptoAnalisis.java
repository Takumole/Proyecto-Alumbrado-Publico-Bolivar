package modelo;

/**
 * Variables disponibles en el cubo O3 del SUI para el análisis del componente
 * energético del alumbrado público.
 */
public enum ConceptoAnalisis {
    FACTURACION_TOTAL("Facturación total ($)", "COP", true),
    FACTURACION_CONSUMO("Facturación por consumo ($)", "COP", true),
    CONSUMO_KWH("Consumo total (kWh)", "kWh", false);

    private final String etiqueta;
    private final String unidad;
    private final boolean monetario;

    ConceptoAnalisis(String etiqueta, String unidad, boolean monetario) {
        this.etiqueta = etiqueta;
        this.unidad = unidad;
        this.monetario = monetario;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getUnidad() {
        return unidad;
    }

    public boolean isMonetario() {
        return monetario;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
