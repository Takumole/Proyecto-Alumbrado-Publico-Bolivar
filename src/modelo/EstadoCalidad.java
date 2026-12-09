package modelo;

import java.util.ArrayList;
import java.util.List;

/**
 * Clasificación de calidad de un registro observado del SUI.
 * Diferencia explícitamente entre dato válido, valor igual a cero,
 * registro con tipo de usuario SIN DATO y refacturaciones negativas.
 */
public enum EstadoCalidad {
    VALIDO("Válido"),
    SIN_DATO_TIPO_USUARIO("Sin dato en tipo de usuario"),
    VALOR_NEGATIVO_REFACTURACION("Valor negativo (refacturación/ajuste)"),
    CERO_REPORTADO("Valor cero reportado"),
    FACTURACION_CERO_CON_CONSUMO("Facturación cero con consumo positivo"),
    CONSUMO_CERO_CON_FACTURACION("Consumo cero con facturación positiva"),
    MULTIPLES_OBSERVACIONES("Múltiples observaciones de calidad");

    /** Valor del campo tipo_usuario que el SUI usa cuando no reporta el dato. */
    public static final String TIPO_USUARIO_SIN_DATO = "SIN DATO";

    private final String descripcion;

    EstadoCalidad(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public static EstadoCalidad desdeCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty() || "VALIDO".equalsIgnoreCase(codigo.trim())) {
            return VALIDO;
        }
        String c = codigo.trim().toUpperCase();
        if (c.contains(";")) {
            return MULTIPLES_OBSERVACIONES;
        }
        for (EstadoCalidad estado : values()) {
            if (estado.name().equals(c)) {
                return estado;
            }
        }
        return MULTIPLES_OBSERVACIONES;
    }

    /**
     * Calcula el código de calidad de un registro a partir de sus valores, con la misma
     * regla aplicada a los 110 registros originales del SUI. Se usa para registros
     * nuevos, corregidos o importados (RF-09), de modo que nadie tenga que escribir
     * el código a mano.
     *
     * @return código listo para guardar en la columna estado_calidad
     *         (por ejemplo "VALIDO" o "SIN_DATO_TIPO_USUARIO;VALOR_NEGATIVO_REFACTURACION").
     */
    public static String clasificar(String tipoUsuario, double consumoKwh, double facturacionTotal) {
        List<String> codigos = new ArrayList<>();
        boolean sinDato = tipoUsuario == null
                || tipoUsuario.trim().isEmpty()
                || TIPO_USUARIO_SIN_DATO.equalsIgnoreCase(tipoUsuario.trim());
        if (sinDato) {
            codigos.add(SIN_DATO_TIPO_USUARIO.name());
        }
        if (facturacionTotal < 0.0) {
            codigos.add(VALOR_NEGATIVO_REFACTURACION.name());
        } else if (!sinDato) {
            if (facturacionTotal == 0.0 && consumoKwh > 0.0) {
                codigos.add(FACTURACION_CERO_CON_CONSUMO.name());
            } else if (consumoKwh == 0.0 && facturacionTotal > 0.0) {
                codigos.add(CONSUMO_CERO_CON_FACTURACION.name());
            } else if (consumoKwh == 0.0 && facturacionTotal == 0.0) {
                codigos.add(CERO_REPORTADO.name());
            }
        }
        return codigos.isEmpty() ? VALIDO.name() : String.join(";", codigos);
    }
}
