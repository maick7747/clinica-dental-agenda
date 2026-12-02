package pe.edu.utp.dentrix.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import pe.edu.utp.dentrix.config.SesionActual;
import pe.edu.utp.dentrix.excepcion.DentrixException;

/**
 * Control de acceso por rol en la capa de servicios.
 * <p>
 * Es fail-closed: sin sesion activa o sin rol, toda accion se deniega. La
 * unica excepcion es {@link #paraPruebas()}, una fabrica explicita pensada para
 * los tests unitarios que ejercitan servicios sin abrir sesion. No debe usarse
 * desde {@code AppContext} ni desde la interfaz.
 */
public final class Autorizador {

    private static final Logger LOG = LoggerFactory.getLogger(Autorizador.class);

    private final SesionActual sesion;
    private final boolean permitirTodo;

    /**
     * Crea el autorizador de produccion ligado a la sesion del usuario.
     *
     * @param sesion sesion actual de la aplicacion
     */
    public Autorizador(SesionActual sesion) {
        this.sesion = sesion;
        this.permitirTodo = false;
    }

    private Autorizador(boolean permitirTodo) {
        this.sesion = null;
        this.permitirTodo = permitirTodo;
    }

    /**
     * Autorizador permisivo solo para pruebas. No tiene efectos en produccion.
     *
     * @return autorizador que concede todas las acciones
     */
    public static Autorizador paraPruebas() {
        return new Autorizador(true);
    }

    /**
     * Indica si el rol actual puede ejecutar la accion.
     *
     * @param accion accion a comprobar
     * @return {@code true} si esta permitida
     */
    public boolean puede(Accion accion) {
        if (permitirTodo) {
            return true;
        }
        if (sesion == null || !sesion.activa() || sesion.getRol() == null) {
            return false;
        }
        return accion.permite(sesion.getRol().getCodigo());
    }

    /**
     * Exige permiso para la accion y lanza una excepcion legible si falta.
     *
     * @param accion accion a comprobar
     * @throws DentrixException si el rol actual no puede ejecutarla
     */
    public void exigir(Accion accion) throws DentrixException {
        if (!puede(accion)) {
            LOG.warn("Acceso denegado accion={}", accion.name());
            throw new DentrixException("Acceso denegado: el rol actual no puede " + accion.descripcion() + ".");
        }
    }
}
