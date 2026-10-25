package pe.edu.utp.dentrix.util;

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
}
