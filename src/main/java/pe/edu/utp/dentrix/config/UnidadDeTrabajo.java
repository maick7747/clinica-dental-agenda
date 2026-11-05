package pe.edu.utp.dentrix.config;

import pe.edu.utp.dentrix.excepcion.DentrixException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Ejecuta un caso de uso que necesita varias escrituras como una sola unidad de trabajo.
 * <p>
 * Abre una conexion del pool, desactiva el autocommit, entrega la {@link Connection}
 * a la operacion y confirma o revierte segun el resultado. Los DAO que participan
 * deben usar esa misma conexion (por eso exponen una variante que la recibe) y no
 * cerrarla. Al terminar, la conexion vuelve al pool.
 */
public final class UnidadDeTrabajo {

    /**
     * Operacion que se ejecuta dentro de la unidad de trabajo.
     *
     * @param <T> tipo del resultado
     */
    @FunctionalInterface
    public interface Operacion<T> {
        T ejecutar(Connection cn) throws Exception;
    }

    /**
     * Ejecuta la operacion dentro de una unidad de trabajo y devuelve su resultado.
     *
     * @param operacion trabajo a ejecutar con la conexion transaccional
     * @param <T> tipo del resultado
     * @return resultado de la operacion
     * @throws DentrixException si falla la conexion, la operacion o el commit; en ese
     *         caso la transaccion se revierte
     */
    public <T> T ejecutar(Operacion<T> operacion) throws DentrixException {
        try (Connection cn = ConexionBD.abrir()) {
            cn.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar(cn);
                cn.commit();
                return resultado;
            } catch (DentrixException e) {
                revertir(cn);
                throw e;
            } catch (Exception e) {
                revertir(cn);
                throw new DentrixException("No se pudo completar la operacion.", e);
            } finally {
                restaurarAutocommit(cn);
            }
        } catch (SQLException e) {
            throw new DentrixException("No se pudo completar la unidad de trabajo.", e);
        }
    }

    private void revertir(Connection cn) {
        try {
            cn.rollback();
        } catch (SQLException e) {
            // La excepcion original se conserva; el rollback fallido no la reemplaza.
        }
    }

    private void restaurarAutocommit(Connection cn) {
        try {
            cn.setAutoCommit(true);
        } catch (SQLException e) {
            // Hikari restablece el estado de la conexion al devolverla al pool.
        }
    }
}
