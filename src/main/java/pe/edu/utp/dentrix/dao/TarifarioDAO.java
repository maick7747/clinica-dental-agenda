package pe.edu.utp.dentrix.dao;

import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Tarifario;
import pe.edu.utp.dentrix.model.TarifarioItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TarifarioDAO {

    Optional<Tarifario> buscarPorId(Long id) throws DentrixException;

    Optional<Tarifario> buscarPorId(Connection cn, Long id) throws DentrixException;

    Optional<Tarifario> buscarPorIdParaActualizar(Connection cn, Long id) throws DentrixException;

    Optional<Tarifario> buscarPublicado() throws DentrixException;

    Optional<Tarifario> buscarPublicado(Connection cn) throws DentrixException;

    List<Tarifario> listarTodos() throws DentrixException;

    List<TarifarioItem> listarItems(Long tarifarioId) throws DentrixException;

    List<TarifarioItem> listarItems(Connection cn, Long tarifarioId) throws DentrixException;

    List<TarifarioItem> listarVigentes() throws DentrixException;

    int ultimaVersion() throws DentrixException;

    int ultimaVersion(Connection cn) throws DentrixException;

    Long insertar(Tarifario tarifario) throws DentrixException;

    Long insertar(Connection cn, Tarifario tarifario) throws DentrixException;

    void insertarItem(TarifarioItem item) throws DentrixException;

    void insertarItem(Connection cn, TarifarioItem item) throws DentrixException;

    boolean actualizarPrecio(Long tarifarioId, Integer tratamientoId, BigDecimal precio) throws DentrixException;

    void fijarPrecio(Connection cn, Long tarifarioId, Integer tratamientoId, BigDecimal precio)
            throws DentrixException;

    void actualizar(Tarifario tarifario) throws DentrixException;

    void publicar(Long tarifarioId, Integer usuarioId) throws DentrixException;

    BigDecimal precioAFecha(Integer tratamientoId, LocalDate fecha) throws DentrixException;
}
