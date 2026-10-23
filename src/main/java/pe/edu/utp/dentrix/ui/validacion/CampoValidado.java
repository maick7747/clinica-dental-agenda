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

    public static CampoValidado texto(TextInputControl campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, campo::getText);
    }

    public static <T> CampoValidado combo(ComboBox<T> campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, () -> {
            T valor = campo.getValue();
            return valor == null ? null : valor.toString();
        });
    }

    public static CampoValidado fecha(DatePicker campo, Label mensaje) {
        return new CampoValidado(campo, mensaje, () -> {
            var valor = campo.getValue();
            return valor == null ? null : valor.toString();
        });
    }

    public CampoValidado regla(Function<String, String> regla) {
        reglas.add(regla);
        return this;
    }

    public boolean esValido() {
        pedido = true;
        return evaluar() == null;
    }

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
