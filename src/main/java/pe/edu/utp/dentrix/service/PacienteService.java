package pe.edu.utp.dentrix.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import pe.edu.utp.dentrix.config.UnidadDeTrabajo;
import pe.edu.utp.dentrix.dao.PacienteDAO;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Paciente;
import pe.edu.utp.dentrix.seguridad.Accion;
import pe.edu.utp.dentrix.seguridad.Autorizador;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Servicio de negocio de pacientes: alta, edicion, busqueda e inactivacion con motivo.
 * <p>
 * Aplica las reglas de identificacion (DNI de 8 digitos, RF-04), genera el codigo de
 * historia clinica HC-nnnnnn, deja el alta en estado ACTIVO y respeta la regla de no
 * borrar: inactivar siempre exige un motivo. Depende de {@link PacienteDAO} para el
 * acceso a datos y traduce los estados SQL de PostgreSQL a mensajes de negocio.
 */
public class PacienteService {

    private static final Logger LOG = LoggerFactory.getLogger(PacienteService.class);

    private final PacienteDAO pacienteDAO;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Autorizador autorizador;

    public PacienteService(PacienteDAO pacienteDAO, Autorizador autorizador) {
        this(pacienteDAO, new UnidadDeTrabajo(), autorizador);
    }

    public PacienteService(PacienteDAO pacienteDAO, UnidadDeTrabajo unidadDeTrabajo,
                           Autorizador autorizador) {
        this.pacienteDAO = pacienteDAO;
        this.unidadDeTrabajo = unidadDeTrabajo;
        this.autorizador = autorizador;
    }

