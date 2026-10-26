package pe.edu.utp.dentrix.ui;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Utilidades para ejecutar trabajo pesado fuera del hilo de JavaFX.
 * <p>
 * {@code ejecutar} lanza el servicio en un hilo virtual mediante un {@code Task} y
 * devuelve el resultado al hilo de la interfaz con los callbacks de exito y de error, de
 * modo que la ventana no se bloquea mientras corre la consulta o la transaccion.
 */
public final class TareasFX {

    private TareasFX() {
    }

    /**
     * Ejecuta un trabajo en segundo plano y notifica el resultado en el hilo de JavaFX.
     * <p>
     * El trabajo corre en un hilo virtual; {@code alTerminar} recibe el valor devuelto y
     * {@code alFallar} la excepcion, o una {@code IllegalStateException} si la tarea fallo
     * sin una causa asociada.
     *
     * @param <T> tipo del resultado que produce el trabajo
     * @param trabajo operacion a ejecutar fuera del hilo de interfaz
     * @param alTerminar consumidor del resultado exitoso
     * @param alFallar consumidor del error
     */
    public static <T> void ejecutar(Callable<T> trabajo, Consumer<T> alTerminar, Consumer<Throwable> alFallar) {
        Task<T> tarea = new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabajo.call();
            }
        };
        tarea.setOnSucceeded(evento -> alTerminar.accept(tarea.getValue()));
        tarea.setOnFailed(evento -> alFallar.accept(
                tarea.getException() == null
                        ? new IllegalStateException("La tarea no pudo completarse")
                        : tarea.getException()));
        Thread.ofVirtual().name("dentrix-tarea").start(tarea);
    }

    /**
     * Extrae un mensaje legible de un error.
     *
     * @param error excepcion capturada
     * @return el mensaje del error o, si viene vacio, el nombre simple de su clase
     */
    public static String mensaje(Throwable error) {
        String mensaje = error.getMessage();
        return mensaje == null || mensaje.isBlank() ? error.getClass().getSimpleName() : mensaje;
    }
}
