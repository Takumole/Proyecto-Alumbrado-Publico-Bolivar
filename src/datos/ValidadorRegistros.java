package datos;

import modelo.EstadoCalidad;
import modelo.Municipio;
import modelo.RegistroAlumbrado;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Reglas de validación de registros de alumbrado (RF-09): formato, tipos,
 * valores inválidos y posibles duplicados. Se aplica a registros nuevos,
 * corregidos e importados; no modifica datos, solo informa los errores.
 */
public class ValidadorRegistros {
    public static final int ANIO_MINIMO = 2015;
    public static final int ANIO_MAXIMO = 2025;
    public static final String[] TIPOS_USUARIO = {"No regulado", "Regulado", EstadoCalidad.TIPO_USUARIO_SIN_DATO};

    private final Collection<Municipio> municipiosValidos;

    public ValidadorRegistros(Collection<Municipio> municipiosValidos) {
        this.municipiosValidos = municipiosValidos;
    }

    /**
     * Devuelve la lista de errores encontrados (vacía si el registro es válido).
     *
     * @param registro    registro a revisar
     * @param existentes  registros ya almacenados, para detectar duplicados
     * @param idIgnorado  ID que no se cuenta como duplicado (el propio registro al corregirlo); puede ser null
     */
    public List<String> validar(RegistroAlumbrado registro, Collection<RegistroAlumbrado> existentes,
                                String idIgnorado) {
        List<String> errores = new ArrayList<>();
        if (registro == null) {
            errores.add("El registro está vacío.");
            return errores;
        }
        validarCampos(registro, errores);
        if (existentes != null) {
            validarDuplicados(registro, existentes, idIgnorado, errores);
        }
        return errores;
    }

    /** Lanza IllegalArgumentException con todos los errores juntos si el registro no es válido. */
    public void verificar(RegistroAlumbrado registro, Collection<RegistroAlumbrado> existentes,
                          String idIgnorado) {
        List<String> errores = validar(registro, existentes, idIgnorado);
        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errores));
        }
    }

    private void validarCampos(RegistroAlumbrado r, List<String> errores) {
        if (vacio(r.getIdRegistro())) {
            errores.add("El ID del registro es obligatorio.");
        }
        if (r.getAnio() < ANIO_MINIMO || r.getAnio() > ANIO_MAXIMO) {
            errores.add("El año debe estar entre " + ANIO_MINIMO + " y " + ANIO_MAXIMO + " (se recibió " + r.getAnio() + ").");
        }
        if (vacio(r.getMunicipio())) {
            errores.add("El municipio es obligatorio.");
        } else if (municipiosValidos != null && buscarMunicipio(r.getCodigoMunicipio()) == null) {
            errores.add("El código DANE " + r.getCodigoMunicipio() + " no corresponde a un municipio del Grupo 1.");
        } else if (municipiosValidos != null
                && !buscarMunicipio(r.getCodigoMunicipio()).getNombre().equalsIgnoreCase(r.getMunicipio().trim())) {
            errores.add("El nombre '" + r.getMunicipio() + "' no coincide con el código DANE " + r.getCodigoMunicipio() + ".");
        }
        if (vacio(r.getEmpresa())) {
            errores.add("La empresa prestadora es obligatoria.");
        }
        if (!tipoUsuarioValido(r.getTipoUsuario())) {
            errores.add("Tipo de usuario no válido: '" + r.getTipoUsuario() + "'. Use: " + String.join(", ", TIPOS_USUARIO) + ".");
        }
        validarNumero("Suscriptores", r.getSuscriptores(), false, errores);
        validarNumero("Consumo (kWh)", r.getConsumoKwh(), false, errores);
        // La facturación puede ser negativa: el SUI reporta refacturaciones/ajustes (queda marcada como anomalía).
        validarNumero("Facturación por consumo", r.getFacturacionConsumo(), true, errores);
        validarNumero("Facturación total", r.getFacturacionTotal(), true, errores);
    }

    private void validarNumero(String nombre, double valor, boolean permiteNegativo, List<String> errores) {
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            errores.add(nombre + ": el valor no es un número válido.");
        } else if (!permiteNegativo && valor < 0.0) {
            errores.add(nombre + ": no puede ser negativo.");
        }
    }

    private void validarDuplicados(RegistroAlumbrado r, Collection<RegistroAlumbrado> existentes,
                                   String idIgnorado, List<String> errores) {
        String clave = claveNatural(r);
        for (RegistroAlumbrado e : existentes) {
            if (idIgnorado != null && e.getIdRegistro().equalsIgnoreCase(idIgnorado)) {
                continue;
            }
            if (!vacio(r.getIdRegistro()) && e.getIdRegistro().equalsIgnoreCase(r.getIdRegistro())) {
                errores.add("Ya existe un registro con el ID " + r.getIdRegistro() + ".");
                return;
            }
            if (claveNatural(e).equals(clave)) {
                errores.add("Posible duplicado de " + e.getIdRegistro() + ": ya hay un registro de "
                        + e.getMunicipio() + " " + e.getAnio() + " / " + e.getEmpresa() + " / " + e.getTipoUsuario() + ".");
                return;
            }
        }
    }

    /**
     * Clave natural de un registro: municipio + vigencia + empresa + tipo de usuario.
     * En los 110 registros del SUI esta combinación es única.
     */
    public static String claveNatural(RegistroAlumbrado r) {
        return normalizar(r.getCodigoMunicipio()) + "|" + r.getAnio() + "|"
                + normalizar(r.getEmpresa()) + "|" + normalizar(r.getTipoUsuario());
    }

    private Municipio buscarMunicipio(String codigo) {
        if (codigo == null) return null;
        for (Municipio m : municipiosValidos) {
            if (m.getCodigoDane().equals(codigo.trim())) {
                return m;
            }
        }
        return null;
    }

    private static boolean tipoUsuarioValido(String tipo) {
        if (tipo == null) return false;
        for (String t : TIPOS_USUARIO) {
            if (t.equalsIgnoreCase(tipo.trim())) return true;
        }
        return false;
    }

    private static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String normalizar(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }
}
