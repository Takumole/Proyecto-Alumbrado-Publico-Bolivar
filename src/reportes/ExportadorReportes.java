package reportes;

import datos.CsvRepositorio;
import modelo.ConceptoAnalisis;
import modelo.DatosReporte;
import modelo.FuenteInformacion;
import modelo.HallazgoCalidad;
import modelo.IndicadorAnual;
import modelo.ResumenMunicipio;
import servicio.Formateador;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Genera reportes en formato CSV, Excel (.xls SpreadsheetML) y PDF nativo
 * sin dependencias externas (RF-10 y Sección 4.5 del PDF).
 * Todos los formatos reciben el mismo {@link DatosReporte}, así las cifras coinciden entre sí.
 */
public class ExportadorReportes {
    private static final String TITULO = "Reporte analítico — Alumbrado público del Norte Bolivarense";
    private static final String AUTORES = "Leonardo Andrés Pájaro Cáceres (0222510033), "
            + "Camilo Andrés Castilla Benavides (0222510049), Alanis Salcedo Mercado (0222510061)";
    private static final String[] NOTAS_METODOLOGICAS = {
        "Las cifras corresponden al componente energético facturado del alumbrado público reportado al SUI "
            + "(cubo O3 SUI_COMERCIAL_ENERGIA / VISTA_FACTURACION_ENERGIA, estrato Alumbrado Público).",
        "No incluyen costos de mantenimiento, expansión de la red ni recaudo del impuesto de alumbrado público.",
        "Los valores negativos (p. ej. Turbaco y Santa Rosa en 2016) son refacturaciones o ajustes reportados por el "
            + "prestador; se conservan tal cual y se marcan como observación de calidad.",
        "Las filas con tipo de usuario SIN DATO se reportan en $0 y se conservan para no ocultar información de la fuente.",
        "La variación porcentual aparece como N/D cuando el valor del año base es cero o negativo (no es calculable).",
        "La participación de un municipio puede superar el 100 % en 2016: las refacturaciones negativas de otros "
            + "municipios reducen el total del grupo de ese año."
    };

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // =====================================================================  CSV

