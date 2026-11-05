package pe.edu.utp.dentrix.dao;

import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Cita;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de acceso a datos de citas y bloques sobre la tabla {@code cita} del esquema
 * {@code dentrix}; lo implementa {@code pe.edu.utp.dentrix.dao.impl.CitaDAOImpl}.
 * <p>
 * Aqui viven citas y bloques; lista de espera, recordatorios e historial usan otro DAO.
 */
public interface CitaDAO {

    /**
     * Lista todas las citas y bloques registrados.
     *
     * @return citas ordenadas por fecha, hora de inicio e identificador
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Cita> listarTodas() throws DentrixException;

    /**
     * Lista las citas y bloques de un dia.
     *
     * @param fecha dia a consultar
     * @return citas de esa fecha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Cita> listarPorFecha(LocalDate fecha) throws DentrixException;

    /**
     * Lista las citas y bloques de un consultorio en una fecha.
     *
     * @param fecha dia a consultar
     * @param consultorioId consultorio filtrado
     * @return citas del consultorio, ordenadas por hora de inicio
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Cita> listarPorFechaYConsultorio(LocalDate fecha, Integer consultorioId) throws DentrixException;

    /**
     * Lista todas las citas de un paciente.
     *
     * @param pacienteId identificador del paciente
     * @return citas del paciente, ordenadas por fecha y hora
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Cita> listarPorPaciente(Integer pacienteId) throws DentrixException;

    /**
     * Lista las citas de un paciente en una fecha concreta.
     * <p>
     * Se usa para detectar el cruce de horario del paciente.
     *
     * @param pacienteId identificador del paciente
     * @param fecha dia a consultar
     * @return citas del paciente en esa fecha, ordenadas por hora de inicio
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Cita> listarPorPacienteEnFecha(Integer pacienteId, LocalDate fecha) throws DentrixException;

    /**
     * Busca una cita o bloque por su identificador.
     *
     * @param id identificador de la cita
     * @return la cita si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    Optional<Cita> buscarPorId(Long id) throws DentrixException;

    /**
     * Inserta una cita o bloque en la agenda.
     *
     * @param cita datos a insertar, incluidos tipo y estado
     * @return identificador generado por la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la insercion viola una
     *         restriccion de horario o si falla la operacion
     */
    int insertar(Cita cita) throws DentrixException;

    /**
     * Inserta una cita o bloque usando una conexion de una transaccion en curso.
     * <p>
     * El llamador es responsable de hacer commit o rollback y de cerrar la conexion;
     * este metodo no la cierra.
     *
     * @param cn conexion transaccional compartida
     * @param cita datos a insertar, incluidos tipo y estado
     * @return identificador generado por la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la insercion viola una
     *         restriccion de horario o si falla la operacion
     */
    int insertar(Connection cn, Cita cita) throws DentrixException;

    /**
     * Actualiza una cita o bloque existente.
     *
     * @param cita cita con el identificador y los datos nuevos
     * @return {@code true} si se modifico al menos una fila; {@code false} si no hubo
     *         coincidencia
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la actualizacion
     */
    boolean actualizar(Cita cita) throws DentrixException;
}
