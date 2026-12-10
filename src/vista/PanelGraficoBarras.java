package vista;

import servicio.Formateador;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Gráfico de barras verticales Java2D para comparación municipal y variación porcentual.
 * Incluye eje Y con escala redonda, nombres completos en dos líneas, tooltip con el valor
 * exacto y su participación, y clic opcional sobre cada barra.
 */
public class PanelGraficoBarras extends PanelGraficoBase {
    private static final long serialVersionUID = 1L;
    private static final Color AZUL = EstiloVisual.VERDE_AZULADO;   // barras de valores
    private static final Color VERDE = new Color(20, 184, 166);      // variaciones positivas
    private static final Color ROJO = new Color(220, 38, 38);

    private boolean modoPorcentaje = false;
    private boolean monetario = true;
    private String ayuda = "";
    private final Map<String, Double> datos = new LinkedHashMap<>();
    private Consumer<String> alSeleccionar;

    public PanelGraficoBarras() {
        setTitulo("Comparación entre municipios");
    }

    public void actualizarDatos(String titulo, Map<String, Double> nuevosDatos,
                                boolean modoPorcentaje, boolean monetario) {
        setTitulo(titulo);
        this.modoPorcentaje = modoPorcentaje;
        this.monetario = monetario;
        this.datos.clear();
        this.datos.putAll(nuevosDatos);
        repaint();
    }

    /** Texto de ayuda que se muestra bajo el título. */
    public void setAyuda(String ayuda) {
        this.ayuda = ayuda == null ? "" : ayuda;
        repaint();
    }

    /** Acción al hacer clic sobre una barra (recibe la etiqueta de la barra). */
    public void setAlSeleccionar(Consumer<String> alSeleccionar) {
        this.alSeleccionar = alSeleccionar;
    }

    @Override
    protected void alHacerClic(Object clave) {
        if (alSeleccionar != null && clave instanceof String) {
            alSeleccionar.accept((String) clave);
        }
    }

    @Override
    protected void dibujarContenido(Graphics2D g2, int w, int h) {
        if (datos.isEmpty()) {
            dibujarSinDatos(g2, "Sin datos disponibles.");
            return;
        }
        if (!ayuda.isEmpty()) {
            dibujarAyuda(g2, ayuda, 16, 40);
        }
        double maxVal = Double.NEGATIVE_INFINITY;
        double minVal = Double.POSITIVE_INFINITY;
        double totalPositivo = 0;
        for (Double v : datos.values()) {
            double x = v == null ? 0.0 : v; // sin dato: no dibuja barra, pero la escala incluye el cero
            maxVal = Math.max(maxVal, x);
            minVal = Math.min(minVal, x);
            if (x > 0) totalPositivo += x;
        }
        double[] esc = calcularEscala(minVal, maxVal, 4);
        double eMin = esc[0], eMax = esc[1], paso = esc[2];

        g2.setFont(FUENTE_EJE);
        FontMetrics fm = g2.getFontMetrics();
        int anchoEtiq = 0;
        for (double v = eMin; v <= eMax + paso / 2; v += paso) {
            anchoEtiq = Math.max(anchoEtiq, fm.stringWidth(etiquetaEje(v)));
        }
        int padL = Math.max(50, anchoEtiq + 16), padR = 18, padT = 56, padB = 44;
        int plotW = Math.max(100, w - padL - padR);
        int plotH = Math.max(60, h - padT - padB);

        for (double v = eMin; v <= eMax + paso / 2; v += paso) {
            int y = aY(v, eMin, eMax, padT, plotH);
            g2.setColor(Math.abs(v) < paso / 1000 ? new Color(148, 163, 184) : COLOR_GRILLA);
            g2.drawLine(padL, y, padL + plotW, y);
            g2.setColor(COLOR_EJE);
            String lbl = etiquetaEje(v);
            g2.drawString(lbl, padL - fm.stringWidth(lbl) - 8, y + 4);
        }

        int zeroY = aY(0.0, eMin, eMax, padT, plotH);
        int n = datos.size();
        int slot = plotW / Math.max(1, n);
        int barW = Math.max(14, Math.min(56, slot - 18));
        Object resaltada = getClaveResaltada();

        int i = 0;
        for (Map.Entry<String, Double> entry : datos.entrySet()) {
            String etiqueta = entry.getKey();
            int cx = padL + i * slot + slot / 2;
            int x = cx - barW / 2;
            if (entry.getValue() == null) {
                dibujarSinDato(g2, etiqueta, cx, slot, zeroY, padT, plotH, fm);
                i++;
                continue;
            }
            double v = entry.getValue();
            int valY = aY(v, eMin, eMax, padT, plotH);
            int yTop = Math.min(zeroY, valY);
            int barH = Math.max(2, Math.abs(zeroY - valY));

            Color color = v < 0 ? ROJO : (modoPorcentaje ? VERDE : AZUL);
            boolean bajoMouse = etiqueta.equals(resaltada);
            g2.setColor(resaltada != null && !bajoMouse ? atenuar(color, 110) : color);
            g2.fillRoundRect(x, yTop, barW, barH, 6, 6);

            g2.setColor(new Color(30, 41, 59));
            String valLbl = etiquetaQueCabe(g2, v, slot);
            if (valLbl != null) { // si no cabe ni la forma más corta, el valor queda en el tooltip
                int lblY = v >= 0 ? yTop - 5 : yTop + barH + 13;
                g2.drawString(valLbl, cx - g2.getFontMetrics().stringWidth(valLbl) / 2, lblY);
            }
            g2.setFont(FUENTE_EJE);

            List<String> lineas = partirEtiqueta(etiqueta, fm, slot - 4);
            g2.setColor(bajoMouse ? COLOR_TITULO : COLOR_EJE);
            for (int k = 0; k < lineas.size(); k++) {
                String l = lineas.get(k);
                g2.drawString(l, cx - fm.stringWidth(l) / 2, padT + plotH + 17 + k * 13);
            }

            StringBuilder tip = new StringBuilder("<html><b>").append(html(etiqueta)).append("</b><br>");
            if (modoPorcentaje) {
                tip.append("Variación: <b>").append(html(Formateador.porcentaje(v))).append("</b>");
            } else {
                tip.append("Valor: <b>").append(html(monetario ? Formateador.moneda(v) : Formateador.kwh(v))).append("</b>");
                if (totalPositivo > 0 && v >= 0) {
                    tip.append("<br>Participación: ").append(html(Formateador.participacion(v / totalPositivo * 100.0)));
                }
            }
            if (alSeleccionar != null) {
                tip.append("<br><i>Clic para ver el detalle</i>");
            }
            tip.append("</html>");
            agregarZona(new Rectangle(cx - slot / 2, padT, slot, plotH + 40), tip.toString(), etiqueta);
            i++;
        }
    }