    /**
     * CSV estándar (coma como separador y punto decimal), en UTF-8 con BOM para que Excel
     * muestre bien las tildes. Cada fila lleva la referencia de la fuente (RF-12).
     */
    public void exportarCsv(File destino, DatosReporte datos) throws IOException {
        ConceptoAnalisis c = datos.getConcepto();
        FuenteInformacion f = datos.getFuente();
        String idFuente = f == null ? "" : f.getIdFuente();
        String fechaConsulta = f == null ? "" : f.getFechaConsulta();
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(destino), StandardCharsets.UTF_8))) {
            bw.write('﻿');
            bw.write("codigo_dane,municipio,concepto,unidad,anio_inicio,anio_fin,valor_inicio,valor_fin,"
                    + "total_periodo,promedio_anual,vigencias_validas,variacion_acumulada_pct,"
                    + "participacion_anio_fin_pct,observaciones_calidad,id_fuente,fecha_consulta");
            bw.newLine();
            for (ResumenMunicipio r : datos.getResumenes()) {
                bw.write(CsvRepositorio.formatearFilaCsv(new String[]{
                    r.getMunicipio().getCodigoDane(),
                    r.getMunicipio().getNombre(),
                    c.name(),
                    c.getUnidad(),
                    String.valueOf(r.getAnioInicio()),
                    String.valueOf(r.getAnioFin()),
                    Formateador.csvDecimal(r.getValorInicio()),
                    Formateador.csvDecimal(r.getValorFin()),
                    Formateador.csvDecimal(r.getTotalPeriodo()),
                    Formateador.csvDecimal(r.getPromedioAnual()),
                    String.valueOf(r.getVigenciasValidas()),
                    Formateador.csvPorcentaje(r.getVariacionAcumuladaPct()),
                    Formateador.csvPorcentaje(r.getParticipacionFinPct()),
                    String.valueOf(r.getRegistrosConAnomalia()),
                    idFuente,
                    fechaConsulta
                }));
                bw.newLine();
            }
        }
    }

    // =====================================================================  EXCEL

    /**
     * Libro de Excel 2003 (SpreadsheetML XML, extensión .xls) con cuatro hojas:
     * Resumen, Serie anual, Calidad de datos y Fuente. Las cifras se guardan como
     * números con formato, así se pueden sumar, ordenar y graficar en Excel.
     */
    public void exportarExcelXml(File destino, DatosReporte datos) throws IOException {
        LibroXml libro = new LibroXml();
        hojaResumen(libro, datos);
        hojaSerieAnual(libro, datos);
        hojaCalidad(libro, datos);
        hojaFuente(libro, datos);
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(destino), StandardCharsets.UTF_8))) {
            bw.write(libro.cerrar());
        }
    }

    private void hojaResumen(LibroXml x, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        String est = estiloValor(c);
        x.abrirHoja("Resumen", new int[]{70, 140, 120, 120, 135, 125, 70, 90, 90, 80}, 6);
        x.fila().texto(TITULO, "titulo").finFila();
        x.fila().texto("Concepto: " + c.getEtiqueta() + "  ·  Período: " + d.getAnioInicio() + "–" + d.getAnioFin()
                + "  ·  Generado: " + d.getFechaGeneracion().format(FORMATO_FECHA), "sub").finFila();
        x.fila().texto(d.getFuente() == null ? "" : "Fuente: " + d.getFuente().getNombreFuente()
                + " (consulta " + d.getFuente().getFechaConsulta() + ")", "sub").finFila();
        x.fila().texto("Valores negativos = refacturaciones del prestador. N/D = variación no calculable (base ≤ 0 o vigencia sin dato). Sin dato = la fuente no reporta la vigencia.", "sub").finFila();
        x.fila().finFila();
        x.fila().texto("Código DANE", "hdr").texto("Municipio", "hdr").texto("Valor inicial (" + d.getAnioInicio() + ")", "hdr")
                .texto("Valor final (" + d.getAnioFin() + ")", "hdr").texto("Total del período", "hdr")
                .texto("Promedio anual", "hdr").texto("Vigencias", "hdr").texto("Var. acumulada", "hdr")
                .texto("Participación final", "hdr").texto("Obs. de calidad", "hdr").finFila();
        for (ResumenMunicipio r : d.getResumenes()) {
            x.fila().texto(r.getMunicipio().getCodigoDane(), "celda").texto(r.getMunicipio().getNombre(), "celda")
                    .numeroOSinDato(r.getValorInicio(), est).numeroOSinDato(r.getValorFin(), est)
                    .numero(r.getTotalPeriodo(), est).numero(r.getPromedioAnual(), est)
                    .numero(r.getVigenciasValidas(), "entero")
                    .porcentaje(r.getVariacionAcumuladaPct()).porcentaje(r.getParticipacionFinPct())
                    .numero(r.getRegistrosConAnomalia(), r.getRegistrosConAnomalia() > 0 ? "enteroAlerta" : "entero")
                    .finFila();
        }
        int n = d.getResumenes().size();
        if (n > 0) {
            String suma = "=SUM(R[-" + n + "]C:R[-1]C)";
            x.fila().texto("TOTAL", "totalTxt").texto("Grupo 1 (" + n + " municipios)", "totalTxt")
                    .formula(suma, est + "Total").formula(suma, est + "Total").formula(suma, est + "Total")
                    .texto("", "totalTxt").texto("", "totalTxt").texto("", "totalTxt").texto("", "totalTxt")
                    .formula(suma, "enteroTotal").finFila();
        }
        x.cerrarHoja();
    }

    private void hojaSerieAnual(LibroXml x, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        String est = estiloValor(c);
        Map<String, List<IndicadorAnual>> series = d.getSeriesMunicipales();
        int[] anchos = new int[series.size() + 4];
        anchos[0] = 55;
        for (int i = 1; i < anchos.length; i++) anchos[i] = 118;
        x.abrirHoja("Serie anual", anchos, 3);
        x.fila().texto("Serie anual por municipio — " + c.getEtiqueta(), "titulo").finFila();
        x.fila().finFila();
        LibroXml.Fila hdr = x.fila().texto("Año", "hdr");
        for (String nombre : series.keySet()) hdr.texto(nombre, "hdr");
        hdr.texto("Total grupo", "hdr").texto("Var. anual grupo", "hdr").texto("Obs. de calidad", "hdr").finFila();
        List<IndicadorAnual> grupo = d.getSerieGrupo();
        for (int i = 0; i < grupo.size(); i++) {
            IndicadorAnual g = grupo.get(i);
            LibroXml.Fila f = x.fila().numero(g.getAnio(), "anio");
            for (List<IndicadorAnual> s : series.values()) {
                IndicadorAnual ind = i < s.size() ? s.get(i) : null;
                if (ind == null || ind.getCantidadRegistros() == 0) {
                    f.texto(Formateador.NO_DISPONIBLE, "celdaCentro");
                } else {
                    f.numero(ind.getValor(), ind.getValor() < 0 ? est + "Alerta" : est);
                }
            }
            f.numero(g.getValor(), est + "Total").porcentaje(g.getVariacionAnualPct())
             .numero(g.getCantidadAnomalias(), g.getCantidadAnomalias() > 0 ? "enteroAlerta" : "entero").finFila();
        }
        x.cerrarHoja();
    }

    private void hojaCalidad(LibroXml x, DatosReporte d) {
        x.abrirHoja("Calidad de datos", new int[]{70, 70, 45, 125, 210, 80, 150, 230, 105, 125}, 3);
        x.fila().texto("Observaciones de calidad y faltantes (RF-11): " + d.contarAnomalias() + " anomalías, "
                + d.contarFaltantes() + " faltantes", "titulo").finFila();
        x.fila().finFila();
        x.fila().texto("Tipo", "hdr").texto("ID registro", "hdr").texto("Año", "hdr").texto("Municipio", "hdr")
                .texto("Empresa", "hdr").texto("Tipo usuario", "hdr").texto("Variables afectadas", "hdr")
                .texto("Descripción", "hdr").texto("Consumo (kWh)", "hdr").texto("Facturación total", "hdr").finFila();
        for (HallazgoCalidad h : d.getHallazgos()) {
            LibroXml.Fila f = x.fila().texto(h.getTipo().getEtiqueta(), "celda")
                    .texto(h.getIdRegistro() == null ? "—" : h.getIdRegistro(), "celda")
                    .numero(h.getAnio(), "anio").texto(h.getMunicipio(), "celda")
                    .texto(h.getEmpresa() == null ? "—" : h.getEmpresa(), "celda")
                    .texto(h.getTipoUsuario() == null ? "—" : h.getTipoUsuario(), "celda")
                    .texto(h.getVariablesAfectadas(), "celda").texto(h.getDescripcion(), "celda");
            if (h.getConsumoKwh() == null) {
                f.texto("—", "celdaCentro").texto("—", "celdaCentro");
            } else {
                f.numero(h.getConsumoKwh(), "kwh")
                 .numero(h.getFacturacionTotal(), h.getFacturacionTotal() < 0 ? "monedaAlerta" : "moneda");
            }
            f.finFila();
        }
        if (d.getHallazgos().isEmpty()) {
            x.fila().texto("Sin hallazgos en el período seleccionado.", "celda").finFila();
        }
        x.cerrarHoja();
    }

    private void hojaFuente(LibroXml x, DatosReporte d) {
        x.abrirHoja("Fuente", new int[]{150, 620}, 0);
        x.fila().texto("Documentación de la fuente (RF-12)", "titulo").finFila();
        x.fila().finFila();
        FuenteInformacion f = d.getFuente();
        if (f != null) {
            par(x, "ID de la fuente", f.getIdFuente());
            par(x, "Nombre", f.getNombreFuente());
            par(x, "Entidad", f.getEntidad());
            par(x, "Vista / reporte", f.getReporteVista());
            par(x, "URL", f.getUrl());
            par(x, "Fecha de consulta", f.getFechaConsulta());
            par(x, "Período", f.getPeriodo());
            par(x, "Alcance", f.getObservaciones());
        }
        par(x, "Concepto del reporte", d.getConcepto().getEtiqueta());
        par(x, "Período del reporte", d.getAnioInicio() + "–" + d.getAnioFin());
        par(x, "Generado", d.getFechaGeneracion().format(FORMATO_FECHA));
        par(x, "Autores", AUTORES);
        for (int i = 0; i < NOTAS_METODOLOGICAS.length; i++) {
            par(x, "Nota " + (i + 1), NOTAS_METODOLOGICAS[i]);
        }
        x.cerrarHoja();
    }

    private void par(LibroXml x, String campo, String valor) {
        x.fila().texto(campo, "etiqueta").texto(valor, "ajustado").finFila();
    }

    private static String estiloValor(ConceptoAnalisis c) {
        return c.isMonetario() ? "moneda" : "kwh";
    }

    // =====================================================================  PDF

    /**
     * Informe PDF de varias páginas: encabezado, indicadores clave, resumen por municipio,
     * barras de participación, serie anual, todas las observaciones de calidad y notas metodológicas.
     */
    public void exportarPdf(File destino, DatosReporte datos) throws IOException {
        EscritorPdf pdf = new EscritorPdf();
        pdf.setMetadatos(TITULO, AUTORES);
        String consulta = datos.getFuente() == null ? "" : " (consulta " + datos.getFuente().getFechaConsulta() + ")";
        pdf.setTextoPie("Fuente: SUI – Superservicios" + consulta + "  ·  Grupo 1 Norte Bolivarense  ·  Universidad de Cartagena");

        pdfEncabezado(pdf, datos);
        pdfIndicadores(pdf, datos);
        pdfResumen(pdf, datos);
        pdfParticipacion(pdf, datos);
        pdfSerieAnual(pdf, datos);
        pdfCalidad(pdf, datos);
        pdfNotas(pdf);
        pdf.guardar(destino);
    }

    private static final Color AZUL_OSCURO = new Color(31, 41, 51);   // grafito del tema
    private static final Color AZUL = new Color(15, 118, 110);        // verde azulado del tema
    private static final Color AMBAR = new Color(245, 158, 11);
    private static final Color GRIS_TEXTO = new Color(110, 104, 96);
    private static final Color GRIS_LINEA = new Color(221, 218, 211);
    private static final Color FONDO_FILA = new Color(246, 245, 242);
    private static final Color FONDO_ALERTA = new Color(254, 226, 226);
    private static final Color TEXTO = new Color(28, 25, 23);

    private void pdfEncabezado(EscritorPdf pdf, DatosReporte d) {
        float x = EscritorPdf.MARGEN;
        float ancho = pdf.getAnchoUtil();
        pdf.rectangulo(x, pdf.getY(), ancho, 54, AZUL_OSCURO);
        pdf.rectangulo(x, pdf.getY() + 54, ancho, 3, AMBAR);
        pdf.texto(x + 14, pdf.getY() + 23, TITULO, 14f, true, Color.WHITE);
        pdf.texto(x + 14, pdf.getY() + 40, "Grupo 1 · Programación Orientada a Objetos · Universidad de Cartagena · Docente: Juan Carlos García Ojeda",
                8f, false, new Color(231, 229, 224));
        pdf.avanzar(68);

        FuenteInformacion f = d.getFuente();
        String[][] meta = {
            {"Concepto:", d.getConcepto().getEtiqueta(), "Período:", d.getAnioInicio() + " – " + d.getAnioFin()},
            {"Fuente:", f == null ? "—" : "SUI – " + f.getEntidad(), "Generado:", d.getFechaGeneracion().format(FORMATO_FECHA)},
            {"Vista:", f == null ? "—" : f.getReporteVista(), "Consulta:", f == null ? "—" : f.getFechaConsulta()},
        };
        for (String[] fila : meta) {
            pdf.texto(x, pdf.getY(), fila[0], 8.5f, true, GRIS_TEXTO);
            pdf.texto(x + 52, pdf.getY(), recortar(fila[1], 330, 8.5f), 8.5f, false, TEXTO);
            pdf.texto(x + 400, pdf.getY(), fila[2], 8.5f, true, GRIS_TEXTO);
            pdf.texto(x + 452, pdf.getY(), fila[3], 8.5f, false, TEXTO);
            pdf.avanzar(13);
        }
        if (f != null) {
            pdf.texto(x, pdf.getY(), "URL:", 8.5f, true, GRIS_TEXTO);
            pdf.texto(x + 52, pdf.getY(), f.getUrl(), 8.5f, false, AZUL);
            pdf.avanzar(13);
        }
        pdf.texto(x, pdf.getY(), "Autores:", 8.5f, true, GRIS_TEXTO);
        for (String linea : EscritorPdf.ajustarTexto(AUTORES, ancho - 52, 8.5f, false)) {
            pdf.texto(x + 52, pdf.getY(), linea, 8.5f, false, TEXTO);
            pdf.avanzar(12);
        }
        pdf.avanzar(8);
    }

    private void pdfIndicadores(EscritorPdf pdf, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        List<IndicadorAnual> serie = d.getSerieGrupo();
        Double varAcum = serie.size() >= 2
                ? servicio.ServicioAnalisis.variacionEntre(serie.get(0), serie.get(serie.size() - 1))
                : null;
        IndicadorAnual pico = null;
        for (IndicadorAnual ind : serie) {
            if (pico == null || ind.getValor() > pico.getValor()) pico = ind;
        }
        String[][] kpis = {
            {"Total del período", Formateador.valor(d.getTotalGrupo(), c)},
            {"Variación " + d.getAnioInicio() + "–" + d.getAnioFin(), Formateador.porcentaje(varAcum)},
            {"Vigencia pico", pico == null ? "—" : pico.getAnio() + "  (" + Formateador.abreviar(pico.getValor(), c.isMonetario()) + ")"},
            {"Observaciones de calidad", d.contarAnomalias() + " obs. · " + d.contarFaltantes() + " faltantes"},
        };
        Color[] colores = {AZUL, AMBAR, new Color(55, 65, 81), new Color(220, 38, 38)};
        float gap = 8;
        float w = (pdf.getAnchoUtil() - gap * 3) / 4f;
        float y0 = pdf.getY();
        for (int i = 0; i < kpis.length; i++) {
            float x = EscritorPdf.MARGEN + i * (w + gap);
            pdf.rectangulo(x, y0, w, 40, FONDO_FILA);
            pdf.rectangulo(x, y0, 3, 40, colores[i]);
            pdf.texto(x + 9, y0 + 14, kpis[i][0], 7.5f, true, GRIS_TEXTO);
            pdf.texto(x + 9, y0 + 30, recortar(kpis[i][1], w - 14, 10f, true), 10f, true, TEXTO);
        }
        pdf.setY(y0 + 54);
    }

    private static boolean esNegativoOFaltante(Double valor) {
        return valor == null || valor < 0;
    }

    private void pdfResumen(EscritorPdf pdf, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        titulo(pdf, "1. Resumen por municipio (" + c.getEtiqueta() + ")");
        String[] enc = {"DANE", "Municipio", "Valor " + d.getAnioInicio(), "Valor " + d.getAnioFin(),
                "Total del período", "Var. acum.", "Part. final", "Obs."};
        float[] anchos = {38, 104, 82, 82, 96, 52, 48, 30};
        boolean[] derecha = {false, false, true, true, true, true, true, true};
        List<String[]> filas = new ArrayList<>();
        Set<Integer> alertas = new HashSet<>();
        for (ResumenMunicipio r : d.getResumenes()) {
            if (esNegativoOFaltante(r.getValorInicio()) || esNegativoOFaltante(r.getValorFin())) alertas.add(filas.size());
            filas.add(new String[]{
                r.getMunicipio().getCodigoDane(), r.getMunicipio().getNombre(),
                Formateador.valor(r.getValorInicio(), c), Formateador.valor(r.getValorFin(), c),
                Formateador.valor(r.getTotalPeriodo(), c), Formateador.porcentaje(r.getVariacionAcumuladaPct()),
                Formateador.participacion(r.getParticipacionFinPct()), String.valueOf(r.getRegistrosConAnomalia())
            });
        }
        int obs = 0;
        for (ResumenMunicipio r : d.getResumenes()) obs += r.getRegistrosConAnomalia();
        String[] total = {"", "Total Grupo 1", "", "", Formateador.valor(d.getTotalGrupo(), c), "", "100,00 %", String.valueOf(obs)};
        tabla(pdf, enc, anchos, derecha, filas, alertas, total, 7.6f);
        pdf.avanzar(14);
    }

    private void pdfParticipacion(EscritorPdf pdf, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        List<ResumenMunicipio> lista = new ArrayList<>(d.getResumenes());
        lista.sort((a, b) -> Double.compare(b.getTotalPeriodo(), a.getTotalPeriodo()));
        float alto = 22 + lista.size() * 15f;
        pdf.asegurarEspacio(alto + 20);
        titulo(pdf, "2. Participación de cada municipio en el total del período");
        double max = 0;
        for (ResumenMunicipio r : lista) max = Math.max(max, r.getTotalPeriodo());
        double total = d.getTotalGrupo();
        float x = EscritorPdf.MARGEN;
        float anchoEtiqueta = 112;
        float anchoBarraMax = pdf.getAnchoUtil() - anchoEtiqueta - 150;
        for (ResumenMunicipio r : lista) {
            float yFila = pdf.getY();
            pdf.texto(x, yFila + 8, r.getMunicipio().getNombre(), 8f, false, TEXTO);
            float largo = max > 0 ? (float) (Math.max(0, r.getTotalPeriodo()) / max * anchoBarraMax) : 0;
            pdf.rectangulo(x + anchoEtiqueta, yFila, anchoBarraMax, 10, FONDO_FILA);
            pdf.rectangulo(x + anchoEtiqueta, yFila, Math.max(1.5f, largo), 10, AZUL);
            String pct = total > 0 ? Formateador.participacion(r.getTotalPeriodo() / total * 100.0) : Formateador.NO_DISPONIBLE;
            pdf.texto(x + anchoEtiqueta + anchoBarraMax + 6, yFila + 8,
                    Formateador.abreviar(r.getTotalPeriodo(), c.isMonetario()) + "  ·  " + pct, 8f, false, GRIS_TEXTO);
            pdf.avanzar(15);
        }
        pdf.avanzar(12);
    }

    private void pdfSerieAnual(EscritorPdf pdf, DatosReporte d) {
        ConceptoAnalisis c = d.getConcepto();
        pdf.asegurarEspacio(80);
        titulo(pdf, "3. Serie anual del grupo (7 municipios)");
        String[] enc = {"Año", "Valor anual", "Var. anual", "Registros", "Obs.", "Nota de cálculo"};
        float[] anchos = {36, 108, 62, 52, 36, 238};
        boolean[] derecha = {false, true, true, true, true, false};
        List<String[]> filas = new ArrayList<>();
        Set<Integer> alertas = new HashSet<>();
        for (IndicadorAnual ind : d.getSerieGrupo()) {
            if (ind.getVariacionAnualPct() == null && ind.getAnio() != d.getAnioInicio()) alertas.add(filas.size());
            filas.add(new String[]{
                String.valueOf(ind.getAnio()), Formateador.valor(ind.getValor(), c),
                Formateador.porcentaje(ind.getVariacionAnualPct()), String.valueOf(ind.getCantidadRegistros()),
                String.valueOf(ind.getCantidadAnomalias()), ind.getNotaCalculo()
            });
        }
        tabla(pdf, enc, anchos, derecha, filas, alertas, null, 7.6f);
        pdf.texto(EscritorPdf.MARGEN, pdf.getY() + 10, "Obs. = registros de la vigencia con observaciones de calidad "
                + "(detalle en la sección 4). En rojo: variación no calculable (base <= 0 o vigencia incompleta).", 7f, false, GRIS_TEXTO);
        pdf.avanzar(24);
    }

    private void pdfCalidad(EscritorPdf pdf, DatosReporte d) {
        pdf.asegurarEspacio(80);
        titulo(pdf, "4. Observaciones de calidad y faltantes (" + d.getHallazgos().size() + ")");
        if (d.getHallazgos().isEmpty()) {
            pdf.texto(EscritorPdf.MARGEN, pdf.getY() + 8, "Sin hallazgos en el período seleccionado.", 8.5f, false, TEXTO);
            pdf.avanzar(20);
            return;
        }
        String[] enc = {"ID", "Año", "Municipio", "Variables afectadas", "Descripción", "Fact. total"};
        float[] anchos = {50, 30, 90, 104, 160, 98};
        boolean[] derecha = {false, false, false, false, false, true};
        List<String[]> filas = new ArrayList<>();
        Set<Integer> alertas = new HashSet<>();
        for (HallazgoCalidad h : d.getHallazgos()) {
            if (h.getFacturacionTotal() != null && h.getFacturacionTotal() < 0) alertas.add(filas.size());
            filas.add(new String[]{
                h.getIdRegistro() == null ? "FALTANTE" : h.getIdRegistro(), String.valueOf(h.getAnio()),
                h.getMunicipio(), h.getVariablesAfectadas(),
                h.getDescripcion() + (h.getTipoUsuario() == null ? "" : " (" + h.getTipoUsuario() + ")"),
                h.getFacturacionTotal() == null ? "—" : Formateador.moneda(h.getFacturacionTotal())
            });
        }
        tabla(pdf, enc, anchos, derecha, filas, alertas, null, 7.4f);
        pdf.texto(EscritorPdf.MARGEN, pdf.getY() + 10, "Filas en rojo: facturación negativa por refacturación o ajuste del prestador.",
                7f, false, GRIS_TEXTO);
        pdf.avanzar(24);
    }

    private void pdfNotas(EscritorPdf pdf) {
        pdf.asegurarEspacio(60);
        titulo(pdf, "5. Alcance metodológico");
        float x = EscritorPdf.MARGEN;
        for (String nota : NOTAS_METODOLOGICAS) {
            List<String> lineas = EscritorPdf.ajustarTexto(nota, pdf.getAnchoUtil() - 12, 8.2f, false);
            pdf.asegurarEspacio(lineas.size() * 11 + 4);
            pdf.texto(x, pdf.getY() + 8, "•", 8.2f, true, AZUL);
            for (String l : lineas) {
                pdf.texto(x + 12, pdf.getY() + 8, l, 8.2f, false, TEXTO);
                pdf.avanzar(11);
            }
            pdf.avanzar(3);
        }
    }

    private void titulo(EscritorPdf pdf, String texto) {
        pdf.asegurarEspacio(40);
        pdf.texto(EscritorPdf.MARGEN, pdf.getY() + 10, texto, 11f, true, AZUL_OSCURO);
        pdf.linea(EscritorPdf.MARGEN, pdf.getY() + 15, EscritorPdf.MARGEN + pdf.getAnchoUtil(), pdf.getY() + 15, AZUL, 1f);
        pdf.avanzar(22);
    }

    /**
     * Dibuja una tabla con ajuste de texto por celda, filas alternas, filas resaltadas
     * y repetición del encabezado cuando la tabla continúa en otra página.
     */
    private void tabla(EscritorPdf pdf, String[] encabezados, float[] anchos, boolean[] derecha,
                       List<String[]> filas, Set<Integer> resaltadas, String[] filaTotal, float tam) {
        float pad = 3.5f;
        float interlinea = tam + 2.6f;
        encabezadoTabla(pdf, encabezados, anchos, derecha, tam);
        for (int i = 0; i < filas.size(); i++) {
            String[] fila = filas.get(i);
            List<List<String>> celdas = new ArrayList<>();
            int maxLineas = 1;
            for (int j = 0; j < fila.length; j++) {
                List<String> lineas = EscritorPdf.ajustarTexto(fila[j], anchos[j] - 2 * pad, tam, false);
                celdas.add(lineas);
                maxLineas = Math.max(maxLineas, lineas.size());
            }
            float alto = maxLineas * interlinea + 5;
            if (pdf.asegurarEspacio(alto)) {
                encabezadoTabla(pdf, encabezados, anchos, derecha, tam);
            }
            float yFila = pdf.getY();
            Color fondo = resaltadas != null && resaltadas.contains(i) ? FONDO_ALERTA
                    : (i % 2 == 1 ? FONDO_FILA : null);
            if (fondo != null) {
                pdf.rectangulo(EscritorPdf.MARGEN, yFila, sumar(anchos), alto, fondo);
            }
            float x = EscritorPdf.MARGEN;
            for (int j = 0; j < fila.length; j++) {
                List<String> lineas = celdas.get(j);
                for (int k = 0; k < lineas.size(); k++) {
                    float yb = yFila + 2.5f + tam + k * interlinea;
                    if (derecha[j]) {
                        pdf.textoDerecha(x + anchos[j] - pad, yb, lineas.get(k), tam, false, TEXTO);
                    } else {
                        pdf.texto(x + pad, yb, lineas.get(k), tam, false, TEXTO);
                    }
                }
                x += anchos[j];
            }
            pdf.linea(EscritorPdf.MARGEN, yFila + alto, EscritorPdf.MARGEN + sumar(anchos), yFila + alto, GRIS_LINEA, 0.4f);
            pdf.avanzar(alto);
        }
        if (filaTotal != null) {
            float alto = interlinea + 7;
            pdf.asegurarEspacio(alto);
            float yFila = pdf.getY();
            pdf.rectangulo(EscritorPdf.MARGEN, yFila, sumar(anchos), alto, new Color(238, 236, 231));
            float x = EscritorPdf.MARGEN;
            for (int j = 0; j < filaTotal.length; j++) {
                float yb = yFila + 3.5f + tam;
                if (derecha[j]) {
                    pdf.textoDerecha(x + anchos[j] - pad, yb, filaTotal[j], tam, true, TEXTO);
                } else {
                    pdf.texto(x + pad, yb, filaTotal[j], tam, true, TEXTO);
                }
                x += anchos[j];
            }
            pdf.avanzar(alto);
        }
    }

    private void encabezadoTabla(EscritorPdf pdf, String[] enc, float[] anchos, boolean[] derecha, float tam) {
        float alto = tam + 9;
        pdf.asegurarEspacio(alto + 14);
        float yFila = pdf.getY();
        pdf.rectangulo(EscritorPdf.MARGEN, yFila, sumar(anchos), alto, new Color(55, 65, 81));
        float x = EscritorPdf.MARGEN;
        for (int j = 0; j < enc.length; j++) {
            float yb = yFila + 3 + tam;
            String t = recortar(enc[j], anchos[j] - 6, tam, true);
            if (derecha[j]) {
                pdf.textoDerecha(x + anchos[j] - 3.5f, yb, t, tam, true, Color.WHITE);
            } else {
                pdf.texto(x + 3.5f, yb, t, tam, true, Color.WHITE);
            }
            x += anchos[j];
        }
        pdf.avanzar(alto);
    }

    private static float sumar(float[] v) {
        float s = 0;
        for (float x : v) s += x;
        return s;
    }

    private static String recortar(String texto, float anchoMax, float tam) {
        return recortar(texto, anchoMax, tam, false);
    }

    private static String recortar(String texto, float anchoMax, float tam, boolean negrita) {
        if (texto == null) return "";
        if (EscritorPdf.anchoTexto(texto, tam, negrita) <= anchoMax) return texto;
        String t = texto;
        while (t.length() > 1 && EscritorPdf.anchoTexto(t + "…", tam, negrita) > anchoMax) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    // =====================================================================  Libro SpreadsheetML

    /**
     * Constructor interno del XML de Excel 2003. Mantiene los estilos en un solo lugar
     * y evita repetir el marcado de celdas en cada hoja.
     */
    private static final class LibroXml {
        private final StringBuilder xml = new StringBuilder();
        private int filasCongeladas;

        LibroXml() {
            xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
               .append("<?mso-application progid=\"Excel.Sheet\"?>\n")
               .append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
               .append(" xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
               .append(" xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
               .append(" xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">\n")
               .append("<DocumentProperties xmlns=\"urn:schemas-microsoft-com:office:office\">")
               .append("<Title>").append(escaparXml(TITULO)).append("</Title>")
               .append("<Author>Grupo 1 - Norte Bolivarense</Author></DocumentProperties>\n")
               .append("<Styles>\n");
            String borde = "<Borders><Border ss:Position=\"Bottom\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\" ss:Color=\"#DDDAD3\"/></Borders>";
            String bordeTotal = "<Borders><Border ss:Position=\"Top\" ss:LineStyle=\"Continuous\" ss:Weight=\"2\" ss:Color=\"#F59E0B\"/></Borders>";
            String alerta = "<Interior ss:Color=\"#FEE2E2\" ss:Pattern=\"Solid\"/><Font ss:Color=\"#B91C1C\"/>";
            String total = "<Font ss:Bold=\"1\"/><Interior ss:Color=\"#EEECE7\" ss:Pattern=\"Solid\"/>";
            estilo("Default", "<Font ss:FontName=\"Calibri\" ss:Size=\"10\"/>", null);
            estilo("titulo", "<Font ss:Bold=\"1\" ss:Size=\"14\" ss:Color=\"#1F2933\"/>", null);
            estilo("sub", "<Font ss:Italic=\"1\" ss:Color=\"#6E6860\"/>", null);
            estilo("hdr", "<Alignment ss:Horizontal=\"Center\" ss:Vertical=\"Center\" ss:WrapText=\"1\"/>"
                    + "<Font ss:Bold=\"1\" ss:Color=\"#FFFFFF\"/><Interior ss:Color=\"#374151\" ss:Pattern=\"Solid\"/>", null);
            estilo("celda", borde, null);
            estilo("celdaCentro", borde + "<Alignment ss:Horizontal=\"Center\"/>", null);
            estilo("etiqueta", "<Font ss:Bold=\"1\" ss:Color=\"#6E6860\"/><Alignment ss:Vertical=\"Top\"/>", null);
            estilo("ajustado", "<Alignment ss:Vertical=\"Top\" ss:WrapText=\"1\"/>", null);
            estilo("moneda", borde, "&quot;$&quot;\\ #,##0");
            estilo("monedaAlerta", borde + alerta, "&quot;$&quot;\\ #,##0");
            estilo("monedaTotal", bordeTotal + total, "&quot;$&quot;\\ #,##0");
            estilo("kwh", borde, "#,##0\\ &quot;kWh&quot;");
            estilo("kwhAlerta", borde + alerta, "#,##0\\ &quot;kWh&quot;");
            estilo("kwhTotal", bordeTotal + total, "#,##0\\ &quot;kWh&quot;");
            estilo("pct", borde, "0.00%");
            estilo("entero", borde + "<Alignment ss:Horizontal=\"Center\"/>", "0");
            estilo("enteroAlerta", borde + alerta + "<Alignment ss:Horizontal=\"Center\"/>", "0");
            estilo("enteroTotal", bordeTotal + total + "<Alignment ss:Horizontal=\"Center\"/>", "0");
            estilo("anio", borde + "<Alignment ss:Horizontal=\"Center\"/>", "0");
            estilo("totalTxt", bordeTotal + total, null);
            xml.append("</Styles>\n");
        }

        private void estilo(String id, String contenido, String formatoNumero) {
            xml.append("<Style ss:ID=\"").append(id).append("\">").append(contenido);
            if (formatoNumero != null) {
                xml.append("<NumberFormat ss:Format=\"").append(formatoNumero).append("\"/>");
            }
            xml.append("</Style>\n");
        }

        void abrirHoja(String nombre, int[] anchosColumna, int filasCongeladas) {
            this.filasCongeladas = filasCongeladas;
            xml.append("<Worksheet ss:Name=\"").append(escaparXml(nombre)).append("\"><Table>\n");
            for (int a : anchosColumna) {
                xml.append("<Column ss:Width=\"").append(a).append("\"/>");
            }
            xml.append('\n');
        }

        void cerrarHoja() {
            xml.append("</Table>\n<WorksheetOptions xmlns=\"urn:schemas-microsoft-com:office:excel\">");
            if (filasCongeladas > 0) {
                xml.append("<FreezePanes/><FrozenNoSplit/><SplitHorizontal>").append(filasCongeladas)
                   .append("</SplitHorizontal><TopRowBottomPane>").append(filasCongeladas)
                   .append("</TopRowBottomPane><ActivePane>2</ActivePane>");
            }
            xml.append("</WorksheetOptions></Worksheet>\n");
        }

        Fila fila() {
            xml.append("<Row>");
            return new Fila();
        }

        String cerrar() {
            xml.append("</Workbook>\n");
            return xml.toString();
        }

        /** Fila en construcción; sus métodos devuelven la misma fila para encadenar celdas. */
        final class Fila {
            Fila texto(String valor, String estilo) {
                xml.append("<Cell ss:StyleID=\"").append(estilo).append("\"><Data ss:Type=\"String\">")
                   .append(escaparXml(valor == null ? "" : valor)).append("</Data></Cell>");
                return this;
            }

            /** Celda numérica, o el texto «Sin dato» si el valor falta (nunca un 0). */
            Fila numeroOSinDato(Double valor, String estilo) {
                return valor == null ? texto(Formateador.SIN_DATO, "celdaCentro") : numero(valor, estilo);
            }

            Fila numero(double valor, String estilo) {
                xml.append("<Cell ss:StyleID=\"").append(estilo).append("\"><Data ss:Type=\"Number\">")
                   .append(numeroXml(valor)).append("</Data></Cell>");
                return this;
            }

            /** Porcentaje expresado en puntos (95.57 = 95,57 %); null se escribe como N/D. */
            Fila porcentaje(Double pct) {
                if (pct == null) {
                    return texto(Formateador.NO_DISPONIBLE, "celdaCentro");
                }
                return numero(pct / 100.0, "pct");
            }

            Fila formula(String formula, String estilo) {
                xml.append("<Cell ss:StyleID=\"").append(estilo).append("\" ss:Formula=\"")
                   .append(escaparXml(formula)).append("\"><Data ss:Type=\"Number\">0</Data></Cell>");
                return this;
            }

            void finFila() {
                xml.append("</Row>\n");
            }
        }

        private static String numeroXml(double v) {
            if (v == Math.rint(v) && Math.abs(v) < 1e15) {
                return String.valueOf((long) v);
            }
            return String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        }

        private static String escaparXml(String s) {
            StringBuilder sb = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '&': sb.append("&amp;"); break;
                    case '<': sb.append("&lt;"); break;
                    case '>': sb.append("&gt;"); break;
                    case '"': sb.append("&quot;"); break;
                    case '\'': sb.append("&apos;"); break;
                    default:
                        if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') sb.append(c);
                }
            }
            return sb.toString();
        }
    }
}
