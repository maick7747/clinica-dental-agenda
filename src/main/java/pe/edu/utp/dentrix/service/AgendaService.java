package pe.edu.utp.dentrix.service;

import pe.edu.utp.dentrix.config.UnidadDeTrabajo;
import pe.edu.utp.dentrix.dao.AgendaExtraDAO;
import pe.edu.utp.dentrix.dao.CitaDAO;
import pe.edu.utp.dentrix.dao.ConsultorioDAO;
import pe.edu.utp.dentrix.dao.PacienteDAO;
import pe.edu.utp.dentrix.dao.TratamientoDAO;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Cita;
import pe.edu.utp.dentrix.model.CitaHistorial;
import pe.edu.utp.dentrix.model.ConsentimientoDatos;
import pe.edu.utp.dentrix.model.ListaEspera;
import pe.edu.utp.dentrix.model.Recordatorio;
import pe.edu.utp.dentrix.seguridad.Accion;
import pe.edu.utp.dentrix.seguridad.Autorizador;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de agenda del proceso P1: citas, bloques, cambios de estado, lista de espera,
 * recordatorios, reprogramacion e inasistencias, con validacion de cruce de horarios.
 * <p>
 * Las citas avanzan de PENDIENTE a ATENDIDA y la inasistencia espera 15 minutos; los
 * bloques exigen motivo. Depende de {@link CitaDAO}, {@link PacienteDAO},
 * {@link ConsultorioDAO}, {@link TratamientoDAO} y {@link AgendaExtraDAO}.
 */
public class AgendaService {

    private static final Set<String> TIPOS_BLOQUE = Set.of("ALMUERZO", "CIERRE", "BLOQUEADO");
    private static final Set<String> ESTADOS_CANCELABLES = Set.of("PENDIENTE", "CONFIRMADA", "EN_SALA");
    private static final Set<String> CANALES_RECORDATORIO = Set.of("WHATSAPP", "SMS", "LLAMADA", "EMAIL");
    private static final Set<String> ESTADOS_RECORDATORIO =
            Set.of("PENDIENTE", "ENVIADO", "FALLIDO", "CONFIRMADO", "RECHAZADO");
    private static final Set<String> ESTADOS_RECORDABLES = Set.of("PENDIENTE", "CONFIRMADA");

    private final CitaDAO citaDAO;
    private final PacienteDAO pacienteDAO;
    private final ConsultorioDAO consultorioDAO;
    private final TratamientoDAO tratamientoDAO;
    private final AgendaExtraDAO agendaExtraDAO;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Autorizador autorizador;

    public AgendaService(CitaDAO citaDAO, PacienteDAO pacienteDAO,
                         ConsultorioDAO consultorioDAO, TratamientoDAO tratamientoDAO,
                         AgendaExtraDAO agendaExtraDAO, Autorizador autorizador) {
        this(citaDAO, pacienteDAO, consultorioDAO, tratamientoDAO, agendaExtraDAO,
                new UnidadDeTrabajo(), autorizador);
    }

    public AgendaService(CitaDAO citaDAO, PacienteDAO pacienteDAO,
                         ConsultorioDAO consultorioDAO, TratamientoDAO tratamientoDAO,
                         AgendaExtraDAO agendaExtraDAO, UnidadDeTrabajo unidadDeTrabajo,
                         Autorizador autorizador) {
        this.citaDAO = citaDAO;
        this.pacienteDAO = pacienteDAO;
        this.consultorioDAO = consultorioDAO;
        this.tratamientoDAO = tratamientoDAO;
        this.agendaExtraDAO = agendaExtraDAO;
        this.unidadDeTrabajo = unidadDeTrabajo;
        this.autorizador = autorizador;
    }

