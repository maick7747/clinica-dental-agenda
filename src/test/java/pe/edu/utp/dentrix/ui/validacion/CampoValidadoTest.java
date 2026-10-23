package pe.edu.utp.dentrix.ui.validacion;

import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.util.Validaciones;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CampoValidadoTest {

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
    @DisplayName("no marca nada mientras el usuario no haya intentado guardar")
    void noInterrumpeMientrasEscribeLaPrimeraVez() throws Exception {
        enFx(() -> {
            TextField campo = new TextField();
            Label mensaje = new Label();
            CampoValidado validado = CampoValidado.texto(campo, mensaje)
                    .regla(v -> Validaciones.requerido(v, "El nombre"));

            campo.setText("A");
            campo.setText("");
            assertFalse(campo.getStyleClass().contains("campo-error"));
            assertTrue(mensaje.getText().isEmpty());
            return null;
        });
    }

    @Test
    @DisplayName("al guardar marca el campo y escribe el mensaje")
    void marcaElErrorAlValidarElFormulario() throws Exception {
        enFx(() -> {
            TextField campo = new TextField("123");
            Label mensaje = new Label();
            CampoValidado validado = CampoValidado.texto(campo, mensaje).regla(Validaciones::dni);

            assertFalse(validado.esValido());
            assertTrue(campo.getStyleClass().contains("campo-error"));
            assertTrue(mensaje.isVisible());
            assertEquals("El DNI debe tener exactamente 8 digitos", mensaje.getText());
            return null;
        });
    }

    @Test
    @DisplayName("al corregir el valor el error desaparece sin volver a guardar")
    void seLimpiaAlCorregir() throws Exception {
        enFx(() -> {
            TextField campo = new TextField("123");
            Label mensaje = new Label();
            CampoValidado validado = CampoValidado.texto(campo, mensaje).regla(Validaciones::dni);
            validado.esValido();

            campo.setText("12345678");
            assertFalse(campo.getStyleClass().contains("campo-error"));
            assertFalse(mensaje.isVisible());
            assertTrue(mensaje.getText().isEmpty());
            assertTrue(validado.esValido());
            return null;
        });
    }

    @Test
    @DisplayName("un combo sin seleccion tambien se puede validar")
    void comboRequerido() throws Exception {
        enFx(() -> {
            ComboBox<String> combo = new ComboBox<>();
            Label mensaje = new Label();
            CampoValidado validado = CampoValidado.combo(combo, mensaje)
                    .regla(v -> Validaciones.requerido(v, "El odontologo"));

            assertFalse(validado.esValido());
            assertEquals("El odontologo es obligatorio", mensaje.getText());

            combo.getItems().add("Dra. Perez");
            combo.getSelectionModel().selectFirst();
            assertTrue(validado.esValido());
            assertFalse(mensaje.isVisible());
            return null;
        });
    }

    @Test
    @DisplayName("una fecha nula o futura se marca en el DatePicker")
    void fechaNoFutura() throws Exception {
        enFx(() -> {
            DatePicker fecha = new DatePicker();
            Label mensaje = new Label();
            CampoValidado validado = CampoValidado.fecha(fecha, mensaje)
                    .regla(v -> Validaciones.fechaNoFutura(fecha.getValue(), "La fecha de nacimiento"));

            assertFalse(validado.esValido());
            assertEquals("La fecha de nacimiento es obligatoria", mensaje.getText());
            return null;
        });
    }

    @Test
    @DisplayName("el formulario valida todos los campos y solo pasa si todos estan bien")
    void formularioValidaTodos() throws Exception {
        enFx(() -> {
            TextField dni = new TextField("12");
            Label errorDni = new Label();
            TextField nombre = new TextField("");
            Label errorNombre = new Label();
            Formulario formulario = new Formulario()
                    .agregar(CampoValidado.texto(dni, errorDni).regla(Validaciones::dni))
                    .agregar(CampoValidado.texto(nombre, errorNombre)
                            .regla(v -> Validaciones.requerido(v, "El nombre")));

            assertFalse(formulario.validar());
            assertTrue(dni.getStyleClass().contains("campo-error"));
            assertTrue(nombre.getStyleClass().contains("campo-error"));

            dni.setText("12345678");
            assertFalse(formulario.validar());

            nombre.setText("Ana Perez");
            assertTrue(formulario.validar());
            assertNotNull(formulario);
            return null;
        });
    }
}
