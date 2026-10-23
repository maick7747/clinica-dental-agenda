package pe.edu.utp.dentrix.util;

import org.apache.commons.lang3.StringUtils;

public final class Csv {

    private static final char SEPARADOR = ';';

    private Csv() {
    }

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
