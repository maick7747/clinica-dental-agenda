package pe.edu.utp.dentrix.ui;

import java.util.function.Consumer;

/**
 * Navegacion entre pantallas FXML de la aplicacion.
 * <p>
 * Mantiene un manejador estatico que registra el shell de la aplicacion y publica las
 * rutas de las pantallas principales. Los controladores piden el cambio con {@code ir} sin
 * conocer al contenedor que lo ejecuta.
 */
public final class Navegador {

    public static final String INICIO = "/pe/edu/utp/dentrix/fxml/dashboard.fxml";

    public static final String PRESUPUESTOS = "/pe/edu/utp/dentrix/fxml/presupuesto.fxml";

    public static final String PACIENTES = "/pe/edu/utp/dentrix/fxml/pacientes.fxml";

    public static final String EJECUCION = "/pe/edu/utp/dentrix/fxml/ejecucion.fxml";

    public static final String FICHA_CLINICA = "/pe/edu/utp/dentrix/fxml/ficha-clinica.fxml";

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
     * Si no hay manejador registrado la llamada no tiene efecto.
     *
     * @param fxml recurso FXML destino, por ejemplo {@code Navegador.PACIENTES}
     */
    public static void ir(String fxml) {
        if (manejador != null) {
            manejador.accept(fxml);
        }
    }
}
