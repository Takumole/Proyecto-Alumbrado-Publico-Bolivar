package vista;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Base de los gráficos Java2D del sistema (plantilla): dibuja el título, el mensaje
 * "sin datos", calcula escalas "redondas" para los ejes y administra las zonas
 * interactivas que muestran tooltips y resaltan el elemento bajo el mouse.
 * Cada subclase solo implementa {@link #dibujarContenido(Graphics2D, int, int)}.
 */
public abstract class PanelGraficoBase extends JPanel {
    private static final long serialVersionUID = 1L;

    /** Paleta categórica del tema: verde azulado, ámbar, índigo, rosa, celeste, oliva y café. */
    protected static final Color[] PALETA = {
        new Color(15, 118, 110), new Color(217, 119, 6), new Color(79, 70, 229),
        new Color(225, 29, 72), new Color(2, 132, 199), new Color(101, 163, 13),
        new Color(146, 64, 14)
    };
    protected static final Color COLOR_TITULO = EstiloVisual.GRAFITO;
    protected static final Color COLOR_EJE = new Color(87, 83, 78);
    protected static final Color COLOR_GRILLA = new Color(236, 233, 227);
    protected static final Font FUENTE_TITULO = new Font("SansSerif", Font.BOLD, 13);
    protected static final Font FUENTE_EJE = new Font("SansSerif", Font.PLAIN, 11);
    protected static final Font FUENTE_AYUDA = new Font("SansSerif", Font.ITALIC, 10);

    private String titulo = "";
    private final List<ZonaInteractiva> zonas = new ArrayList<>();
    private Object claveResaltada;

    /** Área del gráfico asociada a un tooltip y a una clave (serie, barra, municipio...). */
    protected static final class ZonaInteractiva {
        final Shape area;
        final String tooltip;
        final Object clave;

        ZonaInteractiva(Shape area, String tooltip, Object clave) {
            this.area = area;
            this.tooltip = tooltip;
            this.clave = clave;
        }
    }

    protected PanelGraficoBase() {
        setBackground(Color.WHITE);
        setToolTipText("");
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                ZonaInteractiva z = zonaEn(e.getPoint());
                Object nueva = z == null ? null : z.clave;
                if (!Objects.equals(nueva, claveResaltada)) {
                    claveResaltada = nueva;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (claveResaltada != null) {
                    claveResaltada = null;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                ZonaInteractiva z = zonaEn(e.getPoint());
                if (z != null) {
                    alHacerClic(z.clave);
                }
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo == null ? "" : titulo;
    }

    public String getTitulo() {
        return titulo;
    }

    @Override
    protected final void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        zonas.clear();
        g2.setColor(COLOR_TITULO);
        g2.setFont(FUENTE_TITULO);
        g2.drawString(titulo, 16, 24);
        dibujarContenido(g2, getWidth(), getHeight());
        g2.dispose();
    }

    /** Dibuja el gráfico propiamente dicho; el título ya está pintado. */
    protected abstract void dibujarContenido(Graphics2D g2, int ancho, int alto);

    /** Acción al hacer clic sobre una zona; por defecto no hace nada. */
    protected void alHacerClic(Object clave) {
    }

    protected void agregarZona(Shape area, String tooltipHtml, Object clave) {
        zonas.add(new ZonaInteractiva(area, tooltipHtml, clave));
    }

    /** Clave del elemento bajo el mouse (null si ninguno). */
    protected Object getClaveResaltada() {
        return claveResaltada;
    }

    private ZonaInteractiva zonaEn(Point p) {
        // Se recorre al revés para que gane la zona dibujada encima.
        for (int i = zonas.size() - 1; i >= 0; i--) {
            if (zonas.get(i).area.contains(p)) {
                return zonas.get(i);
            }
        }
        return null;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        ZonaInteractiva z = zonaEn(e.getPoint());
        return z == null ? null : z.tooltip;
    }

    protected void dibujarSinDatos(Graphics2D g2, String mensaje) {
        g2.setColor(Color.GRAY);
        g2.setFont(FUENTE_EJE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(mensaje, (getWidth() - fm.stringWidth(mensaje)) / 2, getHeight() / 2);
    }

    protected void dibujarAyuda(Graphics2D g2, String texto, int x, int y) {
        g2.setColor(EstiloVisual.TEXTO_SUAVE);
        g2.setFont(FUENTE_AYUDA);
        g2.drawString(texto, x, y);
    }

    /**
     * Escala "redonda" para un eje (pasos de 1, 2, 2.5 o 5 × 10^n) que incluye el cero.
     *
     * @return {mínimo, máximo, paso}
     */
    protected static double[] calcularEscala(double min, double max, int marcasDeseadas) {
        double lo = Math.min(0.0, min);
        double hi = Math.max(0.0, max);
        if (hi - lo < 1e-9) {
            hi = lo + 1.0;
        }
        double pasoBruto = (hi - lo) / Math.max(1, marcasDeseadas);
        double magnitud = Math.pow(10, Math.floor(Math.log10(pasoBruto)));
        double[] factores = {1, 2, 2.5, 5, 10};
        double paso = magnitud * 10;
        for (double f : factores) {
            if (f * magnitud >= pasoBruto) {
                paso = f * magnitud;
                break;
            }
        }
        double escMin = Math.floor(lo / paso) * paso;
        double escMax = Math.ceil(hi / paso) * paso;
        return new double[]{escMin, escMax, paso};
    }

    /** Escapa texto para usarlo dentro de un tooltip HTML. */
    protected static String html(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Color con transparencia (para atenuar series no resaltadas). */
    protected static Color atenuar(Color c, int alfa) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alfa);
    }
}
