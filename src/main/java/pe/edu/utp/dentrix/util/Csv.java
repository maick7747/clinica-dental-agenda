package pe.edu.utp.dentrix.util;

import java.util.ArrayList;
import java.util.List;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;

import org.apache.commons.lang3.StringUtils;

/**
 * Utilidad de escapado para exportaciones CSV separadas por punto y coma.
 * <p>
 * Se usa en los reportes que exporta la capa de servicios. Aplica las reglas
 * minimas de RFC 4180: encierra el valor entre comillas cuando contiene el
 * separador, comillas o saltos de linea, y duplica las comillas internas.
 */
public final class Csv {

    private static final char SEPARADOR = ';';

    private static final Splitter PARTIDOR =
            Splitter.onPattern(";(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

    private Csv() {
    }

    /**
     * Escapa un valor para que pueda insertarse como campo CSV.
     * <p>
     * Devuelve cadena vacia si el texto es nulo o vacio; si contiene el
     * separador, comillas o saltos de linea, lo entrecomilla y duplica las
     * comillas internas.
     *
     * @param texto valor original
     * @return valor listo para escribir en el archivo CSV
     */
    public static String campo(String texto) {
        if (StringUtils.isEmpty(texto)) {
            return "";
        }
        if (StringUtils.containsAny(texto, SEPARADOR, '"', '\n', '\r')) {
            return '"' + StringUtils.replace(texto, "\"", "\"\"") + '"';
        }
        return texto;
    }

    /**
     * Une los campos de una fila separados por ';'.
     * <p>
     * Cada campo se escapa con {@link #campo(String)} antes de unirlo, de modo
     * que el resultado puede escribirse directamente en el archivo CSV.
     *
     * @param campos valores de la fila
     * @return linea CSV con los campos unidos por ';', o cadena vacia si la
     *         lista es nula o vacia
     */
    public static String fila(List<String> campos) {
        if (campos == null || campos.isEmpty()) {
            return "";
        }
        List<String> escapados = new ArrayList<>();
        for (String valor : campos) {
            escapados.add(campo(valor));
        }
        return Joiner.on(SEPARADOR).join(escapados);
    }

    /**
     * Parte una linea CSV en sus campos.
     * <p>
     * Respeta las comillas: el ';' dentro de comillas no separa campos. Los
     * campos devueltos no incluyen las comillas externas y se conservan los
     * huecos vacios.
     *
     * @param linea linea CSV original
     * @return lista de campos sin las comillas externas
     */
    public static List<String> campos(String linea) {
        if (StringUtils.isEmpty(linea)) {
            return List.of();
        }
        List<String> resultado = new ArrayList<>();
        for (String parte : PARTIDOR.split(linea)) {
            String valor = parte;
            if (valor.length() >= 2 && StringUtils.startsWith(valor, "\"")
                    && StringUtils.endsWith(valor, "\"")) {
                valor = StringUtils.substring(valor, 1, valor.length() - 1);
                valor = StringUtils.replace(valor, "\"\"", "\"");
            }
            resultado.add(valor);
        }
        return resultado;
    }
}
