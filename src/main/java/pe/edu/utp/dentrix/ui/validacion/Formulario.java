package pe.edu.utp.dentrix.ui.validacion;

import java.util.ArrayList;
import java.util.List;

/**
 * Agrupador de campos validados que valida una pantalla completa.
 * <p>
 * Reune varios {@code CampoValidado} y en una sola pasada indica si todos son
 * validos, llevando el foco al primer campo con error. Es el punto de entrada
 * que usan los controladores antes de invocar a un servicio.
 */
public final class Formulario {

    private final List<CampoValidado> campos = new ArrayList<>();

    /**
     * Incorpora un campo al formulario.
     *
     * @param campo campo validado a incluir
     * @return este mismo formulario, para encadenar llamadas
     */
    public Formulario agregar(CampoValidado campo) {
        campos.add(campo);
        return this;
    }

    /**
     * Valida todos los campos registrados y pinta sus errores.
     * <p>
     * Recorre los campos aunque encuentre errores, para que el usuario vea todos
     * los mensajes a la vez; al final lleva el foco al primero invalido.
     *
     * @return {@code true} si todos los campos son validos
     */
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
