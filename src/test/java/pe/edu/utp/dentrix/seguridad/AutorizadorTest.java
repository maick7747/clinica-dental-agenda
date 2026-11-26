package pe.edu.utp.dentrix.seguridad;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.SesionActual;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Rol;
import pe.edu.utp.dentrix.model.Usuario;
import pe.edu.utp.dentrix.model.Paciente;
import pe.edu.utp.dentrix.service.AgendaService;
import pe.edu.utp.dentrix.service.PacienteService;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutorizadorTest {

    private static SesionActual sesionCon(String codigoRol) {
        SesionActual sesion = new SesionActual();
        sesion.abrir(new Usuario(), new Rol(codigoRol, codigoRol, codigoRol));
        return sesion;
    }

    @Test
    void sinSesionDeniegaTodo() {
        Autorizador autorizador = new Autorizador(new SesionActual());
        for (Accion accion : Accion.values()) {
            assertFalse(autorizador.puede(accion), "Sin sesion se deniega " + accion);
        }
        assertThrows(DentrixException.class, () -> autorizador.exigir(Accion.FICHA_VER));
    }

    @Test
    void recepcionNoAccedeALaFichaClinicaPeroSiACaja() {
        Autorizador autorizador = new Autorizador(sesionCon("RECEPCION"));
        assertFalse(autorizador.puede(Accion.FICHA_VER));
        assertFalse(autorizador.puede(Accion.FICHA_EDITAR));
        assertTrue(autorizador.puede(Accion.CAJA_VER));
        assertTrue(autorizador.puede(Accion.CAJA_COBRAR));
        assertTrue(autorizador.puede(Accion.PACIENTE_GESTIONAR));
        assertTrue(autorizador.puede(Accion.AGENDA_GESTIONAR));
        assertFalse(autorizador.puede(Accion.ATENCION_INICIAR));
    }

    @Test
    void odontologoVeLaFichaPeroNoCobraNiGestionaUsuarios() {
        Autorizador autorizador = new Autorizador(sesionCon("ODONTOLOGO"));
        assertTrue(autorizador.puede(Accion.FICHA_VER));
        assertTrue(autorizador.puede(Accion.SESION_FIRMAR));
        assertTrue(autorizador.puede(Accion.ATENCION_INICIAR));
        assertTrue(autorizador.puede(Accion.LABORATORIO_GESTIONAR));
        assertFalse(autorizador.puede(Accion.CAJA_VER));
        assertFalse(autorizador.puede(Accion.USUARIO_GESTIONAR));
        assertFalse(autorizador.puede(Accion.PACIENTE_GESTIONAR));
    }

    @Test
    void losServiciosFallanSinSesionAntesDeTocarLaBase() {
        Autorizador sinSesion = new Autorizador(new SesionActual());
        PacienteService pacientes = new PacienteService(null, sinSesion);
        AgendaService agenda = new AgendaService(null, null, null, null, null, sinSesion);

        DentrixException alPaciente = assertThrows(DentrixException.class,
                () -> pacientes.registrar(new Paciente()));
        DentrixException aLaAgenda = assertThrows(DentrixException.class,
                () -> agenda.agendaDelDia(LocalDate.now()));

        assertTrue(alPaciente.getMessage().contains("Acceso denegado"));
        assertTrue(aLaAgenda.getMessage().contains("Acceso denegado"));
    }

    @Test
    void administradorPuedeVerReportes() {
        Autorizador autorizador = new Autorizador(sesionCon("ADMINISTRADOR"));
        assertTrue(autorizador.puede(Accion.REPORTES_VER));
    }

    @Test
    void recepcionNoPuedeVerReportes() {
        Autorizador autorizador = new Autorizador(sesionCon("RECEPCION"));
        assertFalse(autorizador.puede(Accion.REPORTES_VER));
    }

    @Test
    void administradorPuedeTodasLasAcciones() {
        Autorizador autorizador = new Autorizador(sesionCon("ADMINISTRADOR"));
        for (Accion accion : Accion.values()) {
            assertTrue(autorizador.puede(accion), "El administrador deberia poder " + accion);
        }
        assertDoesNotThrow(() -> autorizador.exigir(Accion.DESCUENTO_APLICAR));
    }

    @Test
    void elModoPruebasEsExplicitoYPermisivo() {
        Autorizador autorizador = Autorizador.paraPruebas();
        for (Accion accion : Accion.values()) {
            assertTrue(autorizador.puede(accion));
        }
        assertDoesNotThrow(() -> autorizador.exigir(Accion.FICHA_EDITAR));
    }
}
