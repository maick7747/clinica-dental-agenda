/**
 * Configuracion transversal de la aplicacion.
 *
 * <p>{@link pe.edu.utp.dentrix.config.AppConfig} lee {@code config.properties};
 * {@link pe.edu.utp.dentrix.config.ConexionBD} crea y cierra el pool de conexiones
 * (HikariCP); {@link pe.edu.utp.dentrix.config.AppContext} arma una sola vez los DAO y
 * servicios con inyeccion manual; y {@link pe.edu.utp.dentrix.config.SesionActual}
 * conserva el usuario y el rol autenticados para las pantallas.</p>
 */
package pe.edu.utp.dentrix.config;
