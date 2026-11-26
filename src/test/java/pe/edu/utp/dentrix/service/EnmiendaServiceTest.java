package pe.edu.utp.dentrix.service;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.ConexionBD;
import pe.edu.utp.dentrix.config.UnidadDeTrabajo;
import pe.edu.utp.dentrix.dao.EnmiendaDAO;
import pe.edu.utp.dentrix.dao.impl.EnmiendaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.FichaClinicaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PresupuestoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.RolDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TarifarioDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TratamientoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.UsuarioDAOImpl;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Enmienda;
import pe.edu.utp.dentrix.model.EnmiendaItem;
import pe.edu.utp.dentrix.model.FichaClinica;
import pe.edu.utp.dentrix.model.Presupuesto;
import pe.edu.utp.dentrix.model.PresupuestoItem;
import pe.edu.utp.dentrix.seguridad.Autorizador;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EnmiendaServiceTest {

    private static final Integer PACIENTE_PRUEBA = 1;
    private static final Integer USUARIO_ADMIN = 1;
    private static final Integer TRATAMIENTO_BASICO = 1;

    private final PresupuestoDAOImpl presupuestoDAO = new PresupuestoDAOImpl();
    private final EnmiendaDAOImpl enmiendaDAO = new EnmiendaDAOImpl();
    private final FichaClinicaDAOImpl fichaDAO = new FichaClinicaDAOImpl();
    private final TarifarioService tarifario = new TarifarioService(new TarifarioDAOImpl());
    private final EnmiendaService servicio = new EnmiendaService(enmiendaDAO, presupuestoDAO,
            tarifario, new TratamientoDAOImpl(), Autorizador.paraPruebas());
    private final PresupuestoService presupuestos = new PresupuestoService(presupuestoDAO, tarifario,
            fichaDAO, new TratamientoDAOImpl(), new UsuarioDAOImpl(), new RolDAOImpl(),
            Autorizador.paraPruebas());

    private boolean hayBaseDeDatos() {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM enmienda WHERE 1 = 0");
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

    private Presupuesto primerAceptado() throws DentrixException {
        return presupuestoDAO.listarPorEstado("ACEPTADO").stream()
                .findFirst()
                .orElse(null);
    }

    private void limpiarVigentes(Long fichaId) throws DentrixException {
        for (Presupuesto previo : presupuestoDAO.listarPorPaciente(PACIENTE_PRUEBA)) {
            if (fichaId.equals(previo.getFichaId())
                    && ("BORRADOR".equals(previo.getEstado()) || "PRESENTADO".equals(previo.getEstado()))) {
                presupuestos.descartar(previo.getId());
            }
        }
    }

    private void descartarBorradores(Long presupuestoId) throws DentrixException {
        Optional<Enmienda> borrador = enmiendaDAO.buscarBorrador(presupuestoId);
        if (borrador.isPresent()) {
            servicio.descartar(borrador.get().getId());
        }
    }

    private void descartarSiExiste(Enmienda enmienda) throws DentrixException {
        if (enmienda == null) {
            return;
        }
        Optional<Enmienda> actual = enmiendaDAO.buscarPorId(enmienda.getId());
        if (actual.isPresent() && actual.get().esBorrador()) {
            servicio.descartar(actual.get().getId());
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

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> tipo, InvocationHandler manejador) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, manejador);
    }

    private EnmiendaDAO enmiendaDAOQueFallaAlInsertarItem() {
        EnmiendaDAO real = new EnmiendaDAOImpl();
        return proxy(EnmiendaDAO.class, (objeto, metodo, argumentos) -> {
            if ("insertarItem".equals(metodo.getName())
                    && argumentos != null && argumentos.length == 2
                    && argumentos[0] instanceof Connection) {
                throw new DentrixException("Fallo simulado al registrar el detalle de la enmienda.");
            }
            try {
                return metodo.invoke(real, argumentos);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        });
    }

    private EnmiendaService servicioCon(EnmiendaDAO dao) {
        return new EnmiendaService(dao, presupuestoDAO, tarifario, new TratamientoDAOImpl(),
                new UnidadDeTrabajo(), Autorizador.paraPruebas());
    }

    private void limpiarPresupuestoConEnmienda(Long presupuestoId) {
        if (presupuestoId == null) {
            return;
        }
        try (Connection cn = ConexionBD.abrir(); Statement st = cn.createStatement()) {
            cn.setAutoCommit(false);
            try {
                st.execute("ALTER TABLE enmienda DISABLE TRIGGER tr_enmienda_no_delete");
                st.execute("ALTER TABLE enmienda_item DISABLE TRIGGER tr_enmienda_item_no_delete");
                st.execute("ALTER TABLE presupuesto_item DISABLE TRIGGER tr_item_no_delete");
                st.execute("ALTER TABLE presupuesto DISABLE TRIGGER tr_presupuesto_no_delete");
                st.execute("ALTER TABLE aceptacion DISABLE TRIGGER tr_aceptacion_no_delete");
                st.execute("ALTER TABLE consentimiento DISABLE TRIGGER tr_consent_no_delete");
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM consentimiento WHERE presupuesto_item_id IN "
                                + "(SELECT id FROM presupuesto_item WHERE presupuesto_id = ?)")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM enmienda_item WHERE enmienda_id IN "
                                + "(SELECT id FROM enmienda WHERE presupuesto_id = ?)")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM presupuesto_item WHERE presupuesto_id = ?")) {
                    ps.setObject(1, presupuestoId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(
                        "DELETE FROM enmienda WHERE presupuesto_id = ?")) {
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
                st.execute("ALTER TABLE enmienda ENABLE TRIGGER tr_enmienda_no_delete");
                st.execute("ALTER TABLE enmienda_item ENABLE TRIGGER tr_enmienda_item_no_delete");
                st.execute("ALTER TABLE presupuesto_item ENABLE TRIGGER tr_item_no_delete");
                st.execute("ALTER TABLE presupuesto ENABLE TRIGGER tr_presupuesto_no_delete");
                st.execute("ALTER TABLE aceptacion ENABLE TRIGGER tr_aceptacion_no_delete");
                st.execute("ALTER TABLE consentimiento ENABLE TRIGGER tr_consent_no_delete");
                cn.commit();
            } catch (Exception e) {
                cn.rollback();
            } finally {
                cn.setAutoCommit(true);
            }
        } catch (Exception e) {
            // La limpieza no debe ocultar el resultado de la prueba.
        }
    }

    @Test
    void abrirExigeUnPresupuestoAceptado() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto borrador = null;
        try {
            borrador = presupuestos.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            final Long presupuestoId = borrador.getId();
            DentrixException noAceptado = assertThrows(DentrixException.class,
                    () -> servicio.abrir(presupuestoId, "Ampliacion de prueba", USUARIO_ADMIN));
            assertTrue(noAceptado.getMessage().contains("ACEPTADO"),
                    "Solo un presupuesto ACEPTADO se enmienda: " + noAceptado.getMessage());
            assertTrue(enmiendaDAO.buscarBorrador(presupuestoId).isEmpty(),
                    "No debe quedar un borrador de enmienda para un presupuesto no ACEPTADO");
            assertEquals("BORRADOR", presupuestos.buscar(presupuestoId).getEstado(),
                    "El presupuesto debe seguir BORRADOR tras el intento fallido");
        } finally {
            if (borrador != null) {
                Presupuesto actual = presupuestos.buscar(borrador.getId());
                if ("BORRADOR".equals(actual.getEstado()) || "PRESENTADO".equals(actual.getEstado())) {
                    presupuestos.descartar(actual.getId());
                }
            }
        }
    }

    @Test
    void firmarUnaEnmiendaVaciaFalla() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Presupuesto aceptado = primerAceptado();
        assumeTrue(aceptado != null, "No hay presupuesto ACEPTADO en la semilla: se omite esta prueba");

        descartarBorradores(aceptado.getId());
        Enmienda enmienda = null;
        try {
            enmienda = servicio.abrir(aceptado.getId(), "Ampliacion de prueba", USUARIO_ADMIN);
            assertEquals("BORRADOR", enmienda.getEstado(), "La enmienda nace BORRADOR");
            assertTrue(servicio.items(enmienda.getId()).isEmpty(),
                    "La enmienda recien abierta no tiene items");

            final Long enmiendaId = enmienda.getId();
            DentrixException vacia = assertThrows(DentrixException.class,
                    () -> servicio.firmar(enmiendaId, "Juan Perez", "45123698", "PACIENTE", USUARIO_ADMIN));
            assertTrue(vacia.getMessage().contains("no hay nada que firmar"),
                    "Una enmienda vacia no se firma: " + vacia.getMessage());
            assertEquals("BORRADOR", servicio.buscar(enmiendaId).getEstado(),
                    "La enmienda vacia debe seguir BORRADOR");
        } finally {
            descartarSiExiste(enmienda);
        }
    }

    @Test
    void descartarUnBorradorNoDejaItemsNuevos() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Presupuesto aceptado = primerAceptado();
        assumeTrue(aceptado != null, "No hay presupuesto ACEPTADO en la semilla: se omite esta prueba");

        descartarBorradores(aceptado.getId());
        int itemsAntes = presupuestoDAO.listarItems(aceptado.getId()).size();
        Enmienda enmienda = null;
        try {
            enmienda = servicio.abrir(aceptado.getId(), "Ampliacion de prueba", USUARIO_ADMIN);
            PresupuestoItem agregado = servicio.agregarItem(enmienda.getId(), item(TRATAMIENTO_BASICO, 16));
            assertEquals(enmienda.getId(), agregado.getEnmiendaId(),
                    "El item agregado queda ligado a la enmienda");
            assertEquals("PROPUESTO", agregado.getEstado(), "El item agregado nace PROPUESTO");
            assertEquals(itemsAntes + 1, presupuestoDAO.listarItems(aceptado.getId()).size(),
                    "Mientras el borrador vive, el item agregado esta en el presupuesto");

            servicio.descartar(enmienda.getId());
            enmienda = null;

            assertEquals(itemsAntes, presupuestoDAO.listarItems(aceptado.getId()).size(),
                    "Descartar el borrador no debe dejar items nuevos en el plan aceptado");
            assertTrue(enmiendaDAO.listarPorPresupuesto(aceptado.getId()).stream()
                            .noneMatch(Enmienda::esBorrador),
                    "No debe quedar borrador de enmienda tras descartarlo");
        } finally {
            descartarSiExiste(enmienda);
        }
    }

    @Test
    void agregarItemRevierteElItemDelPresupuestoSiFallaElDetalle() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Presupuesto aceptado = primerAceptado();
        assumeTrue(aceptado != null, "No hay presupuesto ACEPTADO en la semilla: se omite esta prueba");

        descartarBorradores(aceptado.getId());
        int itemsAntes = presupuestoDAO.listarItems(aceptado.getId()).size();
        Enmienda enmienda = null;
        try {
            enmienda = servicio.abrir(aceptado.getId(), "Ampliacion de prueba", USUARIO_ADMIN);
            final Long enmiendaId = enmienda.getId();
            EnmiendaService servicioConFallo = servicioCon(enmiendaDAOQueFallaAlInsertarItem());

            DentrixException error = assertThrows(DentrixException.class,
                    () -> servicioConFallo.agregarItem(enmiendaId,
                            item(TRATAMIENTO_BASICO, 17)));
            assertTrue(error.getMessage().contains("Fallo simulado"),
                    "El fallo simulado del detalle debe propagarse: " + error.getMessage());

            assertEquals(itemsAntes, presupuestoDAO.listarItems(aceptado.getId()).size(),
                    "El rollback no debe dejar un presupuesto_item huerfano");
            assertTrue(enmiendaDAO.listarItems(enmiendaId).isEmpty(),
                    "El rollback tampoco debe dejar un detalle de enmienda");
        } finally {
            descartarSiExiste(enmienda);
        }
    }

    @Test
    void firmarRevierteLosDatosDeFirmaSiLaFuncionFalla() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Presupuesto aceptado = primerAceptado();
        assumeTrue(aceptado != null, "No hay presupuesto ACEPTADO en la semilla: se omite esta prueba");
        List<PresupuestoItem> baseItems = presupuestoDAO.listarItems(aceptado.getId());
        assumeTrue(!baseItems.isEmpty(), "El presupuesto ACEPTADO debe tener items para esta prueba");

        descartarBorradores(aceptado.getId());
        Enmienda enmienda = null;
        try {
            enmienda = servicio.abrir(aceptado.getId(), "Ampliacion de prueba", USUARIO_ADMIN);
            Long enmiendaId = enmienda.getId();
            EnmiendaItem detalle = new EnmiendaItem();
            detalle.setEnmiendaId(enmiendaId);
            detalle.setPresupuestoItemId(baseItems.get(0).getId());
            detalle.setAccion("AGREGAR");
            enmiendaDAO.insertarItem(detalle);

            DentrixException error = assertThrows(DentrixException.class,
                    () -> servicio.firmar(enmiendaId, "Juan Perez", "45123698", "PACIENTE",
                            USUARIO_ADMIN));
            Throwable causa = error.getCause();
            assertTrue(causa != null && causa.getMessage() != null
                            && causa.getMessage().contains("no fue creado por la enmienda"),
                    "firmar_enmienda debe rechazar el detalle ajeno: " + causa);

            Enmienda recargada = servicio.buscar(enmiendaId);
            assertEquals("BORRADOR", recargada.getEstado(),
                    "Si la funcion falla, la enmienda debe seguir BORRADOR");
            assertNull(recargada.getFirmanteNombre(),
                    "El nombre del firmante no debe quedar grabado tras el rollback");
            assertNull(recargada.getFirmaHash(),
                    "El hash de la firma no debe quedar grabado tras el rollback");
            assertNull(recargada.getFechaFirma(),
                    "La enmienda no debe quedar con fecha de firma tras el rollback");
        } finally {
            descartarSiExiste(enmienda);
        }
    }

    @Test
    void firmarUnaEnmiendaConItemsLaDejaFirmada() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        FichaClinica ficha = fichaDelPaciente();
        assumeTrue(ficha != null, "La semilla no tiene ficha del paciente 1: se omite esta prueba");

        limpiarVigentes(ficha.getId());
        Presupuesto presupuesto = null;
        try {
            presupuesto = presupuestos.crearDesdeFicha(ficha.getId(), USUARIO_ADMIN);
            PresupuestoItem base = presupuestos.agregarItem(presupuesto.getId(),
                    item(TRATAMIENTO_BASICO, 16));
            presupuestos.presentar(presupuesto.getId());
            presupuestos.aceptar(presupuesto.getId(), List.of(base.getId()), "Juan Perez",
                    "45123698", "PACIENTE", "Ortodoncia", "Riesgos", USUARIO_ADMIN);

            Enmienda enmienda = servicio.abrir(presupuesto.getId(), "Ampliacion de prueba",
                    USUARIO_ADMIN);
            PresupuestoItem agregado = servicio.agregarItem(enmienda.getId(),
                    item(TRATAMIENTO_BASICO, 17));
            servicio.firmar(enmienda.getId(), "Juan Perez", "45123698", "PACIENTE", USUARIO_ADMIN);

            Enmienda firmada = servicio.buscar(enmienda.getId());
            assertEquals("FIRMADA", firmada.getEstado(),
                    "Con items y firma valida la enmienda queda FIRMADA");
            assertNotNull(firmada.getFechaFirma(), "La enmienda firmada debe tener fecha de firma");
            assertEquals(USUARIO_ADMIN, firmada.getFirmadoPor(),
                    "La enmienda debe registrar al usuario que firmo");
            assertNotNull(firmada.getFirmaHash(), "La enmienda firmada debe conservar el hash");
            assertFalse(servicio.items(enmienda.getId()).isEmpty(),
                    "La enmienda firmada conserva su detalle");

            PresupuestoItem aprobado = presupuestoDAO.buscarItem(agregado.getId()).orElseThrow();
            assertEquals("ACEPTADO", aprobado.getEstado(),
                    "Al firmar, el item agregado pasa a ACEPTADO");
            assertTrue(aprobado.isPrecioCongelado(),
                    "Al firmar, el item agregado congela su precio (R21)");
        } finally {
            limpiarPresupuestoConEnmienda(presupuesto == null ? null : presupuesto.getId());
        }
    }
}
