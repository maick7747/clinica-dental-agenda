package pe.edu.utp.dentrix.util;

import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validaciones de entrada reutilizables para formularios y servicios.
 * <p>
 * Centraliza las reglas de formato (DNI, telefono, usuario, montos y fechas)
 * para que la interfaz y la capa de negocio apliquen el mismo criterio. Cada
 * metodo devuelve el mensaje de error listo para mostrar, o {@code null} si el
 * valor es valido, lo que permite encadenar reglas sin lanzar excepciones.
 */
public final class Validaciones {

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern TELEFONO = Pattern.compile("[\\d\\s()+-]{6,20}");
    private static final Pattern USUARIO = Pattern.compile("[A-Za-z0-9._-]{3,20}");

    private Validaciones() {
    }

    /**
     * Verifica que un campo de texto no este vacio ni compuesto solo por espacios.
     *
     * @param valor texto a evaluar
     * @param etiqueta nombre visible del campo, usado en el mensaje
     * @return mensaje de error, o {@code null} si el valor es valido
     */
    public static String requerido(String valor, String etiqueta) {
        return StringUtils.isBlank(valor)
                ? "Completa " + etiqueta.toLowerCase(Locale.ROOT)
                : null;
    }

    /**
     * Verifica que el DNI tenga exactamente 8 digitos numericos.
     *
     * @param valor DNI a evaluar
     * @return mensaje de error, o {@code null} si el valor es valido
     */
    public static String dni(String valor) {
        return valor != null && DNI.matcher(valor.trim()).matches()
                ? null
                : "El DNI debe tener exactamente 8 digitos";
    }

    /**
     * Verifica un telefono permitiendo espacios, parentesis, guiones y el signo mas.
     * <p>
     * Ademas del formato, exige entre 6 y 15 digitos efectivos.
     *
     * @param valor telefono a evaluar
     * @return mensaje de error, o {@code null} si el valor es valido
     */
    public static String telefono(String valor) {
        String texto = StringUtils.trimToEmpty(valor);
        long digitos = texto.chars().filter(Character::isDigit).count();
        if (!TELEFONO.matcher(texto).matches() || digitos < 6 || digitos > 15) {
            return "El telefono debe tener entre 6 y 15 digitos";
        }
        return null;
    }

    /**
     * Verifica que el texto sea un entero dentro de un rango inclusivo.
     *
     * @param valor texto a convertir y evaluar
     * @param minimo valor minimo aceptado
     * @param maximo valor maximo aceptado
     * @return mensaje de error, o {@code null} si el valor es valido
     */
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

    /**
     * Verifica que el texto represente un monto monetario positivo.
     * <p>
     * Exige valor mayor a cero y como maximo dos decimales significativos.
     *
     * @param valor monto a evaluar
     * @return mensaje de error, o {@code null} si el valor es valido
     */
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

    /**
     * Verifica el nombre de usuario: longitud, ausencia de espacios y caracteres permitidos.
     * <p>
     * Admite entre 3 y 20 caracteres de letras, numeros, punto, guion y guion bajo.
     *
     * @param valor usuario a evaluar
     * @return mensaje de error, o {@code null} si el valor es valido
     */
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

    /**
     * Verifica que una fecha exista y no sea posterior al dia actual.
     *
     * @param valor fecha a evaluar
     * @param etiqueta nombre visible del campo, usado en el mensaje
     * @return mensaje de error, o {@code null} si el valor es valido
     */
    public static String fechaNoFutura(LocalDate valor, String etiqueta) {
        if (valor == null) {
            return etiqueta + " es obligatoria";
        }
        return valor.isAfter(LocalDate.now()) ? etiqueta + " no puede ser futura" : null;
    }

    /**
     * RF-08: modalidades electronicas requieren N° de operacion.
     * Devuelve null si esta OK; el mensaje de error si falta el numero.
     *
     * @param modalidad modalidad de pago: EFECTIVO, YAPE, PLIN o TARJETA
     * @param numeroOperacion referencia de la operacion
     * @return mensaje de error, o {@code null} si el valor es valido
     */
    public static String validarNumeroOperacion(String modalidad, String numeroOperacion) {
        if (modalidad == null) {
            return null;
        }
        String normalizada = modalidad.trim().toUpperCase(Locale.ROOT);
        boolean requiere = !normalizada.isEmpty() && !"EFECTIVO".equals(normalizada);
        if (requiere && StringUtils.isBlank(numeroOperacion)) {
            return "RF-08: " + normalizada + " requiere N° de operación.";
        }
        return null;
    }
}
