package pe.edu.utp.dentrix.dao;

import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Paciente;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de acceso a datos de pacientes sobre la tabla {@code paciente} del esquema
 * {@code dentrix}.
 * <p>
 * Lo implementa {@code dao.impl.PacienteDAOImpl}; los servicios dependen de esta interfaz.
 */
public interface PacienteDAO {

    /**
     * Lista todos los pacientes registrados.
     *
     * @return pacientes ordenados por identificador
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Paciente> listarTodos() throws DentrixException;

    /**
     * Lista todos los pacientes usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @return pacientes ordenados por identificador
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Paciente> listarTodos(Connection cn) throws DentrixException;

    /**
     * Busca pacientes cuyo DNI, historia clinica, apellidos o nombres contengan el texto
     * indicado, sin distinguir mayusculas.
     *
     * @param texto fragmento a buscar
     * @return pacientes que coinciden, ordenados por apellidos y nombres
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    List<Paciente> listarPorTexto(String texto) throws DentrixException;

    /**
     * Busca un paciente por su identificador.
     *
     * @param id identificador del paciente
     * @return el paciente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    Optional<Paciente> buscarPorId(Integer id) throws DentrixException;

    /**
     * Busca un paciente por su identificador usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @param id identificador del paciente
     * @return el paciente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    Optional<Paciente> buscarPorId(Connection cn, Integer id) throws DentrixException;

    /**
     * Busca un paciente por su DNI.
     *
     * @param dni documento del paciente
     * @return el paciente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    Optional<Paciente> buscarPorDni(String dni) throws DentrixException;

    /**
     * Busca un paciente por su DNI usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @param dni documento del paciente
     * @return el paciente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    Optional<Paciente> buscarPorDni(Connection cn, String dni) throws DentrixException;

    /**
     * Inserta un paciente nuevo.
     *
     * @param paciente datos del paciente a insertar
     * @return identificador generado por la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la insercion o si no
     *         se obtiene el identificador
     */
    int insertar(Paciente paciente) throws DentrixException;

    /**
     * Inserta un paciente nuevo usando una conexion ya abierta.
     * <p>
     * No abre ni cierra la conexion ni confirma la transaccion: el llamador es dueno
     * de la unidad de trabajo.
     *
     * @param cn conexion transaccional del llamador
     * @param paciente datos del paciente a insertar
     * @return identificador generado por la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la insercion o si no
     *         se obtiene el identificador
     */
    int insertar(Connection cn, Paciente paciente) throws DentrixException;

    /**
     * Actualiza los datos de un paciente existente.
     *
     * @param paciente paciente con el identificador y los datos nuevos
     * @return {@code true} si se modifico al menos una fila; {@code false} si no hubo
     *         coincidencia
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la actualizacion
     */
    boolean actualizar(Paciente paciente) throws DentrixException;

    /**
     * Elimina el registro del paciente indicado.
     *
     * @param id identificador del paciente
     * @return {@code true} si se elimino una fila; {@code false} si no existia
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la operacion
     */
    boolean eliminar(Integer id) throws DentrixException;
}
