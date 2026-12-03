package pe.edu.utp.dentrix;

/**
 * Lanzador de la aplicacion empaquetada.
 * <p>
 * La clase principal de JavaFX ({@link DentrixApp}) hereda de {@code Application}; cuando se
 * ejecuta desde un artefacto con JavaFX en el classpath, la JVM rechaza el arranque con el
 * mensaje «JavaFX runtime components are missing». Esta clase no hereda de {@code Application}
 * y delega el arranque, de modo que la distribucion generada con jpackage inicia sin exigir
 * modulos en la linea de comandos.
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Punto de entrada de la distribucion.
     *
     * @param args argumentos de linea de comandos
     */
    public static void main(String[] args) {
        DentrixApp.main(args);
    }
}
