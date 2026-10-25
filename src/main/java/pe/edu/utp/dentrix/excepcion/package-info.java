/**
 * Excepciones propias del dominio.
 *
 * <p>{@link pe.edu.utp.dentrix.excepcion.DentrixException} es la unica excepcion
 * marcada del sistema: envuelve los errores de JDBC y de las reglas de negocio con un
 * mensaje legible para el usuario. Las capas superiores la capturan y la muestran; no
 * se propagan {@code SQLException} ni mensajes crudos de PostgreSQL.</p>
 */
package pe.edu.utp.dentrix.excepcion;
