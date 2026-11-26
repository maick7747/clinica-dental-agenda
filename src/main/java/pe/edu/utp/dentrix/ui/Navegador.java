package pe.edu.utp.dentrix.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * Navegacion entre pantallas FXML de la aplicacion.
 * <p>
 * Mantiene un manejador estatico que registra el shell de la aplicacion y publica las
 * rutas de las pantallas principales. Los controladores piden el cambio con {@code ir} sin
 * conocer al contenedor que lo ejecuta. Tambien conserva una pila para que {@code volver}
 * regrese a la pantalla de origen.
 */
public final class Navegador {

    public static final String LOGIN = "/pe/edu/utp/dentrix/fxml/login.fxml";

    public static final String MENU = "/pe/edu/utp/dentrix/fxml/menu-principal.fxml";

    public static final String INICIO = "/pe/edu/utp/dentrix/fxml/dashboard.fxml";

    public static final String DASHBOARD = INICIO;

    public static final String PRESUPUESTOS = "/pe/edu/utp/dentrix/fxml/presupuesto.fxml";

    public static final String PACIENTES = "/pe/edu/utp/dentrix/fxml/pacientes.fxml";

    public static final String EJECUCION = "/pe/edu/utp/dentrix/fxml/ejecucion.fxml";

    public static final String FICHA_CLINICA = "/pe/edu/utp/dentrix/fxml/ficha-clinica.fxml";

    public static final String SALA_ESPERA = "/pe/edu/utp/dentrix/fxml/sala-espera.fxml";

    public static final String AGENDA = "/pe/edu/utp/dentrix/fxml/agenda.fxml";

    public static final String CAJA = "/pe/edu/utp/dentrix/fxml/caja.fxml";

    public static final String REPORTES = "/pe/edu/utp/dentrix/fxml/reportes.fxml";

    public static final String USUARIOS = "/pe/edu/utp/dentrix/fxml/usuarios.fxml";

    public static final String CONFIGURACION = "/pe/edu/utp/dentrix/fxml/configuracion.fxml";

    private static final Deque<String> PILA = new ArrayDeque<>();

    private static String actual = INICIO;

    private static Consumer<String> manejador;

    private Navegador() {
    }

    /**
     * Registra el manejador que ejecuta el cambio de pantalla.
     *
     * @param destino funcion que recibe la ruta FXML destino y muestra la pantalla
     */
    public static void registrar(Consumer<String> destino) {
        manejador = destino;
    }

    /**
     * Quita el manejador registrado; las llamadas posteriores a {@code ir} se ignoran.
     */
    public static void limpiar() {
        manejador = null;
    }

    /**
     * Solicita la navegacion a una ruta FXML.
     * <p>
     * Si no hay manejador registrado la llamada no tiene efecto. Guarda la pantalla
     * actual en el historial para que {@code volver} pueda regresar a ella.
     *
     * @param fxml recurso FXML destino, por ejemplo {@code Navegador.PACIENTES}
     */
    public static void ir(String fxml) {
        if (fxml == null || fxml.equals(actual)) {
            return;
        }
        PILA.push(actual);
        actual = fxml;
        if (manejador != null) {
            manejador.accept(fxml);
        }
    }

    /**
     * Vuelve a la pantalla anterior; si no hay historial, va al inicio.
     */
    public static void volver() {
        String destino = PILA.isEmpty() ? INICIO : PILA.pop();
        actual = destino;
        if (manejador != null) {
            manejador.accept(destino);
        }
    }

    /**
     * Reinicia el historial (se llama al registrar el shell y al cerrar sesion).
     */
    public static void reiniciar() {
        PILA.clear();
        actual = INICIO;
    }
}
