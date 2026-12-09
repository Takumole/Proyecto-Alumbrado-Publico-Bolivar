package vista;

import datos.ValidadorRegistros;
import modelo.EstadoCalidad;
import modelo.Municipio;
import modelo.RegistroAlumbrado;
import modelo.TipoDato;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.List;

/**
 * Formulario para registrar un dato nuevo o corregir uno existente (RF-08).
 * Revisa el formato de los números antes de devolver el registro; las reglas de
 * negocio (rango, duplicados, municipio válido) las aplica luego el repositorio (RF-09).
 * El estado de calidad se calcula automáticamente con {@link EstadoCalidad#clasificar}.
 */
public class DialogoRegistro {
    private final Component padre;
    private final List<Municipio> municipios;
    private final RegistroAlumbrado base;
    private final String idNuevo;
    private final String idFuentePorDefecto;

    private final JComboBox<Municipio> cbMunicipio;
    private final JSpinner spAnio;
    private final JComboBox<String> cbEmpresa;
    private final JComboBox<String> cbTipoUsuario;
    private final JTextField txtSuscriptores = new JTextField(14);
    private final JTextField txtConsumo = new JTextField(14);
    private final JTextField txtFactConsumo = new JTextField(14);
    private final JTextField txtFactTotal = new JTextField(14);

    /**
     * @param base     registro a corregir, o null para uno nuevo
     * @param idNuevo  ID que tendrá el registro nuevo (se ignora al corregir)
     */
    public DialogoRegistro(Component padre, List<Municipio> municipios, List<String> empresas,
                           RegistroAlumbrado base, String idNuevo, String idFuentePorDefecto) {
        this.padre = padre;
        this.municipios = municipios;
        this.base = base;
        this.idNuevo = idNuevo;
        this.idFuentePorDefecto = idFuentePorDefecto;

        cbMunicipio = new JComboBox<>(municipios.toArray(new Municipio[0]));
        spAnio = new JSpinner(new SpinnerNumberModel(ValidadorRegistros.ANIO_MAXIMO,
                ValidadorRegistros.ANIO_MINIMO, ValidadorRegistros.ANIO_MAXIMO, 1));
        spAnio.setEditor(new JSpinner.NumberEditor(spAnio, "#"));
        cbEmpresa = new JComboBox<>(empresas.toArray(new String[0]));
        cbEmpresa.setEditable(true);
        cbTipoUsuario = new JComboBox<>(ValidadorRegistros.TIPOS_USUARIO);

        if (base != null) {
            for (Municipio m : municipios) {
                if (m.getCodigoDane().equals(base.getCodigoMunicipio())) cbMunicipio.setSelectedItem(m);
            }
            spAnio.setValue(base.getAnio());
            cbEmpresa.setSelectedItem(base.getEmpresa());
            cbTipoUsuario.setSelectedItem(base.getTipoUsuario());
            txtSuscriptores.setText(texto(base.getSuscriptores()));
            txtConsumo.setText(texto(base.getConsumoKwh()));
            txtFactConsumo.setText(texto(base.getFacturacionConsumo()));
            txtFactTotal.setText(texto(base.getFacturacionTotal()));
        } else {
            txtSuscriptores.setText("1");
            txtConsumo.setText("0");
            txtFactConsumo.setText("0");
            txtFactTotal.setText("0");
        }
    }