    /** Un municipio sin registros no es una barra de cero: se marca «Sin dato» sobre el eje. */
    private void dibujarSinDato(Graphics2D g2, String etiqueta, int cx, int slot, int zeroY,
                                int padT, int plotH, FontMetrics fm) {
        g2.setFont(FUENTE_AYUDA);
        g2.setColor(COLOR_EJE);
        String txt = Formateador.SIN_DATO;
        g2.drawString(txt, cx - g2.getFontMetrics().stringWidth(txt) / 2, zeroY - 5);
        g2.setFont(FUENTE_EJE);
        List<String> lineas = partirEtiqueta(etiqueta, fm, slot - 4);
        for (int k = 0; k < lineas.size(); k++) {
            String l = lineas.get(k);
            g2.drawString(l, cx - fm.stringWidth(l) / 2, padT + plotH + 17 + k * 13);
        }
        agregarZona(new Rectangle(cx - slot / 2, padT, slot, plotH + 40),
                "<html><b>" + html(etiqueta) + "</b><br>" + Formateador.SIN_DATO
                        + ": la fuente no reporta esta vigencia</html>", etiqueta);
    }

    /**
     * Etiqueta de valor más completa que quepa sobre la barra: prueba la forma normal,
     * luego una corta y luego una sin decimales, primero con letra normal y luego más pequeña.
     * Deja la fuente elegida puesta en g2. Devuelve null si nada cabe.
     */
    private String etiquetaQueCabe(Graphics2D g2, double v, int slot) {
        String completa = modoPorcentaje ? Formateador.porcentaje(v) : Formateador.abreviar(v, monetario);
        String corta = modoPorcentaje ? Formateador.porcentajeCorto(v) : completa;
        String minima = modoPorcentaje ? (v >= 0 ? "+" : "") + Math.round(v) + "%" : completa.replaceAll(",\\d", "");
        java.awt.Font[] fuentes = {FUENTE_EJE, FUENTE_EJE.deriveFont(9.5f)};
        for (java.awt.Font f : fuentes) {
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            for (String candidata : new String[]{completa, corta, minima}) {
                if (fm.stringWidth(candidata) <= slot - 2) {
                    return candidata;
                }
            }
        }
        g2.setFont(FUENTE_EJE);
        return null;
    }

    private String etiquetaEje(double v) {
        return modoPorcentaje ? Formateador.porcentaje(v).replace(",00", "") : Formateador.abreviar(v, monetario);
    }

    /** Divide el nombre en máximo dos líneas que quepan en el ancho de la barra. */
    private static List<String> partirEtiqueta(String texto, FontMetrics fm, int anchoMax) {
        List<String> lineas = new ArrayList<>();
        if (fm.stringWidth(texto) <= anchoMax || !texto.contains(" ")) {
            lineas.add(recortar(texto, fm, anchoMax));
            return lineas;
        }
        String[] palabras = texto.split(" ");
        StringBuilder primera = new StringBuilder();
        int k = 0;
        while (k < palabras.length) {
            String cand = primera.length() == 0 ? palabras[k] : primera + " " + palabras[k];
            if (fm.stringWidth(cand) > anchoMax && primera.length() > 0) break;
            primera.setLength(0);
            primera.append(cand);
            k++;
        }
        lineas.add(recortar(primera.toString(), fm, anchoMax));
        if (k < palabras.length) {
            StringBuilder resto = new StringBuilder();
            for (int j = k; j < palabras.length; j++) {
                if (resto.length() > 0) resto.append(' ');
                resto.append(palabras[j]);
            }
            lineas.add(recortar(resto.toString(), fm, anchoMax));
        }
        return lineas;
    }

    private static String recortar(String t, FontMetrics fm, int anchoMax) {
        if (fm.stringWidth(t) <= anchoMax) return t;
        String r = t;
        while (r.length() > 1 && fm.stringWidth(r + "…") > anchoMax) {
            r = r.substring(0, r.length() - 1);
        }
        return r + "…";
    }

    private static int aY(double v, double eMin, double eMax, int padT, int plotH) {
        return padT + plotH - (int) Math.round((v - eMin) / (eMax - eMin) * plotH);
    }
}
