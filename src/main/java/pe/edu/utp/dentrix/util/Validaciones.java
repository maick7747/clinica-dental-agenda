package pe.edu.utp.dentrix.util;

import java.time.LocalDate;

public final class Validaciones {

    private Validaciones() {
    }

    public static String requerido(String valor, String etiqueta) {
        throw new UnsupportedOperationException("Validaciones.requerido aun no implementado");
    }

    public static String dni(String valor) {
        throw new UnsupportedOperationException("Validaciones.dni aun no implementado");
    }

    public static String telefono(String valor) {
        throw new UnsupportedOperationException("Validaciones.telefono aun no implementado");
    }

    public static String entero(String valor, int minimo, int maximo) {
        throw new UnsupportedOperationException("Validaciones.entero aun no implementado");
    }

    public static String monto(String valor) {
        throw new UnsupportedOperationException("Validaciones.monto aun no implementado");
    }

    public static String usuario(String valor) {
        throw new UnsupportedOperationException("Validaciones.usuario aun no implementado");
    }

    public static String fechaNoFutura(LocalDate valor, String etiqueta) {
        throw new UnsupportedOperationException("Validaciones.fechaNoFutura aun no implementado");
    }
}
