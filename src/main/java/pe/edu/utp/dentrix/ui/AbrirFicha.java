package pe.edu.utp.dentrix.ui;

import pe.edu.utp.dentrix.config.AppContext;
import pe.edu.utp.dentrix.model.Paciente;
import pe.edu.utp.dentrix.seguridad.Accion;

/** Única vía para abrir la ficha clínica de un paciente. */
public final class AbrirFicha {

    private AbrirFicha() { }

    /** Coloca al paciente en atención y navega a la ficha. Devuelve true si abrió. */
    public static boolean abrir(Paciente paciente) {
        if (paciente == null) {
            return false;
        }
        if (!AppContext.get().autorizador().puede(Accion.FICHA_VER)) {
            // El caller muestra el mensaje: esta utilidad no se acopla a la UI.
            return false;
        }
        AppContext.get().sesion().setPacienteEnAtencion(paciente);
        Navegador.ir(Navegador.FICHA_CLINICA);
        return true;
    }
}
