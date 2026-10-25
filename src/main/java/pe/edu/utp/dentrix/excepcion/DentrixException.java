package pe.edu.utp.dentrix.excepcion;

/**
 * Excepcion comprobada propia del dominio de Dentrix.
 * <p>
 * Unifica los fallos de infraestructura y de negocio para que las capas
 * superiores (servicios y controladores) manejen un solo tipo, sin filtrar
 * detalles de JDBC ni de la tecnologia de persistencia.
 */
public class DentrixException extends Exception {

    /**
     * Crea la excepcion con un mensaje legible para el usuario.
     *
     * @param mensaje descripcion del error
     */
    public DentrixException(String mensaje) {
        super(mensaje);
    }

    /**
     * Crea la excepcion conservando la causa original para depuracion.
     *
     * @param mensaje descripcion del error
     * @param causa excepcion original que provoco el fallo
     */
    public DentrixException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
