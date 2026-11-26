package pe.edu.utp.dentrix.service;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.ConexionBD;
import pe.edu.utp.dentrix.dao.PacienteDAO;
import pe.edu.utp.dentrix.dao.impl.PacienteDAOImpl;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Paciente;
import pe.edu.utp.dentrix.seguridad.Autorizador;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PacienteServiceTest {

    private final PacienteDAO pacienteDAO = new PacienteDAOImpl();
    private final PacienteService servicio = new PacienteService(pacienteDAO, Autorizador.paraPruebas());

    private boolean hayBaseDeDatos() {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM paciente WHERE 1 = 0");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Paciente pacienteTemporal(String dni, String apellidos, String nombres) {
        Paciente paciente = new Paciente();
        paciente.setDni(dni);
        paciente.setApellidos(apellidos);
        paciente.setNombres(nombres);
        paciente.setFechaNac(LocalDate.of(1995, 3, 15));
        paciente.setCelular("999888777");
        paciente.setEmail("temporal" + dni + "@correo.com");
        paciente.setDireccion("Av. Temporal 123, Chilca - Huancayo");
        paciente.setAlergias("Sin alergias registradas");
        paciente.setAntecedentes("Paciente de prueba temporal");
        return paciente;
    }

    private void limpiar(String dni) throws DentrixException {
        Optional<Paciente> existente = pacienteDAO.buscarPorDni(dni);
        if (existente.isPresent()) {
            pacienteDAO.eliminar(existente.get().getId());
        }
    }

    private int maximoIdPaciente() throws Exception {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT COALESCE(MAX(id), 0) FROM paciente");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void registraUnPacienteTemporalYGeneraElCodigoHc() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000011");
        Paciente creado = null;
        try {
            creado = servicio.registrar(pacienteTemporal("90000011", "Pruebas Temporal", "Augusto"));

            assertNotNull(creado.getId(), "El paciente debe quedar registrado con id");
            assertNotNull(creado.getCodigoHc(), "El código de historia clínica es obligatorio");
            assertTrue(creado.getCodigoHc().startsWith("HC-"),
                    "El código debe empezar con HC-: " + creado.getCodigoHc());
            assertTrue(creado.getCodigoHc().matches("HC-\\d{6}"),
                    "El código debe tener 6 dígitos: " + creado.getCodigoHc());
            assertEquals("ACTIVO", creado.getEstado(), "El estado inicial debe ser ACTIVO");
            assertEquals(LocalDate.now(), creado.getFechaApertura(), "La fecha de apertura debe ser hoy");

            Paciente guardado = pacienteDAO.buscarPorId(creado.getId()).orElseThrow();
            assertEquals("90000011", guardado.getDni());
            assertEquals(creado.getCodigoHc(), guardado.getCodigoHc());
        } finally {
            if (creado != null && creado.getId() != null) {
                pacienteDAO.eliminar(creado.getId());
            }
        }
    }

    @Test
    void registraDosPacientesYAsignaCodigosHcDistintosYCorrelativos() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000016");
        limpiar("90000017");
        Paciente primero = null;
        Paciente segundo = null;
        try {
            int maximoAntesPrimero = maximoIdPaciente();
            primero = servicio.registrar(pacienteTemporal("90000016", "Pruebas Temporal", "Carmen"));
            int maximoAntesSegundo = maximoIdPaciente();
            segundo = servicio.registrar(pacienteTemporal("90000017", "Pruebas Temporal", "Daniel"));

            assertEquals(String.format("HC-%06d", maximoAntesPrimero + 1), primero.getCodigoHc(),
                    "El código HC se calcula con el máximo id vigente más uno");
            assertEquals(String.format("HC-%06d", maximoAntesSegundo + 1), segundo.getCodigoHc(),
                    "El código HC se calcula con el máximo id vigente más uno");
            assertNotEquals(primero.getCodigoHc(), segundo.getCodigoHc(),
                    "Dos altas no pueden compartir el código de historia clínica");
            int numeroPrimero = Integer.parseInt(primero.getCodigoHc().substring("HC-".length()));
            int numeroSegundo = Integer.parseInt(segundo.getCodigoHc().substring("HC-".length()));
            assertTrue(numeroSegundo > numeroPrimero,
                    "Los códigos HC deben ser crecientes: "
                            + primero.getCodigoHc() + " y " + segundo.getCodigoHc());
        } finally {
            if (primero != null && primero.getId() != null) {
                pacienteDAO.eliminar(primero.getId());
            }
            if (segundo != null && segundo.getId() != null) {
                pacienteDAO.eliminar(segundo.getId());
            }
            limpiar("90000016");
            limpiar("90000017");
        }
    }

    @Test
    void registrosConcurrentesNoRepitenElCodigoHc() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000018");
        limpiar("90000019");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch salida = new CountDownLatch(1);
        Paciente primero = null;
        Paciente segundo = null;
        try {
            Callable<Paciente> altaA = () -> {
                listos.countDown();
                salida.await(10, TimeUnit.SECONDS);
                return servicio.registrar(pacienteTemporal("90000018", "Pruebas Concurrente", "Ana"));
            };
            Callable<Paciente> altaB = () -> {
                listos.countDown();
                salida.await(10, TimeUnit.SECONDS);
                return servicio.registrar(pacienteTemporal("90000019", "Pruebas Concurrente", "Beto"));
            };
            Future<Paciente> futuroA = pool.submit(altaA);
            Future<Paciente> futuroB = pool.submit(altaB);
            assertTrue(listos.await(10, TimeUnit.SECONDS), "Los dos hilos deben quedar listos");
            salida.countDown();
            primero = futuroA.get(30, TimeUnit.SECONDS);
            segundo = futuroB.get(30, TimeUnit.SECONDS);

            assertNotEquals(primero.getCodigoHc(), segundo.getCodigoHc(),
                    "Las altas concurrentes no pueden repetir el código HC");
            assertTrue(primero.getCodigoHc().matches("HC-\\d{6}"),
                    "El código debe conservar el formato HC-nnnnnn: " + primero.getCodigoHc());
            assertTrue(segundo.getCodigoHc().matches("HC-\\d{6}"),
                    "El código debe conservar el formato HC-nnnnnn: " + segundo.getCodigoHc());
        } finally {
            pool.shutdownNow();
            limpiar("90000018");
            limpiar("90000019");
        }
    }

    @Test
    void rechazaElRegistroConDniDuplicado() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000012");
        Paciente creado = null;
        try {
            creado = servicio.registrar(pacienteTemporal("90000012", "Pruebas Temporal", "Blanca"));

            DentrixException error = assertThrows(DentrixException.class,
                    () -> servicio.registrar(pacienteTemporal("90000012", "Otro Apellido", "Otro Nombre")));
            assertTrue(error.getMessage().contains("90000012"),
                    "El mensaje debe indicar el DNI repetido: " + error.getMessage());
            assertTrue(error.getMessage().contains("RF-04"),
                    "El mensaje debe invocar el RF-04: " + error.getMessage());
        } finally {
            if (creado != null && creado.getId() != null) {
                pacienteDAO.eliminar(creado.getId());
            }
        }
    }

    @Test
    void buscaUnPacientePorApellido() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000013");
        Paciente creado = null;
        try {
            creado = servicio.registrar(pacienteTemporal("90000013", "ZzzzApellidoUnico", "Zoe"));

            List<Paciente> porApellido = servicio.buscar("ZzzzApellidoUnico");
            assertTrue(porApellido.stream().anyMatch(p -> "90000013".equals(p.getDni())),
                    "La búsqueda por apellido debe encontrar al paciente temporal");

            List<Paciente> porDni = servicio.buscar("90000013");
            Integer creadoId = creado.getId();
            assertTrue(porDni.stream().anyMatch(p -> creadoId.equals(p.getId())),
                    "La búsqueda por DNI debe encontrar al paciente temporal");
        } finally {
            if (creado != null && creado.getId() != null) {
                pacienteDAO.eliminar(creado.getId());
            }
        }
    }

    @Test
    void inactivaElPacienteSinPerderElExpediente() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        limpiar("90000015");
        Paciente creado = null;
        try {
            creado = servicio.registrar(pacienteTemporal("90000015", "Pruebas Temporal", "Rosa"));

            servicio.inactivar(creado.getId(), "Prueba de baja logica");

            Paciente consultado = servicio.buscarPorId(creado.getId());
            assertEquals("INACTIVO", consultado.getEstado(), "La baja debe ser lógica (RF-04)");
            assertEquals(creado.getCodigoHc(), consultado.getCodigoHc(),
                    "El expediente no debe perderse al inactivar");
            assertEquals("Prueba de baja logica", consultado.getMotivoAnulacion(),
                    "R22: el motivo de la anulacion debe quedar registrado");
        } finally {
            if (creado != null && creado.getId() != null) {
                pacienteDAO.eliminar(creado.getId());
            }
        }
    }
}
