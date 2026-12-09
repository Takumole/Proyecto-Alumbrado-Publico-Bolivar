package vista;

import modelo.Municipio;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lista de casillas para elegir qué municipios comparar (RF-06).
 * Ofrece accesos rápidos: todos, ninguno y "sin el municipio dominante"
 * (Cartagena), que aplasta visualmente a los demás en los gráficos.
 */
public class PanelSelectorMunicipios extends JPanel {
    private static final long serialVersionUID = 1L;
    private final Map<String, JCheckBox> casillas = new LinkedHashMap<>();
    private final Runnable alCambiar;
    private boolean notificar = true;

    /**
     * @param municipios         municipios disponibles
     * @param municipioDominante nombre del municipio para el botón "Sin ..." (puede ser null)
     * @param alCambiar          acción a ejecutar cuando cambia la selección
     */
    public PanelSelectorMunicipios(List<Municipio> municipios, String municipioDominante, Runnable alCambiar) {
        this.alCambiar = alCambiar;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(EstiloVisual.bordeTitulado("Municipios a comparar"));
        setPreferredSize(new Dimension(205, 0));

        JLabel ayuda = new JLabel("<html>Marque los municipios que quiere ver en los gráficos de esta vista.</html>");
        ayuda.setFont(EstiloVisual.FUENTE_NORMAL.deriveFont(11f));
        ayuda.setForeground(EstiloVisual.TEXTO_SUAVE);
        ayuda.setAlignmentX(Component.LEFT_ALIGNMENT);
        ayuda.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        add(ayuda);
        add(Box.createVerticalStrut(6));

        for (Municipio m : municipios) {
            JCheckBox cb = new JCheckBox(m.getNombre(), true);
            cb.setOpaque(false);
            cb.setFont(EstiloVisual.FUENTE_NORMAL);
            cb.setToolTipText("Código DANE " + m.getCodigoDane());
            cb.setAlignmentX(Component.LEFT_ALIGNMENT);
            cb.addItemListener(e -> avisarCambio());
            casillas.put(m.getNombre(), cb);
            add(cb);
        }
        add(Box.createVerticalStrut(10));

        JPanel botones = new JPanel(new GridLayout(0, 1, 0, 6));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        JButton todos = EstiloVisual.crearBotonSecundario("Todos");
        todos.addActionListener(e -> marcar(null, true));
        botones.add(todos);
        if (municipioDominante != null && casillas.containsKey(municipioDominante)) {
            JButton sin = EstiloVisual.crearBotonAccion("Sin " + municipioDominante);
            sin.setToolTipText("<html>" + municipioDominante + " concentra la mayor parte del valor;<br>"
                    + "quítelo para comparar mejor a los demás municipios.</html>");
            sin.addActionListener(e -> marcar(municipioDominante, false));
            botones.add(sin);
        }
        JButton ninguno = EstiloVisual.crearBotonSecundario("Ninguno");
        ninguno.addActionListener(e -> {
            notificar = false;
            for (JCheckBox cb : casillas.values()) cb.setSelected(false);
            notificar = true;
            avisarCambio();
        });
        botones.add(ninguno);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, botones.getPreferredSize().height));
        add(botones);
        add(Box.createVerticalGlue());
    }

    /**
     * Marca todos los municipios; si {@code excepto} no es null, ese queda con el valor contrario.
     */
    private void marcar(String excepto, boolean valorExcepcion) {
        notificar = false;
        for (Map.Entry<String, JCheckBox> e : casillas.entrySet()) {
            boolean esExcepcion = e.getKey().equals(excepto);
            e.getValue().setSelected(esExcepcion ? valorExcepcion : true);
        }
        notificar = true;
        avisarCambio();
    }

    private void avisarCambio() {
        if (notificar && alCambiar != null) {
            alCambiar.run();
        }
    }

    /** Nombres de los municipios marcados, en el orden original. */
    public List<String> getSeleccionados() {
        List<String> lista = new ArrayList<>();
        for (Map.Entry<String, JCheckBox> e : casillas.entrySet()) {
            if (e.getValue().isSelected()) lista.add(e.getKey());
        }
        return lista;
    }
}
