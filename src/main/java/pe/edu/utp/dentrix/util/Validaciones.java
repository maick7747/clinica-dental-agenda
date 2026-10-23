package pe.edu.utp.dentrix.util;

import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Validaciones {

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern TELEFONO = Pattern.compile("[\\d\\s()+-]{6,20}");
    private static final Pattern USUARIO = Pattern.compile("[A-Za-z0-9._-]{3,20}");

    private Validaciones() {
    }

    public static String requerido(String valor, String etiqueta) {
        return StringUtils.isBlank(valor)
                ? "Completa " + etiqueta.toLowerCase(Locale.ROOT)
                : null;
    }

    public static String dni(String valor) {
        return valor != null && DNI.matcher(valor.trim()).matches()
                ? null
                : "El DNI debe tener exactamente 8 digitos";
    }

    public static String telefono(String valor) {
        String texto = StringUtils.trimToEmpty(valor);
        long digitos = texto.chars().filter(Character::isDigit).count();
        if (!TELEFONO.matcher(texto).matches() || digitos < 6 || digitos > 15) {
            return "El telefono debe tener entre 6 y 15 digitos";
        }
        return null;
    }

    public static String entero(String valor, int minimo, int maximo) {
        String mensaje = "Debe ser un numero entre " + minimo + " y " + maximo;
        if (StringUtils.isBlank(valor)) {
            return mensaje;
        }
        try {
            int numero = Integer.parseInt(valor.trim());
            return numero >= minimo && numero <= maximo ? null : mensaje;
        } catch (NumberFormatException e) {
            return mensaje;
        }
    }

    public static String monto(String valor) {
        if (StringUtils.isBlank(valor)) {
            return "El monto no es valido";
        }
        BigDecimal numero;
        try {
            numero = new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            return "El monto no es valido";
        }
        if (numero.signum() <= 0) {
            return "El monto debe ser mayor a 0";
        }
        if (numero.stripTrailingZeros().scale() > 2) {
            return "El monto admite hasta 2 decimales";
        }
        return null;
    }

    public static String usuario(String valor) {
        String texto = StringUtils.trimToEmpty(valor);
        if (texto.length() < 3 || texto.length() > 20) {
            return "El usuario debe tener entre 3 y 20 caracteres";
        }
        if (StringUtils.containsWhitespace(texto)) {
            return "El usuario no admite espacios";
        }
        if (!USUARIO.matcher(texto).matches()) {
            return "El usuario solo admite letras, numeros, punto, guion y guion bajo";
        }
        return null;
    }

    public static String fechaNoFutura(LocalDate valor, String etiqueta) {
        if (valor == null) {
            return etiqueta + " es obligatoria";
        }
        return valor.isAfter(LocalDate.now()) ? etiqueta + " no puede ser futura" : null;
    }
}
