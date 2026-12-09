package vista;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.util.function.IntPredicate;

/**
 * JTable con el estilo del sistema: filas alternas, resaltado de filas con
 * observaciones de calidad, ordenamiento por columnas, tooltips con el texto
 * completo de la celda y renderizadores numéricos por columna.
 * <p>
 * Las columnas se ajustan solas al contenido; si no caben en el ancho disponible,
 * aparece la barra de desplazamiento horizontal en lugar de cortar los valores.
 */
public class TablaDatos extends JTable {
    private static final long serialVersionUID = 1L;
    private static final int ANCHO_MAXIMO_COLUMNA = 340;
    private IntPredicate filaResaltada;
    private int[] anchosMinimos = new int[0];
    private boolean ajustePendiente;

    public TablaDatos(ModeloTablaSoloLectura modelo) {
        super(modelo);
        setAutoCreateRowSorter(true);
        setRowHeight(24);
        setFont(EstiloVisual.FUENTE_NORMAL);
        setShowVerticalLines(false);
        setGridColor(EstiloVisual.BORDE);
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setSelectionBackground(EstiloVisual.AMBAR_CLARO);
        setSelectionForeground(EstiloVisual.TEXTO);
        JTableHeader h = getTableHeader();
        h.setFont(EstiloVisual.FUENTE_NEGRITA);
        h.setReorderingAllowed(false);
        modelo.addTableModelListener(e -> programarAjusteAnchos());
    }

    private void programarAjusteAnchos() {
        if (ajustePendiente) return;
        ajustePendiente = true;
        SwingUtilities.invokeLater(() -> {
            ajustePendiente = false;
            ajustarAnchosAlContenido();
        });
    }

    /** Calcula el ancho de cada columna según su encabezado y su contenido (hasta 500 filas). */
    public void ajustarAnchosAlContenido() {
        int filas = Math.min(getRowCount(), 500);
        for (int c = 0; c < getColumnCount(); c++) {
            TableColumn col = getColumnModel().getColumn(c);
            Component enc = getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(this, col.getHeaderValue(), false, false, -1, c);
            int ancho = enc.getPreferredSize().width;
            for (int f = 0; f < filas; f++) {
                Component celda = prepareRenderer(getCellRenderer(f, c), f, c);
                ancho = Math.max(ancho, celda.getPreferredSize().width);
            }
            int minimo = c < anchosMinimos.length ? anchosMinimos[c] : 0;
            col.setPreferredWidth(Math.max(minimo, Math.min(ANCHO_MAXIMO_COLUMNA, ancho + 16)));
        }
        revalidate();
    }

    /** Ocupa todo el ancho si las columnas caben; si no, deja que aparezca el desplazamiento horizontal. */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        Container padre = getParent();
        if (padre instanceof JViewport) {
            return getPreferredSize().width < padre.getWidth();
        }
        return super.getScrollableTracksViewportWidth();
    }

    /** Define qué filas (índice del modelo) se pintan con fondo de alerta. */
    public void setResaltador(IntPredicate filaModeloResaltada) {
        this.filaResaltada = filaModeloResaltada;
        repaint();
    }

    /** Asigna un formato numérico a una columna y devuelve el renderizador para poder cambiarlo luego. */
    public RenderizadorNumerico usarFormato(int columna, RenderizadorNumerico.Formato formato) {
        RenderizadorNumerico r = new RenderizadorNumerico(formato);
        getColumnModel().getColumn(columna).setCellRenderer(r);
        return r;
    }

    /** Fija anchos mínimos de columna (en píxeles); 0 deja solo el ajuste automático. */
    public void setAnchos(int... anchos) {
        this.anchosMinimos = anchos.clone();
        ajustarAnchosAlContenido();
    }

    /** Índice en el modelo de la fila seleccionada (considera el ordenamiento); -1 si no hay selección. */
    public int getFilaModeloSeleccionada() {
        int vista = getSelectedRow();
        return vista < 0 ? -1 : convertRowIndexToModel(vista);
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int fila, int columna) {
        Component c = super.prepareRenderer(renderer, fila, columna);
        if (!isRowSelected(fila)) {
            int filaModelo = convertRowIndexToModel(fila);
            if (filaResaltada != null && filaResaltada.test(filaModelo)) {
                c.setBackground(EstiloVisual.FONDO_ALERTA);
            } else {
                c.setBackground(fila % 2 == 0 ? getBackground() : EstiloVisual.FONDO_FILA_ALTERNA);
            }
        }
        if (c instanceof JComponent) {
            ((JComponent) c).setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 6));
        }
        return c;
    }

    /** Tooltip con el contenido completo de la celda (útil cuando el texto se corta). */
    @Override
    public String getToolTipText(MouseEvent e) {
        int fila = rowAtPoint(e.getPoint());
        int col = columnAtPoint(e.getPoint());
        if (fila < 0 || col < 0) return null;
        Component c = prepareRenderer(getCellRenderer(fila, col), fila, col);
        if (c instanceof javax.swing.JLabel) {
            String texto = ((javax.swing.JLabel) c).getText();
            return texto == null || texto.isEmpty() ? null : texto;
        }
        Object v = getValueAt(fila, col);
        return v == null ? null : v.toString();
    }
}
