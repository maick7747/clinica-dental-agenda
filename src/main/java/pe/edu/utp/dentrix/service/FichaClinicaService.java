package pe.edu.utp.dentrix.service;

import pe.edu.utp.dentrix.config.UnidadDeTrabajo;
import pe.edu.utp.dentrix.dao.CitaDAO;
import pe.edu.utp.dentrix.dao.DiagnosticoCie10DAO;
import pe.edu.utp.dentrix.dao.FichaClinicaDAO;
import pe.edu.utp.dentrix.dao.FichaDiagnosticoDAO;
import pe.edu.utp.dentrix.dao.HallazgoDentalDAO;
import pe.edu.utp.dentrix.dao.PlanTratamientoDAO;
import pe.edu.utp.dentrix.dao.TratamientoDAO;
import pe.edu.utp.dentrix.dto.CambioPrincipal;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.Cita;
import pe.edu.utp.dentrix.model.FichaClinica;
import pe.edu.utp.dentrix.model.FichaDiagnostico;
import pe.edu.utp.dentrix.model.HallazgoDental;
import pe.edu.utp.dentrix.model.PlanTratamiento;
import pe.edu.utp.dentrix.model.Tratamiento;
import pe.edu.utp.dentrix.seguridad.Accion;
import pe.edu.utp.dentrix.seguridad.Autorizador;
import pe.edu.utp.dentrix.util.PiezaFdi;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Servicio de ficha clinica (procesos P3 y P4): contenido, diagnosticos CIE-10,
 * odontograma, plan de tratamiento y derivacion a caja.
 * <p>
 * Exige un diagnostico principal unico corregido con motivo (RF-06), valida piezas FDI y
 * solo permite cobrar con derivacion ACEPTADA (RF-07). Depende de los DAO de ficha,
 * diagnostico, hallazgo dental, plan de tratamiento, cita, CIE-10 y tratamiento.
 */
public class FichaClinicaService {

    private final FichaClinicaDAO fichaDAO;
    private final FichaDiagnosticoDAO diagnosticoDAO;
    private final HallazgoDentalDAO hallazgoDAO;
    private final PlanTratamientoDAO planDAO;
    private final CitaDAO citaDAO;
    private final DiagnosticoCie10DAO cie10DAO;
    private final TratamientoDAO tratamientoDAO;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Autorizador autorizador;

    public FichaClinicaService(FichaClinicaDAO fichaDAO, FichaDiagnosticoDAO diagnosticoDAO,
                               HallazgoDentalDAO hallazgoDAO, PlanTratamientoDAO planDAO,
                               CitaDAO citaDAO, DiagnosticoCie10DAO cie10DAO,
                               TratamientoDAO tratamientoDAO, Autorizador autorizador) {
        this(fichaDAO, diagnosticoDAO, hallazgoDAO, planDAO, citaDAO, cie10DAO, tratamientoDAO,
                new UnidadDeTrabajo(), autorizador);
    }

    public FichaClinicaService(FichaClinicaDAO fichaDAO, FichaDiagnosticoDAO diagnosticoDAO,
                               HallazgoDentalDAO hallazgoDAO, PlanTratamientoDAO planDAO,
                               CitaDAO citaDAO, DiagnosticoCie10DAO cie10DAO,
                               TratamientoDAO tratamientoDAO, UnidadDeTrabajo unidadDeTrabajo,
                               Autorizador autorizador) {
        this.fichaDAO = fichaDAO;
        this.diagnosticoDAO = diagnosticoDAO;
        this.hallazgoDAO = hallazgoDAO;
        this.planDAO = planDAO;
        this.citaDAO = citaDAO;
        this.cie10DAO = cie10DAO;
        this.tratamientoDAO = tratamientoDAO;
        this.unidadDeTrabajo = unidadDeTrabajo;
        this.autorizador = autorizador;
    }