    /**
     * Registra un paciente nuevo con estado ACTIVO.
     * <p>
     * Valida que el DNI tenga 8 digitos y que no este registrado, asigna el codigo de
     * historia clinica correlativo (HC-nnnnnn), la fecha de apertura de hoy y persiste
     * el registro. Un DNI duplicado en base de datos se informa como RF-04.
     *
     * @param paciente datos del paciente; se completan id, codigoHc, fechaApertura y estado
     * @return el mismo paciente con identificador y codigo de historia asignados
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el paciente o su DNI son
     *         invalidos, si el DNI ya existe o si falla la insercion
     */
    public Paciente registrar(Paciente paciente) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_GESTIONAR);
        validarDni(paciente);
        Paciente creado = unidadDeTrabajo.ejecutar(cn -> {
            bloquear(cn, "paciente_hc");
            if (pacienteDAO.buscarPorDni(cn, paciente.getDni()).isPresent()) {
                throw new DentrixException("El DNI " + paciente.getDni() + " ya está registrado (RF-04)");
            }
            int maximo = pacienteDAO.listarTodos(cn).stream()
                    .map(Paciente::getId)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .max()
                    .orElse(0);
            paciente.setCodigoHc(String.format(Locale.ROOT, "HC-%06d", maximo + 1));
            paciente.setFechaApertura(LocalDate.now());
            paciente.setEstado("ACTIVO");
            try {
                paciente.setId(pacienteDAO.insertar(cn, paciente));
            } catch (DentrixException e) {
                throw esDuplicado(e)
                        ? new DentrixException("El DNI " + paciente.getDni() + " ya está registrado (RF-04)", e)
                        : traducir(e);
            }
            return paciente;
        });
        LOG.info("Paciente registrado id={} codigo={}", creado.getId(), creado.getCodigoHc());
        return creado;
    }

    /**
     * Actualiza un paciente existente conservando los datos que no se envian.
     * <p>
     * Exige el identificador; si el DNI cambia verifica que no pertenezca a otro
     * paciente. Los valores nulos de fecha de apertura, estado y usuario de registro se
     * completan con los que ya estan guardados.
     *
     * @param paciente datos a guardar; el id es obligatorio
     * @return el paciente actualizado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el id, si el paciente
     *         no existe, si el DNI es invalido o duplicado, o si falla la actualizacion
     */
    public Paciente editar(Paciente paciente) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_GESTIONAR);
        validarDni(paciente);
        if (paciente.getId() == null) {
            throw new DentrixException("El id del paciente es obligatorio para editar");
        }
        Paciente actual = pacienteDAO.buscarPorId(paciente.getId())
                .orElseThrow(() -> new DentrixException("Paciente no encontrado"));
        if (!Objects.equals(actual.getDni(), paciente.getDni())
                && pacienteDAO.buscarPorDni(paciente.getDni()).isPresent()) {
            throw new DentrixException("El DNI " + paciente.getDni() + " ya está registrado (RF-04)");
        }
        if (paciente.getFechaApertura() == null) {
            paciente.setFechaApertura(actual.getFechaApertura());
        }
        if (paciente.getEstado() == null) {
            paciente.setEstado(actual.getEstado());
        }
        if (paciente.getUsuarioRegistroId() == null) {
            paciente.setUsuarioRegistroId(actual.getUsuarioRegistroId());
        }
        try {
            if (!pacienteDAO.actualizar(paciente)) {
                throw new DentrixException("Paciente no encontrado");
            }
        } catch (DentrixException e) {
            throw esDuplicado(e)
                    ? new DentrixException("El DNI " + paciente.getDni() + " ya está registrado (RF-04)", e)
                    : traducir(e);
        }
        return paciente;
    }

    /**
     * Lista todos los pacientes del sistema.
     *
     * @return pacientes ordenados por identificador; lista vacia si no hay registros
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<Paciente> listar() throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_VER);
        return pacienteDAO.listarTodos();
    }

    /**
     * Busca pacientes por texto libre en DNI, historia clinica, apellidos o nombres.
     *
     * @param texto criterio de busqueda; si es nulo o esta en blanco se listan todos
     * @return pacientes que coinciden con el texto
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<Paciente> buscar(String texto) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_VER);
        if (texto == null || texto.isBlank()) {
            return pacienteDAO.listarTodos();
        }
        return pacienteDAO.listarPorTexto(texto.trim());
    }

    /**
     * Obtiene un paciente por su identificador.
     *
     * @param id identificador del paciente
     * @return el paciente encontrado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el paciente no existe o
     *         si falla la consulta
     */
    public Paciente buscarPorId(Integer id) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_VER);
        return pacienteDAO.buscarPorId(id)
                .orElseThrow(() -> new DentrixException("Paciente no encontrado"));
    }

    /**
     * Busca un paciente por su DNI.
     *
     * @param dni documento de 8 digitos
     * @return el paciente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public Optional<Paciente> buscarPorDni(String dni) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_VER);
        return pacienteDAO.buscarPorDni(dni);
    }

    /**
     * Inactiva un paciente con motivo, sin borrar el registro.
     * <p>
     * Exige un motivo no vacio (R22); deja el estado INACTIVO y guarda el motivo y la
     * fecha de anulacion. El paciente sigue consultable para conservar la evidencia.
     *
     * @param id identificador del paciente
     * @param motivo razon de la inactivacion; obligatoria
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el motivo, si el
     *         paciente no existe o si falla la actualizacion
     */
    public void inactivar(Integer id, String motivo) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_GESTIONAR);
        if (motivo == null || motivo.isBlank()) {
            throw new DentrixException("R22: anular el paciente exige un motivo");
        }
        try {
            Paciente paciente = buscarPorId(id);
            paciente.setEstado("INACTIVO");
            paciente.setMotivoAnulacion(motivo.trim());
            paciente.setFechaAnulacion(java.time.LocalDateTime.now());
            if (!pacienteDAO.actualizar(paciente)) {
                throw new DentrixException("Paciente no encontrado");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Reactiva un paciente cambiando su estado a ACTIVO.
     *
     * @param id identificador del paciente
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el paciente no existe o
     *         si falla la actualizacion
     */
    public void reactivar(Integer id) throws DentrixException {
        autorizador.exigir(Accion.PACIENTE_GESTIONAR);
        try {
            Paciente paciente = buscarPorId(id);
            paciente.setEstado("ACTIVO");
            if (!pacienteDAO.actualizar(paciente)) {
                throw new DentrixException("Paciente no encontrado");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private void validarDni(Paciente paciente) throws DentrixException {
        if (paciente == null) {
            throw new DentrixException("Los datos del paciente son obligatorios");
        }
        String dni = paciente.getDni() == null ? null : paciente.getDni().trim();
        if (dni == null || dni.isEmpty()) {
            throw new DentrixException("El DNI es obligatorio (RF-04)");
        }
        paciente.setDni(dni);
        if (!dni.matches("\\d{8}")) {
            throw new DentrixException("El DNI debe tener 8 dígitos: " + dni);
        }
    }

    private void bloquear(Connection cn, String clave) throws DentrixException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT pg_advisory_xact_lock(hashtext(?))")) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
        } catch (SQLException e) {
            throw new DentrixException("No se pudo bloquear el registro de pacientes.", e);
        }
    }

    private boolean esDuplicado(DentrixException e) {
        return e.getCause() instanceof SQLException sqle && "23505".equals(sqle.getSQLState());
    }

    private DentrixException traducir(DentrixException e) {
        if (e.getCause() instanceof SQLException sqle) {
            String estado = sqle.getSQLState();
            String mensaje = sqle.getMessage() == null ? "" : sqle.getMessage();
            if ("23505".equals(estado)) {
                return new DentrixException("Ya existe un paciente con los mismos datos (duplicado).", e);
            }
            if ("23514".equals(estado)) {
                return new DentrixException("Los datos del paciente no cumplen una regla de validación.", e);
            }
            if ("23502".equals(estado)) {
                return new DentrixException("Faltan datos obligatorios del paciente.", e);
            }
            if (mensaje.contains("RF-")) {
                return new DentrixException("Regla de negocio: " + mensaje, e);
            }
        }
        return e;
    }
}
