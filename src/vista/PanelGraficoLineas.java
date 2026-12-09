package vista;

import modelo.ConceptoAnalisis;
import modelo.IndicadorAnual;
import servicio.Formateador;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Componente gráfico Java2D para la evolución anual (RF-05).
 * <ul>
 *   <li>Tooltip con el valor exacto, la variación y la nota de cálculo de cada punto.</li>
 *   <li>Puntos con anillo rojo cuando la vigencia tiene observaciones de calidad.</li>
 *   <li>Leyenda en varias filas; al pasar el mouse por una serie se resalta y las demás se atenúan.</li>
 * </ul>
 */
public class PanelGraficoLineas extends PanelGraficoBase {
    private static final long serialVersionUID = 1L;
    private static final String PREFIJO_PUNTO = "P\u0000";

    private ConceptoAnalisis concepto = ConceptoAnalisis.FACTURACION_TOTAL;
    private final Map<String, List<IndicadorAnual>> series = new LinkedHashMap<>();

    public PanelGraficoLineas() {
        setTitulo("Evolución anual");
    }

    public void actualizarDatos(String titulo, ConceptoAnalisis concepto,
                                Map<String, List<IndicadorAnual>> nuevasSeries) {
        setTitulo(titulo);
        this.concepto = concepto;
        this.series.clear();
        this.series.putAll(nuevasSeries);
        repaint();
    }

    @Override
    protected void dibujarContenido(Graphics2D g2, int w, int h) {
        List<IndicadorAnual> ref = null;
        double maxVal = Double.NEGATIVE_INFINITY;
        double minVal = Double.POSITIVE_INFINITY;
        for (List<IndicadorAnual> s : series.values()) {
            if (ref == null || s.size() > ref.size()) ref = s;
            for (IndicadorAnual ind : s) {
                maxVal = Math.max(maxVal, ind.getValor());
                minVal = Math.min(minVal, ind.getValor());
            }
        }
        if (ref == null || ref.isEmpty()) {
            dibujarSinDatos(g2, series.isEmpty() ? "Seleccione al menos un municipio para graficar." : "Sin datos para graficar.");
            return;
        }
        int nPuntos = ref.size();
        double[] escala = calcularEscala(minVal, maxVal, 5);
        double eMin = escala[0], eMax = escala[1], paso = escala[2];

        // Leyenda: se calcula primero para reservar su alto.
        g2.setFont(FUENTE_EJE);
        FontMetrics fm = g2.getFontMetrics();
        List<String> nombres = new ArrayList<>(series.keySet());
        List<Rectangle> cajasLeyenda = distribuirLeyenda(nombres, fm, w - 32);
        int altoLeyenda = cajasLeyenda.isEmpty() ? 0 : cajasLeyenda.get(cajasLeyenda.size() - 1).y + 18;

        int anchoEtiquetaY = 0;
        for (double v = eMin; v <= eMax + paso / 2; v += paso) {
            anchoEtiquetaY = Math.max(anchoEtiquetaY, fm.stringWidth(Formateador.abreviar(v, concepto.isMonetario())));
        }
        int padL = Math.max(54, anchoEtiquetaY + 18), padR = 24, padT = 50;
        int padB = 34 + altoLeyenda;
        int plotW = Math.max(100, w - padL - padR);
        int plotH = Math.max(60, h - padT - padB);

        dibujarAyuda(g2, "Mouse sobre un punto = valor exacto · anillo rojo = vigencia con observaciones", 16, 40);

        // Cuadrícula y eje Y
        for (double v = eMin; v <= eMax + paso / 2; v += paso) {
            int y = aY(v, eMin, eMax, padT, plotH);
            g2.setColor(Math.abs(v) < paso / 1000 ? new Color(168, 162, 158) : COLOR_GRILLA);
            g2.drawLine(padL, y, padL + plotW, y);
            g2.setColor(COLOR_EJE);
            String lbl = Formateador.abreviar(v, concepto.isMonetario());
            g2.drawString(lbl, padL - fm.stringWidth(lbl) - 8, y + 4);
        }

        // Eje X (años)
        g2.setColor(COLOR_EJE);
        for (int i = 0; i < nPuntos; i++) {
            int x = aX(i, nPuntos, padL, plotW);
            String yr = String.valueOf(ref.get(i).getAnio());
            g2.drawString(yr, x - fm.stringWidth(yr) / 2, padT + plotH + 18);
        }

        String resaltada = serieResaltada();
        // Primero las series atenuadas y al final la resaltada, para que quede encima.
        List<String> orden = new ArrayList<>(nombres);
        if (resaltada != null && orden.remove(resaltada)) orden.add(resaltada);
        for (String nombre : orden) {
            Color base = PALETA[nombres.indexOf(nombre) % PALETA.length];
            boolean atenuada = resaltada != null && !resaltada.equals(nombre);
            Color c = atenuada ? atenuar(base, 55) : base;
            dibujarSerie(g2, nombre, series.get(nombre), c, !atenuada && resaltada != null, eMin, eMax, padL, padT, plotW, plotH);
        }

        // Leyenda inferior
        int baseLeyenda = padT + plotH + 30;
        for (int i = 0; i < nombres.size(); i++) {
            Rectangle r = cajasLeyenda.get(i);
            String nombre = nombres.get(i);
            Color c = PALETA[i % PALETA.length];
            boolean atenuada = resaltada != null && !resaltada.equals(nombre);
            int x = 16 + r.x;
            int y = baseLeyenda + r.y;
            g2.setColor(atenuada ? atenuar(c, 80) : c);
            g2.fillRoundRect(x, y - 9, 12, 12, 4, 4);
            g2.setColor(atenuada ? new Color(168, 162, 158) : EstiloVisual.TEXTO);
            g2.drawString(nombre, x + 16, y + 1);
            agregarZona(new Rectangle(x - 2, y - 12, r.width + 4, 17),
                    "<html><b>" + html(nombre) + "</b><br>Total del intervalo: "
                            + html(Formateador.valor(sumar(series.get(nombre)), concepto)) + "</html>", nombre);
        }
    }

