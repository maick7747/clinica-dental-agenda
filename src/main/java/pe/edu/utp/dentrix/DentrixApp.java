package pe.edu.utp.dentrix;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.edu.utp.dentrix.config.ConexionBD;

import java.io.IOException;

/**
 * Punto de entrada JavaFX del sistema Dentrix.
 * <p>
 * Cumple el rol de arranque de la capa de presentacion: carga el FXML de login,
 * aplica la hoja de estilos global y libera el pool de conexiones al cerrar.
 * No contiene logica de negocio; delega en los servicios expuestos por
 * {@code AppContext}.
 */
public class DentrixApp extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(DentrixApp.class);
    private static final String FXML_LOGIN = "/pe/edu/utp/dentrix/fxml/login.fxml";
    private static final String CSS_BASE = "/pe/edu/utp/dentrix/estilos.css";
    private static final int ANCHO = 1280;
    private static final int ALTO = 800;

    /**
     * Inicia la interfaz principal cargando la pantalla de login.
     * <p>
     * Construye la escena con el tamano fijo de la aplicacion, registra la hoja
     * de estilos base y muestra la ventana principal.
     *
     * @param stage ventana primaria provista por el runtime de JavaFX
     * @throws IOException si el FXML de login o la hoja de estilos no se pueden leer
     */
    @Override
    public void start(Stage stage) throws IOException {
        LOG.info("Iniciando Dentrix");
        FXMLLoader loader = new FXMLLoader(DentrixApp.class.getResource(FXML_LOGIN));
        Scene scene = new Scene(loader.load(), ANCHO, ALTO);
        scene.getStylesheets().add(DentrixApp.class.getResource(CSS_BASE).toExternalForm());
        stage.setTitle("Dentrix - Sistema de Gestion Clinica");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Cierra los recursos de la aplicacion al terminar el ciclo de vida JavaFX.
     * <p>
     * Cierra el pool de conexiones a la base de datos para liberar las conexiones
     * abiertas contra PostgreSQL.
     */
    @Override
    public void stop() {
        LOG.info("Cerrando Dentrix");
        ConexionBD.cerrar();
    }

    /**
     * Arranca el runtime de JavaFX y ejecuta la aplicacion.
     *
     * @param args argumentos de linea de comandos; no se usan
     */
    public static void main(String[] args) {
        launch();
    }
}
