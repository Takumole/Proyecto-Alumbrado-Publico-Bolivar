package modelo;

import java.util.Objects;

/**
 * Entidad Municipio con codificación oficial DIVIPOLA del DANE y coordenadas
 * geográficas aproximadas de la cabecera municipal.
 */
public class Municipio {
    private final String codigoDane;
    private final String nombre;
    private final String departamento;
    private final String subregion;
    private final double latitud;
    private final double longitud;

    public Municipio(String codigoDane, String nombre, String departamento,
                     String subregion, double latitud, double longitud) {
        this.codigoDane = codigoDane;
        this.nombre = nombre;
        this.departamento = departamento;
        this.subregion = subregion;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getCodigoDane() { return codigoDane; }
    public String getNombre() { return nombre; }
    public String getDepartamento() { return departamento; }
    public String getSubregion() { return subregion; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }

    @Override
    public String toString() {
        return nombre + " (" + codigoDane + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Municipio)) return false;
        Municipio that = (Municipio) o;
        return Objects.equals(codigoDane, that.codigoDane);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoDane);
    }
}
