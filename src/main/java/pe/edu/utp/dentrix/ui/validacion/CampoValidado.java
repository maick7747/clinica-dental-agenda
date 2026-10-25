package pe.edu.utp.dentrix.ui.validacion;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Envoltorio de validacion para un control JavaFX (texto, combo o fecha).
 * <p>
 * Asocia un control con un mensaje de error y una cadena de reglas que
 * devuelven texto de error o {@code null}. Escucha los cambios y el foco del
 * control para pintar el estado invalido solo cuando el usuario ya interactuo.
 * Forma parte de la capa de presentacion y no conoce la persistencia.
 */
public final class CampoValidado {

    public static final String ESTILO_ERROR = "campo-error";

    private final Node control;
    private final Label mensaje;
    private final Supplier<String> lector;
    private final List<Function<String, String>> reglas = new ArrayList<>();
    private boolean pedido;

    private CampoValidado(Node control, Label mensaje, Supplier<String> lector) {
        this.control = control;
        this.mensaje = mensaje;
        this.lector = lector;
        if (control instanceof TextInputControl texto) {
            texto.textProperty().addListener((observado, anterior, actual) -> evaluar());
            texto.focusedProperty().addListener((observado, anterior, enfocado) -> {
                if (!enfocado) {
                    pedido = true;
                    evaluar();
                }
            });
        } else if (control instanceof ComboBox<?> combo) {
            combo.valueProperty().addListener((observado, anterior, actual) -> {
                pedido = true;
                evaluar();
            });
        } else if (control instanceof DatePicker fecha) {
            fecha.valueProperty().addListener((observado, anterior, actual) -> {
                pedido = true;
                evaluar();
            });
            fecha.focusedProperty().addListener((observado, anterior, enfocado) -> {
                if (!enfocado) {
                    pedido = true;
                    evaluar();
                }
            });
        }
        if (mensaje != null) {
            mensaje.setVisible(false);
            mensaje.setManaged(false);
        }
    }

    /**
     * Crea un campo validado sobre un control de texto editable.
     *
     * @param campo control de entrada de texto
     * @param mensaje etiqueta donde se mostrara el error; puede ser {@code null}
     * @return campo validado asociado al control
     */
    public static CampoValidado texto(TextInputControl campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, campo::getText);
    }

    /**
     * Crea un campo validado sobre un combo box.
     * <p>
     * El valor evaluado es el {@code toString()} del elemento seleccionado, o
     * {@code null} si no hay seleccion.
     *
     * @param campo combo box a validar
     * @param mensaje etiqueta donde se mostrara el error; puede ser {@code null}
     * @param <T> tipo de elemento del combo
     * @return campo validado asociado al combo
     */
    public static <T> CampoValidado combo(ComboBox<T> campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, () -> {
            T valor = campo.getValue();
            return valor == null ? null : valor.toString();
        });
    }

    /**
     * Crea un campo validado sobre un selector de fecha.
     * <p>
     * El valor evaluado es la fecha seleccionada en formato ISO, o {@code null}
     * si el selector esta vacio.
     *
     * @param campo selector de fecha a validar
     * @param mensaje etiqueta donde se mostrara el error; puede ser {@code null}
     * @return campo validado asociado al selector
     */
    public static CampoValidado fecha(DatePicker campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, () -> {
            var valor = campo.getValue();
            return valor == null ? null : valor.toString();
        });
    }

    /**
     * Agrega una regla de validacion al campo.
     * <p>
     * Las reglas se evaluan en orden de registro y se detiene en la primera que
     * devuelva un mensaje. Permite encadenar varias reglas sobre el mismo control.
     *
     * @param regla funcion que recibe el valor y devuelve el error, o {@code null}
     * @return este mismo campo, para encadenar llamadas
     */
    public CampoValidado regla(Function<String, String> regla) {
        reglas.add(regla);
        return this;
    }

    /**
     * Fuerza la evaluacion de las reglas y pinta el resultado.
     * <p>
     * Marca el campo como ya interactuado, de modo que el error quede visible
     * aunque el usuario no haya salido del control.
     *
     * @return {@code true} si el valor cumple todas las reglas
     */
    public boolean esValido() {
        pedido = true;
        return evaluar() == null;
    }

    /**
     * Devuelve el control JavaFX asociado, por ejemplo para pedirle el foco.
     *
     * @return nodo que representa el control validado
     */
    public Node control() {
        return control;
    }

    private String evaluar() {
        String valor = lector.get();
        String error = null;
        for (Function<String, String> regla : reglas) {
            error = regla.apply(valor);
            if (error != null) {
                break;
            }
        }
        if (pedido) {
            pintar(error);
        }
        return error;
    }

    private void pintar(String error) {
        boolean hayError = error != null;
        if (hayError) {
            if (!control.getStyleClass().contains(ESTILO_ERROR)) {
                control.getStyleClass().add(ESTILO_ERROR);
            }
        } else {
            control.getStyleClass().remove(ESTILO_ERROR);
        }
        if (mensaje != null) {
            mensaje.setText(hayError ? error : "");
            mensaje.setVisible(hayError);
            mensaje.setManaged(hayError);
        }
    }
}
