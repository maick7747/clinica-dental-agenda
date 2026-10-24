package pe.edu.utp.dentrix.ui;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.AppContext;
import pe.edu.utp.dentrix.config.ConexionBD;
import pe.edu.utp.dentrix.excepcion.DentrixException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Capturas del antes/despues de la validacion en vivo (F2).
 * No forma parte de la suite funcional: se ejecuta solo con
 * -Dtest=CapturasValidacionTest -Dcapturas.dir=docs/capturas_app
 */
class CapturasValidacionTest {

    private static final int ANCHO = 1280;
    private static final int ALTO = 800;

    private static void arrancarJavaFx() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException yaArrancado) {
        }
        Platform.setImplicitExit(false);
    }

    private static <T> T enFx(Callable<T> accion) throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        AtomicReference<T> valor = new AtomicReference<>();
        AtomicReference<Throwable> fallo = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                valor.set(accion.call());
            } catch (Throwable t) {
                fallo.set(t);
            } finally {
                listo.countDown();
            }
        });
        if (!listo.await(40, TimeUnit.SECONDS)) {
            throw new AssertionError("La operacion en el hilo de JavaFX no termino");
        }
        if (fallo.get() != null) {
            throw new AssertionError(fallo.get().getMessage(), fallo.get());
        }
        return valor.get();
    }

    @Test
    void capturarValidacionEnVivo() throws Exception {
        String destino = System.getenv("CAPTURAS_DIR");
        if (destino == null || destino.isBlank()) {
            destino = System.getProperty("capturas.dir");
        }
        assumeTrue(destino != null && !destino.isBlank(), "Falta CAPTURAS_DIR");

        Connection conexion = null;
        try {
            conexion = ConexionBD.abrir();
        } catch (DentrixException e) {
            conexion = null;
        }
        assumeTrue(conexion != null, "config.properties o BD no disponibles");
        conexion.close();

        File carpeta = new File(destino);
        carpeta.mkdirs();

        AppContext contexto = AppContext.get();
        var usuario = contexto.usuarios().buscarPorUsername("jvallejos")
                .orElseThrow(() -> new IllegalStateException("Falta el usuario jvallejos"));
        var rol = contexto.roles().buscarPorId(usuario.getRolId())
                .orElseThrow(() -> new IllegalStateException("Falta el rol de jvallejos"));
        contexto.sesion().abrir(usuario, rol);

        arrancarJavaFx();

        capturar(carpeta, "V3_login_validacion", "/pe/edu/utp/dentrix/fxml/login.fxml",
                raiz -> ((Button) raiz.lookup("#btnIngresar")).fire());

        capturar(carpeta, "V3_pacientes_validacion", "/pe/edu/utp/dentrix/fxml/pacientes.fxml",
                raiz -> {
                    ((TextField) raiz.lookup("#campoDni")).setText("12");
                    ((TextField) raiz.lookup("#campoApellidos")).setText("");
                    ((TextField) raiz.lookup("#campoNombres")).setText("");
                    ((TextField) raiz.lookup("#campoCelular")).setText("abc");
                    ((DatePicker) raiz.lookup("#campoFechaNac")).setValue(null);
                    ((Button) raiz.lookup("#btnGuardar")).fire();
                });

        capturar(carpeta, "V4_usuarios_validacion", "/pe/edu/utp/dentrix/fxml/usuarios.fxml",
                raiz -> {
                    ((TextField) raiz.lookup("#campoUsername")).setText("ab");
                    ((TextField) raiz.lookup("#campoNombres")).setText("");
                    ((TextField) raiz.lookup("#campoApellidos")).setText("");
                    ((TextField) raiz.lookup("#campoDni")).setText("12");
                    ((Button) raiz.lookup("#btnGuardarUsuario")).fire();
                });

        capturar(carpeta, "V4_caja_validacion", "/pe/edu/utp/dentrix/fxml/caja.fxml",
                raiz -> {
                    ((TextField) raiz.lookup("#campoCantidad")).setText("abc");
                    ((TextField) raiz.lookup("#campoPieza")).setText("49");
                    ((Button) raiz.lookup("#btnAgregarLinea")).fire();
                    javafx.scene.control.ComboBox<?> modalidad =
                            (javafx.scene.control.ComboBox<?>) raiz.lookup("#comboModalidad");
                    if (modalidad != null && !modalidad.getItems().isEmpty()) {
                        int indice = 0;
                        for (int i = 0; i < modalidad.getItems().size(); i++) {
                            if ("YAPE".equals(String.valueOf(modalidad.getItems().get(i)))) {
                                indice = i;
                                break;
                            }
                        }
                        modalidad.getSelectionModel().select(indice);
                    }
                    ((TextField) raiz.lookup("#campoOperacion")).setText("");
                    ((Button) raiz.lookup("#btnEmitirBoleta")).fire();
                });

        capturar(carpeta, "V5_agenda_validacion", "/pe/edu/utp/dentrix/fxml/agenda.fxml",
                ANCHO, 1180,
                raiz -> {
                    ((javafx.scene.control.ComboBox<?>) raiz.lookup("#comboPaciente"))
                            .getSelectionModel().clearSelection();
                    ((javafx.scene.control.ComboBox<?>) raiz.lookup("#comboOdontologo"))
                            .getSelectionModel().clearSelection();
                    ((javafx.scene.control.ComboBox<?>) raiz.lookup("#comboConsultorio"))
                            .getSelectionModel().clearSelection();
                    ((TextField) raiz.lookup("#campoInicio")).setText("9");
                    ((Button) raiz.lookup("#btnGuardarCita")).fire();
                });

        Long borrador = null;
        boolean creado = false;
        for (var previo : contexto.presupuestos().listarPorPaciente(2)) {
            if ("BORRADOR".equals(previo.getEstado())) {
                borrador = previo.getId();
                break;
            }
        }
        if (borrador == null) {
            var fichas = contexto.fichas().listarPorPaciente(2);
            if (!fichas.isEmpty()) {
                borrador = contexto.presupuestos()
                        .crearDesdeFicha(fichas.get(0).getId(), usuario.getId()).getId();
                creado = true;
            }
        }
        try {
            if (borrador != null) {
                Long idBorrador = borrador;
                capturar(carpeta, "V5_presupuesto_validacion",
                        "/pe/edu/utp/dentrix/fxml/presupuesto.fxml",
                        raiz -> seleccionarPaciente(raiz, 2),
                        raiz -> seleccionarPresupuesto(raiz, idBorrador),
                        raiz -> {
                            ((TextField) raiz.lookup("#campoPieza")).setText("49");
                            ((Button) raiz.lookup("#btnAgregarItem")).fire();
                        });
            }
        } finally {
            if (creado && borrador != null) {
                contexto.presupuestos().descartar(borrador);
            }
        }

        capturar(carpeta, "V5_configuracion_validacion",
                "/pe/edu/utp/dentrix/fxml/configuracion.fxml",
                raiz -> {
                    ((TextField) raiz.lookup("#campoCodTrat")).setText("");
                    ((TextField) raiz.lookup("#campoNomTrat")).setText("");
                    ((TextField) raiz.lookup("#campoPrecio")).setText("abc");
                    ((Button) raiz.lookup("#btnGuardarTratamiento")).fire();
                });

        capturar(carpeta, "V6_ficha_odontograma_validacion",
                "/pe/edu/utp/dentrix/fxml/ficha-clinica.fxml", ANCHO, 900,
                raiz -> seleccionarPaciente(raiz, 2),
                raiz -> seleccionarFicha(raiz),
                raiz -> {
                    ((javafx.scene.control.ComboBox<?>) raiz.lookup("#comboPiezaOdonto"))
                            .setValue(null);
                    ((Button) raiz.lookup("#btnGuardarPieza")).fire();
                });

        capturar(carpeta, "V6_ficha_plan_validacion",
                "/pe/edu/utp/dentrix/fxml/ficha-clinica.fxml", ANCHO, 900,
                raiz -> seleccionarPaciente(raiz, 2),
                raiz -> seleccionarFicha(raiz),
                raiz -> {
                    ((Button) raiz.lookup("#btnAgregarDiagnostico")).fire();
                    ((Button) raiz.lookup("#btnAgregarLineaPlan")).fire();
                    raiz.applyCss();
                    raiz.layout();
                    ((javafx.scene.control.ScrollPane) raiz.lookup("#scrollFicha"))
                            .setVvalue(0.5);
                });
    }

    private static void seleccionarFicha(Parent raiz) {
        javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.FichaClinica> combo =
                (javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.FichaClinica>)
                        raiz.lookup("#comboFichas");
        if (!combo.getItems().isEmpty()) {
            combo.getSelectionModel().select(0);
        }
    }

    private static void seleccionarPaciente(Parent raiz, int pacienteId) {
        javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.Paciente> combo =
                (javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.Paciente>)
                        raiz.lookup("#comboPaciente");
        combo.getItems().stream()
                .filter(p -> Integer.valueOf(pacienteId).equals(p.getId()))
                .findFirst()
                .ifPresent(combo::setValue);
    }

    private static void seleccionarPresupuesto(Parent raiz, Long presupuestoId) {
        javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.Presupuesto> combo =
                (javafx.scene.control.ComboBox<pe.edu.utp.dentrix.model.Presupuesto>)
                        raiz.lookup("#comboPresupuesto");
        combo.getItems().stream()
                .filter(p -> presupuestoId.equals(p.getId()))
                .findFirst()
                .ifPresent(combo::setValue);
    }

    @SafeVarargs
    private final void capturar(File carpeta, String nombre, String fxml,
                                Consumer<Parent>... preparar) throws Exception {
        capturar(carpeta, nombre, fxml, ANCHO, ALTO, preparar);
    }

    @SafeVarargs
    private final void capturar(File carpeta, String nombre, String fxml, int ancho, int alto,
                                Consumer<Parent>... preparar) throws Exception {
        Parent raiz = enFx(() -> {
            Parent cargado = FXMLLoader.load(getClass().getResource(fxml));
            Scene escena = new Scene(cargado, ancho, alto);
            escena.setFill(Color.WHITE);
            escena.getStylesheets().add(getClass()
                    .getResource("/pe/edu/utp/dentrix/estilos.css").toExternalForm());
            Stage stage = new Stage();
            stage.setScene(escena);
            stage.show();
            cargado.applyCss();
            cargado.layout();
            return cargado;
        });
        Thread.sleep(2200);
        if (preparar != null) {
            for (Consumer<Parent> paso : preparar) {
                enFx(() -> {
                    paso.accept(raiz);
                    return null;
                });
                Thread.sleep(1800);
            }
        }
        enFx(() -> {
            raiz.applyCss();
            raiz.layout();
            return null;
        });
        WritableImage imagen = enFx(() -> raiz.getScene().snapshot(null));
        guardar(imagen, new File(carpeta, nombre + ".png"));
        enFx(() -> {
            ((Stage) raiz.getScene().getWindow()).close();
            return null;
        });
        System.out.println("CAPTURA " + new File(carpeta, nombre + ".png").getAbsolutePath());
    }

    private void guardar(WritableImage imagen, File archivo) throws Exception {
        int ancho = (int) imagen.getWidth();
        int alto = (int) imagen.getHeight();
        BufferedImage salida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        PixelReader lector = imagen.getPixelReader();
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                salida.setRGB(x, y, lector.getArgb(x, y));
            }
        }
        ImageIO.write(salida, "png", archivo);
    }
}