    /**
     * Abre una ficha clinica nueva.
     * <p>
     * Exige paciente y odontologo; la cita es opcional pero debe existir si se indica.
     * La ficha nace con derivacion PENDIENTE, sin derivar a caja y con la fecha actual.
     *
     * @param ficha datos de la ficha; se completan estadoDerivacion, derivadoACaja y fecha
     * @return la ficha registrada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha, el paciente o el
     *         odontologo faltan, si la cita no existe o si falla la insercion
     */
    public FichaClinica crear(FichaClinica ficha) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        if (ficha == null) {
            throw new DentrixException("La ficha clinica es obligatoria.");
        }
        if (ficha.getPacienteId() == null) {
            throw new DentrixException("La ficha clinica requiere un paciente.");
        }
        if (ficha.getOdontologoId() == null) {
            throw new DentrixException("La ficha clinica requiere un odontologo.");
        }
        if (ficha.getCitaId() != null && citaDAO.buscarPorId(ficha.getCitaId()).isEmpty()) {
            throw new DentrixException("La cita indicada no existe.");
        }
        ficha.setEstadoDerivacion("PENDIENTE");
        ficha.setDerivadoACaja(false);
        ficha.setFecha(LocalDateTime.now());
        fichaDAO.insertar(ficha);
        return ficha;
    }

    /**
     * Abre una ficha clinica a partir de una cita de atencion.
     * <p>
     * Copia paciente y odontologo de la cita, exige que la cita sea tipo CITA y que tenga
     * paciente asignado, y delega el alta en {@code crear}.
     *
     * @param citaId identificador de la cita
     * @return la ficha creada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la cita no existe, no es
     *         tipo CITA, no tiene paciente o si falla la insercion
     */
    public FichaClinica crearDesdeCita(Long citaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        Cita cita = citaDAO.buscarPorId(citaId)
                .orElseThrow(() -> new DentrixException("La cita indicada no existe."));
        if (!"CITA".equals(cita.getTipo())) {
            throw new DentrixException("La seleccionada no es una cita valida.");
        }
        if (cita.getPacienteId() == null) {
            throw new DentrixException("La cita no tiene paciente asignado.");
        }
        FichaClinica ficha = new FichaClinica();
        ficha.setCitaId(cita.getId());
        ficha.setPacienteId(cita.getPacienteId());
        ficha.setOdontologoId(cita.getUsuarioId());
        return crear(ficha);
    }

    /**
     * Obtiene una ficha clinica por su identificador.
     *
     * @param id identificador de la ficha
     * @return la ficha encontrada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe o si
     *         falla la consulta
     */
    public FichaClinica buscarPorId(Long id) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return fichaDAO.buscarPorId(id)
                .orElseThrow(() -> new DentrixException("Ficha clinica no encontrada: " + id));
    }

    /**
     * Lista las fichas clinicas de un paciente.
     *
     * @param pacienteId identificador del paciente
     * @return fichas del paciente, de la mas reciente a la mas antigua segun el DAO
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<FichaClinica> listarPorPaciente(Integer pacienteId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return fichaDAO.listarPorPaciente(pacienteId);
    }

    /**
     * Actualiza el contenido narrativo de la ficha: motivo, examen, prescripcion y plan.
     *
     * @param id identificador de la ficha
     * @param motivoConsulta motivo de consulta
     * @param examenClinico hallazgos del examen clinico
     * @param prescripcion receta o indicaciones medicas
     * @param planIndicaciones indicaciones del plan
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe o no
     *         pudo actualizarse
     */
    public void actualizarContenido(Long id, String motivoConsulta, String examenClinico,
                                    String prescripcion, String planIndicaciones) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        FichaClinica ficha = buscarPorId(id);
        ficha.setMotivoConsulta(motivoConsulta);
        ficha.setExamenClinico(examenClinico);
        ficha.setPrescripcion(prescripcion);
        ficha.setPlanIndicaciones(planIndicaciones);
        if (!fichaDAO.actualizar(ficha)) {
            throw new DentrixException("La ficha clinica no pudo actualizarse: " + id);
        }
    }

    /**
     * Registra un diagnostico CIE-10 en la ficha.
     * <p>
     * Valida que el codigo exista en el catalogo y que la pieza, si se indica, sea FDI
     * valida. Si se marca como principal y ya hay otro principal distinto, exige motivo
     * y registra el cambio en el historial en lugar de duplicar (RF-06).
     * <p>
     * La lectura de la ficha, la validacion del codigo, el reemplazo del principal y la
     * insercion se ejecutan en una sola unidad de trabajo: si la insercion falla, el
     * cambio de principal y su historial se revierten.
     *
     * @param fichaId ficha destino
     * @param codigoCie10 codigo del catalogo CIE-10
     * @param piezaFdi pieza dental afectada; puede ser nula
     * @param principal indica si es el diagnostico principal
     * @param observacion nota clinica; puede ser nula
     * @param motivoCambio motivo cuando se reemplaza el principal vigente
     * @return el diagnostico insertado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe, si el
     *         codigo falta o no existe, si la pieza es invalida, si falta el motivo del
     *         cambio o si el diagnostico ya estaba registrado
     */
    public FichaDiagnostico registrarDiagnostico(Long fichaId, String codigoCie10, Integer piezaFdi,
                                                 boolean principal, String observacion, String motivoCambio)
            throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        return unidadDeTrabajo.ejecutar(cn -> {
            FichaClinica ficha = fichaDAO.buscarPorId(cn, fichaId)
                    .orElseThrow(() -> new DentrixException("Ficha clinica no encontrada: " + fichaId));
            if (codigoCie10 == null || codigoCie10.isBlank()) {
                throw new DentrixException("El codigo CIE-10 es obligatorio.");
            }
            if (cie10DAO.buscarPorCodigo(cn, codigoCie10).isEmpty()) {
                throw new DentrixException("Codigo CIE-10 inexistente: " + codigoCie10);
            }
            if (piezaFdi != null) {
                validarPiezaFdi(piezaFdi);
            }
            if (principal) {
                Optional<FichaDiagnostico> vigente = diagnosticoDAO.listarPorFicha(cn, fichaId).stream()
                        .filter(FichaDiagnostico::isEsPrincipal)
                        .findFirst();
                if (vigente.isPresent() && !vigente.get().getCie10Codigo().equals(codigoCie10)) {
                    if (motivoCambio == null || motivoCambio.isBlank()) {
                        throw new DentrixException("El diagnostico principal cambia de "
                                + vigente.get().getCie10Codigo() + " a " + codigoCie10
                                + "; indica el motivo del cambio (RF-06)");
                    }
                    diagnosticoDAO.reemplazarPrincipal(cn, fichaId, codigoCie10, motivoCambio.trim(),
                            ficha.getOdontologoId());
                }
            }
            FichaDiagnostico diagnostico =
                    new FichaDiagnostico(fichaId, codigoCie10, piezaFdi, principal, observacion);
            try {
                diagnosticoDAO.insertar(cn, diagnostico);
            } catch (DentrixException e) {
                throw traducirDiagnostico(e, codigoCie10);
            }
            return diagnostico;
        });
    }

    /**
     * Devuelve el historial de cambios del diagnostico principal de la ficha.
     *
     * @param fichaId identificador de la ficha
     * @return cambios de diagnostico principal registrados
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe o si
     *         falla la consulta
     */
    public List<CambioPrincipal> historialPrincipal(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        buscarPorId(fichaId);
        return diagnosticoDAO.historialPrincipal(fichaId);
    }

    /**
     * Lista los diagnosticos registrados en una ficha.
     *
     * @param fichaId identificador de la ficha
     * @return diagnosticos de la ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<FichaDiagnostico> listarDiagnosticos(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return diagnosticoDAO.listarPorFicha(fichaId);
    }

    /**
     * Actualiza un diagnostico existente de la ficha.
     * <p>
     * Verifica que la ficha exista y, si se indica pieza, que sea FDI valida.
     *
     * @param diagnostico diagnostico con los cambios; debe estar registrado en su ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el diagnostico es nulo, si
     *         la ficha no existe, si la pieza es invalida o si el diagnostico no esta
     *         registrado
     */
    public void actualizarDiagnostico(FichaDiagnostico diagnostico) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        if (diagnostico == null) {
            throw new DentrixException("El diagnostico es obligatorio.");
        }
        buscarPorId(diagnostico.getFichaId());
        if (diagnostico.getPiezaFdi() != null) {
            validarPiezaFdi(diagnostico.getPiezaFdi());
        }
        boolean actualizado;
        try {
            actualizado = diagnosticoDAO.actualizar(diagnostico);
        } catch (DentrixException e) {
            throw traducirDiagnostico(e, diagnostico.getCie10Codigo());
        }
        if (!actualizado) {
            throw new DentrixException("El diagnostico no esta registrado en la ficha: "
                    + diagnostico.getCie10Codigo());
        }
    }

    /**
     * Elimina un diagnostico concreto de la ficha por codigo CIE-10.
     *
     * @param fichaId identificador de la ficha
     * @param codigo codigo CIE-10 del diagnostico a quitar
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la operacion
     */
    public void eliminarDiagnostico(Long fichaId, String codigo) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        diagnosticoDAO.eliminar(fichaId, codigo);
    }

    /**
     * Elimina todos los diagnosticos de una ficha.
     *
     * @param fichaId identificador de la ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la operacion
     */
    public void eliminarTodosLosDiagnosticos(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        diagnosticoDAO.eliminarPorFicha(fichaId);
    }

    /**
     * Devuelve los hallazgos del odontograma de un paciente.
     *
     * @param pacienteId identificador del paciente
     * @return hallazgos dentales por pieza
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<HallazgoDental> odontograma(Integer pacienteId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return hallazgoDAO.listarPorPaciente(pacienteId);
    }

    /**
     * Registra o guarda un hallazgo del odontograma.
     * <p>
     * Exige el paciente y una pieza FDI valida; el hallazgo es append-only por diseno de
     * base de datos.
     *
     * @param hallazgo hallazgo dental a guardar
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el hallazgo es nulo, si
     *         falta el paciente, si la pieza es invalida o si falla el guardado
     */
    public void registrarHallazgo(HallazgoDental hallazgo) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        if (hallazgo == null) {
            throw new DentrixException("El hallazgo dental es obligatorio.");
        }
        if (hallazgo.getPacienteId() == null) {
            throw new DentrixException("El hallazgo dental requiere un paciente.");
        }
        validarPiezaFdi(hallazgo.getPiezaFdi());
        hallazgoDAO.guardar(hallazgo);
    }

    /**
     * Actualiza el estado de una pieza del odontograma.
     * <p>
     * Si la pieza ya tiene hallazgo se reutiliza la fila y se reemplazan estado, cara y
     * observacion; si no, se crea una nueva.
     *
     * @param pacienteId identificador del paciente
     * @param pieza pieza FDI a actualizar
     * @param estado nuevo estado clinico de la pieza
     * @param cara cara dental afectada; puede ser nula
     * @param observacion nota del hallazgo; puede ser nula
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente, si la
     *         pieza es invalida o si falla el guardado
     */
    public void actualizarEstadoPieza(Integer pacienteId, Integer pieza, String estado,
                                      String cara, String observacion) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio.");
        }
        validarPiezaFdi(pieza);
        HallazgoDental hallazgo = hallazgoDAO.buscarPorPacienteYPieza(pacienteId, pieza)
                .orElseGet(HallazgoDental::new);
        hallazgo.setPacienteId(pacienteId);
        hallazgo.setPiezaFdi(pieza);
        hallazgo.setEstado(estado);
        hallazgo.setCara(cara);
        hallazgo.setObservacion(observacion);
        hallazgoDAO.guardar(hallazgo);
    }

    /**
     * Elimina el hallazgo de una pieza del odontograma del paciente.
     *
     * @param pacienteId identificador del paciente
     * @param pieza pieza FDI a limpiar
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente, si la
     *         pieza es invalida o si falla la operacion
     */
    public void eliminarHallazgo(Integer pacienteId, Integer pieza) throws DentrixException {
        autorizador.exigir(Accion.FICHA_EDITAR);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio.");
        }
        validarPiezaFdi(pieza);
        hallazgoDAO.eliminar(pacienteId, pieza);
    }

    /**
     * Agrega una linea al plan de tratamiento del paciente.
     * <p>
     * Exige paciente y tratamiento existente; si el precio unitario falta o es cero toma
     * el precio del catalogo, la cantidad por defecto es 1 y la linea nace PLANIFICADO.
     * Valida ficha y pieza FDI cuando se informan.
     *
     * @param linea linea de plan a registrar
     * @return la linea guardada con precio, cantidad y estado completados
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato, si el
     *         tratamiento no existe, si la cantidad es menor a 1, si la ficha o la pieza
     *         no son validas
     */
    public PlanTratamiento agregarLinea(PlanTratamiento linea) throws DentrixException {
        autorizador.exigir(Accion.PLAN_CLINICO_EDITAR);
        if (linea == null) {
            throw new DentrixException("La linea de plan es obligatoria.");
        }
        if (linea.getPacienteId() == null) {
            throw new DentrixException("La linea de plan requiere un paciente.");
        }
        if (linea.getTratamientoId() == null) {
            throw new DentrixException("La linea de plan requiere un tratamiento.");
        }
        Tratamiento tratamiento = tratamientoDAO.buscarPorId(linea.getTratamientoId())
                .orElseThrow(() -> new DentrixException("El tratamiento indicado no existe."));
        if (linea.getPrecioUnitario() == null || linea.getPrecioUnitario().signum() == 0) {
            linea.setPrecioUnitario(tratamiento.getPrecio());
        }
        if (linea.getCantidad() == null) {
            linea.setCantidad(1);
        }
        if (linea.getCantidad() < 1) {
            throw new DentrixException("La cantidad de la linea de plan debe ser al menos 1.");
        }
        if (linea.getFichaId() != null) {
            buscarPorId(linea.getFichaId());
        }
        if (linea.getPiezaFdi() != null) {
            validarPiezaFdi(linea.getPiezaFdi());
        }
        linea.setEstado("PLANIFICADO");
        try {
            planDAO.insertar(linea);
        } catch (DentrixException e) {
            throw traducirError(e);
        }
        return linea;
    }

    /**
     * Marca una linea del plan como ejecutada.
     * <p>
     * Solo se admite desde el estado PLANIFICADO; el cambio a EJECUTADO es el que habilita
     * los pasos posteriores de cobro y control.
     *
     * @param id identificador de la linea de plan
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la linea no existe, si su
     *         estado no es PLANIFICADO o si no pudo actualizarse
     */
    public void marcarEjecutada(Long id) throws DentrixException {
        autorizador.exigir(Accion.PLAN_CLINICO_EDITAR);
        PlanTratamiento linea = planDAO.buscarPorId(id)
                .orElseThrow(() -> new DentrixException("La linea de plan no existe: " + id));
        if (!"PLANIFICADO".equals(linea.getEstado())) {
            throw new DentrixException("Solo se puede ejecutar una linea en estado PLANIFICADO; estado actual: "
                    + linea.getEstado());
        }
        linea.setEstado("EJECUTADO");
        if (!planDAO.actualizar(linea)) {
            throw new DentrixException("La linea de plan no pudo actualizarse: " + id);
        }
    }

    /**
     * Lista las lineas del plan de tratamiento de un paciente.
     *
     * @param pacienteId identificador del paciente
     * @return lineas del plan del paciente
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<PlanTratamiento> planPorPaciente(Integer pacienteId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return planDAO.listarPorPaciente(pacienteId);
    }

    /**
     * Lista las lineas del plan asociadas a una ficha clinica.
     *
     * @param fichaId identificador de la ficha
     * @return lineas de plan de la ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<PlanTratamiento> planPorFicha(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        return planDAO.listarPorFicha(fichaId);
    }

    /**
     * Elimina una linea del plan de tratamiento.
     *
     * @param id identificador de la linea de plan
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la linea no existe o no
     *         pudo eliminarse
     */
    public void eliminarLinea(Long id) throws DentrixException {
        autorizador.exigir(Accion.PLAN_CLINICO_EDITAR);
        if (!planDAO.eliminar(id)) {
            throw new DentrixException("La linea de plan no existe: " + id);
        }
    }

    /**
     * Deriva la ficha a caja dejando la derivacion ACEPTADA.
     * <p>
     * Una ficha con derivacion RECHAZADA no puede derivarse; el cambio habilita el cobro
     * de sus items (RF-07) y registra la fecha de derivacion.
     *
     * @param fichaId identificador de la ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe, si su
     *         derivacion esta RECHAZADA o si no pudo actualizarse
     */
    public void derivarACaja(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_DERIVAR);
        FichaClinica ficha = buscarPorId(fichaId);
        if ("RECHAZADA".equals(ficha.getEstadoDerivacion())) {
            throw new DentrixException("La ficha tiene la derivacion RECHAZADA; no puede derivarse a caja.");
        }
        ficha.setEstadoDerivacion("ACEPTADA");
        ficha.setDerivadoACaja(true);
        ficha.setFechaDerivacion(LocalDateTime.now());
        boolean actualizada;
        try {
            actualizada = fichaDAO.actualizar(ficha);
        } catch (DentrixException e) {
            throw traducirError(e);
        }
        if (!actualizada) {
            throw new DentrixException("La ficha clinica no pudo derivarse a caja: " + fichaId);
        }
    }

    /**
     * Indica si la ficha puede cobrarse, es decir, si su derivacion esta ACEPTADA.
     *
     * @param fichaId identificador de la ficha
     * @return {@code true} si la derivacion esta ACEPTADA
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe o si
     *         falla la consulta
     */
    public boolean esCobrable(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_VER);
        FichaClinica ficha = buscarPorId(fichaId);
        return "ACEPTADA".equals(ficha.getEstadoDerivacion());
    }

    /**
     * Rechaza la derivacion de la ficha a caja.
     * <p>
     * Deja la derivacion RECHAZADA, quita la marca de derivado y limpia la fecha, de modo
     * que la ficha no pueda cobrarse hasta una nueva derivacion valida.
     *
     * @param fichaId identificador de la ficha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si la ficha no existe o si no
     *         pudo actualizarse
     */
    public void rechazarDerivacion(Long fichaId) throws DentrixException {
        autorizador.exigir(Accion.FICHA_DERIVAR);
        FichaClinica ficha = buscarPorId(fichaId);
        ficha.setEstadoDerivacion("RECHAZADA");
        ficha.setDerivadoACaja(false);
        ficha.setFechaDerivacion(null);
        if (!fichaDAO.actualizar(ficha)) {
            throw new DentrixException("La ficha clinica no pudo rechazarse: " + fichaId);
        }
    }

    private void validarPiezaFdi(Integer pieza) throws DentrixException {
        if (pieza == null) {
            throw new DentrixException("La pieza dental es obligatoria.");
        }
        if (!PiezaFdi.esValida(pieza)) {
            throw new DentrixException("La pieza FDI " + pieza + " es invalida; debe estar entre 11 y 48 "
                    + "con un diente de 1 a 8 o entre 51 y 85 con un diente de 1 a 5.");
        }
    }

    private DentrixException traducirDiagnostico(DentrixException e, String codigoCie10) {
        if (mensajeSql(e).contains("RF-06")) {
            return new DentrixException("Solo puede haber un diagnostico principal por ficha (RF-06)", e);
        }
        if ("23505".equals(sqlState(e))) {
            return new DentrixException("El diagnostico " + codigoCie10 + " ya esta registrado en esta ficha", e);
        }
        return traducirError(e);
    }

    private DentrixException traducirError(DentrixException e) {
        String mensaje = mensajeSql(e);
        String estado = sqlState(e);
        if (mensaje.contains("RF-06")) {
            return new DentrixException("Solo puede haber un diagnostico principal por ficha (RF-06)", e);
        }
        if (mensaje.contains("RF-07")) {
            return new DentrixException("La ficha debe tener una derivacion ACEPTADA para ser cobrada (RF-07)", e);
        }
        if ("23505".equals(estado)) {
            return new DentrixException("La operacion genera un registro duplicado.", e);
        }
        if ("23514".equals(estado)) {
            return new DentrixException("La operacion viola una regla de validacion de la base de datos.", e);
        }
        return e;
    }

    private String mensajeSql(DentrixException e) {
        return e.getMessage() == null ? "" : e.getMessage();
    }

    private String sqlState(DentrixException e) {
        Throwable causa = e.getCause();
        while (causa != null) {
            if (causa instanceof SQLException SQLException) {
                return SQLException.getSQLState();
            }
            causa = causa.getCause();
        }
        return null;
    }
}
