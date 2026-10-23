package pe.edu.utp.dentrix.ui;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginFxmlTest {

    @BeforeAll
    static void arrancarJavaFx() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException yaArrancado) {
        }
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
        if (!listo.await(20, TimeUnit.SECONDS)) {
            throw new AssertionError("La operacion en el hilo de JavaFX no termino");
        }
        if (fallo.get() != null) {
            throw new AssertionError(fallo.get().getMessage(), fallo.get());
        }
        return valor.get();
    }

    @Test
    @DisplayName("el login avisa en cada campo cuando faltan usuario o clave")
    void validaLosCamposDelLogin() throws Exception {
        Parent pantalla = enFx(() -> {
            FXMLLoader cargador = new FXMLLoader(getClass()
                    .getResource("/pe/edu/utp/dentrix/fxml/login.fxml"));
            Parent raiz = cargador.load();
            Scene escena = new Scene(raiz, 1280, 800);
            escena.getStylesheets().add(getClass()
                    .getResource("/pe/edu/utp/dentrix/estilos.css").toExternalForm());
            raiz.applyCss();
            raiz.layout();
            return raiz;
        });

        assertNotNull(pantalla.lookup("#campoUsuario"), "Falta el campo de usuario");
        assertNotNull(pantalla.lookup("#campoClave"), "Falta el campo de clave");
        assertNotNull(pantalla.lookup("#btnIngresar"), "Falta el boton de ingreso");

        Label errorUsuario = (Label) pantalla.lookup("#errorUsuario");
        Label errorClave = (Label) pantalla.lookup("#errorClave");
        assertNotNull(errorUsuario, "Falta la etiqueta de error del usuario");
        assertNotNull(errorClave, "Falta la etiqueta de error de la clave");
        assertFalse(errorUsuario.isVisible(), "El error del usuario no debe mostrarse al abrir");
        assertFalse(errorClave.isVisible(), "El error de la clave no debe mostrarse al abrir");

        enFx(() -> {
            ((Button) pantalla.lookup("#btnIngresar")).fire();
            return null;
        });

        assertTrue(errorUsuario.isVisible(), "Al ingresar sin usuario debe marcarse el campo");
        assertEquals("El usuario es obligatorio", errorUsuario.getText());
        assertTrue(errorClave.isVisible(), "Al ingresar sin clave debe marcarse el campo");
        assertEquals("La clave es obligatoria", errorClave.getText());
    }
}
