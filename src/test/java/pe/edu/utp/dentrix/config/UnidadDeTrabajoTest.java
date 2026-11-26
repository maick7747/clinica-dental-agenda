package pe.edu.utp.dentrix.config;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.dao.CitaDAO;
import pe.edu.utp.dentrix.dao.impl.CitaDAOImpl;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Cita;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class UnidadDeTrabajoTest {

    private static final LocalDate FECHA_PRUEBA = LocalDate.of(2099, 12, 31);

    private final CitaDAO citaDAO = new CitaDAOImpl();
    private final UnidadDeTrabajo unidad = new UnidadDeTrabajo();

    private boolean hayBaseDeDatos() {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM cita WHERE 1 = 0");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Integer buscarId(String sql) throws Exception {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : null;
        }
    }

    private Cita citaLibre(Integer pacienteId, Integer usuarioId, Integer consultorioId)
            throws Exception {
        List<Cita> ocupadas = citaDAO.listarPorFechaYConsultorio(FECHA_PRUEBA, consultorioId);
        for (int minuto = 6 * 60; minuto <= 21 * 60; minuto += 30) {
            LocalTime hora = LocalTime.of(minuto / 60, minuto % 60);
            boolean libre = ocupadas.stream().noneMatch(c -> hora.equals(c.getHoraInicio()));
            if (libre) {
                Cita cita = new Cita();
                cita.setTipo("CITA");
                cita.setEstado("PENDIENTE");
                cita.setPacienteId(pacienteId);
                cita.setUsuarioId(usuarioId);
                cita.setConsultorioId(consultorioId);
                cita.setFechaCita(FECHA_PRUEBA);
                cita.setHoraInicio(hora);
                cita.setHoraFin(hora.plusMinutes(30));
                cita.setMotivo("Prueba de rollback de unidad de trabajo");
                return cita;
            }
        }
        return null;
    }

    @Test
    void revierteLaPrimeraEscrituraCuandoLaOperacionFalla() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Integer pacienteId = buscarId("SELECT id FROM paciente ORDER BY id LIMIT 1");
        Integer usuarioId = buscarId("SELECT id FROM usuario ORDER BY id LIMIT 1");
        Integer consultorioId = buscarId("SELECT id FROM consultorio ORDER BY id LIMIT 1");
        assumeTrue(pacienteId != null && usuarioId != null && consultorioId != null,
                "La semilla no tiene paciente, usuario o consultorio: se omite esta prueba");

        Cita cita = citaLibre(pacienteId, usuarioId, consultorioId);
        assumeTrue(cita != null, "Sin horario libre para la prueba: se omite");

        DentrixException error = assertThrows(DentrixException.class, () ->
                unidad.ejecutar(cn -> {
                    citaDAO.insertar(cn, cita);
                    throw new DentrixException("fallo simulado");
                }));

        assertTrue(error.getMessage().contains("fallo simulado"),
                "La unidad debe propagar el error de la operacion: " + error.getMessage());
        assertTrue(citaDAO.listarPorFechaYConsultorio(FECHA_PRUEBA, consultorioId).stream()
                        .noneMatch(c -> cita.getHoraInicio().equals(c.getHoraInicio())),
                "El rollback debe deshacer la cita insertada antes del fallo");
    }
}
