package vista;

import datos.RepositorioDatos;
import datos.ResultadoImportacion;
import datos.ValidadorRegistros;
import modelo.ConceptoAnalisis;
import modelo.DatosReporte;
import modelo.EstadoCalidad;
import modelo.FuenteInformacion;
import modelo.HallazgoCalidad;
import modelo.IndicadorAnual;
import modelo.Municipio;
import modelo.RegistroAlumbrado;
import modelo.ResumenMunicipio;
import reportes.ExportadorReportes;
import servicio.Formateador;
import servicio.ServicioAnalisis;
import servicio.ServicioAutenticacion;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Interfaz gráfica principal en Java Swing con 7 vistas:
 * Inicio (Dashboard), Consulta de Municipios, Análisis Gráfico, Mapa Territorial,
 * Detalle Municipal, Reportes y Gestión/Calidad de Datos.
 * <p>
 * Los filtros superiores (concepto y años) se aplican al instante en todas las vistas.
 */
public class VentanaPrincipal extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNAS_REGISTRO = {
        "ID", "Año", "Municipio", "Empresa", "Tipo usuario",
        "Consumo (kWh)", "Fact. consumo", "Fact. total", "Estado de calidad", "Fuente"
    };
    private static final Class<?>[] TIPOS_REGISTRO = {
        String.class, Integer.class, String.class, String.class, String.class,
        Double.class, Double.class, Double.class, String.class, String.class
    };
    private static final int COL_ESTADO_REGISTRO = 8;
    private static final String CARPETA_REPORTES = "reportes_generados";

    private final RepositorioDatos repositorio;
    private final ServicioAnalisis analisis;
    private final ServicioAutenticacion auth;
    private final ExportadorReportes exportador = new ExportadorReportes();
    private final String municipioDominante;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel panelContenido = new JPanel(cardLayout);
    private final Map<String, JButton> botonesMenu = new LinkedHashMap<>();
    private boolean ajustandoFiltros = false;

    // Filtros globales
    private JComboBox<ConceptoAnalisis> cbConcepto;
    private JComboBox<Integer> cbAnioIni;
    private JComboBox<Integer> cbAnioFin;

    // Inicio
    private JLabel lblKpiTotal;
    private JLabel lblKpiVariacion;
    private JLabel lblKpiPico;
    private JLabel lblKpiCalidad;
    private PanelGraficoLineas graficoInicio;
    private PanelGraficoBarras graficoBarrasInicio;

    // Consulta de municipios
    private JComboBox<String> cbMunFiltro;
    private JTextField txtBuscar;
    private JLabel lblConteoConsulta;
    private ModeloTablaSoloLectura modeloResumen;
    private TablaDatos tblResumen;
    private final List<RenderizadorNumerico> renderValoresResumen = new ArrayList<>();
    private ModeloTablaSoloLectura modeloDetalle;

    // Gráficos
    private PanelSelectorMunicipios selectorMunicipios;
    private JLabel lblNotaGraficos;
    private PanelGraficoLineas graficoMultiLineas;
    private PanelGraficoBarras graficoComparacion;
    private PanelGraficoBarras graficoVarAnual;

    // Mapa
    private JComboBox<Integer> cbAnioMapa;
    private PanelMapaBolivar panelMapa;

    // Detalle municipal
    private JComboBox<String> cbMunDetalle;
    private JEditorPane panelResumenDetalle;
    private PanelGraficoLineas graficoDetalleMun;
    private ModeloTablaSoloLectura modeloIndicadores;
    private TablaDatos tblIndicadores;
    private RenderizadorNumerico renderValorIndicador;
    private ModeloTablaSoloLectura modeloSustento;
    private JComponent contenedorSustento;

    // Reportes y calidad
    private JEditorPane panelFuente;
    private JLabel lblResumenHallazgos;
    private ModeloTablaSoloLectura modeloHallazgos;
    private TablaDatos tblHallazgos;

    // Gestión
    private JLabel lblEstadoSesion;
    private JButton btnLogin;
    private JButton btnLogout;
    private JButton btnNuevo;
    private JButton btnCorregir;
    private JButton btnImportar;
    private JTextField txtBuscarGestion;
    private ModeloTablaSoloLectura modeloGestion;
    private TablaDatos tblGestion;
    private ModeloTablaSoloLectura modeloHistorial;

    // Barra de estado y sesión
    private JLabel lblBarraEstado;
    private JButton btnChipSesion;

    public VentanaPrincipal(RepositorioDatos repositorio) {
        this.repositorio = repositorio;
        this.analisis = new ServicioAnalisis(repositorio);
        this.auth = new ServicioAutenticacion(repositorio);
        this.municipioDominante = calcularMunicipioDominante();

        ToolTipManager.sharedInstance().setInitialDelay(250);
        ToolTipManager.sharedInstance().setDismissDelay(15000);

        setTitle("Sistema de Análisis del Alumbrado Público — Norte Bolivarense (Grupo 1, 2015–2025)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearBarraEstado(), BorderLayout.SOUTH);

        panelContenido.setBackground(EstiloVisual.FONDO_APP);
        panelContenido.add(crearPanelInicio(), "INICIO");
        panelContenido.add(crearPanelMunicipios(), "MUNICIPIOS");
        panelContenido.add(crearPanelGraficos(), "GRAFICOS");
        panelContenido.add(crearPanelMapa(), "MAPA");
        panelContenido.add(crearPanelDetalle(), "DETALLE");
        panelContenido.add(crearPanelReportes(), "REPORTES");
        panelContenido.add(crearPanelGestion(), "GESTION");

        add(panelContenido, BorderLayout.CENTER);
        actualizarTodo();
        actualizarGestion();
        mostrarVista("INICIO");
    }

    /** Municipio con mayor facturación total 2015-2025 (Cartagena en los datos actuales). */
    private String calcularMunicipioDominante() {
        Map<String, Double> totales = analisis.calcularTotalesPeriodoPorMunicipio(null,
                ValidadorRegistros.ANIO_MINIMO, ValidadorRegistros.ANIO_MAXIMO, ConceptoAnalisis.FACTURACION_TOTAL);
        String mayor = null;
        double max = Double.NEGATIVE_INFINITY;
        for (Map.Entry<String, Double> e : totales.entrySet()) {
            if (e.getValue() > max) {
                max = e.getValue();
                mayor = e.getKey();
            }
        }
        return mayor;
    }

    // =========================================================== estructura general

    /**
     * Encabezado en tres franjas: identidad del sistema (con el ícono del farol y el estado
     * de la sesión), pestañas de navegación y la franja de filtros globales.
     */
    private JPanel crearEncabezado() {
        JPanel encabezado = new JPanel();
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.add(crearFranjaIdentidad());
        encabezado.add(crearFranjaPestanas());
        encabezado.add(crearFranjaFiltros());
        return encabezado;
    }

    private JPanel crearFranjaIdentidad() {
        JPanel franja = new JPanel(new BorderLayout());
        franja.setBackground(Color.WHITE);
        franja.setBorder(new EmptyBorder(10, 20, 2, 20));

        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        marca.setOpaque(false);
        marca.add(new JLabel(EstiloVisual.crearIconoFarol(42)));
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 0));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Sistema de Análisis del Alumbrado Público");
        titulo.setFont(EstiloVisual.FUENTE_TITULO);
        titulo.setForeground(EstiloVisual.GRAFITO);
        JLabel subtitulo = new JLabel("Norte Bolivarense · Grupo 1 · Vigencias 2015–2025 · Datos oficiales SUI – Superservicios");
        subtitulo.setFont(EstiloVisual.FUENTE_NORMAL);
        subtitulo.setForeground(EstiloVisual.TEXTO_SUAVE);
        textos.add(titulo);
        textos.add(subtitulo);
        marca.add(textos);
        franja.add(marca, BorderLayout.WEST);

        btnChipSesion = EstiloVisual.crearBotonRedondeado(" ", EstiloVisual.FONDO_FRANJA, EstiloVisual.GRAFITO, SwingConstants.CENTER);
        btnChipSesion.setFont(EstiloVisual.FUENTE_NORMAL);
        btnChipSesion.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnChipSesion.setToolTipText("Ir a Gestión de datos para iniciar o cerrar sesión");
        btnChipSesion.addActionListener(e -> mostrarVista("GESTION"));
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        derecha.setOpaque(false);
        derecha.add(btnChipSesion);
        franja.add(derecha, BorderLayout.EAST);
        return franja;
    }

    private JPanel crearFranjaPestanas() {
        JPanel franja = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        franja.setBackground(Color.WHITE);
        franja.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, EstiloVisual.BORDE),
                new EmptyBorder(0, 14, 0, 14)));
        String[][] items = {
            {"Inicio", "INICIO"},
            {"Consulta", "MUNICIPIOS"},
            {"Gráficos", "GRAFICOS"},
            {"Mapa", "MAPA"},
            {"Detalle municipal", "DETALLE"},
            {"Reportes y calidad", "REPORTES"},
            {"Gestión de datos", "GESTION"}
        };
        for (String[] it : items) {
            JButton pestana = EstiloVisual.crearPestana(it[0]);
            pestana.addActionListener(e -> mostrarVista(it[1]));
            botonesMenu.put(it[1], pestana);
            franja.add(pestana);
        }
        return franja;
    }

    private JPanel crearFranjaFiltros() {
        JPanel franja = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
        franja.setBackground(EstiloVisual.FONDO_FRANJA);
        franja.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, EstiloVisual.BORDE),
                new EmptyBorder(0, 14, 0, 14)));

        cbConcepto = new JComboBox<>(ConceptoAnalisis.values());
        cbAnioIni = new JComboBox<>();
        cbAnioFin = new JComboBox<>();
        for (int a = ValidadorRegistros.ANIO_MINIMO; a <= ValidadorRegistros.ANIO_MAXIMO; a++) {
            cbAnioIni.addItem(a);
            cbAnioFin.addItem(a);
        }
        cbAnioIni.setSelectedItem(ValidadorRegistros.ANIO_MINIMO);
        cbAnioFin.setSelectedItem(ValidadorRegistros.ANIO_MAXIMO);
        cbConcepto.setPreferredSize(new Dimension(215, 28));
        cbAnioIni.setPreferredSize(new Dimension(78, 28));
        cbAnioFin.setPreferredSize(new Dimension(78, 28));
        cbConcepto.setToolTipText("Variable del SUI que se analiza en todas las vistas");
        cbAnioIni.setToolTipText("Primer año del intervalo (RF-03)");
        cbAnioFin.setToolTipText("Último año del intervalo (RF-03); para un solo año, elija el mismo en ambos");

        cbConcepto.addActionListener(e -> aplicarFiltros(null));
        cbAnioIni.addActionListener(e -> aplicarFiltros(cbAnioIni));
        cbAnioFin.addActionListener(e -> aplicarFiltros(cbAnioFin));

        JButton btnRestablecer = EstiloVisual.crearBotonSecundario("Restablecer");
        btnRestablecer.setToolTipText("Volver a Facturación total, 2015–2025");
        btnRestablecer.addActionListener(e -> restablecerFiltros());

        franja.add(EstiloVisual.etiquetaFiltro("Analizar:"));
        franja.add(cbConcepto);
        franja.add(Box.createHorizontalStrut(8));
        franja.add(EstiloVisual.etiquetaFiltro("Desde"));
        franja.add(cbAnioIni);
        franja.add(EstiloVisual.etiquetaFiltro("hasta"));
        franja.add(cbAnioFin);
        franja.add(Box.createHorizontalStrut(8));
        franja.add(btnRestablecer);
        franja.add(EstiloVisual.etiquetaAyuda("   Los filtros se aplican al instante en todas las vistas."));
        return franja;
    }

    /**
     * Aplica los filtros al instante. Si el intervalo queda invertido, ajusta el otro año
     * en lugar de mostrar un error.
     */
    private void aplicarFiltros(JComboBox<Integer> origen) {
        if (ajustandoFiltros) return;
        ajustandoFiltros = true;
        try {
            int ini = anioIni();
            int fin = anioFin();
            if (ini > fin) {
                if (origen == cbAnioFin) {
                    cbAnioIni.setSelectedItem(fin);
                } else {
                    cbAnioFin.setSelectedItem(ini);
                }
            }
            if (cbAnioMapa != null) {
                cbAnioMapa.setSelectedItem(anioFin());
            }
        } finally {
            ajustandoFiltros = false;
        }
        actualizarTodo();
    }

    private void restablecerFiltros() {
        ajustandoFiltros = true;
        try {
            cbConcepto.setSelectedItem(ConceptoAnalisis.FACTURACION_TOTAL);
            cbAnioIni.setSelectedItem(ValidadorRegistros.ANIO_MINIMO);
            cbAnioFin.setSelectedItem(ValidadorRegistros.ANIO_MAXIMO);
        } finally {
            ajustandoFiltros = false;
        }
        aplicarFiltros(null);
    }

    private int anioIni() {
        return (Integer) cbAnioIni.getSelectedItem();
    }

    private int anioFin() {
        return (Integer) cbAnioFin.getSelectedItem();
    }

    private ConceptoAnalisis concepto() {
        return (ConceptoAnalisis) cbConcepto.getSelectedItem();
    }

    /** Cambia de vista y marca la pestaña activa. */
    private void mostrarVista(String clave) {
        cardLayout.show(panelContenido, clave);
        for (Map.Entry<String, JButton> e : botonesMenu.entrySet()) {
            EstiloVisual.marcarPestana(e.getValue(), e.getKey().equals(clave));
        }
    }

    private JPanel crearBarraEstado() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(EstiloVisual.FONDO_FRANJA);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, EstiloVisual.BORDE), new EmptyBorder(4, 20, 4, 20)));
        lblBarraEstado = new JLabel(" ");
        lblBarraEstado.setFont(EstiloVisual.FUENTE_NORMAL.deriveFont(11f));
        lblBarraEstado.setForeground(EstiloVisual.GRAFITO_SUAVE);
        barra.add(lblBarraEstado, BorderLayout.WEST);
        return barra;
    }

    private void actualizarBarraEstado() {
        List<FuenteInformacion> fuentes = repositorio.obtenerFuentes();
        String fuente = fuentes.isEmpty() ? "sin fuente" : "SUI (consulta " + fuentes.get(0).getFechaConsulta() + ")";
        int adv = repositorio.obtenerAdvertenciasCarga().size();
        lblBarraEstado.setText(repositorio.obtenerRegistros().size() + " registros · "
                + analisis.getMunicipios().size() + " municipios · Fuente: " + fuente
                + (adv > 0 ? " · " + adv + " advertencias de carga" : "")
                + "   |   Sesión: " + auth.describirSesion());
        boolean activa = auth.haySesionActiva();
        btnChipSesion.setText(activa ? "● " + auth.getUsuarioActivo().getNombreCompleto() + " · " + auth.getUsuarioActivo().getRol()
                : "○ Sin sesión · solo consulta");
        EstiloVisual.cambiarFondo(btnChipSesion, auth.puedeModificarDatos() ? EstiloVisual.AMBAR_CLARO : EstiloVisual.FONDO_FRANJA);
    }

    // =========================================================== vistas

    private JPanel crearPanelInicio() {
        JPanel p = panelVista(new BorderLayout(12, 12));

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 12));
        kpis.setOpaque(false);
        lblKpiTotal = new JLabel("-");
        lblKpiVariacion = new JLabel("-");
        lblKpiPico = new JLabel("-");
        lblKpiCalidad = new JLabel("-");
        kpis.add(crearTarjetaKpi("Acumulado del período", lblKpiTotal, EstiloVisual.VERDE_AZULADO,
                "Suma del concepto en los 7 municipios durante el intervalo elegido"));
        kpis.add(crearTarjetaKpi("Variación acumulada", lblKpiVariacion, EstiloVisual.AMBAR_LUZ,
                "Cambio porcentual entre el primer y el último año del intervalo"));
        kpis.add(crearTarjetaKpi("Vigencia pico del grupo", lblKpiPico, EstiloVisual.GRAFITO_SUAVE,
                "Año con el mayor valor del concepto"));
        kpis.add(crearTarjetaKpi("Observaciones de calidad", lblKpiCalidad, new Color(220, 38, 38),
                "Registros con cero, negativo o SIN DATO (detalle en Reportes y Calidad)"));
        p.add(kpis, BorderLayout.NORTH);

        JPanel graficos = new JPanel(new GridLayout(1, 2, 12, 12));
        graficos.setOpaque(false);
        graficoInicio = new PanelGraficoLineas();
        graficoBarrasInicio = new PanelGraficoBarras();
        graficoBarrasInicio.setAlSeleccionar(m -> abrirDetalle(m, null));
        graficoInicio.setBorder(EstiloVisual.bordeSimple());
        graficoBarrasInicio.setBorder(EstiloVisual.bordeSimple());
        graficos.add(graficoInicio);
        graficos.add(graficoBarrasInicio);
        p.add(graficos, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelMunicipios() {
        JPanel p = panelVista(new BorderLayout(10, 10));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        barra.setOpaque(false);
        cbMunFiltro = new JComboBox<>();
        cbMunFiltro.addItem("Todos");
        for (Municipio m : analisis.getMunicipios()) cbMunFiltro.addItem(m.getNombre());
        cbMunFiltro.addActionListener(e -> actualizarTablasConsulta());
        txtBuscar = new JTextField(20);
        txtBuscar.setToolTipText("Filtra mientras escribe: ID, empresa, tipo de usuario, estado de calidad o año");
        txtBuscar.getDocument().addDocumentListener(alCambiarTexto(this::actualizarTablasConsulta));
        JButton btnLimpiar = EstiloVisual.crearBotonSecundario("Limpiar");
        btnLimpiar.addActionListener(e -> {
            cbMunFiltro.setSelectedItem("Todos");
            txtBuscar.setText("");
        });
        lblConteoConsulta = EstiloVisual.etiquetaAyuda("");

        barra.add(new JLabel("Municipio (RF-02):"));
        barra.add(cbMunFiltro);
        barra.add(new JLabel("Buscar:"));
        barra.add(txtBuscar);
        barra.add(btnLimpiar);
        barra.add(lblConteoConsulta);
        p.add(barra, BorderLayout.NORTH);

        modeloResumen = new ModeloTablaSoloLectura(new String[]{
            "DANE", "Municipio", "Valor inicial", "Valor final", "Total del período",
            "Promedio anual", "Vigencias", "Var. acumulada", "Part. final", "Obs. calidad"
        }, new Class<?>[]{String.class, String.class, Double.class, Double.class, Double.class,
            Double.class, Integer.class, Double.class, Double.class, Integer.class});
        tblResumen = new TablaDatos(modeloResumen);
        for (int c = 2; c <= 5; c++) {
            renderValoresResumen.add(tblResumen.usarFormato(c, RenderizadorNumerico.Formato.MONEDA));
        }
        tblResumen.usarFormato(7, RenderizadorNumerico.Formato.PORCENTAJE);
        tblResumen.usarFormato(8, RenderizadorNumerico.Formato.PARTICIPACION);
        tblResumen.setToolTipText("Doble clic en un municipio para abrir su detalle");
        tblResumen.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tblResumen.getFilaModeloSeleccionada();
                if (e.getClickCount() == 2 && fila >= 0) {
                    abrirDetalle((String) modeloResumen.getValueAt(fila, 1), null);
                }
            }
        });

        modeloDetalle = new ModeloTablaSoloLectura(COLUMNAS_REGISTRO, TIPOS_REGISTRO);
        TablaDatos tblDetalle = crearTablaRegistros(modeloDetalle);

        JScrollPane sp1 = new JScrollPane(tblResumen);
        sp1.setBorder(EstiloVisual.bordeTitulado("Resumen comparativo por municipio (valores calculados · RF-04) — doble clic para ver el detalle"));
        JScrollPane sp2 = new JScrollPane(tblDetalle);
        sp2.setBorder(EstiloVisual.bordeTitulado("Registros históricos del SUI (valores observados · RF-01) — en rojo: con observaciones de calidad"));
        p.add(dividir(sp1, sp2, 0.42), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelGraficos() {
        JPanel p = panelVista(new BorderLayout(12, 12));
        selectorMunicipios = new PanelSelectorMunicipios(analisis.getMunicipios(), municipioDominante,
                this::actualizarGraficosComparativos);
        p.add(selectorMunicipios, BorderLayout.WEST);

        lblNotaGraficos = EstiloVisual.etiquetaAyuda(" ");
        p.add(lblNotaGraficos, BorderLayout.NORTH);

        graficoMultiLineas = new PanelGraficoLineas();
        graficoComparacion = new PanelGraficoBarras();
        graficoComparacion.setAlSeleccionar(m -> abrirDetalle(m, null));
        graficoVarAnual = new PanelGraficoBarras();
        graficoMultiLineas.setBorder(EstiloVisual.bordeSimple());
        graficoComparacion.setBorder(EstiloVisual.bordeSimple());
        graficoVarAnual.setBorder(EstiloVisual.bordeSimple());

        JPanel abajo = new JPanel(new GridLayout(1, 2, 12, 12));
        abajo.setOpaque(false);
        abajo.add(graficoComparacion);
        abajo.add(graficoVarAnual);
        JPanel centro = new JPanel(new GridLayout(2, 1, 12, 12));
        centro.setOpaque(false);
        centro.add(graficoMultiLineas);
        centro.add(abajo);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelMapa() {
        JPanel p = panelVista(new BorderLayout(10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        cbAnioMapa = new JComboBox<>();
        for (int a = ValidadorRegistros.ANIO_MINIMO; a <= ValidadorRegistros.ANIO_MAXIMO; a++) cbAnioMapa.addItem(a);
        cbAnioMapa.setSelectedItem(ValidadorRegistros.ANIO_MAXIMO);
        cbAnioMapa.setPreferredSize(new Dimension(78, 28));
        cbAnioMapa.addActionListener(e -> actualizarMapa());
        top.add(new JLabel("Vigencia en el mapa:"));
        top.add(cbAnioMapa);
        top.add(EstiloVisual.etiquetaAyuda("  (se sincroniza con el año 'Hasta' y puede cambiarse aquí)"));
        p.add(top, BorderLayout.NORTH);

        panelMapa = new PanelMapaBolivar(analisis.getMunicipios(), nombreMun -> abrirDetalle(nombreMun, null));
        panelMapa.setBorder(EstiloVisual.bordeSimple());
        p.add(panelMapa, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelDetalle() {
        JPanel p = panelVista(new BorderLayout(10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        cbMunDetalle = new JComboBox<>();
        for (Municipio m : analisis.getMunicipios()) cbMunDetalle.addItem(m.getNombre());
        cbMunDetalle.addActionListener(e -> actualizarDetalleMunicipal());
        top.add(new JLabel("Seleccionar municipio:"));
        top.add(cbMunDetalle);
        top.add(EstiloVisual.etiquetaAyuda("  Seleccione un año en la tabla de indicadores para ver los registros que lo sustentan (RF-07)."));
        p.add(top, BorderLayout.NORTH);

        JPanel sup = new JPanel(new GridLayout(1, 2, 12, 12));
        sup.setOpaque(false);
        panelResumenDetalle = crearPanelHtml();
        graficoDetalleMun = new PanelGraficoLineas();
        graficoDetalleMun.setBorder(EstiloVisual.bordeSimple());
        JScrollPane spResumen = new JScrollPane(panelResumenDetalle);
        spResumen.setBorder(EstiloVisual.bordeSimple());
        sup.add(spResumen);
        sup.add(graficoDetalleMun);

        modeloIndicadores = new ModeloTablaSoloLectura(new String[]{
            "Año", "Valor anual", "Variación anual", "Participación", "Registros", "Obs.", "Nota de cálculo"
        }, new Class<?>[]{Integer.class, Double.class, Double.class, Double.class, Integer.class, Integer.class, String.class});
        tblIndicadores = new TablaDatos(modeloIndicadores);
        renderValorIndicador = tblIndicadores.usarFormato(1, RenderizadorNumerico.Formato.MONEDA);
        tblIndicadores.usarFormato(2, RenderizadorNumerico.Formato.PORCENTAJE);
        tblIndicadores.usarFormato(3, RenderizadorNumerico.Formato.PARTICIPACION);
        tblIndicadores.setAnchos(0, 0, 0, 0, 0, 0, 230);
        tblIndicadores.setResaltador(f -> ((Integer) modeloIndicadores.getValueAt(f, 5)) > 0);
        tblIndicadores.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualizarSustento();
        });

        modeloSustento = new ModeloTablaSoloLectura(COLUMNAS_REGISTRO, TIPOS_REGISTRO);
        TablaDatos tblSustento = crearTablaRegistros(modeloSustento);

        JScrollPane spInd = new JScrollPane(tblIndicadores);
        spInd.setBorder(EstiloVisual.bordeTitulado("Indicadores anuales (en rojo: vigencias con observaciones)"));
        JScrollPane spSus = new JScrollPane(tblSustento);
        spSus.setBorder(EstiloVisual.bordeTitulado("Registros que sustentan el indicador"));
        contenedorSustento = spSus;

        JSplitPane abajo = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, spInd, spSus);
        abajo.setResizeWeight(0.5);
        abajo.setBorder(null);
        abajo.setOpaque(false);
        p.add(dividir(sup, abajo, 0.5), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelReportes() {
        JPanel p = panelVista(new BorderLayout(12, 12));

        JPanel norte = new JPanel(new BorderLayout(12, 8));
        norte.setOpaque(false);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        botones.setBackground(Color.WHITE);
        botones.setBorder(EstiloVisual.bordeTitulado("Exportar el período y concepto seleccionados (RF-10)"));
        JButton btnCsv = crearBotonAccion("Exportar CSV");
        JButton btnXls = crearBotonAccion("Exportar Excel (.xls)");
        JButton btnPdf = crearBotonAccion("Generar informe PDF");
        btnCsv.setToolTipText("Tabla resumen por municipio, separada por comas y con punto decimal");
        btnXls.setToolTipText("Libro con 4 hojas: Resumen, Serie anual, Calidad de datos y Fuente");
        btnPdf.setToolTipText("Informe de varias páginas con tablas, participación y todas las observaciones");
        btnCsv.addActionListener(e -> ejecutarExportacion("csv"));
        btnXls.addActionListener(e -> ejecutarExportacion("xls"));
        btnPdf.addActionListener(e -> ejecutarExportacion("pdf"));
        botones.add(btnCsv);
        botones.add(btnXls);
        botones.add(btnPdf);
        norte.add(botones, BorderLayout.NORTH);

        panelFuente = crearPanelHtml();
        JScrollPane spFuente = new JScrollPane(panelFuente);
        spFuente.setBorder(EstiloVisual.bordeTitulado("Documentación de la fuente (RF-12)"));
        spFuente.setPreferredSize(new Dimension(0, 150));
        norte.add(spFuente, BorderLayout.CENTER);
        p.add(norte, BorderLayout.NORTH);

        modeloHallazgos = new ModeloTablaSoloLectura(new String[]{
            "Tipo", "ID", "Año", "Municipio", "Empresa", "Tipo usuario",
            "Variables afectadas", "Descripción", "Consumo (kWh)", "Fact. total"
        }, new Class<?>[]{String.class, String.class, Integer.class, String.class, String.class, String.class,
            String.class, String.class, Double.class, Double.class});
        tblHallazgos = new TablaDatos(modeloHallazgos);
        tblHallazgos.usarFormato(8, RenderizadorNumerico.Formato.KWH);
        tblHallazgos.usarFormato(9, RenderizadorNumerico.Formato.MONEDA);
        tblHallazgos.setResaltador(f -> {
            Object v = modeloHallazgos.getValueAt(f, 9);
            return v instanceof Double && (Double) v < 0;
        });
        tblHallazgos.setToolTipText("Doble clic para abrir el municipio y el año en el Detalle Municipal");
        tblHallazgos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tblHallazgos.getFilaModeloSeleccionada();
                if (e.getClickCount() == 2 && fila >= 0) {
                    abrirDetalle((String) modeloHallazgos.getValueAt(fila, 3), (Integer) modeloHallazgos.getValueAt(fila, 2));
                }
            }
        });

        JPanel centro = new JPanel(new BorderLayout(4, 4));
        centro.setOpaque(false);
        lblResumenHallazgos = new JLabel(" ");
        lblResumenHallazgos.setFont(EstiloVisual.FUENTE_NEGRITA);
        centro.add(lblResumenHallazgos, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(tblHallazgos);
        sp.setBorder(EstiloVisual.bordeTitulado("Faltantes y observaciones de calidad (RF-11) — en rojo: facturación negativa"));
        centro.add(sp, BorderLayout.CENTER);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelGestion() {
        JPanel p = panelVista(new BorderLayout(12, 12));

        JPanel sesion = new JPanel(new BorderLayout(8, 6));
        sesion.setBackground(Color.WHITE);
        sesion.setBorder(EstiloVisual.bordeTitulado("Control de acceso y gestión de datos (RF-08)"));
        lblEstadoSesion = new JLabel(" ");
        lblEstadoSesion.setFont(EstiloVisual.FUENTE_NEGRITA);
        sesion.add(lblEstadoSesion, BorderLayout.NORTH);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        acciones.setOpaque(false);
        btnLogin = crearBotonAccion("Iniciar sesión");
        btnLogin.addActionListener(e -> mostrarDialogoLogin());
        btnLogout = EstiloVisual.crearBotonSecundario("Cerrar sesión");
        btnLogout.addActionListener(e -> {
            auth.cerrarSesion();
            actualizarGestion();
        });
        btnNuevo = crearBotonAccion("Registrar nuevo dato");
        btnNuevo.addActionListener(e -> mostrarDialogoNuevoRegistro());
        btnCorregir = crearBotonAccion("Corregir registro seleccionado");
        btnCorregir.addActionListener(e -> corregirRegistroSeleccionado());
        btnImportar = crearBotonAccion("Importar CSV…");
        btnImportar.setToolTipText("CSV con las mismas 19 columnas de data/registros_alumbrado.csv");
        btnImportar.addActionListener(e -> importarCsv());
        acciones.add(btnLogin);
        acciones.add(btnLogout);
        acciones.add(Box.createHorizontalStrut(16));
        acciones.add(btnNuevo);
        acciones.add(btnCorregir);
        acciones.add(btnImportar);
        sesion.add(acciones, BorderLayout.CENTER);
        sesion.add(EstiloVisual.etiquetaAyuda("Solo el rol ADMINISTRADOR modifica datos. Cada cambio se valida (RF-09) y queda en "
                + "data/historial_cambios.csv. El archivo original del SUI (data/fuente_original) nunca se modifica."), BorderLayout.SOUTH);
        p.add(sesion, BorderLayout.NORTH);

        JPanel registros = new JPanel(new BorderLayout(4, 4));
        registros.setOpaque(false);
        JPanel buscar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buscar.setOpaque(false);
        txtBuscarGestion = new JTextField(22);
        txtBuscarGestion.getDocument().addDocumentListener(alCambiarTexto(this::actualizarTablaGestion));
        buscar.add(new JLabel("Buscar registro:"));
        buscar.add(txtBuscarGestion);
        registros.add(buscar, BorderLayout.NORTH);
        modeloGestion = new ModeloTablaSoloLectura(COLUMNAS_REGISTRO, TIPOS_REGISTRO);
        tblGestion = crearTablaRegistros(modeloGestion);
        tblGestion.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && auth.puedeModificarDatos()) corregirRegistroSeleccionado();
            }
        });
        JScrollPane spReg = new JScrollPane(tblGestion);
        spReg.setBorder(EstiloVisual.bordeTitulado("Registros almacenados (2015–2025) — seleccione uno para corregirlo"));
        registros.add(spReg, BorderLayout.CENTER);

        modeloHistorial = new ModeloTablaSoloLectura(new String[]{"Fecha y hora", "Usuario", "Acción", "ID registro", "Detalle del cambio"},
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class});
        TablaDatos tblHistorial = new TablaDatos(modeloHistorial);
        tblHistorial.setAnchos(0, 0, 0, 0, 420);
        JScrollPane spHist = new JScrollPane(tblHistorial);
        spHist.setBorder(EstiloVisual.bordeTitulado("Historial de cambios (trazabilidad)"));

        p.add(dividir(registros, spHist, 0.62), BorderLayout.CENTER);
        return p;
    }

    // =========================================================== actualización de datos

    private void actualizarTodo() {
        int ini = anioIni();
        int fin = anioFin();
        ConceptoAnalisis concepto = concepto();

        List<IndicadorAnual> serieGrupo = analisis.calcularSerieGrupo(ini, fin, concepto);
        double total = 0;
        IndicadorAnual pico = null;
        for (IndicadorAnual ind : serieGrupo) {
            total += ind.getValor();
            if (pico == null || ind.getValor() > pico.getValor()) pico = ind;
        }
        Double varAcum = serieGrupo.size() >= 2
                ? ServicioAnalisis.variacionEntre(serieGrupo.get(0), serieGrupo.get(serieGrupo.size() - 1))
                : null;
        int anomalias = 0;
        for (HallazgoCalidad h : analisis.obtenerHallazgos(ini, fin)) {
            if (!h.esFaltante()) anomalias++;
        }

        lblKpiTotal.setText(Formateador.valor(total, concepto));
        lblKpiVariacion.setText(Formateador.porcentaje(varAcum) + (serieGrupo.size() >= 2 ? "  (" + ini + "–" + fin + ")" : ""));
        lblKpiPico.setText(pico == null ? "-" : pico.getAnio() + "  (" + Formateador.abreviar(pico.getValor(), concepto.isMonetario()) + ")");
        lblKpiCalidad.setText(anomalias + " registros");

        Map<String, List<IndicadorAnual>> mapInicio = new LinkedHashMap<>();
        mapInicio.put("Total Norte Bolivarense", serieGrupo);
        graficoInicio.actualizarDatos("Evolución anual del grupo (" + concepto.getEtiqueta() + ")", concepto, mapInicio);

        graficoBarrasInicio.actualizarDatos("Comparación entre municipios (" + fin + ")",
                ordenarDescendente(analisis.obtenerValoresPorMunicipioEnAnio(fin, concepto)), false, concepto.isMonetario());
        graficoBarrasInicio.setAyuda("Clic en una barra para ver el detalle del municipio");

        actualizarGraficosComparativos();
        actualizarTablasConsulta();
        actualizarMapa();
        actualizarDetalleMunicipal();
        actualizarDiagnosticoCalidad();
        actualizarBarraEstado();
    }

    /** Gráficos de la vista "Análisis Gráfico" para los municipios marcados (RF-05 y RF-06). */
    private void actualizarGraficosComparativos() {
        int ini = anioIni();
        int fin = anioFin();
        ConceptoAnalisis concepto = concepto();
        List<String> seleccion = selectorMunicipios.getSeleccionados();

        Map<String, List<IndicadorAnual>> multi = seleccion.isEmpty()
                ? new LinkedHashMap<String, List<IndicadorAnual>>()
                : analisis.calcularSeriesMunicipales(seleccion, ini, fin, concepto);
        graficoMultiLineas.actualizarDatos("Evolución por municipio (" + ini + "–" + fin + ") · " + seleccion.size()
                + " de " + analisis.getMunicipios().size() + " seleccionados", concepto, multi);

        Map<String, Double> totales = seleccion.isEmpty()
                ? new LinkedHashMap<String, Double>()
                : analisis.calcularTotalesPeriodoPorMunicipio(seleccion, ini, fin, concepto);
        graficoComparacion.actualizarDatos("Total " + ini + "–" + fin + " por municipio seleccionado",
                ordenarDescendente(totales), false, concepto.isMonetario());
        graficoComparacion.setAyuda("Clic en una barra para ver el detalle");

        Map<String, Double> varAnualMap = new LinkedHashMap<>();
        for (IndicadorAnual ind : analisis.calcularSerieGrupo(ini, fin, concepto)) {
            if (ind.getVariacionAnualPct() != null) {
                varAnualMap.put(String.valueOf(ind.getAnio()), ind.getVariacionAnualPct());
            }
        }
        graficoVarAnual.actualizarDatos("Variación porcentual anual del grupo", varAnualMap, true, false);
        graficoVarAnual.setAyuda(concepto.getEtiqueta() + " · los 7 municipios");

        if (municipioDominante != null) {
            Map<String, Double> todos = analisis.calcularTotalesPeriodoPorMunicipio(null, ini, fin, concepto);
            double suma = 0;
            for (double v : todos.values()) suma += v;
            Double dom = todos.get(municipioDominante);
            if (dom != null && suma > 0) {
                lblNotaGraficos.setText(municipioDominante + " representa el "
                        + Formateador.participacion(dom / suma * 100.0) + " del total " + ini + "–" + fin
                        + ". Use \"Sin " + municipioDominante + "\" para comparar mejor a los demás municipios.");
            }
        }
    }

    private void actualizarTablasConsulta() {
        int ini = anioIni();
        int fin = anioFin();
        ConceptoAnalisis concepto = concepto();
        String munSel = (String) cbMunFiltro.getSelectedItem();
        if (munSel == null) return;

        for (RenderizadorNumerico r : renderValoresResumen) {
            r.setFormato(RenderizadorNumerico.segunConcepto(concepto));
        }
        List<Object[]> filas = new ArrayList<>();
        for (ResumenMunicipio r : analisis.calcularResumenesMunicipales(ini, fin, concepto)) {
            if (!"Todos".equalsIgnoreCase(munSel) && !r.getMunicipio().getNombre().equalsIgnoreCase(munSel)) {
                continue;
            }
            filas.add(new Object[]{
                r.getMunicipio().getCodigoDane(), r.getMunicipio().getNombre(),
                r.getValorInicio(), r.getValorFin(), r.getTotalPeriodo(), r.getPromedioAnual(),
                r.getVigenciasValidas(), r.getVariacionAcumuladaPct(), r.getParticipacionFinPct(),
                r.getRegistrosConAnomalia()
            });
        }
        modeloResumen.reemplazarFilas(filas);
        tblResumen.repaint();

        List<RegistroAlumbrado> registros = analisis.filtrarRegistros(munSel, ini, fin, txtBuscar.getText());
        llenarTablaRegistros(modeloDetalle, registros);
        lblConteoConsulta.setText(registros.size() + " registros encontrados (" + ini + "–" + fin + ")");
    }

    private void actualizarMapa() {
        Integer anioMapa = (Integer) cbAnioMapa.getSelectedItem();
        if (anioMapa == null) return;
        ConceptoAnalisis concepto = concepto();
        panelMapa.actualizar(anioMapa, concepto, analisis.obtenerValoresPorMunicipioEnAnio(anioMapa, concepto));
    }

    private void actualizarDetalleMunicipal() {
        String mun = (String) cbMunDetalle.getSelectedItem();
        if (mun == null) return;
        int ini = anioIni();
        int fin = anioFin();
        ConceptoAnalisis concepto = concepto();

        List<IndicadorAnual> serie = analisis.calcularSerieMunicipio(mun, ini, fin, concepto);
        Map<String, List<IndicadorAnual>> map = new LinkedHashMap<>();
        map.put(mun, serie);
        graficoDetalleMun.actualizarDatos("Evolución de " + mun + " (" + concepto.getEtiqueta() + ")", concepto, map);

        renderValorIndicador.setFormato(RenderizadorNumerico.segunConcepto(concepto));
        List<Object[]> filas = new ArrayList<>();
        for (IndicadorAnual ind : serie) {
            filas.add(new Object[]{
                ind.getAnio(), ind.getValorReportado(), ind.getVariacionAnualPct(), ind.getParticipacionPct(),
                ind.getCantidadRegistros(), ind.getCantidadAnomalias(), ind.getNotaCalculo()
            });
        }
        modeloIndicadores.reemplazarFilas(filas);
        if (!filas.isEmpty()) {
            int ultima = tblIndicadores.convertRowIndexToView(filas.size() - 1);
            tblIndicadores.setRowSelectionInterval(ultima, ultima);
        } else {
            actualizarSustento();
        }

        for (ResumenMunicipio r : analisis.calcularResumenesMunicipales(ini, fin, concepto)) {
            if (r.getMunicipio().getNombre().equalsIgnoreCase(mun)) {
                panelResumenDetalle.setText(htmlResumenMunicipio(r, concepto));
                panelResumenDetalle.setCaretPosition(0);
                break;
            }
        }
    }

    private String htmlResumenMunicipio(ResumenMunicipio r, ConceptoAnalisis c) {
        Municipio m = r.getMunicipio();
        String[][] filas = {
            {"Departamento / subregión", m.getDepartamento() + " · " + m.getSubregion()},
            {"Coordenadas (cabecera)", m.getLatitud() + ", " + m.getLongitud()},
            {"Concepto", c.getEtiqueta()},
            {"Período", r.getAnioInicio() + " – " + r.getAnioFin() + " (" + r.getVigenciasValidas() + " vigencias con datos)"},
            {"Valor " + r.getAnioInicio(), Formateador.valor(r.getValorInicio(), c)},
            {"Valor " + r.getAnioFin(), Formateador.valor(r.getValorFin(), c)},
            {"Variación acumulada", Formateador.porcentaje(r.getVariacionAcumuladaPct())},
            {"Total del período", Formateador.valor(r.getTotalPeriodo(), c)},
            {"Promedio anual", Formateador.valor(r.getPromedioAnual(), c)},
            {"Máximo", Formateador.valor(r.getValorMaximo(), c) + " (" + r.getAnioMaximo() + ")"},
            {"Mínimo", Formateador.valor(r.getValorMinimo(), c) + " (" + r.getAnioMinimo() + ")"},
            {"Participación " + r.getAnioFin(), Formateador.participacion(r.getParticipacionFinPct())},
            {"Registros con observaciones", String.valueOf(r.getRegistrosConAnomalia())},
        };
        StringBuilder sb = new StringBuilder("<html><body style='font-family:SansSerif;font-size:11px;margin:6px'>")
                .append("<div style='font-size:14px;font-weight:bold;color:#0F2744'>").append(escaparHtml(m.getNombre()))
                .append(" <span style='color:#64748B;font-weight:normal'>(DANE ").append(m.getCodigoDane()).append(")</span></div>")
                .append("<table cellpadding='2' cellspacing='0' style='margin-top:6px'>");
        for (String[] f : filas) {
            boolean negativo = f[1].startsWith("-");
            sb.append("<tr><td style='color:#475569'>").append(escaparHtml(f[0])).append("</td><td><b")
              .append(negativo ? " style='color:#B91C1C'" : "").append(">").append(escaparHtml(f[1])).append("</b></td></tr>");
        }
        return sb.append("</table></body></html>").toString();
    }

    /** Muestra los registros del municipio y año seleccionados en la tabla de indicadores (RF-07). */
    private void actualizarSustento() {
        String mun = (String) cbMunDetalle.getSelectedItem();
        int fila = tblIndicadores.getFilaModeloSeleccionada();
        if (mun == null || fila < 0) {
            modeloSustento.setRowCount(0);
            return;
        }
        int anio = (Integer) modeloIndicadores.getValueAt(fila, 0);
        List<RegistroAlumbrado> regs = analisis.obtenerRegistrosSustento(mun, anio);
        llenarTablaRegistros(modeloSustento, regs);
        contenedorSustento.setBorder(EstiloVisual.bordeTitulado("Registros que sustentan el indicador: " + mun + " " + anio
                + " (" + regs.size() + ")"));
    }

    private void actualizarDiagnosticoCalidad() {
        int ini = anioIni();
        int fin = anioFin();
        StringBuilder sb = new StringBuilder("<html><body style='font-family:SansSerif;font-size:11px;margin:4px'>");
        for (FuenteInformacion f : repositorio.obtenerFuentes()) {
            sb.append("<b>").append(escaparHtml(f.getNombreFuente())).append("</b> [").append(escaparHtml(f.getIdFuente())).append("]<br>")
              .append("Entidad: ").append(escaparHtml(f.getEntidad())).append("<br>")
              .append("Vista: ").append(escaparHtml(f.getReporteVista())).append("<br>")
              .append("URL: <span style='color:#1D4ED8'>").append(escaparHtml(f.getUrl())).append("</span>")
              .append(" &nbsp;·&nbsp; Fecha de consulta: <b>").append(escaparHtml(f.getFechaConsulta())).append("</b>")
              .append(" &nbsp;·&nbsp; Período: ").append(escaparHtml(f.getPeriodo())).append("<br>")
              .append("<i>").append(escaparHtml(f.getObservaciones())).append("</i><br><br>");
        }
        panelFuente.setText(sb.append("</body></html>").toString());
        panelFuente.setCaretPosition(0);

        List<HallazgoCalidad> hallazgos = analisis.obtenerHallazgos(ini, fin);
        List<Object[]> filas = new ArrayList<>();
        int faltantes = 0;
        for (HallazgoCalidad h : hallazgos) {
            if (h.esFaltante()) faltantes++;
            filas.add(new Object[]{
                h.getTipo().getEtiqueta(), h.getIdRegistro() == null ? "—" : h.getIdRegistro(), h.getAnio(),
                h.getMunicipio(), h.getEmpresa() == null ? "—" : h.getEmpresa(),
                h.getTipoUsuario() == null ? "—" : h.getTipoUsuario(), h.getVariablesAfectadas(), h.getDescripcion(),
                h.getConsumoKwh(), h.getFacturacionTotal()
            });
        }
        modeloHallazgos.reemplazarFilas(filas);
        int cobertura = analisis.getMunicipios().size() * (fin - ini + 1);
        lblResumenHallazgos.setText(String.format("Período %d–%d: %d hallazgos · %d registros con observaciones · "
                + "%d combinaciones municipio-año faltantes (cobertura %d/%d)",
                ini, fin, hallazgos.size(), hallazgos.size() - faltantes, faltantes, cobertura - faltantes, cobertura));
    }

    private void actualizarGestion() {
        boolean admin = auth.puedeModificarDatos();
        lblEstadoSesion.setText("Sesión: " + auth.describirSesion());
        lblEstadoSesion.setForeground(admin ? EstiloVisual.VERDE_OK : EstiloVisual.TEXTO);
        btnLogin.setVisible(!auth.haySesionActiva());
        btnLogout.setVisible(auth.haySesionActiva());
        String motivo = admin ? null : "Requiere iniciar sesión con rol ADMINISTRADOR";
        for (JButton b : new JButton[]{btnNuevo, btnCorregir, btnImportar}) {
            b.setEnabled(admin);
            if (motivo != null) b.setToolTipText(motivo);
        }
        if (admin) {
            btnNuevo.setToolTipText("Agrega un registro validado y auditado");
            btnCorregir.setToolTipText("Corrige el registro seleccionado (también con doble clic)");
            btnImportar.setToolTipText("CSV con las mismas 19 columnas de data/registros_alumbrado.csv");
        }
        actualizarTablaGestion();
        actualizarHistorial();
        actualizarBarraEstado();
    }

    private void actualizarTablaGestion() {
        llenarTablaRegistros(modeloGestion, analisis.filtrarRegistros("Todos",
                ValidadorRegistros.ANIO_MINIMO, ValidadorRegistros.ANIO_MAXIMO, txtBuscarGestion.getText()));
    }

    private void actualizarHistorial() {
        try {
            List<String[]> filas = repositorio.obtenerHistorialCambios();
            List<Object[]> datosTabla = new ArrayList<>();
            for (int i = filas.size() - 1; i >= 0; i--) { // lo más reciente primero
                String[] f = filas.get(i);
                datosTabla.add(new Object[]{celda(f, 0), celda(f, 1), celda(f, 2), celda(f, 3), celda(f, 4)});
            }
            modeloHistorial.reemplazarFilas(datosTabla);
        } catch (IOException ex) {
            modeloHistorial.setRowCount(0);
        }
    }

    // =========================================================== acciones

    private void abrirDetalle(String municipio, Integer anio) {
        if (municipio == null) return;
        cbMunDetalle.setSelectedItem(municipio);
        if (anio != null) {
            for (int i = 0; i < modeloIndicadores.getRowCount(); i++) {
                if (anio.equals(modeloIndicadores.getValueAt(i, 0))) {
                    int vista = tblIndicadores.convertRowIndexToView(i);
                    tblIndicadores.setRowSelectionInterval(vista, vista);
                    tblIndicadores.scrollRectToVisible(tblIndicadores.getCellRect(vista, 0, true));
                    break;
                }
            }
        }
        mostrarVista("DETALLE");
    }

    private void ejecutarExportacion(String formato) {
        int ini = anioIni();
        int fin = anioFin();
        ConceptoAnalisis concepto = concepto();
        DatosReporte datos = analisis.prepararDatosReporte(ini, fin, concepto);

        File carpeta = new File(CARPETA_REPORTES);
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            carpeta = new File(System.getProperty("user.home"));
        }
        String descripcion = "csv".equals(formato) ? "Archivo CSV (*.csv)"
                : "xls".equals(formato) ? "Libro de Excel 2003 XML (*.xls)" : "Documento PDF (*.pdf)";
        JFileChooser fc = new JFileChooser(carpeta);
        fc.setDialogTitle("Guardar reporte");
        fc.setFileFilter(new FileNameExtensionFilter(descripcion, formato));
        fc.setSelectedFile(new File(carpeta, "reporte_alumbrado_" + concepto.name().toLowerCase() + "_" + ini + "_" + fin + "." + formato));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File dest = fc.getSelectedFile();
        if (!dest.getName().toLowerCase().endsWith("." + formato)) {
            dest = new File(dest.getParentFile(), dest.getName() + "." + formato);
        }
        if (dest.exists() && JOptionPane.showConfirmDialog(this, "El archivo ya existe:\n" + dest.getName()
                + "\n¿Desea reemplazarlo?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            if ("csv".equals(formato)) {
                exportador.exportarCsv(dest, datos);
            } else if ("xls".equals(formato)) {
                exportador.exportarExcelXml(dest, datos);
            } else {
                exportador.exportarPdf(dest, datos);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el reporte:\n" + ex.getMessage()
                    + "\n\nVerifique que el archivo no esté abierto en otro programa.", "Error al exportar", JOptionPane.ERROR_MESSAGE);
            return;
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
        ofrecerAbrir(dest);
    }

    private void ofrecerAbrir(File archivo) {
        String mensaje = "Reporte guardado en:\n" + archivo.getAbsolutePath();
        if ("xls".equals(extension(archivo))) {
            mensaje += "\n\nNota: si Excel advierte que el formato no coincide con la extensión, elija \"Sí\";"
                    + "\nes un libro Excel 2003 XML generado sin librerías externas.";
        }
        if (!Desktop.isDesktopSupported()) {
            JOptionPane.showMessageDialog(this, mensaje, "Exportación exitosa", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object[] opciones = {"Abrir archivo", "Abrir carpeta", "Cerrar"};
        int r = JOptionPane.showOptionDialog(this, mensaje, "Exportación exitosa", JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, opciones, opciones[0]);
        try {
            if (r == 0) {
                Desktop.getDesktop().open(archivo);
            } else if (r == 1) {
                Desktop.getDesktop().open(archivo.getAbsoluteFile().getParentFile());
            }
        } catch (IOException | UnsupportedOperationException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir automáticamente:\n" + ex.getMessage(),
                    "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void mostrarDialogoLogin() {
        JTextField txtUser = new JTextField(14);
        JPasswordField txtPass = new JPasswordField(14);
        Object[] msg = {"Usuario:", txtUser, "Contraseña:", txtPass};
        SwingUtilities.invokeLater(txtUser::requestFocusInWindow);
        int opt = JOptionPane.showConfirmDialog(this, msg, "Iniciar sesión", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) return;
        char[] clave = txtPass.getPassword();
        boolean ok = auth.iniciarSesion(txtUser.getText().trim(), new String(clave));
        java.util.Arrays.fill(clave, '\0');
        if (!ok) {
            JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.", "Acceso denegado", JOptionPane.ERROR_MESSAGE);
        }
        actualizarGestion();
    }

    private boolean verificarPermiso() {
        if (auth.puedeModificarDatos()) return true;
        JOptionPane.showMessageDialog(this, "Debe iniciar sesión como ADMINISTRADOR para modificar datos.",
                "Acceso restringido", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    private void mostrarDialogoNuevoRegistro() {
        if (!verificarPermiso()) return;
        DialogoRegistro dialogo = new DialogoRegistro(this, analisis.getMunicipios(), empresasConocidas(), null,
                repositorio.generarSiguienteIdRegistro(), idFuentePrincipal());
        while (true) {
            RegistroAlumbrado reg = dialogo.mostrar();
            if (reg == null) return;
            try {
                repositorio.agregarRegistro(reg, auth.getUsuarioActivo().getUsername());
                datosModificados("Registro " + reg.getIdRegistro() + " guardado y auditado.\nEstado de calidad: "
                        + reg.getEstadoCalidad().getDescripcion());
                return;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validación (RF-09)", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
    }

    private void corregirRegistroSeleccionado() {
        if (!verificarPermiso()) return;
        int fila = tblGestion.getFilaModeloSeleccionada();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione en la tabla el registro que desea corregir.",
                    "Corregir registro", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RegistroAlumbrado original = repositorio.buscarRegistroPorId((String) modeloGestion.getValueAt(fila, 0));
        if (original == null) return;
        DialogoRegistro dialogo = new DialogoRegistro(this, analisis.getMunicipios(), empresasConocidas(), original,
                null, idFuentePrincipal());
        while (true) {
            RegistroAlumbrado corregido = dialogo.mostrar();
            if (corregido == null) return;
            int conf = JOptionPane.showConfirmDialog(this, "Se modificará " + original.getIdRegistro()
                    + " en data/registros_alumbrado.csv.\nEl valor anterior quedará en el historial de cambios.\n¿Continuar?",
                    "Confirmar corrección", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (conf != JOptionPane.YES_OPTION) return;
            try {
                repositorio.actualizarRegistro(corregido, auth.getUsuarioActivo().getUsername());
                datosModificados("Registro " + corregido.getIdRegistro() + " corregido.\nEstado de calidad: "
                        + corregido.getEstadoCalidad().getDescripcion());
                return;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validación (RF-09)", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
    }

    private void importarCsv() {
        if (!verificarPermiso()) return;
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setDialogTitle("Importar registros desde CSV");
        fc.setFileFilter(new FileNameExtensionFilter("Archivo CSV (*.csv)", "csv"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            ResultadoImportacion res = repositorio.importarRegistros(fc.getSelectedFile(), auth.getUsuarioActivo().getUsername());
            if (res.getCantidadImportados() > 0) {
                datosModificados(res.resumen());
            } else {
                actualizarHistorial();
                JOptionPane.showMessageDialog(this, res.resumen(), "Importación sin cambios", JOptionPane.WARNING_MESSAGE);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo leer el archivo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void datosModificados(String mensaje) {
        actualizarTodo();
        actualizarGestion();
        JOptionPane.showMessageDialog(this, mensaje, "Datos actualizados", JOptionPane.INFORMATION_MESSAGE);
    }

    // =========================================================== utilidades de la vista

    private TablaDatos crearTablaRegistros(ModeloTablaSoloLectura modelo) {
        TablaDatos t = new TablaDatos(modelo);
        t.usarFormato(5, RenderizadorNumerico.Formato.KWH);
        t.usarFormato(6, RenderizadorNumerico.Formato.MONEDA);
        t.usarFormato(7, RenderizadorNumerico.Formato.MONEDA);
        String valido = EstadoCalidad.VALIDO.getDescripcion();
        t.setResaltador(f -> !valido.equals(modelo.getValueAt(f, COL_ESTADO_REGISTRO)));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return t;
    }

    private static void llenarTablaRegistros(ModeloTablaSoloLectura modelo, List<RegistroAlumbrado> registros) {
        List<Object[]> filas = new ArrayList<>();
        for (RegistroAlumbrado r : registros) {
            filas.add(new Object[]{
                r.getIdRegistro(), r.getAnio(), r.getMunicipio(), r.getEmpresa(), r.getTipoUsuario(),
                r.getConsumoKwh(), r.getFacturacionConsumo(), r.getFacturacionTotal(),
                r.getEstadoCalidad().getDescripcion(), r.getIdFuente()
            });
        }
        modelo.reemplazarFilas(filas);
    }

    private List<String> empresasConocidas() {
        TreeSet<String> empresas = new TreeSet<>();
        for (RegistroAlumbrado r : repositorio.obtenerRegistros()) {
            empresas.add(r.getEmpresa());
        }
        return new ArrayList<>(empresas);
    }

    private String idFuentePrincipal() {
        List<FuenteInformacion> f = repositorio.obtenerFuentes();
        return f.isEmpty() ? "MANUAL" : f.get(0).getIdFuente();
    }

    /** Ordena de mayor a menor; los municipios sin dato (null) quedan al final. */
    private static Map<String, Double> ordenarDescendente(Map<String, Double> datos) {
        List<Map.Entry<String, Double>> lista = new ArrayList<>(datos.entrySet());
        lista.sort((a, b) -> {
            if (a.getValue() == null || b.getValue() == null) {
                return a.getValue() == null ? (b.getValue() == null ? 0 : 1) : -1;
            }
            return Double.compare(b.getValue(), a.getValue());
        });
        Map<String, Double> ordenado = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : lista) ordenado.put(e.getKey(), e.getValue());
        return ordenado;
    }

    private static JPanel panelVista(java.awt.LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(EstiloVisual.FONDO_APP);
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        return p;
    }

    private static JSplitPane dividir(Component arriba, Component abajo, double proporcion) {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        split.setResizeWeight(proporcion);
        split.setBorder(null);
        split.setOpaque(false);
        split.setContinuousLayout(true);
        return split;
    }

    private static JEditorPane crearPanelHtml() {
        JEditorPane ep = new JEditorPane("text/html", "");
        ep.setEditable(false);
        ep.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        ep.setFont(EstiloVisual.FUENTE_NORMAL);
        return ep;
    }

    private static DocumentListener alCambiarTexto(Runnable accion) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { accion.run(); }
            @Override public void removeUpdate(DocumentEvent e) { accion.run(); }
            @Override public void changedUpdate(DocumentEvent e) { accion.run(); }
        };
    }

    private static String celda(String[] fila, int i) {
        return i < fila.length ? fila[i] : "";
    }

    private static String extension(File f) {
        String n = f.getName();
        int punto = n.lastIndexOf('.');
        return punto < 0 ? "" : n.substring(punto + 1).toLowerCase();
    }

    private static String escaparHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Tarjeta de indicador: fondo blanco, franja superior de color y valor grande. */
    private JPanel crearTarjetaKpi(String titulo, JLabel valorLbl, Color color, String ayuda) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloVisual.BORDE),
                BorderFactory.createMatteBorder(4, 0, 0, 0, color)),
            new EmptyBorder(10, 14, 12, 14)
        ));
        card.setToolTipText(ayuda);
        JLabel t = new JLabel(titulo.toUpperCase(Formateador.LOCALE_CO));
        t.setForeground(EstiloVisual.TEXTO_SUAVE);
        t.setFont(new Font("SansSerif", Font.BOLD, 10));
        valorLbl.setForeground(EstiloVisual.TEXTO);
        valorLbl.setFont(new Font("SansSerif", Font.BOLD, 19));
        valorLbl.setToolTipText(ayuda);
        card.add(t, BorderLayout.NORTH);
        card.add(valorLbl, BorderLayout.CENTER);
        return card;
    }

    private JButton crearBotonAccion(String texto) {
        return EstiloVisual.crearBotonAccion(texto);
    }
}
