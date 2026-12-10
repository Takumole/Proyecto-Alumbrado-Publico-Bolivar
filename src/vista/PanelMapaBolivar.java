package vista;

import modelo.ConceptoAnalisis;
import modelo.Municipio;
import servicio.Formateador;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Mapa territorial temático interactivo del Norte Bolivarense (Sección 4.4 del PDF)
 * basado en las coordenadas geográficas reales (latitud/longitud) de los 7 municipios.
 * <p>
 * Usa una escala logarítmica de color y tamaño: Cartagena concentra más del 90 % del
 * valor, y con una escala lineal los otros seis municipios se verían iguales.
 */
public class PanelMapaBolivar extends PanelGraficoBase {
    private static final long serialVersionUID = 1L;
    private static final Color TONO_BAJO = new Color(125, 206, 191);
    private static final Color TONO_ALTO = new Color(17, 94, 89);
    private static final Color GRIS_SIN_VALOR = new Color(168, 162, 158);

    private final List<Municipio> municipios;
    private Map<String, Double> valores = new HashMap<>();
    private ConceptoAnalisis concepto = ConceptoAnalisis.FACTURACION_TOTAL;
    private int anio = 2025;
    private final Consumer<String> alSeleccionarMunicipio;

    public PanelMapaBolivar(List<Municipio> municipios, Consumer<String> alSeleccionarMunicipio) {
        this.municipios = municipios == null ? Collections.<Municipio>emptyList() : municipios;
        this.alSeleccionarMunicipio = alSeleccionarMunicipio;
        setBackground(new Color(224, 234, 238));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setTitulo("Mapa Territorial — Norte Bolivarense");
    }

    public void actualizar(int anio, ConceptoAnalisis concepto, Map<String, Double> valores) {
        this.anio = anio;
        this.concepto = concepto;
        this.valores = valores == null ? new HashMap<String, Double>() : valores;
        setTitulo("Mapa Territorial — Norte Bolivarense (" + anio + ") · " + concepto.getEtiqueta());
        repaint();
    }

    @Override
    protected void alHacerClic(Object clave) {
        if (alSeleccionarMunicipio != null && clave instanceof String) {
            alSeleccionarMunicipio.accept((String) clave);
        }
    }

    @Override
    protected void dibujarContenido(Graphics2D g2, int w, int h) {
        dibujarAyuda(g2, "Pase el mouse para ver el valor exacto · clic en un municipio para abrir su detalle", 16, 40);

        // Fondo de referencia geográfica (Mar Caribe a la izquierda, tierra continental al centro-derecha)
        int[] polyX = {(int) (w * 0.22), (int) (w * 0.88), (int) (w * 0.90), (int) (w * 0.30), (int) (w * 0.18)};
        int[] polyY = {(int) (h * 0.12), (int) (h * 0.12), (int) (h * 0.90), (int) (h * 0.90), (int) (h * 0.55)};
        g2.setColor(new Color(250, 248, 244));
        g2.fillPolygon(polyX, polyY, polyX.length);
        g2.setColor(new Color(190, 184, 172));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawPolygon(polyX, polyY, polyX.length);
        g2.setColor(new Color(71, 110, 125));
        g2.setFont(FUENTE_AYUDA.deriveFont(12f));
        g2.drawString("Mar Caribe", 22, h / 2);

        if (municipios.isEmpty()) {
            return;
        }

        // Escala logarítmica sobre los valores positivos.
        double minLog = Double.POSITIVE_INFINITY, maxLog = Double.NEGATIVE_INFINITY;
        double total = 0;
        for (Double v : valores.values()) {
            if (v != null && v > 0) {
                minLog = Math.min(minLog, Math.log10(v));
                maxLog = Math.max(maxLog, Math.log10(v));
                total += v;
            }
        }
        List<String> ranking = new ArrayList<>();
        for (Map.Entry<String, Double> e : valores.entrySet()) {
            if (e.getValue() != null) ranking.add(e.getKey()); // los municipios sin dato no entran al ranking
        }
        ranking.sort((a, b) -> Double.compare(valorDe(b), valorDe(a)));

        double minLat = 10.22, maxLat = 10.66;
        double minLon = -75.54, maxLon = -75.20;
        int padX = 95, padY = 70;
        int areaW = Math.max(200, w - 2 * padX);
        int areaH = Math.max(180, h - 2 * padY);
        Object resaltado = getClaveResaltada();

        for (Municipio m : municipios) {
            double normX = (m.getLongitud() - minLon) / (maxLon - minLon);
            double normY = 1.0 - (m.getLatitud() - minLat) / (maxLat - minLat);
            int px = padX + (int) (normX * areaW);
            int py = padY + (int) (normY * areaH);

            boolean sinDato = valores.get(m.getNombre()) == null;
            double val = valorDe(m.getNombre());
            double t = intensidad(val, minLog, maxLog);
            Color c = t < 0 ? GRIS_SIN_VALOR : mezclar(TONO_BAJO, TONO_ALTO, t);
            int radio = t < 0 ? 8 : (int) Math.round(9 + 17 * t);
            boolean bajoMouse = m.getNombre().equals(resaltado);

            g2.setColor(atenuar(c, 60));
            g2.fillOval(px - radio - 6, py - radio - 6, (radio + 6) * 2, (radio + 6) * 2);
            g2.setColor(c);
            g2.fillOval(px - radio, py - radio, radio * 2, radio * 2);
            g2.setColor(bajoMouse ? EstiloVisual.AMBAR_LUZ : Color.WHITE);
            g2.setStroke(new BasicStroke(bajoMouse ? 3f : 2f));
            g2.drawOval(px - radio, py - radio, radio * 2, radio * 2);

            g2.setColor(new Color(15, 23, 42));
            g2.setFont(FUENTE_TITULO.deriveFont(11f));
            g2.drawString(m.getNombre(), px + radio + 6, py - 2);
            g2.setFont(FUENTE_EJE.deriveFont(10f));
            g2.setColor(new Color(51, 65, 85));
            g2.drawString(sinDato ? Formateador.SIN_DATO : Formateador.abreviar(val, concepto.isMonetario()),
                    px + radio + 6, py + 12);

            int puesto = ranking.indexOf(m.getNombre()) + 1;
            String part = total > 0 && val > 0 ? Formateador.participacion(val / total * 100.0) : Formateador.NO_DISPONIBLE;
            String tip = "<html><b>" + html(m.getNombre()) + "</b> (DANE " + m.getCodigoDane() + ")<br>"
                    + html(concepto.getEtiqueta()) + " " + anio + ": <b>"
                    + html(sinDato ? Formateador.SIN_DATO + " (la fuente no reporta esta vigencia)" : Formateador.valor(val, concepto))
                    + "</b><br>"
                    + "Participación en el grupo: " + html(part) + "<br>"
                    + (sinDato ? "Sin puesto en el ranking" : "Puesto " + puesto + " de " + ranking.size())
                    + "<br><i>Clic para ver el detalle municipal</i></html>";
            int zona = Math.max(radio + 6, 16);
            agregarZona(new Ellipse2D.Double(px - zona, py - zona, zona * 2, zona * 2), tip, m.getNombre());
        }

        dibujarLeyenda(g2, w, h, minLog, maxLog);
    }

