package pe.edu.utp.dentrix.ui.validacion;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;

import java.util.function.Function;

public final class CampoValidado {

    private CampoValidado() {
    }

    public static CampoValidado texto(TextInputControl campo, Label mensaje) {
        throw new UnsupportedOperationException("CampoValidado.texto aun no implementado");
    }

    public static <T> CampoValidado combo(ComboBox<T> campo, Label mensaje) {
        throw new UnsupportedOperationException("CampoValidado.combo aun no implementado");
    }

    public static CampoValidado fecha(DatePicker campo, Label mensaje) {
        throw new UnsupportedOperationException("CampoValidado.fecha aun no implementado");
    }

    public CampoValidado regla(Function<String, String> regla) {
        throw new UnsupportedOperationException("CampoValidado.regla aun no implementado");
    }

    public boolean esValido() {
        throw new UnsupportedOperationException("CampoValidado.esValido aun no implementado");
    }

    public Node control() {
        throw new UnsupportedOperationException("CampoValidado.control aun no implementado");
    }
}
