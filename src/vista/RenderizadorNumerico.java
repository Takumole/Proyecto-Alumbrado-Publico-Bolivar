package vista;

import modelo.ConceptoAnalisis;
import servicio.Formateador;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;

/**
 * Muestra números guardados como Double con el formato del sistema
 * ($ 1.234.567, 1.234.567 kWh, +12,50 %), alineados a la derecha y en rojo si son negativos.
 * El valor real sigue siendo numérico, así que la columna se ordena correctamente.
 */
public class RenderizadorNumerico extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;

    /** Forma de presentar el número. */
    public enum Formato { MONEDA, KWH, PORCENTAJE, PARTICIPACION, ENTERO }

    private Formato formato;

    public RenderizadorNumerico(Formato formato) {
        this.formato = formato;
        setHorizontalAlignment(SwingConstants.RIGHT);
    }

    public void setFormato(Formato formato) {
        this.formato = formato;
    }

    /** Formato de valor (moneda o kWh) según el concepto seleccionado. */
    public static Formato segunConcepto(ConceptoAnalisis concepto) {
        return concepto != null && concepto.isMonetario() ? Formato.MONEDA : Formato.KWH;
    }

    @Override
    public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                                                   boolean foco, int fila, int columna) {
        Component c = super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
        if (!seleccionada && valor instanceof Number && ((Number) valor).doubleValue() < 0) {
            c.setForeground(EstiloVisual.ROJO_TEXTO);
        } else if (!seleccionada) {
            c.setForeground(EstiloVisual.TEXTO);
        }
        return c;
    }

    @Override
    protected void setValue(Object valor) {
        setText(formatear(valor, formato));
    }

    public static String formatear(Object valor, Formato formato) {
        if (valor == null) {
            // Un valor faltante no es un cero: «Sin dato»; un porcentaje no calculable: «N/D».
            return formato == Formato.MONEDA || formato == Formato.KWH
                    ? Formateador.SIN_DATO : Formateador.NO_DISPONIBLE;
        }
        if (!(valor instanceof Number)) {
            return valor.toString();
        }
        double v = ((Number) valor).doubleValue();
        switch (formato) {
            case MONEDA: return Formateador.moneda(v);
            case KWH: return Formateador.kwh(v);
            case PORCENTAJE: return Formateador.porcentaje(v);
            case PARTICIPACION: return Formateador.participacion(v);
            case ENTERO:
            default: return Formateador.entero(v);
        }
    }
}