    private void dibujarLeyenda(Graphics2D g2, int w, int h, double minLog, double maxLog) {
        int lw = 210, lh = 84;
        int lx = w - lw - 18, ly = h - lh - 18;
        g2.setColor(new Color(255, 255, 255, 235));
        g2.fillRoundRect(lx, ly, lw, lh, 8, 8);
        g2.setColor(EstiloVisual.BORDE);
        g2.drawRoundRect(lx, ly, lw, lh, 8, 8);
        g2.setColor(COLOR_TITULO);
        g2.setFont(FUENTE_TITULO.deriveFont(10f));
        g2.drawString("Escala logarítmica (" + anio + ")", lx + 10, ly + 16);

        int bx = lx + 10, by = ly + 24, bw = lw - 20;
        g2.setPaint(new GradientPaint(bx, by, TONO_BAJO, bx + bw, by, TONO_ALTO));
        g2.fillRoundRect(bx, by, bw, 10, 4, 4);
        g2.setFont(FUENTE_EJE.deriveFont(10f));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(51, 65, 85));
        if (minLog <= maxLog) {
            String sMin = Formateador.abreviar(Math.pow(10, minLog), concepto.isMonetario());
            String sMax = Formateador.abreviar(Math.pow(10, maxLog), concepto.isMonetario());
            g2.drawString(sMin, bx, by + 23);
            g2.drawString(sMax, bx + bw - fm.stringWidth(sMax), by + 23);
        }
        g2.setColor(GRIS_SIN_VALOR);
        g2.fillOval(bx, by + 33, 9, 9);
        g2.setColor(new Color(51, 65, 85));
        g2.drawString("Valor ≤ 0 (refacturación) o sin dato", bx + 15, by + 42);
    }

    private double valorDe(String nombre) {
        Double v = valores.get(nombre);
        return v == null ? 0.0 : v;
    }

    /** Posición del valor en la escala logarítmica [0, 1]; -1 si no es positivo. */
    private static double intensidad(double valor, double minLog, double maxLog) {
        if (valor <= 0 || minLog > maxLog) return -1;
        if (maxLog - minLog < 1e-9) return 1.0;
        return (Math.log10(valor) - minLog) / (maxLog - minLog);
    }

    private static Color mezclar(Color a, Color b, double t) {
        double k = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }
}