    /**
     * Devuelve la agenda de un dia ordenada por hora de inicio.
     * <p>
     * Incluye citas y bloques; las filas sin hora quedan al final.
     *
     * @param fecha dia a consultar; obligatorio
     * @return citas y bloques de la fecha, ordenados por hora de inicio
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la fecha es nula o si
     *         falla la consulta
     */
    public List<Cita> agendaDelDia(LocalDate fecha) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        if (fecha == null) {
            throw new DentrixException("La fecha de la agenda es obligatoria");
        }
        List<Cita> citas = new ArrayList<>(citaDAO.listarPorFecha(fecha));
        citas.sort(Comparator.comparing(Cita::getHoraInicio,
                Comparator.nullsLast(java.time.LocalTime::compareTo)));
        return citas;
    }

    /**
     * Agenda una cita de atencion (tipo CITA) en estado PENDIENTE.
     * <p>
     * Fuerza el tipo CITA, valida consultorio, odontologo responsable, fecha, rango de
     * horas, paciente y tratamiento, y rechaza el cruce de horario del consultorio o del
     * paciente. Los bloques de horario se crean con {@code bloquear}.
     * <p>
     * La cita y el cierre de la lista de espera del paciente se escriben en una sola
     * transaccion: si el paciente tenia una espera ESPERANDO, pasa a AGENDADO con el id
     * de la cita recien creada, o no se registra nada.
     *
     * @param cita datos de la cita; se completan tipo, estado e identificador
     * @return la cita registrada con su id
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato obligatorio,
     *         si el horario ya esta ocupado o si falla la insercion
     */
    public Cita agendar(Cita cita) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_GESTIONAR);
        try {
            if (cita == null) {
                throw new DentrixException("Los datos de la cita son obligatorios");
            }
            if (cita.getTipo() == null) {
                cita.setTipo("CITA");
            } else if (!"CITA".equals(cita.getTipo())) {
                throw new DentrixException(
                        "Para agendar bloques use el método bloquear (tipo " + cita.getTipo() + ")");
            }
            validarHorario(cita);
            validarPaciente(cita);
            validarTratamiento(cita);
            validarSolapamiento(cita);
            cita.setEstado("PENDIENTE");
            return unidadDeTrabajo.ejecutar(cn -> {
                int id = citaDAO.insertar(cn, cita);
                cita.setId((long) id);
                agendaExtraDAO.marcarEsperaAgendadaPorPaciente(cn, cita.getPacienteId(), (long) id);
                return cita;
            });
        } catch (DentrixException e) {
            throw traducirCita(e, cita);
        }
    }

    /**
     * Crea un bloque de horario en la agenda con estado BLOQUEADA.
     * <p>
     * El tipo debe ser ALMUERZO, CIERRE o BLOQUEADO, el motivo es obligatorio y se
     * descarta cualquier paciente asociado. Comparte validacion de consultorio, fecha y
     * rango de horas con las citas.
     *
     * @param cita bloque a registrar; se completan paciente, estado e identificador
     * @return el bloque registrado con su id
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el tipo no es valido, si
     *         falta el motivo o el horario, o si falla la insercion
     */
    public Cita bloquear(Cita cita) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_GESTIONAR);
        try {
            if (cita == null) {
                throw new DentrixException("Los datos del bloque son obligatorios");
            }
            if (cita.getTipo() == null || !TIPOS_BLOQUE.contains(cita.getTipo())) {
                throw new DentrixException("Tipo de bloque no válido: use ALMUERZO, CIERRE o BLOQUEADO");
            }
            if (cita.getMotivo() == null || cita.getMotivo().isBlank()) {
                throw new DentrixException("El motivo del bloque es obligatorio");
            }
            cita.setPacienteId(null);
            validarHorario(cita);
            cita.setEstado("BLOQUEADA");
            int id = citaDAO.insertar(cita);
            cita.setId((long) id);
            return cita;
        } catch (DentrixException e) {
            throw traducirCita(e, cita);
        }
    }

    /**
     * Confirma una cita que estaba PENDIENTE.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe, no es
     *         tipo CITA, no esta PENDIENTE o si falla la actualizacion
     */
    public void confirmar(Long id) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_GESTIONAR);
        cambiarEstado(id, "CONFIRMADA", Set.of("PENDIENTE"));
    }

    /**
     * Marca la llegada del paciente y pasa la cita a EN_SALA.
     * <p>
     * Solo se admite desde PENDIENTE o CONFIRMADA.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe o su
     *         estado no permite el cambio
     */
    public void marcarLlegada(Long id) throws DentrixException {
        autorizador.exigir(Accion.ADMISION_GESTIONAR);
        cambiarEstado(id, "EN_SALA", Set.of("PENDIENTE", "CONFIRMADA"));
    }

    /**
     * Inicia la atencion de una cita que esta EN_SALA.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe o no
     *         esta EN_SALA
     */
    public void iniciarAtencion(Long id) throws DentrixException {
        autorizador.exigir(Accion.ATENCION_INICIAR);
        cambiarEstado(id, "EN_ATENCION", Set.of("EN_SALA"));
    }

    /**
     * Finaliza la atencion de una cita que esta EN_ATENCION y la deja ATENDIDA.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe o no
     *         esta EN_ATENCION
     */
    public void finalizar(Long id) throws DentrixException {
        autorizador.exigir(Accion.ATENCION_FINALIZAR);
        cambiarEstado(id, "ATENDIDA", Set.of("EN_ATENCION"));
    }

    /**
     * Marca la inasistencia de una cita y la deja en FALTO.
     * <p>
     * Solo aplica a citas tipo CITA en estado PENDIENTE o CONFIRMADA y exige que hayan
     * transcurrido 15 minutos desde la hora de inicio; antes de eso se rechaza para no
     * perder la tolerancia.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe, no es
     *         tipo CITA, su estado no lo permite o aun esta dentro de la tolerancia
     */
    public void marcarFalto(Long id) throws DentrixException {
        autorizador.exigir(Accion.ADMISION_GESTIONAR);
        if (id == null) {
            throw new DentrixException("La cita es obligatoria");
        }
        try {
            Cita cita = citaDAO.buscarPorId(id)
                    .orElseThrow(() -> new DentrixException("Cita no encontrada"));
            if (!"CITA".equals(cita.getTipo())) {
                throw new DentrixException("Las transiciones de estado solo aplican a citas tipo CITA");
            }
            if (!Set.of("PENDIENTE", "CONFIRMADA").contains(cita.getEstado())) {
                throw new DentrixException("Solo se marca la inasistencia de una cita PENDIENTE o "
                        + "CONFIRMADA; la cita esta en estado " + cita.getEstado());
            }
            if (cita.getFechaCita() == null || cita.getHoraInicio() == null) {
                throw new DentrixException(
                        "La cita no tiene fecha u hora para validar la tolerancia de 15 minutos");
            }
            LocalDateTime inicio = LocalDateTime.of(cita.getFechaCita(), cita.getHoraInicio());
            if (LocalDateTime.now().isBefore(inicio.plusMinutes(15))) {
                throw new DentrixException("Todavia esta dentro de la tolerancia de 15 minutos; "
                        + "no se marca la inasistencia");
            }
            cambiarEstado(id, "FALTO", Set.of("PENDIENTE", "CONFIRMADA"));
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Cancela una cita en estado PENDIENTE, CONFIRMADA o EN_SALA.
     *
     * @param id identificador de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe o su
     *         estado ya no permite cancelarla
     */
    public void cancelar(Long id) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_GESTIONAR);
        cambiarEstado(id, "CANCELADA", ESTADOS_CANCELABLES);
    }

    /**
     * Lista los pacientes que siguen en estado ESPERANDO.
     *
     * @return solicitudes de lista de espera pendientes de cupo
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<ListaEspera> listaEspera() throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        try {
            return agendaExtraDAO.listarEspera("ESPERANDO");
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Agrega un paciente a la lista de espera con estado ESPERANDO.
     * <p>
     * Paciente y usuario son obligatorios; el tratamiento es opcional. La prioridad va
     * de 1 a 5 y toma 3 cuando no se indica.
     *
     * @param pacienteId paciente que espera un cupo
     * @param tratamientoId tratamiento requerido; puede ser nulo
     * @param prioridad prioridad de 1 a 5; nulo equivale a 3
     * @param nota observacion libre; se guarda sin espacios sobrantes
     * @param usuarioId usuario que registra la espera
     * @return la solicitud de espera creada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente o el
     *         usuario, si alguno de ellos no existe, si la prioridad sale de rango o si
     *         el paciente ya esta en espera
     */
    public ListaEspera agregarEspera(Integer pacienteId, Integer tratamientoId, Integer prioridad,
                                     String nota, Integer usuarioId) throws DentrixException {
        autorizador.exigir(Accion.ESPERA_GESTIONAR);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio para la lista de espera");
        }
        if (usuarioId == null) {
            throw new DentrixException("El usuario que registra la espera es obligatorio");
        }
        if (pacienteDAO.buscarPorId(pacienteId).isEmpty()) {
            throw new DentrixException("Paciente no encontrado");
        }
        if (tratamientoId != null && tratamientoDAO.buscarPorId(tratamientoId).isEmpty()) {
            throw new DentrixException("Tratamiento no encontrado");
        }
        int orden = prioridad == null ? 3 : prioridad;
        if (orden < 1 || orden > 5) {
            throw new DentrixException("La prioridad debe estar entre 1 y 5");
        }
        ListaEspera espera = new ListaEspera();
        espera.setPacienteId(pacienteId);
        espera.setTratamientoId(tratamientoId);
        espera.setPrioridad(orden);
        espera.setNota(limpiar(nota));
        espera.setEstado("ESPERANDO");
        espera.setUsuarioId(usuarioId);
        try {
            agendaExtraDAO.insertarEspera(espera);
            return espera;
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Retira una solicitud de la lista de espera sin borrarla.
     * <p>
     * El motivo es obligatorio y solo aplica a solicitudes que sigan en estado ESPERANDO.
     *
     * @param id identificador de la solicitud de espera
     * @param motivo razon del retiro; obligatoria
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el motivo o si la
     *         solicitud no existe o ya no esta ESPERANDO
     */
    public void retirarEspera(Long id, String motivo) throws DentrixException {
        autorizador.exigir(Accion.ESPERA_GESTIONAR);
        if (id == null) {
            throw new DentrixException("La espera es obligatoria");
        }
        String limpio = limpiar(motivo);
        if (limpio == null) {
            throw new DentrixException("El motivo del retiro es obligatorio");
        }
        try {
            if (!agendaExtraDAO.retirarEspera(id, limpio)) {
                throw new DentrixException("La espera no existe o ya no esta ESPERANDO");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Marca una solicitud de espera como AGENDADO y la vincula a la cita asignada.
     *
     * @param id identificador de la solicitud de espera
     * @param citaId cita que ocupa el cupo
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la solicitud o la
     *         cita, o si la solicitud ya no esta ESPERANDO
     */
    public void marcarEsperaAgendada(Long id, Long citaId) throws DentrixException {
        autorizador.exigir(Accion.ESPERA_GESTIONAR);
        if (id == null) {
            throw new DentrixException("La espera es obligatoria");
        }
        if (citaId == null) {
            throw new DentrixException("La cita asignada es obligatoria");
        }
        try {
            if (!agendaExtraDAO.marcarEsperaAgendada(id, citaId)) {
                throw new DentrixException("La espera no existe o ya no esta ESPERANDO");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Lista los recordatorios registrados para una cita, en cualquier estado.
     *
     * @param citaId identificador de la cita
     * @return recordatorios de la cita
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la cita o si falla
     *         la consulta
     */
    public List<Recordatorio> recordatorios(Long citaId) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        if (citaId == null) {
            throw new DentrixException("La cita es obligatoria");
        }
        try {
            return agendaExtraDAO.listarRecordatorios(citaId);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Programa un recordatorio PENDIENTE para una cita.
     * <p>
     * La fecha y hora deben ser futuras; el canal debe ser WHATSAPP, SMS, LLAMADA o
     * EMAIL y la cita debe estar PENDIENTE o CONFIRMADA. El envio real es simulado.
     *
     * @param citaId cita a recordar
     * @param canal canal de contacto
     * @param cuando fecha y hora de envio; debe ser futura
     * @param usuarioId usuario que programa el recordatorio
     * @return el recordatorio creado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato, si la
     *         fecha no es futura, si el canal no es valido, si la cita no existe o su
     *         estado no lo permite
     */
    public Recordatorio programarRecordatorio(Long citaId, String canal, LocalDateTime cuando,
                                              Integer usuarioId) throws DentrixException {
        autorizador.exigir(Accion.RECORDATORIO_GESTIONAR);
        if (citaId == null) {
            throw new DentrixException("La cita es obligatoria");
        }
        if (cuando == null) {
            throw new DentrixException("La fecha del recordatorio es obligatoria");
        }
        if (!cuando.isAfter(LocalDateTime.now())) {
            throw new DentrixException("El recordatorio debe programarse en el futuro");
        }
        String canalLimpio = limpiar(canal);
        if (canalLimpio == null || !CANALES_RECORDATORIO.contains(canalLimpio)) {
            throw new DentrixException("Canal no valido: use WHATSAPP, SMS, LLAMADA o EMAIL");
        }
        if (usuarioId == null) {
            throw new DentrixException("El usuario que programa el recordatorio es obligatorio");
        }
        Cita cita = citaDAO.buscarPorId(citaId)
                .orElseThrow(() -> new DentrixException("Cita no encontrada"));
        if (!ESTADOS_RECORDABLES.contains(cita.getEstado())) {
            throw new DentrixException("Solo se programa recordatorio para una cita PENDIENTE o CONFIRMADA");
        }
        Recordatorio recordatorio = new Recordatorio();
        recordatorio.setCitaId(citaId);
        recordatorio.setCanal(canalLimpio);
        recordatorio.setProgramado(cuando);
        recordatorio.setEstado("PENDIENTE");
        recordatorio.setUsuarioId(usuarioId);
        try {
            agendaExtraDAO.insertarRecordatorio(recordatorio);
            return recordatorio;
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Actualiza el estado de un recordatorio y opcionalmente la respuesta del paciente.
     * <p>
     * El estado debe ser PENDIENTE, ENVIADO, FALLIDO, CONFIRMADO o RECHAZADO. Al salir de
     * PENDIENTE se registra la fecha de envio con el momento actual.
     *
     * @param id identificador del recordatorio
     * @param estado nuevo estado del recordatorio
     * @param respuesta respuesta registrada del paciente; puede ser nula
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el recordatorio, si
     *         el estado no es valido o si el recordatorio no existe
     */
    public void marcarRecordatorio(Long id, String estado, String respuesta) throws DentrixException {
        autorizador.exigir(Accion.RECORDATORIO_GESTIONAR);
        if (id == null) {
            throw new DentrixException("El recordatorio es obligatorio");
        }
        String limpio = limpiar(estado);
        if (limpio == null || !ESTADOS_RECORDATORIO.contains(limpio)) {
            throw new DentrixException("Estado de recordatorio no valido");
        }
        LocalDateTime enviado = "PENDIENTE".equals(limpio) ? null : LocalDateTime.now();
        try {
            if (!agendaExtraDAO.actualizarRecordatorio(id, limpio, limpiar(respuesta), enviado)) {
                throw new DentrixException("El recordatorio no existe");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Devuelve el historial append-only de estados de una cita (R24).
     *
     * @param citaId identificador de la cita
     * @return cambios de estado registrados por los triggers de la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la cita o si falla
     *         la consulta
     */
    public List<CitaHistorial> historial(Long citaId) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        if (citaId == null) {
            throw new DentrixException("La cita es obligatoria");
        }
        try {
            return agendaExtraDAO.listarHistorial(citaId);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Cuenta las inasistencias recientes del paciente mediante la funcion de base de datos.
     *
     * @param pacienteId identificador del paciente
     * @return numero de citas en FALTO dentro de la ventana que define la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente o si
     *         falla la consulta
     */
    public int inasistencias(Integer pacienteId) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio");
        }
        try {
            return agendaExtraDAO.inasistenciasRecientes(pacienteId);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Reprograma una cita creando una nueva fecha u hora y conservando el origen.
     * <p>
     * Delegado en la funcion de base de datos, que mueve la cita y registra el historial.
     * El motivo toma "Reprogramacion" cuando no se indica y el consultorio es opcional.
     *
     * @param citaId cita a reprogramar
     * @param fecha nueva fecha; obligatoria
     * @param hora nueva hora de inicio; obligatoria
     * @param consultorioId consultorio destino; nulo conserva el actual
     * @param motivo motivo del cambio; nulo usa "Reprogramacion"
     * @param usuarioId usuario que reprograma
     * @return la cita ya reprogramada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato, si el
     *         consultorio no existe o si el nuevo horario se cruza con otro
     */
    public Cita reprogramar(Long citaId, LocalDate fecha, LocalTime hora, Integer consultorioId,
                            String motivo, Integer usuarioId) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_GESTIONAR);
        if (citaId == null) {
            throw new DentrixException("La cita a reprogramar es obligatoria");
        }
        if (fecha == null) {
            throw new DentrixException("La nueva fecha es obligatoria");
        }
        if (hora == null) {
            throw new DentrixException("La nueva hora es obligatoria");
        }
        if (usuarioId == null) {
            throw new DentrixException("El usuario que reprograma es obligatorio");
        }
        if (consultorioId != null && consultorioDAO.buscarPorId(consultorioId).isEmpty()) {
            throw new DentrixException("Consultorio no encontrado");
        }
        String limpio = limpiar(motivo);
        String motivoFinal = limpio == null ? "Reprogramacion" : limpio;
        try {
            Long nuevaId = agendaExtraDAO.reprogramar(citaId, fecha, hora, consultorioId,
                    usuarioId, motivoFinal);
            return citaDAO.buscarPorId(nuevaId)
                    .orElseThrow(() -> new DentrixException("No se encontro la cita reprogramada"));
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Registra el consentimiento de datos personales del paciente (Ley 29733).
     * <p>
     * Version y medio son obligatorios; un rechazo exige motivo. Se guarda una fila por
     * paciente y version y se devuelve la version vigente registrada.
     *
     * @param pacienteId paciente que otorga o rechaza el consentimiento
     * @param version version del texto de consentimiento
     * @param aceptado indica si el consentimiento fue aceptado
     * @param medio canal por el que se recogio
     * @param evidencia referencia de la evidencia; puede ser nula
     * @param motivoRechazo motivo cuando no se acepta; obligatorio en ese caso
     * @return el consentimiento guardado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato obligatorio,
     *         si el paciente no existe, si se rechaza sin motivo o si ya existe la
     *         combinacion paciente y version
     */
    public ConsentimientoDatos registrarConsentimientoDatos(Integer pacienteId, String version,
                                                            boolean aceptado, String medio,
                                                            String evidencia, String motivoRechazo)
            throws DentrixException {
        autorizador.exigir(Accion.CONSENTIMIENTO_DATOS);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio");
        }
        if (pacienteDAO.buscarPorId(pacienteId).isEmpty()) {
            throw new DentrixException("Paciente no encontrado");
        }
        String versionLimpia = limpiar(version);
        if (versionLimpia == null) {
            throw new DentrixException("La version del consentimiento es obligatoria");
        }
        String medioLimpio = limpiar(medio);
        if (medioLimpio == null) {
            throw new DentrixException("El medio del consentimiento es obligatorio");
        }
        String rechazo = limpiar(motivoRechazo);
        if (!aceptado && rechazo == null) {
            throw new DentrixException("El rechazo del consentimiento exige un motivo");
        }
        ConsentimientoDatos consentimiento = new ConsentimientoDatos();
        consentimiento.setPacienteId(pacienteId);
        consentimiento.setVersion(versionLimpia);
        consentimiento.setAceptado(aceptado);
        consentimiento.setMedio(medioLimpio);
        consentimiento.setEvidencia(limpiar(evidencia));
        consentimiento.setMotivoRechazo(rechazo);
        try {
            agendaExtraDAO.insertarConsentimientoDatos(consentimiento);
            return agendaExtraDAO.consentimientoDatos(pacienteId, versionLimpia).orElse(consentimiento);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Consulta el ultimo consentimiento de datos registrado para el paciente.
     *
     * @param pacienteId identificador del paciente
     * @return el consentimiento vigente si existe; {@code Optional.empty()} en caso contrario
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente o si
     *         falla la consulta
     */
    public Optional<ConsentimientoDatos> consentimientoDatos(Integer pacienteId) throws DentrixException {
        autorizador.exigir(Accion.AGENDA_VER);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio");
        }
        try {
            return agendaExtraDAO.consentimientoDatos(pacienteId, null);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private void cambiarEstado(Long id, String destino, Set<String> estadosPermitidos) throws DentrixException {
        if (id == null) {
            throw new DentrixException("La cita es obligatoria");
        }
        try {
            Cita cita = citaDAO.buscarPorId(id)
                    .orElseThrow(() -> new DentrixException("Cita no encontrada"));
            if (!"CITA".equals(cita.getTipo())) {
                throw new DentrixException("Las transiciones de estado solo aplican a citas tipo CITA");
            }
            if (!estadosPermitidos.contains(cita.getEstado())) {
                throw new DentrixException(
                        "La cita está en estado " + cita.getEstado() + "; no puede pasar a " + destino);
            }
            cita.setEstado(destino);
            if (!citaDAO.actualizar(cita)) {
                throw new DentrixException("No se pudo actualizar la cita");
            }
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private void validarHorario(Cita cita) throws DentrixException {
        if (cita.getConsultorioId() == null) {
            throw new DentrixException("El consultorio es obligatorio");
        }
        if (consultorioDAO.buscarPorId(cita.getConsultorioId()).isEmpty()) {
            throw new DentrixException("Consultorio no encontrado");
        }
        if (cita.getUsuarioId() == null) {
            throw new DentrixException("El odontólogo responsable es obligatorio");
        }
        if (cita.getFechaCita() == null) {
            throw new DentrixException("La fecha de la cita es obligatoria");
        }
        if (cita.getHoraInicio() == null || cita.getHoraFin() == null) {
            throw new DentrixException("La hora de inicio y la hora de fin son obligatorias");
        }
        if (!cita.getHoraFin().isAfter(cita.getHoraInicio())) {
            throw new DentrixException("La hora de fin debe ser mayor a la hora de inicio");
        }
    }

    private void validarPaciente(Cita cita) throws DentrixException {
        if (cita.getPacienteId() == null) {
            throw new DentrixException("El paciente es obligatorio para agendar una cita");
        }
        if (pacienteDAO.buscarPorId(cita.getPacienteId()).isEmpty()) {
            throw new DentrixException("Paciente no encontrado");
        }
    }

    private void validarTratamiento(Cita cita) throws DentrixException {
        if (cita.getTratamientoId() != null && tratamientoDAO.buscarPorId(cita.getTratamientoId()).isEmpty()) {
            throw new DentrixException("Tratamiento no encontrado");
        }
    }

    private void validarSolapamiento(Cita cita) throws DentrixException {
        for (Cita otra : citaDAO.listarPorFechaYConsultorio(cita.getFechaCita(), cita.getConsultorioId())) {
            if (cita.getHoraInicio().equals(otra.getHoraInicio()) && !"CANCELADA".equals(otra.getEstado())) {
                throw new DentrixException("El consultorio ya tiene una cita a las " + cita.getHoraInicio());
            }
        }
        for (Cita otra : citaDAO.listarPorPacienteEnFecha(cita.getPacienteId(), cita.getFechaCita())) {
            if (cita.getHoraInicio().equals(otra.getHoraInicio())
                    && !"CANCELADA".equals(otra.getEstado())) {
                throw new DentrixException("El paciente ya tiene una cita a las " + cita.getHoraInicio());
            }
        }
    }

    private DentrixException traducirCita(DentrixException e, Cita cita) {
        if (e.getCause() instanceof SQLException sqle && "23505".equals(sqle.getSQLState())) {
            String mensaje = sqle.getMessage() == null ? "" : sqle.getMessage();
            String hora = cita == null || cita.getHoraInicio() == null ? "" : cita.getHoraInicio().toString();
            if (mensaje.contains("cita_unica_consultorio")) {
                return new DentrixException("El consultorio ya tiene una cita a las " + hora, e);
            }
            if (mensaje.contains("cita_unica_paciente")) {
                return new DentrixException("El paciente ya tiene una cita a las " + hora, e);
            }
            return new DentrixException("Ya existe una cita o un bloque a las " + hora + " en esa fecha.", e);
        }
        return traducir(e);
    }

    private DentrixException traducir(DentrixException e) {
        if (e.getCause() instanceof SQLException sqle) {
            String estado = sqle.getSQLState();
            String mensaje = sqle.getMessage() == null ? "" : sqle.getMessage();
            if ("23P01".equals(estado)) {
                return new DentrixException(
                        "Ese horario se cruza con otra cita del mismo consultorio u odontologo", e);
            }
            if ("23505".equals(estado)) {
                if (mensaje.contains("ux_espera_paciente")) {
                    return new DentrixException("El paciente ya esta en la lista de espera.", e);
                }
                if (mensaje.contains("ux_recordatorio_pendiente")) {
                    return new DentrixException(
                            "La cita ya tiene un recordatorio pendiente en ese canal.", e);
                }
                if (mensaje.contains("consent_datos_unico")) {
                    return new DentrixException(
                            "Ya existe un consentimiento de datos para ese paciente y version.", e);
                }
                return new DentrixException("Ya existe una cita o un bloque en ese horario.", e);
            }
            if ("23514".equals(estado)) {
                return new DentrixException("La cita no cumple una regla de validación de la base de datos.", e);
            }
            if ("23502".equals(estado)) {
                return new DentrixException("Faltan datos obligatorios de la cita.", e);
            }
            if (mensaje.contains("RF-")) {
                return new DentrixException("Regla de negocio: " + mensaje, e);
            }
            if ("P0001".equals(estado) && !mensaje.isBlank()) {
                return new DentrixException(mensaje, e);
            }
        }
        return e;
    }
}