    /**
     * Muestra el formulario hasta que los datos tengan un formato válido o el usuario cancele.
     *
     * @return el registro construido, o null si se canceló
     */
    public RegistroAlumbrado mostrar() {
        String titulo = base == null ? "Nuevo registro (" + idNuevo + ")" : "Corregir registro " + base.getIdRegistro();
        JPanel panel = construirFormulario();
        while (true) {
            int opcion = JOptionPane.showConfirmDialog(padre, panel, titulo,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) {
                return null;
            }
            try {
                return construirRegistro();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(padre, ex.getMessage(), "Revise los datos", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private JPanel construirFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(6, 4, 6, 4));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        Object[][] filas = {
            {"Municipio:", cbMunicipio},
            {"Año (2015-2025):", spAnio},
            {"Empresa prestadora:", cbEmpresa},
            {"Tipo de usuario:", cbTipoUsuario},
            {"Suscriptores:", txtSuscriptores},
            {"Consumo (kWh):", txtConsumo},
            {"Facturación por consumo ($):", txtFactConsumo},
            {"Facturación total ($):", txtFactTotal},
        };
        for (int i = 0; i < filas.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.weightx = 0;
            p.add(new JLabel((String) filas[i][0]), c);
            c.gridx = 1;
            c.weightx = 1;
            p.add((Component) filas[i][1], c);
        }
        c.gridx = 0;
        c.gridy = filas.length;
        c.gridwidth = 2;
        p.add(EstiloVisual.etiquetaAyuda("<html>Números sin separador de miles (ej. 1234567,89 o 1234567.89).<br>"
                + "La facturación puede ser negativa (refacturación). El estado de calidad se calcula solo.</html>"), c);
        return p;
    }

    private RegistroAlumbrado construirRegistro() {
        Municipio m = (Municipio) cbMunicipio.getSelectedItem();
        if (m == null) {
            throw new IllegalArgumentException("Seleccione un municipio.");
        }
        int anio = ((Number) spAnio.getValue()).intValue();
        Object empSel = cbEmpresa.getEditor().getItem();
        String empresa = empSel == null ? "" : empSel.toString().trim();
        if (empresa.isEmpty()) {
            throw new IllegalArgumentException("Escriba o seleccione la empresa prestadora.");
        }
        String tipoUsuario = (String) cbTipoUsuario.getSelectedItem();
        double susc = parsearNumero(txtSuscriptores.getText(), "Suscriptores");
        double kwh = parsearNumero(txtConsumo.getText(), "Consumo (kWh)");
        double factCons = parsearNumero(txtFactConsumo.getText(), "Facturación por consumo");
        double factTot = parsearNumero(txtFactTotal.getText(), "Facturación total");
        String estado = EstadoCalidad.clasificar(tipoUsuario, kwh, factTot);

        if (base == null) {
            return new RegistroAlumbrado(idNuevo, m.getCodigoDane(), m.getNombre(), m.getDepartamento(), anio,
                    "MANUAL", empresa, tipoUsuario, "Alumbrado Publico", susc, kwh, factCons, factTot,
                    "kWh", "COP", estado, TipoDato.OBSERVADO, idFuentePorDefecto, 0);
        }
        String codigoEmpresa = empresa.equalsIgnoreCase(base.getEmpresa()) ? base.getCodigoEmpresa() : "MANUAL";
        return new RegistroAlumbrado(base.getIdRegistro(), m.getCodigoDane(), m.getNombre(), m.getDepartamento(), anio,
                codigoEmpresa, empresa, tipoUsuario, base.getEstrato(), susc, kwh, factCons, factTot,
                base.getUnidadConsumo(), base.getUnidadMoneda(), estado, base.getTipoDato(), base.getIdFuente(),
                base.getFilaOrigen());
    }

    /**
     * Convierte texto a número aceptando coma o punto decimal ("1234,5" o "1234.5")
     * y separadores de miles cuando no hay ambigüedad ("1.234.567,8" o "1,234,567.8").
     *
     * @throws IllegalArgumentException con un mensaje claro si el texto no es un número
     */
    public static double parsearNumero(String texto, String campo) {
        String t = texto == null ? "" : texto.trim().replace(" ", "").replace("$", "");
        if (t.isEmpty()) {
            throw new IllegalArgumentException(campo + ": el valor es obligatorio.");
        }
        int comas = t.length() - t.replace(",", "").length();
        int puntos = t.length() - t.replace(".", "").length();
        if (comas > 0 && puntos > 0) {
            // El último separador que aparece es el decimal.
            t = t.lastIndexOf(',') > t.lastIndexOf('.') ? t.replace(".", "").replace(',', '.') : t.replace(",", "");
        } else if (comas > 1) {
            t = t.replace(",", "");
        } else if (comas == 1) {
            t = t.replace(',', '.');
        } else if (puntos > 1) {
            t = t.replace(".", "");
        }
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v)) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(campo + ": '" + texto.trim() + "' no es un número válido.");
        }
    }

    /** Texto exacto del número (sin redondear), para no generar cambios falsos al corregir. */
    private static String texto(double v) {
        String s = BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
        return "-0".equals(s) ? "0" : s;
    }
}
