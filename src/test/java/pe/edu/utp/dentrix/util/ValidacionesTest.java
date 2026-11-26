package pe.edu.utp.dentrix.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ValidacionesTest {

    @Test
    @DisplayName("requerido: un texto con contenido pasa")
    void requeridoConTexto() {
        assertNull(Validaciones.requerido("Ana", "El nombre"));
    }

    @Test
    @DisplayName("requerido: vacio y solo espacios fallan con el nombre del campo")
    void requeridoVacio() {
        assertEquals("Completa el nombre", Validaciones.requerido("   ", "El nombre"));
        assertEquals("Completa el nombre", Validaciones.requerido(null, "El nombre"));
    }

    @Test
    @DisplayName("dni: exactamente 8 digitos")
    void dniValido() {
        assertNull(Validaciones.dni("12345678"));
    }

    @Test
    @DisplayName("dni: corto, largo o con letras falla")
    void dniInvalido() {
        String esperado = "El DNI debe tener exactamente 8 digitos";
        assertEquals(esperado, Validaciones.dni("1234567"));
        assertEquals(esperado, Validaciones.dni("123456789"));
        assertEquals(esperado, Validaciones.dni("1234567A"));
        assertEquals(esperado, Validaciones.dni(null));
    }

    @Test
    @DisplayName("telefono: acepta digitos y separadores habituales")
    void telefonoValido() {
        assertNull(Validaciones.telefono("987654321"));
        assertNull(Validaciones.telefono("+51 987 654 321"));
        assertNull(Validaciones.telefono("(064) 123-456"));
    }

    @Test
    @DisplayName("telefono: menos de 6 digitos o letras falla")
    void telefonoInvalido() {
        String esperado = "El telefono debe tener entre 6 y 15 digitos";
        assertEquals(esperado, Validaciones.telefono("12345"));
        assertEquals(esperado, Validaciones.telefono("abcdefgh"));
        assertEquals(esperado, Validaciones.telefono(""));
    }

    @Test
    @DisplayName("entero: dentro del rango pasa")
    void enteroEnRango() {
        assertNull(Validaciones.entero("3", 1, 5));
        assertNull(Validaciones.entero(" 6 ", 1, 6));
    }

    @Test
    @DisplayName("entero: fuera de rango o no numerico falla con el rango en el mensaje")
    void enteroInvalido() {
        String esperado = "Debe ser un numero entre 1 y 5";
        assertEquals(esperado, Validaciones.entero("0", 1, 5));
        assertEquals(esperado, Validaciones.entero("6", 1, 5));
        assertEquals(esperado, Validaciones.entero("tres", 1, 5));
        assertEquals(esperado, Validaciones.entero("", 1, 5));
    }

    @Test
    @DisplayName("monto: positivo con hasta dos decimales")
    void montoValido() {
        assertNull(Validaciones.monto("120"));
        assertNull(Validaciones.monto("120.50"));
        assertNull(Validaciones.monto("120.500"));
    }

    @Test
    @DisplayName("monto: cero o negativo se rechaza")
    void montoNoPositivo() {
        assertEquals("El monto debe ser mayor a 0", Validaciones.monto("0"));
        assertEquals("El monto debe ser mayor a 0", Validaciones.monto("-5.20"));
    }

    @Test
    @DisplayName("monto: mas de dos decimales se rechaza")
    void montoConDemasiadosDecimales() {
        assertEquals("El monto admite hasta 2 decimales", Validaciones.monto("12.345"));
    }

    @Test
    @DisplayName("monto: texto no numerico se rechaza")
    void montoNoNumerico() {
        assertEquals("El monto no es valido", Validaciones.monto("doce"));
        assertEquals("El monto no es valido", Validaciones.monto(""));
    }

    @Test
    @DisplayName("usuario: letras, numeros, punto, guion y guion bajo")
    void usuarioValido() {
        assertNull(Validaciones.usuario("jvallejos"));
        assertNull(Validaciones.usuario("maick.v_2026"));
    }

    @Test
    @DisplayName("usuario: fuera de 3 a 20 caracteres")
    void usuarioLongitud() {
        assertEquals("El usuario debe tener entre 3 y 20 caracteres", Validaciones.usuario("ab"));
        assertEquals("El usuario debe tener entre 3 y 20 caracteres",
                Validaciones.usuario("a".repeat(21)));
    }

    @Test
    @DisplayName("usuario: no admite espacios ni simbolos")
    void usuarioCaracteres() {
        assertEquals("El usuario no admite espacios", Validaciones.usuario("juan perez"));
        assertEquals("El usuario solo admite letras, numeros, punto, guion y guion bajo",
                Validaciones.usuario("juan@dental"));
    }

    @Test
    @DisplayName("fecha: hoy y pasado pasan")
    void fechaValida() {
        assertNull(Validaciones.fechaNoFutura(LocalDate.now(), "La fecha de nacimiento"));
        assertNull(Validaciones.fechaNoFutura(LocalDate.now().minusDays(1), "La fecha de nacimiento"));
    }

    @Test
    @DisplayName("fecha: futura se rechaza")
    void fechaFutura() {
        assertEquals("La fecha de nacimiento no puede ser futura",
                Validaciones.fechaNoFutura(LocalDate.now().plusDays(1), "La fecha de nacimiento"));
    }

    @Test
    @DisplayName("fecha: nula se rechaza")
    void fechaNula() {
        assertEquals("La fecha de nacimiento es obligatoria",
                Validaciones.fechaNoFutura(null, "La fecha de nacimiento"));
    }

    @Test
    @DisplayName("RF-08: YAPE sin numero de operacion se rechaza")
    void operacionYapeSinNumero() {
        assertEquals("RF-08: YAPE requiere N° de operación.",
                Validaciones.validarNumeroOperacion("YAPE", " "));
    }

    @Test
    @DisplayName("RF-08: EFECTIVO no requiere numero de operacion")
    void operacionEfectivo() {
        assertNull(Validaciones.validarNumeroOperacion("EFECTIVO", null));
    }

    @Test
    @DisplayName("RF-08: con numero de operacion pasa")
    void operacionConNumero() {
        assertNull(Validaciones.validarNumeroOperacion("PLIN", "OP-123456"));
    }
}
