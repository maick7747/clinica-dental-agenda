package pe.edu.utp.dentrix.ui.validacion;

import java.util.ArrayList;
import java.util.List;

public final class Formulario {

    private final List<CampoValidado> campos = new ArrayList<>();

    public Formulario agregar(CampoValidado campo) {
        campos.add(campo);
        return this;
    }

    public boolean validar() {
        boolean valido = true;
        CampoValidado primero = null;
        for (CampoValidado campo : campos) {
            if (!campo.esValido()) {
                valido = false;
                if (primero == null) {
                    primero = campo;
                }
            }
        }
        if (primero != null) {
            primero.control().requestFocus();
        }
        return valido;
    }
}
