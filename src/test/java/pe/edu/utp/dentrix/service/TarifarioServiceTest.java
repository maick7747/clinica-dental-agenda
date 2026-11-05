package pe.edu.utp.dentrix.service;

import org.junit.jupiter.api.Test;
import pe.edu.utp.dentrix.config.ConexionBD;
import pe.edu.utp.dentrix.dao.TarifarioDAO;
import pe.edu.utp.dentrix.dao.impl.TarifarioDAOImpl;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Tarifario;
import pe.edu.utp.dentrix.model.TarifarioItem;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TarifarioServiceTest {

    private final TarifarioDAO tarifarioDAO = new TarifarioDAOImpl();
    private final TarifarioService servicio = new TarifarioService(tarifarioDAO);

    private boolean hayBaseDeDatos() {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM v_precio_vigente WHERE 1 = 0");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void eliminarBorrador(Long tarifarioId) {
        if (tarifarioId == null) {
            return;
        }
        try (Connection cn = ConexionBD.abrir()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "DELETE FROM tarifario_item WHERE tarifario_id = ?")) {
                ps.setLong(1, tarifarioId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = cn.prepareStatement("DELETE FROM tarifario WHERE id = ?")) {
                ps.setLong(1, tarifarioId);
                ps.executeUpdate();
            }
        } catch (Exception ignored) {
        }
    }

    private boolean existeVersion(int version) {
        try (Connection cn = ConexionBD.abrir();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT 1 FROM tarifario WHERE version = ?")) {
            ps.setInt(1, version);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return true;
        }
    }

    private TarifarioDAO daoQueFallaAlSegundoItem(AtomicInteger copias) {
        TarifarioDAO real = new TarifarioDAOImpl();
        return (TarifarioDAO) Proxy.newProxyInstance(
                TarifarioDAO.class.getClassLoader(),
                new Class<?>[]{TarifarioDAO.class},
                (objeto, metodo, argumentos) -> {
                    if ("insertarItem".equals(metodo.getName())
                            && argumentos != null && argumentos.length == 2
                            && argumentos[0] instanceof Connection
                            && copias.incrementAndGet() == 2) {
                        throw new DentrixException("Fallo simulado al copiar el segundo item.");
                    }
                    try {
                        return metodo.invoke(real, argumentos);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    @Test
    void abrirVersionCreaLaCabeceraYCopiaLosItemsEnUnaSolaUnidadDeTrabajo() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Long tarifarioId = null;
        try {
            Tarifario borrador = servicio.abrirVersion(LocalDate.of(2027, 3, 1),
                    "Prueba de apertura atomica", 1);
            tarifarioId = borrador.getId();
            assertNotNull(tarifarioId, "La cabecera debe quedar registrada con id");

            Tarifario guardado = tarifarioDAO.buscarPorId(tarifarioId).orElseThrow();
            assertEquals("BORRADOR", guardado.getEstado(),
                    "La version nueva debe quedar en estado BORRADOR");
            assertEquals("PEN", guardado.getMoneda(), "La moneda por defecto es PEN");
            assertEquals(borrador.getVersion(), guardado.getVersion(),
                    "La version debe coincidir con la calculada por el servicio");

            List<TarifarioItem> copiados = servicio.items(tarifarioId);
            assertEquals(servicio.preciosVigentes().size(), copiados.size(),
                    "La cabecera y todos los items de la version publicada deben quedar juntos");
            assertFalse(copiados.isEmpty(), "Debe haber items copiados desde la version publicada");
        } finally {
            eliminarBorrador(tarifarioId);
        }
    }

    @Test
    void siFallaLaCopiaDeUnItemNoQuedaLaCabeceraBorrador() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        assumeTrue(servicio.preciosVigentes().size() >= 2,
                "Se necesitan al menos dos items publicados para forzar el fallo");

        int versionAntes = tarifarioDAO.ultimaVersion();
        AtomicInteger copias = new AtomicInteger();
        TarifarioService servicioConFallo = new TarifarioService(daoQueFallaAlSegundoItem(copias));

        DentrixException error = assertThrows(DentrixException.class,
                () -> servicioConFallo.abrirVersion(LocalDate.of(2027, 4, 1),
                        "Prueba de rollback del tarifario", 1));
        assertTrue(error.getMessage().contains("Fallo simulado"),
                "El fallo del item debe propagarse: " + error.getMessage());
        assertTrue(copias.get() >= 2, "El fallo debe ocurrir tras insertar la cabecera y un item");

        assertEquals(versionAntes, tarifarioDAO.ultimaVersion(),
                "El rollback no debe dejar una version nueva");
        assertFalse(existeVersion(versionAntes + 1),
                "La cabecera BORRADOR no debe quedar persistida si falla la copia de un item");
    }

    @Test
    void losPreciosVigentesCubrenLosCincoTratamientosDelTarifario() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Map<Integer, BigDecimal> precios = servicio.preciosVigentes();
        assertEquals(5, precios.size(), "El tarifario vigente debe cubrir los 5 tratamientos del catalogo");
    }

    @Test
    void elTratamientoCincoTieneUnPrecioVigentePositivo() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        BigDecimal precio = servicio.precioVigente(5);
        assertNotNull(precio, "El tratamiento 5 debe tener precio en la vista de vigentes");
        assertTrue(precio.signum() > 0, "El precio vigente del tratamiento 5 debe ser mayor a cero");
    }

    @Test
    void elPrecioALaFechaDelPrimeroDeJunioNoEsNulo() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        BigDecimal precio = servicio.precioAFecha(5, LocalDate.of(2026, 6, 1));
        assertNotNull(precio, "precio_a_fecha debe resolver el precio del tratamiento 5 al 01/06/2026");
    }

    @Test
    void abreUnBorradorQueCopiaLosPreciosYPermiteFijarUnoNuevo() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Long tarifarioId = null;
        try {
            Tarifario borrador = servicio.abrirVersion(LocalDate.of(2026, 12, 1),
                    "Prueba automatizada del tarifario", 1);
            tarifarioId = borrador.getId();
            assertNotNull(tarifarioId, "El borrador debe quedar registrado con id");
            assertTrue(borrador.esBorrador(), "La version nueva debe nacer en estado BORRADOR");
            assertEquals("PEN", borrador.getMoneda(), "La moneda por defecto es PEN");

            List<TarifarioItem> copiados = servicio.items(tarifarioId);
            assertEquals(servicio.preciosVigentes().size(), copiados.size(),
                    "El borrador debe copiar todos los precios del tarifario publicado");

            BigDecimal nuevoPrecio = new BigDecimal("123.45");
            servicio.fijarPrecio(tarifarioId, 5, nuevoPrecio);

            TarifarioItem item = servicio.items(tarifarioId).stream()
                    .filter(i -> Integer.valueOf(5).equals(i.getTratamientoId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(0, nuevoPrecio.compareTo(item.getPrecio()),
                    "El precio fijado en el borrador debe quedar registrado");
            assertNotNull(item.getTratamientoNombre(),
                    "Los items deben traer el nombre del tratamiento desde el catalogo");
        } finally {
            eliminarBorrador(tarifarioId);
        }
    }

    @Test
    void fijaPrecioExistenteYAgregaElQueFaltaEnElBorrador() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");
        Long tarifarioId = null;
        try {
            Tarifario borrador = servicio.abrirVersion(LocalDate.of(2027, 6, 1),
                    "Prueba de upsert del tarifario", 1);
            tarifarioId = borrador.getId();

            BigDecimal actualizado = new BigDecimal("98.76");
            servicio.fijarPrecio(tarifarioId, 5, actualizado);
            TarifarioItem existente = servicio.items(tarifarioId).stream()
                    .filter(i -> Integer.valueOf(5).equals(i.getTratamientoId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(0, actualizado.compareTo(existente.getPrecio()),
                    "El precio existente se actualiza con ON CONFLICT DO UPDATE");

            int tratamientos = servicio.items(tarifarioId).size();
            int nuevoTratamiento = 4;
            try (Connection cn = ConexionBD.abrir();
                 PreparedStatement ps = cn.prepareStatement(
                         "DELETE FROM tarifario_item WHERE tarifario_id = ? AND tratamiento_id = ?")) {
                ps.setLong(1, tarifarioId);
                ps.setInt(2, nuevoTratamiento);
                ps.executeUpdate();
            }
            assertEquals(tratamientos - 1, servicio.items(tarifarioId).size(),
                    "El borrador debe quedar sin el item que se probara como nuevo");

            BigDecimal nuevo = new BigDecimal("45.67");
            servicio.fijarPrecio(tarifarioId, nuevoTratamiento, nuevo);
            List<TarifarioItem> items = servicio.items(tarifarioId);
            assertEquals(tratamientos, items.size(),
                    "El ON CONFLICT INSERTA la fila que faltaba");
            TarifarioItem insertado = items.stream()
                    .filter(i -> Integer.valueOf(nuevoTratamiento).equals(i.getTratamientoId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(0, nuevo.compareTo(insertado.getPrecio()),
                    "El precio nuevo debe quedar registrado");
        } finally {
            eliminarBorrador(tarifarioId);
        }
    }

    @Test
    void rechazaUnPrecioNegativoYUnTarifarioQueNoEsBorrador() throws Exception {
        assumeTrue(hayBaseDeDatos(), "BD o config no disponibles: se omite esta prueba");

        DentrixException negativo = assertThrows(DentrixException.class,
                () -> servicio.fijarPrecio(1L, 5, new BigDecimal("-1.00")));
        assertTrue(negativo.getMessage().contains("negativo"),
                "El precio negativo debe rechazarse antes de tocar la BD: " + negativo.getMessage());

        Tarifario publicado = servicio.versionPublicada().orElse(null);
        if (publicado == null) {
            return;
        }
        DentrixException noBorrador = assertThrows(DentrixException.class,
                () -> servicio.fijarPrecio(publicado.getId(), 5, new BigDecimal("99.00")));
        assertTrue(noBorrador.getMessage().contains("BORRADOR"),
                "Solo un tarifario BORRADOR admite cambios de precio: " + noBorrador.getMessage());
    }
}
