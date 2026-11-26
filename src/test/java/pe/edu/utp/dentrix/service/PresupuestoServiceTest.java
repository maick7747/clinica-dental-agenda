package pe.edu.utp.dentrix.service;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.ConexionBD;
import pe.edu.utp.dentrix.dao.impl.FichaClinicaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PresupuestoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.RolDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TarifarioDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TratamientoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.UsuarioDAOImpl;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Consentimiento;
import pe.edu.utp.dentrix.model.FichaClinica;
import pe.edu.utp.dentrix.model.Presupuesto;
import pe.edu.utp.dentrix.model.PresupuestoItem;
import pe.edu.utp.dentrix.seguridad.Autorizador;
import pe.edu.utp.dentrix.util.FirmaSimulada;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PresupuestoServiceTest {

    private static final Integer PACIENTE_PRUEBA = 1;
    private static final Integer USUARIO_ADMIN = 1;
    private static final Integer USUARIO_ODONTOLOGO = 2;

    private final PresupuestoDAOImpl presupuestoDAO = new PresupuestoDAOImpl();
    private final FichaClinicaDAOImpl fichaDAO = new FichaClinicaDAOImpl();
    private final TarifarioService tarifario = new TarifarioService(new TarifarioDAOImpl());
    private final PresupuestoService servicio = new PresupuestoService(presupuestoDAO, tarifario,
            fichaDAO, new TratamientoDAOImpl(), new UsuarioDAOImpl(), new RolDAOImpl(),
            Autorizador.paraPruebas());

    private boolean hayBaseDeDatos() {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM presupuesto WHERE 1 = 0");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private FichaClinica fichaDelPaciente() throws DentrixException {
        return fichaDAO.listarPorPaciente(PACIENTE_PRUEBA).stream()
                .findFirst()
                .orElse(null);
    }

    private void limpiarVigentes(Long fichaId) throws DentrixException {
        for (Presupuesto previo : presupuestoDAO.listarPorPaciente(PACIENTE_PRUEBA)) {
            if (fichaId.equals(previo.getFichaId())
                    && ("BORRADOR".equals(previo.getEstado()) || "PRESENTADO".equals(previo.getEstado()))) {
                servicio.descartar(previo.getId());
            }
        }
    }

    private PresupuestoItem item(int tratamientoId, Integer pieza) {
        PresupuestoItem item = new PresupuestoItem();
        item.setTratamientoId(tratamientoId);
        item.setPiezaFdi(pieza);
        item.setFase("BASICA");
        item.setPrioridad(2);
        item.setSecuencia(1);
        item.setCantidad(1);
        item.setSesionesPlanificadas(1);
        return item;
    }

    private String estadoItem(Long presupuestoId, Long itemId) throws DentrixException {
        for (PresupuestoItem item : servicio.items(presupuestoId)) {
            if (itemId.equals(item.getId())) {
                return item.getEstado();
            }
        }
        return null;
    }

    private void insertarAceptacionCompatible(Long presupuestoId) throws Exception {
        String sql = "INSERT INTO aceptacion (presupuesto_id, tipo, firmante_nombre, firmante_documento, "
                + "firmante_rol, fecha, firma_hash, alternativas_ofrecidas, riesgos_informados, registrado_por) "
                + "VALUES (?, 'TOTAL'::tipo_aceptacion, ?, ?, 'PACIENTE', CURRENT_TIMESTAMP, ?, ?, ?, ?)";
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, presupuestoId);
            ps.setString(2, "Aceptacion previa");
            ps.setString(3, "45123698");
            ps.setString(4, "a".repeat(64));
            ps.setString(5, "Alternativas previas");
            ps.setString(6, "Riesgos previos");
            ps.setObject(7, USUARIO_ADMIN);
            ps.executeUpdate();
        }
    }

    private void limpiarPresupuestoForzado(Long presupuestoId) {
        if (presupuestoId == null) {
            return;
        }
        try (Connection cn = ConexionBD.abrir()) {
            boolean autoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try (Statement st = cn.createStatement()) {
                st.execute("ALTER TABLE aceptacion DISABLE TRIGGER tr_aceptacion_no_delete");
                st.execute("ALTER TABLE consentimiento DISABLE TRIGGER tr_consent_no_delete");
                st.execute("ALTER TABLE presupuesto_item DISABLE TRIGGER tr_item_no_delete");
                st.execute("ALTER TABLE presupuesto DISABLE TRIGGER tr_presupuesto_no_delete");
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM consentimiento WHERE presupuesto_item_id IN "
                                + "(SELECT id FROM presupuesto_item WHERE presupuesto_id = ?)")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM aceptacion WHERE presupuesto_id = ?")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM presupuesto WHERE id = ?")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                st.execute("ALTER TABLE presupuesto ENABLE TRIGGER tr_presupuesto_no_delete");
                st.execute("ALTER TABLE presupuesto_item ENABLE TRIGGER tr_item_no_delete");
                st.execute("ALTER TABLE consentimiento ENABLE TRIGGER tr_consent_no_delete");
                st.execute("ALTER TABLE aceptacion ENABLE TRIGGER tr_aceptacion_no_delete");
                cn.commit();
            } catch (Exception e) {
                cn.rollback();
            } finally {
                cn.setAutoCommit(autoCommit);
            }
        } catch (Exception e) {
            // La limpieza no debe ocultar el resultado de la prueba.
        }
    }

    @Test
    void creaDosVersionesParaLaMismaFichaEnSecuencia() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto primera = null;
        Presupuesto segunda = null;
        try {
            primera = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            servicio.agregarItem(primera.getId(), item(1, 16));
            servicio.presentar(primera.getId());
            servicio.rechazar(primera.getId(), "Version base de la prueba de versionado");

            segunda = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);

            assertEquals(primera.getFichaId(), segunda.getFichaId(),
                    "Las dos versiones deben pertenecer a la misma ficha");
            assertNotEquals(primera.getVersion(), segunda.getVersion(),
                    "Dos presupuestos de la misma ficha no pueden compartir version");
            assertTrue(segunda.getVersion() > primera.getVersion(),
                    "La segunda version debe ser mayor: v" + primera.getVersion()
                            + " y v" + segunda.getVersion());
            assertEquals("BORRADOR", segunda.getEstado(), "La version nueva nace BORRADOR");
        } finally {
            if (segunda != null) {
                servicio.descartar(segunda.getId());
            }
            limpiarPresupuestoForzado(primera == null ? null : primera.getId());
        }
    }

    @Test
    void laCreacionConcurrenteDejaUnSoloPresupuestoVigente() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch salida = new CountDownLatch(1);
        try {
            List<Future<Presupuesto>> futuros = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futuros.add(pool.submit(() -> {
                    listos.countDown();
                    salida.await(10, TimeUnit.SECONDS);
                    return servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
                }));
            }
            assertTrue(listos.await(10, TimeUnit.SECONDS), "Los dos hilos deben quedar listos");
            salida.countDown();

            int creados = 0;
            int rechazados = 0;
            for (Future<Presupuesto> futuro : futuros) {
                try {
                    assertNotNull(futuro.get(30, TimeUnit.SECONDS).getId(),
                            "El presupuesto creado debe tener id");
                    creados++;
                } catch (ExecutionException e) {
                    assertTrue(e.getCause() instanceof DentrixException,
                            "El hilo perdedor debe fallar con una regla de negocio: " + e.getCause());
                    assertTrue(e.getCause().getMessage().contains("vigente"),
                            "El hilo perdedor debe ser rechazado por presupuesto vigente: "
                                    + e.getCause().getMessage());
                    rechazados++;
                }
            }
            assertEquals(1, creados, "Solo un hilo debe crear el presupuesto vigente");
            assertEquals(1, rechazados, "El otro hilo debe rechazarse por presupuesto vigente");
        } finally {
            pool.shutdownNow();
            limpiarVigentes(ficha.getId());
        }
    }

    @Test
    void firmaSimuladaGeneraUnSha256Hexadecimal() {
        String firma = FirmaSimulada.hash("Juan Perez", "45123698", "1", "123");
        assertEquals(64, firma.length(), "El hash debe tener 64 caracteres hexadecimales");
        assertTrue(firma.matches("[0-9a-f]{64}"), "El hash debe ser hexadecimal en minusculas: " + firma);
        assertEquals(firma, FirmaSimulada.hash("Juan Perez", "45123698", "1", "123"),
                "El mismo contenido debe producir el mismo hash");
        assertFalse(firma.equals(FirmaSimulada.hash("Juan Perez", "45123698", "2", "123")),
                "Un contenido distinto debe producir otro hash");
    }

    @Test
    void elFlujoDeBorradorAPresentadoCuadraLosTotales() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            assertNotNull(presupuesto.getId(), "El presupuesto debe quedar registrado con id");
            assertEquals("BORRADOR", presupuesto.getEstado(), "El presupuesto nace BORRADOR");
            assertEquals(1, presupuesto.getVersion(), "La primera version debe ser la 1");
            assertEquals("PEN", presupuesto.getMoneda().trim(), "La moneda debe ser PEN");
            assertEquals(0, BigDecimal.ZERO.compareTo(presupuesto.getSubtotal()),
                    "El presupuesto nace con subtotal 0");

            PresupuestoItem resina = servicio.agregarItem(presupuesto.getId(), item(1, 16));
            assertEquals(0, new BigDecimal("80.00").compareTo(resina.getPrecioUnitario()),
                    "El precio lo toma el servicio del tarifario vigente (S/80.00)");
            assertEquals("PROPUESTO", resina.getEstado(), "El item nace PROPUESTO");
            assertFalse(resina.isPrecioCongelado(), "El item nace sin precio congelado");
            assertEquals("BASICA", resina.getFase(), "La fase indicada se conserva");

            PresupuestoItem endodoncia = servicio.agregarItem(presupuesto.getId(), item(5, 36));
            assertEquals(0, new BigDecimal("120.00").compareTo(endodoncia.getPrecioUnitario()),
                    "El precio lo toma el servicio del tarifario vigente (S/120.00)");

            assertEquals(0, new BigDecimal("200.00").compareTo(servicio.buscar(presupuesto.getId()).getSubtotal()),
                    "El subtotal lo recalcula la base al insertar los items (200.00)");

            servicio.aplicarDescuento(presupuesto.getId(), new BigDecimal("20.00"), "Prueba", USUARIO_ADMIN);
            assertEquals(0, new BigDecimal("180.00").compareTo(servicio.buscar(presupuesto.getId()).getTotal()),
                    "El total generado por la base debe ser 180.00");

            servicio.presentar(presupuesto.getId());
            assertEquals("PRESENTADO", servicio.buscar(presupuesto.getId()).getEstado(),
                    "El presupuesto presentado queda PRESENTADO");
            assertEquals(2, servicio.items(presupuesto.getId()).size(),
                    "El presupuesto conserva sus dos items");
        } finally {
            if (presupuesto != null) {
                servicio.descartar(presupuesto.getId());
            }
        }
    }

    @Test
    void validaLasReglasDelPresupuesto() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            final Long id = presupuesto.getId();

            DentrixException borradorNoSeAcepta = assertThrows(DentrixException.class,
                    () -> servicio.aceptar(id, List.of(), "Juan Perez", "45123698", "PACIENTE",
                            "Ortodoncia", "Riesgos", USUARIO_ADMIN));
            assertTrue(borradorNoSeAcepta.getMessage().contains("PRESENTADO"),
                    "Solo un presupuesto PRESENTADO se acepta: " + borradorNoSeAcepta.getMessage());

            servicio.agregarItem(id, item(1, 16));

            DentrixException autorizadorNoAdmin = assertThrows(DentrixException.class,
                    () -> servicio.aplicarDescuento(id, new BigDecimal("10.00"), "Prueba", USUARIO_ODONTOLOGO));
            assertTrue(autorizadorNoAdmin.getMessage().contains("ADMINISTRADOR"),
                    "El descuento exige autorizador ADMINISTRADOR: " + autorizadorNoAdmin.getMessage());

            DentrixException descuentoExcesivo = assertThrows(DentrixException.class,
                    () -> servicio.aplicarDescuento(id, new BigDecimal("500.00"), "Prueba", USUARIO_ADMIN));
            assertTrue(descuentoExcesivo.getMessage().contains("subtotal"),
                    "El descuento no puede superar el subtotal: " + descuentoExcesivo.getMessage());

            servicio.presentar(id);

            DentrixException presentadoNoAdmiteItems = assertThrows(DentrixException.class,
                    () -> servicio.agregarItem(id, item(5, 36)));
            assertTrue(presentadoNoAdmiteItems.getMessage().contains("BORRADOR"),
                    "Un presupuesto PRESENTADO no admite items nuevos: "
                            + presentadoNoAdmiteItems.getMessage());

            DentrixException rechazoSinMotivo = assertThrows(DentrixException.class,
                    () -> servicio.rechazar(id, "   "));
            assertTrue(rechazoSinMotivo.getMessage().contains("motivo"),
                    "El rechazo exige motivo: " + rechazoSinMotivo.getMessage());

            assertEquals("PRESENTADO", servicio.buscar(id).getEstado(),
                    "Tras los errores el presupuesto debe seguir PRESENTADO");
        } finally {
            if (presupuesto != null) {
                servicio.descartar(presupuesto.getId());
            }
        }
    }

    @Test
    void aceptarParcialRegistraLaAceptacionYDifiereElResto() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            PresupuestoItem aceptado = servicio.agregarItem(presupuesto.getId(), item(1, 16));
            PresupuestoItem diferido = servicio.agregarItem(presupuesto.getId(), item(5, 36));
            servicio.presentar(presupuesto.getId());

            servicio.aceptar(presupuesto.getId(), List.of(aceptado.getId()), "Juan Perez",
                    "45123698", "PACIENTE", "Ortodoncia", "Riesgos", USUARIO_ADMIN);

            assertEquals("ACEPTADO", servicio.buscar(presupuesto.getId()).getEstado(),
                    "La aceptacion deja el presupuesto ACEPTADO");
            assertTrue(servicio.aceptacion(presupuesto.getId()).isPresent(),
                    "La aceptacion firmada debe quedar registrada");
            assertEquals("ACEPTADO", estadoItem(presupuesto.getId(), aceptado.getId()),
                    "El item aceptado pasa a ACEPTADO");
            assertEquals("DIFERIDO", estadoItem(presupuesto.getId(), diferido.getId()),
                    "El item no incluido queda DIFERIDO");
        } finally {
            limpiarPresupuestoForzado(presupuesto == null ? null : presupuesto.getId());
        }
    }

    @Test
    void rechazarMarcaElPresupuestoYLosItemsPropuestos() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            PresupuestoItem primero = servicio.agregarItem(presupuesto.getId(), item(1, 16));
            PresupuestoItem segundo = servicio.agregarItem(presupuesto.getId(), item(5, 36));
            servicio.presentar(presupuesto.getId());

            servicio.rechazar(presupuesto.getId(), "El paciente no acepta el plan");

            Presupuesto rechazado = servicio.buscar(presupuesto.getId());
            assertEquals("RECHAZADO", rechazado.getEstado(), "El presupuesto queda RECHAZADO");
            assertEquals("El paciente no acepta el plan", rechazado.getMotivoRechazo().trim(),
                    "El motivo del rechazo queda guardado");
            assertEquals("RECHAZADO", estadoItem(presupuesto.getId(), primero.getId()),
                    "El primer item propuesto queda RECHAZADO");
            assertEquals("RECHAZADO", estadoItem(presupuesto.getId(), segundo.getId()),
                    "El segundo item propuesto queda RECHAZADO");
        } finally {
            limpiarPresupuestoForzado(presupuesto == null ? null : presupuesto.getId());
        }
    }

    @Test
    void firmarConsentimientoRegistraTodosLosItemsEnUnaSolaUnidad() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            PresupuestoItem primero = servicio.agregarItem(presupuesto.getId(), item(1, 16));
            PresupuestoItem segundo = servicio.agregarItem(presupuesto.getId(), item(5, 36));
            servicio.presentar(presupuesto.getId());
            servicio.aceptar(presupuesto.getId(), List.of(primero.getId(), segundo.getId()),
                    "Juan Perez", "45123698", "PACIENTE", "Ortodoncia", "Riesgos", USUARIO_ADMIN);

            List<Consentimiento> firmados = servicio.firmarConsentimiento(
                    List.of(primero.getId(), segundo.getId()), "Endodoncia", "Riesgo de fractura",
                    "Alternativa conservadora", "Juan Perez", "45123698", "PACIENTE", null,
                    USUARIO_ADMIN);

            assertEquals(2, firmados.size(), "Se firma un consentimiento por item");
            List<Consentimiento> registrados = servicio.consentimientos(presupuesto.getId());
            assertEquals(2, registrados.size(), "Los dos consentimientos quedan en la base");
            for (Consentimiento consentimiento : registrados) {
                assertEquals("FIRMADO", consentimiento.getEstado(), "El consentimiento queda FIRMADO");
                assertEquals(firmados.get(0).getFirmaHash(), consentimiento.getFirmaHash(),
                        "El lote comparte un unico hash de firma");
            }
        } finally {
            limpiarPresupuestoForzado(presupuesto == null ? null : presupuesto.getId());
        }
    }

    @Test
    void firmarConsentimientoRevierteTodoSiUnItemFalla() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            PresupuestoItem primero = servicio.agregarItem(presupuesto.getId(), item(1, 16));
            PresupuestoItem segundo = servicio.agregarItem(presupuesto.getId(), item(5, 36));
            servicio.presentar(presupuesto.getId());
            servicio.aceptar(presupuesto.getId(), List.of(primero.getId(), segundo.getId()),
                    "Juan Perez", "45123698", "PACIENTE", "Ortodoncia", "Riesgos", USUARIO_ADMIN);
            int antes = servicio.consentimientos(presupuesto.getId()).size();

            DentrixException error = assertThrows(DentrixException.class,
                    () -> servicio.firmarConsentimiento(List.of(primero.getId(), primero.getId()),
                            "Endodoncia", "Riesgo de fractura", "Alternativa conservadora",
                            "Juan Perez", "45123698", "PACIENTE", null, USUARIO_ADMIN));
            assertTrue(error.getMessage().contains("consentimiento"),
                    "El segundo item debe fallar por consentimiento duplicado: " + error.getMessage());

            assertEquals(antes, servicio.consentimientos(presupuesto.getId()).size(),
                    "El rollback no debe dejar el consentimiento del primer item");
            assertFalse(presupuestoDAO.existeConsentimientoFirmado(primero.getId()),
                    "El primer item no debe quedar con consentimiento firmado");
            assertFalse(presupuestoDAO.existeConsentimientoFirmado(segundo.getId()),
                    "El segundo item no debe quedar con consentimiento firmado");
        } finally {
            limpiarPresupuestoForzado(presupuesto == null ? null : presupuesto.getId());
        }
    }

    @Test
    void aceptarRevierteLosDiferidosSiFallaLaInsercionDeLaAceptacion() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = servicio.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            final Long presupuestoId = presupuesto.getId();
            PresupuestoItem aceptado = servicio.agregarItem(presupuestoId, item(1, 16));
            PresupuestoItem diferido = servicio.agregarItem(presupuestoId, item(5, 36));
            servicio.presentar(presupuestoId);
            insertarAceptacionCompatible(presupuestoId);

            DentrixException error = assertThrows(DentrixException.class,
                    () -> servicio.aceptar(presupuestoId, List.of(aceptado.getId()),
                            "Juan Perez", "45123698", "PACIENTE", "Ortodoncia", "Riesgos",
                            USUARIO_ADMIN));
            assertTrue(error.getMessage().toLowerCase().contains("duplicado"),
                    "La aceptacion duplicada debe fallar: " + error.getMessage());

            assertEquals("PRESENTADO", servicio.buscar(presupuestoId).getEstado(),
                    "El rollback debe dejar el presupuesto PRESENTADO");
            assertEquals("PROPUESTO", estadoItem(presupuestoId, diferido.getId()),
                    "El rollback no debe dejar el item diferido");
            assertEquals("PROPUESTO", estadoItem(presupuestoId, aceptado.getId()),
                    "El item aceptado tampoco debe cambiar");
        } finally {
            limpiarPresupuestoForzado(presupuesto == null ? null : presupuesto.getId());
        }
    }
}
