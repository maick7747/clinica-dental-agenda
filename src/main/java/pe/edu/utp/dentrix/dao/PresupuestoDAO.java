package pe.edu.utp.dentrix.dao;

import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Aceptacion;
import pe.edu.utp.dentrix.model.Consentimiento;
import pe.edu.utp.dentrix.model.Presupuesto;
import pe.edu.utp.dentrix.model.PresupuestoItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface PresupuestoDAO {

    Long insertar(Presupuesto presupuesto) throws DentrixException;

    /**
     * Inserta un presupuesto usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @param presupuesto datos del presupuesto a insertar
     * @return identificador generado por la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la insercion
     */
    Long insertar(Connection cn, Presupuesto presupuesto) throws DentrixException;

    Optional<Presupuesto> buscarPorId(Long id) throws DentrixException;

    Optional<Presupuesto> buscarPorId(Connection cn, Long id) throws DentrixException;

    List<Presupuesto> listarPorPaciente(Integer pacienteId) throws DentrixException;

    /**
     * Lista los presupuestos de un paciente usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @param pacienteId identificador del paciente
     * @return presupuestos del paciente, del mas nuevo al mas antiguo
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Presupuesto> listarPorPaciente(Connection cn, Integer pacienteId) throws DentrixException;

    List<Presupuesto> listarPorEstado(String estado) throws DentrixException;

    List<Presupuesto> listarRecientes(int limite) throws DentrixException;

    boolean actualizarEstado(Long id, String estado, String motivoRechazo) throws DentrixException;

    boolean actualizarDescuento(Long id, BigDecimal descuento, String motivo, Integer autorizadorId)
            throws DentrixException;

    Long insertarItem(PresupuestoItem item) throws DentrixException;

    Long insertarItem(Connection cn, PresupuestoItem item) throws DentrixException;

    Optional<PresupuestoItem> buscarItem(Long id) throws DentrixException;

    Optional<PresupuestoItem> buscarItem(Connection cn, Long id) throws DentrixException;

    List<PresupuestoItem> listarItems(Long presupuestoId) throws DentrixException;

    List<PresupuestoItem> listarItems(Connection cn, Long presupuestoId) throws DentrixException;

    boolean actualizarEstadoItem(Long itemId, String estado, String motivoRechazo) throws DentrixException;

    boolean eliminarItem(Long itemId) throws DentrixException;

    boolean eliminarItem(Connection cn, Long itemId) throws DentrixException;

    BigDecimal totalAceptado(Long presupuestoId) throws DentrixException;

    boolean estaFacturado(Long presupuestoItemId) throws DentrixException;

    boolean estaFacturado(Connection cn, Long presupuestoItemId) throws DentrixException;

    BigDecimal imputadoDeItem(Long presupuestoItemId) throws DentrixException;

    BigDecimal imputadoDeItem(Connection cn, Long presupuestoItemId) throws DentrixException;

    void aplicarAceptacion(Connection cn, Long presupuestoId, List<Long> itemsDiferidos,
            Aceptacion aceptacion) throws DentrixException;

    void aplicarRechazo(Connection cn, Long presupuestoId, String motivo) throws DentrixException;

    Optional<Aceptacion> buscarAceptacion(Long presupuestoId) throws DentrixException;

    List<Consentimiento> listarConsentimientos(Long presupuestoId) throws DentrixException;

    Long insertarConsentimiento(Consentimiento consentimiento) throws DentrixException;

    Long insertarConsentimiento(Connection cn, Consentimiento consentimiento) throws DentrixException;

    boolean existeConsentimientoFirmado(Long presupuestoItemId) throws DentrixException;

    boolean existeConsentimientoFirmado(Connection cn, Long presupuestoItemId) throws DentrixException;

    boolean eliminar(Long presupuestoId) throws DentrixException;
}
