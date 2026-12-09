package vista;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;

/**
 * Identidad visual del sistema (tema "alumbrado nocturno"): grafito como base,
 * ámbar (la luz del farol) para las acciones y verde azulado para los datos.
 * Reúne la paleta, las tipografías y las fábricas de botones, pestañas e íconos.
 * <p>
 * Los botones se pintan a mano ({@link #crearBotonRedondeado}) porque con
 * WindowsLookAndFeel los JButton estándar quedan blancos y el texto blanco no se lee.
 */
public final class EstiloVisual {
    // Base
    public static final Color GRAFITO = new Color(31, 41, 51);
    public static final Color GRAFITO_SUAVE = new Color(55, 65, 81);
    public static final Color FONDO_APP = new Color(246, 245, 242);
    public static final Color FONDO_FRANJA = new Color(238, 236, 231);
    public static final Color BORDE = new Color(221, 218, 211);
    public static final Color TEXTO = new Color(28, 25, 23);
    public static final Color TEXTO_SUAVE = new Color(110, 104, 96);

    // Acentos
    public static final Color AMBAR = new Color(180, 83, 9);           // botones (contraste AA con blanco)
    public static final Color AMBAR_LUZ = new Color(245, 158, 11);     // brillo del farol, pestaña activa
    public static final Color AMBAR_CLARO = new Color(254, 243, 199);  // selección de filas
    public static final Color VERDE_AZULADO = new Color(15, 118, 110); // serie principal de datos
    public static final Color GRIS_BOTON = new Color(87, 83, 78);

    // Estados
    public static final Color ROJO_TEXTO = new Color(185, 28, 28);
    public static final Color VERDE_OK = new Color(21, 128, 61);
    public static final Color FONDO_ALERTA = new Color(254, 226, 226);
    public static final Color FONDO_FILA_ALTERNA = new Color(250, 249, 247);

    public static final Font FUENTE_NORMAL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FUENTE_NEGRITA = new Font("SansSerif", Font.BOLD, 12);
    public static final Font FUENTE_TITULO = new Font("SansSerif", Font.BOLD, 17);

    /** Propiedad del botón que guarda su color de fondo actual. */
    public static final String PROP_FONDO = "estilo.fondo";
    /** Propiedad de una pestaña que indica si está activa. */
    public static final String PROP_ACTIVA = "estilo.activa";

    private EstiloVisual() {
    }

