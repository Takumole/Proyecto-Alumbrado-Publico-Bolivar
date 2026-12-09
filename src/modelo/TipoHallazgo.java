package modelo;

/**
 * Tipos de hallazgo que reporta el diagnóstico de calidad (RF-11).
 */
public enum TipoHallazgo {
    /** Combinación municipio-vigencia sin ningún registro en la fuente. */
    FALTANTE("Faltante"),
    /** Registro presente pero con observaciones de calidad (cero, negativo, SIN DATO...). */
    ANOMALIA("Anomalía");

    private final String etiqueta;

    TipoHallazgo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
