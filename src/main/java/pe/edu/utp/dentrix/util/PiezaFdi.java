package pe.edu.utp.dentrix.util;

/**
 * Reglas de la notacion FDI (Federacion Dental Internacional) para piezas dentales.
 * <p>
 * Define que codigos de pieza se aceptan en el sistema: 11-48 para denticion
 * permanente y 51-85 para denticion temporal, con el digito de la unidad
 * (diente) validado dentro de cada cuadrante. Se usa en la ficha clinica y en la
 * validacion previa a persistir, de modo que Java y los CHECK de la base
 * apliquen la misma regla.
 */
public final class PiezaFdi {

    private PiezaFdi() {
    }

    /**
     * Indica si el codigo de pieza es valido segun la notacion FDI.
     * <p>
     * Acepta 11-48 (permanente, unidad 1-8) y 51-85 (temporal, unidad 1-5).
     * Un valor {@code null} se considera valido para permitir piezas opcionales.
     *
     * @param pieza codigo FDI a evaluar
     * @return {@code true} si el codigo es admisible o es {@code null}
     */
    public static boolean esValida(Integer pieza) {
        if (pieza == null) {
            return true;
        }
        if (pieza >= 11 && pieza <= 48) {
            int diente = pieza % 10;
            return diente >= 1 && diente <= 8;
        }
        if (pieza >= 51 && pieza <= 85) {
            int diente = pieza % 10;
            return diente >= 1 && diente <= 5;
        }
        return false;
    }
}
