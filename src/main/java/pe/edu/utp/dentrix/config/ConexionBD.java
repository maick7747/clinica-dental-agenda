package pe.edu.utp.dentrix.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.edu.utp.dentrix.excepcion.DentrixException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Fuente unica de conexiones JDBC a PostgreSQL mediante un pool HikariCP.
 * <p>
 * Encapsula la configuracion de la base (host, puerto, esquema y credenciales),
 * crea el pool de forma perezosa y lo cierra al apagar la aplicacion. Los DAO
 * piden conexiones a traves de {@link #abrir()} en lugar de abrir sockets propios,
 * de modo que el resto del sistema depende de esta unica infraestructura.
 */
public final class ConexionBD {

    private static final Logger LOG = LoggerFactory.getLogger(ConexionBD.class);
    private static final String DRIVER = "org.postgresql.Driver";
    private static final int MAXIMO_POOL = 5;

    private static HikariDataSource pool;

    private ConexionBD() {
    }

    /**
     * Obtiene una conexion del pool, creandolo si aun no existe.
     * <p>
     * La conexion devuelta debe cerrarse por el llamador (o usarse en
     * try-with-resources) para devolverla al pool. No abre transacciones:
     * el manejo de commit y rollback es responsabilidad de
     * {@link UnidadDeTrabajo}; los DAO que participan reciben esa conexion y no la cierran.
     *
     * @return conexion JDBC activa contra la base dentrix
     * @throws DentrixException si no se puede crear el pool o tomar una conexion
     */
    public static Connection abrir() throws DentrixException {
        try {
            return pool().getConnection();
        } catch (SQLException e) {
            LOG.error("No se pudo obtener una conexion del pool: {}", e.getMessage(), e);
            throw new DentrixException("No se pudo conectar a PostgreSQL: " + e.getMessage(), e);
        }
    }

    /**
     * Cierra el pool de conexiones y lo deja en null.
     * <p>
     * Es idempotente: si el pool ya estaba cerrado o no fue creado, no hace nada.
     * Se invoca al detener la aplicacion y desde el shutdown hook del runtime.
     */
    public static synchronized void cerrar() {
        if (pool != null && !pool.isClosed()) {
            pool.close();
            LOG.info("Pool de conexiones cerrado");
        }
        pool = null;
    }

    private static synchronized HikariDataSource pool() throws DentrixException {
        if (pool == null || pool.isClosed()) {
            AppConfig cfg = AppConfig.get();
            String url = "jdbc:postgresql://" + cfg.get("db.host", "localhost")
                    + ":" + cfg.get("db.puerto", "5432")
                    + "/" + cfg.get("db.nombre", "dentrix")
                    + "?currentSchema=" + cfg.get("db.esquema", "dentrix");
            HikariConfig configuracion = new HikariConfig();
            configuracion.setPoolName("dentrix-pool");
            configuracion.setDriverClassName(DRIVER);
            configuracion.setJdbcUrl(url);
            configuracion.setUsername(cfg.get("db.usuario"));
            configuracion.setPassword(cfg.get("db.clave"));
            configuracion.setMaximumPoolSize(MAXIMO_POOL);
            configuracion.setMinimumIdle(1);
            configuracion.setConnectionTimeout(10_000);
            try {
                pool = new HikariDataSource(configuracion);
                LOG.info("Pool de conexiones iniciado: {}", url);
            } catch (RuntimeException e) {
                LOG.error("No se pudo iniciar el pool contra {}: {}", url, causa(e), e);
                throw new DentrixException("No se pudo conectar a PostgreSQL: " + causa(e), e);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(ConexionBD::cerrar, "dentrix-pool-cierre"));
        }
        return pool;
    }

    private static String causa(RuntimeException e) {
        Throwable raiz = e;
        while (raiz.getCause() != null) {
            raiz = raiz.getCause();
        }
        return raiz.getMessage() == null ? e.getMessage() : raiz.getMessage();
    }
}