    private void dibujarSerie(Graphics2D g2, String nombre, List<IndicadorAnual> pts, Color c, boolean resaltada,
                              double eMin, double eMax, int padL, int padT, int plotW, int plotH) {
        g2.setColor(c);
        g2.setStroke(new BasicStroke(resaltada ? 3.4f : 2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int prevX = -1, prevY = -1;
        for (int i = 0; i < pts.size(); i++) {
            IndicadorAnual ind = pts.get(i);
            if (ind.getCantidadRegistros() == 0 && !"GRUPO1".equals(ind.getCodigoMunicipio())) {
                prevX = -1; // vigencia sin registros: se corta la línea
                continue;
            }
            int x = aX(i, pts.size(), padL, plotW);
            int y = aY(ind.getValor(), eMin, eMax, padT, plotH);
            if (prevX >= 0) {
                g2.drawLine(prevX, prevY, x, y);
            }
            prevX = x;
            prevY = y;
        }
        g2.setStroke(new BasicStroke(1.6f));
        for (int i = 0; i < pts.size(); i++) {
            IndicadorAnual ind = pts.get(i);
            if (ind.getCantidadRegistros() == 0 && !"GRUPO1".equals(ind.getCodigoMunicipio())) continue;
            int x = aX(i, pts.size(), padL, plotW);
            int y = aY(ind.getValor(), eMin, eMax, padT, plotH);
            String clavePunto = PREFIJO_PUNTO + nombre + "\u0000" + i;
            boolean bajoMouse = clavePunto.equals(getClaveResaltada());
            int r = bajoMouse ? 6 : 4;
            if (ind.getCantidadAnomalias() > 0) {
                g2.setColor(Color.WHITE);
                g2.fillOval(x - r, y - r, 2 * r, 2 * r);
                g2.setColor(c.getAlpha() < 255 ? atenuar(new Color(220, 38, 38), c.getAlpha()) : new Color(220, 38, 38));
                g2.drawOval(x - r, y - r, 2 * r, 2 * r);
            } else {
                g2.setColor(c);
                g2.fillOval(x - r, y - r, 2 * r, 2 * r);
            }
            agregarZona(new Ellipse2D.Double(x - 8, y - 8, 16, 16), tooltipPunto(nombre, ind), clavePunto);
        }
    }

    private String tooltipPunto(String nombre, IndicadorAnual ind) {
        StringBuilder sb = new StringBuilder("<html><b>").append(html(nombre)).append(" · ").append(ind.getAnio()).append("</b><br>")
                .append(html(concepto.getEtiqueta())).append(": <b>").append(html(Formateador.valor(ind.getValor(), concepto))).append("</b><br>")
                .append("Variación anual: ").append(html(Formateador.porcentaje(ind.getVariacionAnualPct())));
        if (!"GRUPO1".equals(ind.getCodigoMunicipio())) {
            sb.append("<br>Participación en el grupo: ").append(html(Formateador.participacion(ind.getParticipacionPct())));
        }
        sb.append("<br>Registros: ").append(ind.getCantidadRegistros())
          .append(" · Obs. de calidad: ").append(ind.getCantidadAnomalias())
          .append("<br><i>").append(html(ind.getNotaCalculo())).append("</i></html>");
        return sb.toString();
    }

    /** Serie a resaltar según lo que esté bajo el mouse (una entrada de la leyenda o un punto). */
    private String serieResaltada() {
        Object clave = getClaveResaltada();
        if (!(clave instanceof String) || series.size() < 2) return null;
        String s = (String) clave;
        if (s.startsWith(PREFIJO_PUNTO)) {
            String resto = s.substring(PREFIJO_PUNTO.length());
            int corte = resto.lastIndexOf('\u0000');
            return corte > 0 ? resto.substring(0, corte) : null;
        }
        return series.containsKey(s) ? s : null;
    }

    /** Ubica las entradas de la leyenda en filas que no superen el ancho disponible. */
    private static List<Rectangle> distribuirLeyenda(List<String> nombres, FontMetrics fm, int anchoMax) {
        List<Rectangle> cajas = new ArrayList<>();
        int x = 0, y = 0;
        for (String n : nombres) {
            int ancho = 16 + fm.stringWidth(n);
            if (x > 0 && x + ancho > anchoMax) {
                x = 0;
                y += 18;
            }
            cajas.add(new Rectangle(x, y, ancho, 14));
            x += ancho + 20;
        }
        return cajas;
    }

    private static double sumar(List<IndicadorAnual> serie) {
        double s = 0;
        for (IndicadorAnual ind : serie) s += ind.getValor();
        return s;
    }

    private static int aX(int i, int n, int padL, int plotW) {
        return n == 1 ? padL + plotW / 2 : padL + (i * plotW) / (n - 1);
    }

    private static int aY(double v, double eMin, double eMax, int padT, int plotH) {
        return padT + plotH - (int) Math.round((v - eMin) / (eMax - eMin) * plotH);
    }

    /** Equivale a {@link Formateador#abreviar(double, boolean)}; se conserva por compatibilidad. */
    public static String abreviarNumero(double val, boolean moneda) {
        return Formateador.abreviar(val, moneda);
    }
}
