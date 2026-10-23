package pe.edu.utp.dentrix.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import pe.edu.utp.dentrix.config.AppContext;
import pe.edu.utp.dentrix.model.Rol;
import pe.edu.utp.dentrix.model.Usuario;
import pe.edu.utp.dentrix.ui.TareasFX;
import pe.edu.utp.dentrix.ui.validacion.CampoValidado;
import pe.edu.utp.dentrix.ui.validacion.Formulario;
import pe.edu.utp.dentrix.util.Validaciones;

public class LoginController {

    private static final String FXML_MENU = "/pe/edu/utp/dentrix/fxml/menu-principal.fxml";

    private final Formulario formulario = new Formulario();

    @FXML
    private TextField campoUsuario;

    @FXML
    private PasswordField campoClave;

    @FXML
    private Label errorUsuario;

    @FXML
    private Label errorClave;

    @FXML
    private Label etiquetaError;

    @FXML
    private HBox cajaError;

    private boolean ingresando;

    @FXML
    private void initialize() {
        formulario.agregar(CampoValidado.texto(campoUsuario, errorUsuario)
                        .regla(v -> Validaciones.requerido(v, "El usuario")))
                .agregar(CampoValidado.texto(campoClave, errorClave)
                        .regla(v -> Validaciones.requerido(v, "La clave")));
    }

    @FXML
    private void onIngresarClick() {
        if (ingresando) {
            return;
        }
        mostrarError("");
        if (!formulario.validar()) {
            return;
        }
        String usuario = campoUsuario.getText().trim();
        String clave = campoClave.getText();
        ingresando = true;
        TareasFX.ejecutar(() -> {
            AppContext contexto = AppContext.get();
            Usuario logueado = contexto.autenticacion().iniciarSesion(usuario, clave);
            Rol rol = contexto.autenticacion().rolDe(logueado);
            contexto.sesion().abrir(logueado, rol);
            return null;
        }, ok -> {
            ingresando = false;
            campoClave.clear();
            try {
                campoUsuario.getScene().setRoot(FXMLLoader.load(getClass().getResource(FXML_MENU)));
            } catch (Exception e) {
                mostrarError("No se pudo iniciar la aplicación: " + e.getMessage());
            }
        }, error -> {
            ingresando = false;
            mostrarError(TareasFX.mensaje(error));
        });
    }

    private void mostrarError(String mensaje) {
        boolean hay = mensaje != null && !mensaje.isEmpty();
        etiquetaError.setText(hay ? mensaje : "");
        cajaError.setVisible(hay);
        cajaError.setManaged(hay);
    }
}
