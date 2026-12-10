package servicio;

import modelo.ConceptoAnalisis;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formato único de números del sistema, independiente del idioma configurado en Windows.
 * <ul>
 *   <li>Pantalla, Excel y PDF: convención colombiana ($ 1.234.567 · 12,50 %).</li>
 *   <li>CSV: punto decimal y sin separador de miles (legible por cualquier programa).</li>
 * </ul>
 * Clase utilitaria: no se instancia.
 */
public final class Formateador {
    /** Configuración regional usada en la interfaz: español de Colombia. */
    public static final Locale LOCALE_CO = Locale.forLanguageTag("es-CO");
    /** Texto mostrado cuando un indicador no se puede calcular. */
    public static final String NO_DISPONIBLE = "N/D";
    /** Texto mostrado cuando una vigencia no tiene registros en la fuente (faltante, no cero). */
    public static final String SIN_DATO = "Sin dato";

    private Formateador() {
    }

    /** Símbolos fijos: punto para miles y coma para decimales (no dependen del JDK ni de Windows). */
    private static DecimalFormat crearFormato(String patron) {
        DecimalFormatSymbols s = new DecimalFormatSymbols(LOCALE_CO);
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        s.setMinusSign('-');
        DecimalFormat df = new DecimalFormat(patron, s);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df;
    }

    /** 1234567.4 → "1.234.567". */
    public static String entero(double valor) {
        return crearFormato("#,##0").format(valor);
    }

    /** 1234567.4 → "$ 1.234.567"; negativos como "-$ 1.032.440.580". */
    public static String moneda(double valor) {
        return (valor < 0 ? "-$ " : "$ ") + entero(Math.abs(valor));
    }

    /** 369489515 → "369.489.515 kWh". */
    public static String kwh(double valor) {
        return entero(valor) + " kWh";
    }

    /** Formatea según la unidad del concepto analizado. */
    public static String valor(double valor, ConceptoAnalisis concepto) {
        return concepto != null && concepto.isMonetario() ? moneda(valor) : kwh(valor);
    }

    /** Igual que {@link #valor(double, ConceptoAnalisis)}, pero null (faltante) → "Sin dato". */
    public static String valor(Double valor, ConceptoAnalisis concepto) {
        return valor == null ? SIN_DATO : valor(valor.doubleValue(), concepto);
    }

    /** Porcentaje con signo: 95.567 → "+95,57 %"; null → "N/D". */
    public static String porcentaje(Double pct) {
        if (pct == null) return NO_DISPONIBLE;
        double redondeado = Math.round(pct * 100.0) / 100.0 + 0.0; // + 0.0 convierte -0.0 en 0.0
        return (redondeado >= 0 ? "+" : "") + crearFormato("#,##0.00").format(redondeado) + " %";
    }

    /** Porcentaje corto para etiquetas de gráficos: 6.634 → "+6,6%"; null → "N/D". */
    public static String porcentajeCorto(Double pct) {
        if (pct == null) return NO_DISPONIBLE;
        double redondeado = Math.round(pct * 10.0) / 10.0 + 0.0;
        return (redondeado >= 0 ? "+" : "") + crearFormato("#,##0.#").format(redondeado) + "%";
    }

    /** Porcentaje sin signo (participaciones): 90.32 → "90,32 %"; null → "N/D". */
    public static String participacion(Double pct) {
        if (pct == null) return NO_DISPONIBLE;
        return crearFormato("#,##0.00").format(pct) + " %";
    }

    /** Forma corta para ejes y etiquetas de gráficos: 9.6e9 → "$9,6 MM", 3.5e6 → "3,5 M". */
    public static String abreviar(double valor, boolean moneda) {
        String signo = valor < 0 ? "-" : "";
        String pref = signo + (moneda ? "$" : "");
        double abs = Math.abs(valor);
        DecimalFormat uno = crearFormato("#,##0.#");
        if (abs >= 1_000_000_000.0) return pref + uno.format(abs / 1_000_000_000.0) + " MM";
        if (abs >= 1_000_000.0) return pref + uno.format(abs / 1_000_000.0) + " M";
        if (abs >= 1_000.0) return pref + crearFormato("#,##0").format(abs / 1_000.0) + " K";
        return pref + crearFormato("#,##0").format(abs);
    }

    /** Número para CSV: punto decimal, 2 decimales, sin miles (ej. "179367791364.00"). */
    public static String csvDecimal(double valor) {
        return String.format(Locale.ROOT, "%.2f", valor);
    }

    /** Número para CSV; null (faltante) → "SIN_DATO", nunca 0. */
    public static String csvDecimal(Double valor) {
        return valor == null ? "SIN_DATO" : csvDecimal(valor.doubleValue());
    }

    /** Porcentaje para CSV (sin símbolo); null → "N/D". */
    public static String csvPorcentaje(Double pct) {
        return pct == null ? NO_DISPONIBLE : String.format(Locale.ROOT, "%.4f", pct);
    }
}
