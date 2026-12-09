package reportes;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generador mínimo de PDF 1.4 escrito solo con Java estándar (sin iText ni librerías externas).
 * <p>
 * Soporta varias páginas tamaño carta, fuentes Helvetica normal y negrita con
 * codificación WinAnsi (tildes y eñes correctas), texto alineado, rectángulos
 * de color y líneas. Las coordenadas se manejan de arriba hacia abajo
 * (y = 0 es el borde superior), como en Java2D, y se convierten al guardar.
 */
public class EscritorPdf {
    public static final float ANCHO_PAGINA = 612f;
    public static final float ALTO_PAGINA = 792f;
    public static final float MARGEN = 40f;
    /** Espacio reservado abajo para el pie de página. */
    public static final float RESERVA_PIE = 34f;

    private static final Charset WIN_ANSI = cargarWinAnsi();

    // Anchos de Helvetica y Helvetica-Bold (unidades de 1/1000 em) para los caracteres 32..126.
    private static final int[] ANCHOS_NORMAL = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584
    };
    private static final int[] ANCHOS_NEGRITA = {
        278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
        975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
        333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
        611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584
    };

    private final List<StringBuilder> paginas = new ArrayList<>();
    private StringBuilder actual;
    private float y;
    private String titulo = "Reporte";
    private String autor = "";
    private String textoPie = "";

    public EscritorPdf() {
        nuevaPagina();
    }

    private static Charset cargarWinAnsi() {
        try {
            return Charset.forName("windows-1252");
        } catch (RuntimeException ex) {
            return StandardCharsets.ISO_8859_1;
        }
    }

    // ------------------------------------------------------------ páginas y cursor

    public final void nuevaPagina() {
        actual = new StringBuilder();
        paginas.add(actual);
        y = MARGEN;
    }

    public int getNumeroPaginas() {
        return paginas.size();
    }

    public float getY() {
        return y;
    }

    public void setY(float nuevaY) {
        this.y = nuevaY;
    }

    public void avanzar(float dy) {
        y += dy;
    }

    /** Límite inferior útil de la página (antes del pie). */
    public float getLimiteInferior() {
        return ALTO_PAGINA - MARGEN - RESERVA_PIE;
    }

    public float getAnchoUtil() {
        return ANCHO_PAGINA - 2 * MARGEN;
    }

    /**
     * Garantiza que quepan {@code alto} puntos en la página actual; si no, abre una nueva.
     *
     * @return true si se creó una página nueva
     */
    public boolean asegurarEspacio(float alto) {
        if (y + alto > getLimiteInferior()) {
            nuevaPagina();
            return true;
        }
        return false;
    }

    public void setMetadatos(String titulo, String autor) {
        this.titulo = titulo;
        this.autor = autor;
    }

    /** Texto que se escribe a la izquierda del pie de cada página (a la derecha va "Página X de Y"). */
    public void setTextoPie(String textoPie) {
        this.textoPie = textoPie;
    }

    // ------------------------------------------------------------ dibujo

    /** Escribe texto con la línea base en (x, yBase). */
    public void texto(float x, float yBase, String texto, float tam, boolean negrita, Color color) {
        if (texto == null || texto.isEmpty()) return;
        actual.append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg%n",
                color.getRed() / 255f, color.getGreen() / 255f, color.getBlue() / 255f));
        actual.append("BT /").append(negrita ? "F2" : "F1").append(' ')
              .append(fmt(tam)).append(" Tf ")
              .append(fmt(x)).append(' ').append(fmt(ALTO_PAGINA - yBase)).append(" Td (")
              .append(escapar(texto)).append(") Tj ET\n");
    }

    /** Texto alineado a la derecha terminando en xDerecha. */
    public void textoDerecha(float xDerecha, float yBase, String texto, float tam, boolean negrita, Color color) {
        texto(xDerecha - anchoTexto(texto, tam, negrita), yBase, texto, tam, negrita, color);
    }

    /** Texto centrado en xCentro. */
    public void textoCentrado(float xCentro, float yBase, String texto, float tam, boolean negrita, Color color) {
        texto(xCentro - anchoTexto(texto, tam, negrita) / 2f, yBase, texto, tam, negrita, color);
    }

    /** Rectángulo relleno; (x, ySup) es la esquina superior izquierda. */
    public void rectangulo(float x, float ySup, float ancho, float alto, Color relleno) {
        actual.append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg %s %s %s %s re f%n",
                relleno.getRed() / 255f, relleno.getGreen() / 255f, relleno.getBlue() / 255f,
                fmt(x), fmt(ALTO_PAGINA - ySup - alto), fmt(ancho), fmt(alto)));
    }

    /** Borde de rectángulo. */
    public void marco(float x, float ySup, float ancho, float alto, Color color, float grosor) {
        actual.append(String.format(Locale.ROOT, "%.3f %.3f %.3f RG %s w %s %s %s %s re S%n",
                color.getRed() / 255f, color.getGreen() / 255f, color.getBlue() / 255f, fmt(grosor),
                fmt(x), fmt(ALTO_PAGINA - ySup - alto), fmt(ancho), fmt(alto)));
    }

    public void linea(float x1, float y1, float x2, float y2, Color color, float grosor) {
        actual.append(String.format(Locale.ROOT, "%.3f %.3f %.3f RG %s w %s %s m %s %s l S%n",
                color.getRed() / 255f, color.getGreen() / 255f, color.getBlue() / 255f, fmt(grosor),
                fmt(x1), fmt(ALTO_PAGINA - y1), fmt(x2), fmt(ALTO_PAGINA - y2)));
    }

    // ------------------------------------------------------------ medidas y ajuste de texto

    /** Ancho aproximado del texto en puntos, según las métricas estándar de Helvetica. */
    public static float anchoTexto(String texto, float tam, boolean negrita) {
        if (texto == null) return 0f;
        int[] tabla = negrita ? ANCHOS_NEGRITA : ANCHOS_NORMAL;
        float total = 0f;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c > 126) {
                // Letras con tilde: se usa el ancho de la letra base (á → a).
                String base = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
                c = base.isEmpty() ? c : base.charAt(0);
            }
            total += (c >= 32 && c <= 126) ? tabla[c - 32] : 556;
        }
        return total * tam / 1000f;
    }

    /** Parte el texto en líneas que no superen el ancho indicado. */
    public static List<String> ajustarTexto(String texto, float anchoMax, float tam, boolean negrita) {
        List<String> lineas = new ArrayList<>();
        if (texto == null || texto.isEmpty()) {
            lineas.add("");
            return lineas;
        }
        StringBuilder linea = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String candidata = linea.length() == 0 ? palabra : linea + " " + palabra;
            if (anchoTexto(candidata, tam, negrita) <= anchoMax) {
                linea.setLength(0);
                linea.append(candidata);
            } else {
                if (linea.length() > 0) {
                    lineas.add(linea.toString());
                }
                // Palabra más larga que la columna: se corta por caracteres.
                String resto = palabra;
                while (anchoTexto(resto, tam, negrita) > anchoMax && resto.length() > 1) {
                    int corte = resto.length() - 1;
                    while (corte > 1 && anchoTexto(resto.substring(0, corte), tam, negrita) > anchoMax) corte--;
                    lineas.add(resto.substring(0, corte));
                    resto = resto.substring(corte);
                }
                linea.setLength(0);
                linea.append(resto);
            }
        }
        if (linea.length() > 0) {
            lineas.add(linea.toString());
        }
        return lineas;
    }

    // ------------------------------------------------------------ escritura del archivo

    public void guardar(File destino) throws IOException {
        int n = paginas.size();
        for (int i = 0; i < n; i++) {
            dibujarPie(paginas.get(i), i + 1, n);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        // Objetos: 1 catálogo, 2 árbol de páginas, 3 Helvetica, 4 Helvetica-Bold, 5 info,
        // luego por cada página: (6 + 2i) página y (7 + 2i) contenido.
        escribirAscii(out, "%PDF-1.4\n%âãÏÓ\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            kids.append(6 + 2 * i).append(" 0 R ");
        }

        offsets.add(out.size());
        escribirAscii(out, "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
        offsets.add(out.size());
        escribirAscii(out, "2 0 obj << /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + n + " >> endobj\n");
        offsets.add(out.size());
        escribirAscii(out, "3 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >> endobj\n");
        offsets.add(out.size());
        escribirAscii(out, "4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >> endobj\n");
        offsets.add(out.size());
        out.write(("5 0 obj << /Title (" + escapar(titulo) + ") /Author (" + escapar(autor)
                + ") /Producer (Sistema Alumbrado Publico Bolivar - Java estandar) >> endobj\n").getBytes(WIN_ANSI));

        for (int i = 0; i < n; i++) {
            int objPagina = 6 + 2 * i;
            int objContenido = objPagina + 1;
            byte[] contenido = paginas.get(i).toString().getBytes(WIN_ANSI);
            offsets.add(out.size());
            escribirAscii(out, objPagina + " 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + (int) ANCHO_PAGINA + " " + (int) ALTO_PAGINA + "] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + objContenido + " 0 R >> endobj\n");
            offsets.add(out.size());
            escribirAscii(out, objContenido + " 0 obj << /Length " + contenido.length + " >> stream\n");
            out.write(contenido);
            escribirAscii(out, "\nendstream endobj\n");
        }

        int xref = out.size();
        escribirAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) {
            escribirAscii(out, String.format(Locale.ROOT, "%010d 00000 n \n", off));
        }
        escribirAscii(out, "trailer << /Size " + (offsets.size() + 1) + " /Root 1 0 R /Info 5 0 R >>\n"
                + "startxref\n" + xref + "\n%%EOF\n");

        try (FileOutputStream fos = new FileOutputStream(destino)) {
            out.writeTo(fos);
        }
    }

    private void dibujarPie(StringBuilder pagina, int numero, int total) {
        StringBuilder anterior = actual;
        actual = pagina;
        float yPie = ALTO_PAGINA - MARGEN + 4;
        Color gris = new Color(110, 104, 96);
        linea(MARGEN, yPie - 12, ANCHO_PAGINA - MARGEN, yPie - 12, new Color(221, 218, 211), 0.6f);
        texto(MARGEN, yPie, textoPie, 7.5f, false, gris);
        textoDerecha(ANCHO_PAGINA - MARGEN, yPie, "Página " + numero + " de " + total, 7.5f, false, gris);
        actual = anterior;
    }

    private static void escribirAscii(ByteArrayOutputStream out, String s) {
        byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
        out.write(b, 0, b.length);
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** Escapa los caracteres especiales de las cadenas PDF y reemplaza lo que WinAnsi no puede representar. */
    private static String escapar(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c == '\n' || c == '\r' || c == '\t') {
                sb.append(' ');
            } else if (!WIN_ANSI.newEncoder().canEncode(c)) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