    /**
     * Botón con fondo redondeado pintado manualmente; se ve igual en cualquier Look and Feel.
     * El color de fondo se puede cambiar luego con {@link #cambiarFondo(JButton, Color)}.
     */
    public static JButton crearBotonRedondeado(String texto, Color fondo, Color textoColor, int alineacion) {
        JButton b = new JButton(texto) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Object prop = getClientProperty(PROP_FONDO);
                Color base = prop instanceof Color ? (Color) prop : fondo;
                if (!isEnabled()) {
                    base = new Color(231, 229, 224);
                }
                Color bg = getModel().isPressed() ? base.darker()
                        : (getModel().isRollover() && isEnabled() ? aclarar(base) : base);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.putClientProperty(PROP_FONDO, fondo);
        b.setForeground(textoColor);
        b.setFont(FUENTE_NEGRITA);
        b.setHorizontalAlignment(alineacion);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Botón ámbar de acción principal. */
    public static JButton crearBotonAccion(String texto) {
        JButton b = crearBotonRedondeado(texto, AMBAR, Color.WHITE, SwingConstants.CENTER);
        b.setBorder(new EmptyBorder(7, 16, 7, 16));
        return b;
    }

    /** Botón gris cálido para acciones secundarias (limpiar, cerrar sesión...). */
    public static JButton crearBotonSecundario(String texto) {
        JButton b = crearBotonRedondeado(texto, GRIS_BOTON, Color.WHITE, SwingConstants.CENTER);
        b.setBorder(new EmptyBorder(7, 16, 7, 16));
        return b;
    }

    /**
     * Pestaña de navegación horizontal: texto gris y, cuando está activa,
     * texto oscuro en negrita con una línea ámbar debajo.
     */
    public static JButton crearPestana(String texto) {
        JButton b = new JButton(texto) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean activa = Boolean.TRUE.equals(getClientProperty(PROP_ACTIVA));
                if (getModel().isRollover() && !activa) {
                    g2.setColor(FONDO_FRANJA);
                    g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 10, 10, 10);
                }
                if (activa) {
                    g2.setColor(AMBAR_LUZ);
                    g2.fillRoundRect(10, getHeight() - 4, getWidth() - 20, 4, 4, 4);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(FUENTE_NORMAL.deriveFont(13f));
        b.setForeground(TEXTO_SUAVE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(10, 14, 12, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Marca una pestaña como activa o inactiva. */
    public static void marcarPestana(JButton pestana, boolean activa) {
        pestana.putClientProperty(PROP_ACTIVA, activa);
        pestana.setForeground(activa ? TEXTO : TEXTO_SUAVE);
        pestana.setFont(activa ? FUENTE_NEGRITA.deriveFont(13f) : FUENTE_NORMAL.deriveFont(13f));
        pestana.repaint();
    }

    public static void cambiarFondo(JButton boton, Color fondo) {
        boton.putClientProperty(PROP_FONDO, fondo);
        boton.repaint();
    }

    private static Color aclarar(Color c) {
        return new Color(Math.min(255, c.getRed() + 22), Math.min(255, c.getGreen() + 22), Math.min(255, c.getBlue() + 22));
    }

    /** Etiqueta para los controles de la franja de filtros. */
    public static JLabel etiquetaFiltro(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(GRAFITO_SUAVE);
        l.setFont(FUENTE_NEGRITA);
        return l;
    }

    /** Etiqueta gris pequeña para ayudas y notas bajo los controles. */
    public static JLabel etiquetaAyuda(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(TEXTO_SUAVE);
        l.setFont(new Font("SansSerif", Font.ITALIC, 11));
        return l;
    }

    /** Borde con título usado en tarjetas y tablas. */
    public static Border bordeTitulado(String titulo) {
        TitledBorder tb = BorderFactory.createTitledBorder(BorderFactory.createLineBorder(BORDE), titulo);
        tb.setTitleFont(FUENTE_NEGRITA);
        tb.setTitleColor(GRAFITO);
        return BorderFactory.createCompoundBorder(tb, new EmptyBorder(2, 4, 4, 4));
    }

    public static Border bordeSimple() {
        return BorderFactory.createLineBorder(BORDE);
    }

    /**
     * Ícono de un farol de alumbrado público con su halo de luz, dibujado con Java2D
     * (no usa imágenes externas).
     */
    public static Icon crearIconoFarol(int tamano) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                float s = tamano / 40f;
                g2.scale(s, s);
                // Halo de luz
                g2.setPaint(new RadialGradientPaint(new Point2D.Float(25.5f, 17), 17,
                        new float[]{0f, 0.45f, 1f}, new Color[]{new Color(251, 191, 36, 235),
                            new Color(252, 211, 77, 140), new Color(253, 230, 138, 0)}));
                g2.fillOval(8, 0, 35, 35);
                // Poste y brazo
                g2.setColor(GRAFITO);
                g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(12, 38, 12, 10);
                g2.drawArc(12, 4, 14, 12, 90, 90);
                g2.drawLine(19, 4, 25, 4);
                g2.fillRoundRect(6, 36, 12, 4, 2, 2);
                // Luminaria
                g2.fillRoundRect(20, 6, 11, 5, 3, 3);
                g2.setColor(AMBAR_LUZ);
                g2.fillOval(22, 10, 7, 6);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return tamano;
            }

            @Override
            public int getIconHeight() {
                return tamano;
            }
        };
    }
}
