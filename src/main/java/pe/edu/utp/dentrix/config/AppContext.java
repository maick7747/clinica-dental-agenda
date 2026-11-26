package pe.edu.utp.dentrix.config;

import pe.edu.utp.dentrix.dao.CierreCajaDAO;
import pe.edu.utp.dentrix.dao.AgendaExtraDAO;
import pe.edu.utp.dentrix.dao.CitaDAO;
import pe.edu.utp.dentrix.dao.ComprobanteDAO;
import pe.edu.utp.dentrix.dao.ConfiguracionDAO;
import pe.edu.utp.dentrix.dao.ConsultorioDAO;
import pe.edu.utp.dentrix.dao.DiagnosticoCie10DAO;
import pe.edu.utp.dentrix.dao.EjecucionDAO;
import pe.edu.utp.dentrix.dao.EnmiendaDAO;
import pe.edu.utp.dentrix.dao.FichaClinicaDAO;
import pe.edu.utp.dentrix.dao.FichaDiagnosticoDAO;
import pe.edu.utp.dentrix.dao.HallazgoDentalDAO;
import pe.edu.utp.dentrix.dao.LaboratorioDAO;
import pe.edu.utp.dentrix.dao.PacienteDAO;
import pe.edu.utp.dentrix.dao.PagoDAO;
import pe.edu.utp.dentrix.dao.PlanTratamientoDAO;
import pe.edu.utp.dentrix.dao.PresupuestoDAO;
import pe.edu.utp.dentrix.dao.RolDAO;
import pe.edu.utp.dentrix.dao.TarifarioDAO;
import pe.edu.utp.dentrix.dao.TratamientoDAO;
import pe.edu.utp.dentrix.dao.UsuarioDAO;
import pe.edu.utp.dentrix.dao.impl.CierreCajaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.AgendaExtraDAOImpl;
import pe.edu.utp.dentrix.dao.impl.CitaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.ComprobanteDAOImpl;
import pe.edu.utp.dentrix.dao.impl.ConfiguracionDAOImpl;
import pe.edu.utp.dentrix.dao.impl.ConsultorioDAOImpl;
import pe.edu.utp.dentrix.dao.impl.DiagnosticoCie10DAOImpl;
import pe.edu.utp.dentrix.dao.impl.EjecucionDAOImpl;
import pe.edu.utp.dentrix.dao.impl.EnmiendaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.FichaClinicaDAOImpl;
import pe.edu.utp.dentrix.dao.impl.FichaDiagnosticoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.HallazgoDentalDAOImpl;
import pe.edu.utp.dentrix.dao.impl.LaboratorioDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PacienteDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PagoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PlanTratamientoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.PresupuestoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.ReporteDAOImpl;
import pe.edu.utp.dentrix.dao.impl.RolDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TarifarioDAOImpl;
import pe.edu.utp.dentrix.dao.impl.TratamientoDAOImpl;
import pe.edu.utp.dentrix.dao.impl.UsuarioDAOImpl;
import pe.edu.utp.dentrix.service.AgendaService;
import pe.edu.utp.dentrix.service.AutenticacionService;
import pe.edu.utp.dentrix.service.BackupService;
import pe.edu.utp.dentrix.service.CajaService;
import pe.edu.utp.dentrix.service.CatalogoService;
import pe.edu.utp.dentrix.service.EjecucionService;
import pe.edu.utp.dentrix.service.EnmiendaService;
import pe.edu.utp.dentrix.service.FichaClinicaService;
import pe.edu.utp.dentrix.service.LaboratorioService;
import pe.edu.utp.dentrix.service.PacienteService;
import pe.edu.utp.dentrix.service.PresupuestoService;
import pe.edu.utp.dentrix.service.ReporteService;
import pe.edu.utp.dentrix.service.TarifarioService;
import pe.edu.utp.dentrix.service.UsuarioService;
import pe.edu.utp.dentrix.seguridad.Autorizador;

/**
 * Contenedor raiz de dependencias y punto de composicion del sistema.
 * <p>
 * Construye una sola vez los DAO, servicios y la sesion del usuario, y los
 * expone a los controladores JavaFX. Al ser singleton se evita instanciar
 * implementaciones concretas en la interfaz, manteniendo el bajo acoplamiento
 * entre las capas de presentacion, servicio y persistencia.
 */
public final class AppContext {

    private static AppContext instancia;

    private final RolDAO rolDAO = new RolDAOImpl();
    private final ConfiguracionDAO configuracionDAO = new ConfiguracionDAOImpl();
    private final ConsultorioDAO consultorioDAO = new ConsultorioDAOImpl();
    private final UsuarioDAO usuarioDAO = new UsuarioDAOImpl();
    private final PacienteDAO pacienteDAO = new PacienteDAOImpl();
    private final DiagnosticoCie10DAO diagnosticoCie10DAO = new DiagnosticoCie10DAOImpl();
    private final TratamientoDAO tratamientoDAO = new TratamientoDAOImpl();
    private final CitaDAO citaDAO = new CitaDAOImpl();
    private final AgendaExtraDAO agendaExtraDAO = new AgendaExtraDAOImpl();
    private final FichaClinicaDAO fichaClinicaDAO = new FichaClinicaDAOImpl();
    private final FichaDiagnosticoDAO fichaDiagnosticoDAO = new FichaDiagnosticoDAOImpl();
    private final HallazgoDentalDAO hallazgoDentalDAO = new HallazgoDentalDAOImpl();
    private final CierreCajaDAO cierreCajaDAO = new CierreCajaDAOImpl();
    private final PagoDAO pagoDAO = new PagoDAOImpl();
    private final ComprobanteDAO comprobanteDAO = new ComprobanteDAOImpl();
    private final PlanTratamientoDAO planTratamientoDAO = new PlanTratamientoDAOImpl();
    private final TarifarioDAO tarifarioDAO = new TarifarioDAOImpl();
    private final PresupuestoDAO presupuestoDAO = new PresupuestoDAOImpl();
    private final EnmiendaDAO enmiendaDAO = new EnmiendaDAOImpl();
    private final EjecucionDAO ejecucionDAO = new EjecucionDAOImpl();
    private final LaboratorioDAO laboratorioDAO = new LaboratorioDAOImpl();
    private final UnidadDeTrabajo unidadDeTrabajo = new UnidadDeTrabajo();

    private final AutenticacionService autenticacion;
    private final CatalogoService catalogo;
    private final PacienteService pacientes;
    private final AgendaService agenda;
    private final FichaClinicaService fichas;
    private final CajaService caja;
    private final ReporteService reportes;
    private final UsuarioService usuariosService;
    private final BackupService respaldos;
    private final TarifarioService tarifarios;
    private final PresupuestoService presupuestos;
    private final EnmiendaService enmiendas;
    private final EjecucionService ejecucion;
    private final LaboratorioService laboratorio;
    private final SesionActual sesion = new SesionActual();
    private final Autorizador autorizador = new Autorizador(sesion);

    private AppContext() {
        autenticacion = new AutenticacionService(usuarioDAO, rolDAO);
        catalogo = new CatalogoService(tratamientoDAO, diagnosticoCie10DAO, consultorioDAO,
                configuracionDAO, autorizador);
        pacientes = new PacienteService(pacienteDAO, unidadDeTrabajo, autorizador);
        agenda = new AgendaService(citaDAO, pacienteDAO, consultorioDAO, tratamientoDAO, agendaExtraDAO,
                unidadDeTrabajo, autorizador);
        fichas = new FichaClinicaService(fichaClinicaDAO, fichaDiagnosticoDAO, hallazgoDentalDAO,
                planTratamientoDAO, citaDAO, diagnosticoCie10DAO, tratamientoDAO, unidadDeTrabajo,
                autorizador);
        tarifarios = new TarifarioService(tarifarioDAO, unidadDeTrabajo);
        caja = new CajaService(pagoDAO, cierreCajaDAO, pacienteDAO, tratamientoDAO,
                fichaClinicaDAO, presupuestoDAO, tarifarios, comprobanteDAO, unidadDeTrabajo,
                autorizador);
        reportes = new ReporteService(new ReporteDAOImpl(), pagoDAO);
        usuariosService = new UsuarioService(usuarioDAO, rolDAO, autorizador);
        respaldos = new BackupService();
        presupuestos = new PresupuestoService(presupuestoDAO, tarifarios, fichaClinicaDAO,
                tratamientoDAO, usuarioDAO, rolDAO, unidadDeTrabajo, autorizador);
        enmiendas = new EnmiendaService(enmiendaDAO, presupuestoDAO, tarifarios, tratamientoDAO,
                unidadDeTrabajo, autorizador);
        ejecucion = new EjecucionService(ejecucionDAO, presupuestoDAO, fichaClinicaDAO,
                unidadDeTrabajo, autorizador);
        laboratorio = new LaboratorioService(laboratorioDAO, ejecucionDAO, presupuestoDAO, autorizador);
    }

    /**
     * Devuelve la instancia unica del contexto, creandola en el primer uso.
     * <p>
     * La creacion es perezosa y no esta sincronizada: debe invocarse desde el
     * hilo de JavaFX durante el arranque de la aplicacion.
     *
     * @return instancia compartida de {@code AppContext}
     */
    public static AppContext get() {
        if (instancia == null) {
            instancia = new AppContext();
        }
        return instancia;
    }

    /**
     * Servicio de autenticacion de usuarios y roles.
     *
     * @return servicio de autenticacion
     */
    public AutenticacionService autenticacion() {
        return autenticacion;
    }

    /**
     * Servicio de catalogos maestros (tratamientos, diagnosticos, consultorios y configuracion).
     *
     * @return servicio de catalogos
     */
    public CatalogoService catalogo() {
        return catalogo;
    }

    /**
     * Servicio de gestion de pacientes.
     *
     * @return servicio de pacientes
     */
    public PacienteService pacientes() {
        return pacientes;
    }

    /**
     * Servicio de agenda de citas y disponibilidad de consultorios.
     *
     * @return servicio de agenda
     */
    public AgendaService agenda() {
        return agenda;
    }

    /**
     * Servicio de ficha clinica, diagnostico y hallazgos dentales.
     *
     * @return servicio de fichas clinicas
     */
    public FichaClinicaService fichas() {
        return fichas;
    }

    /**
     * Servicio de caja: pagos, comprobantes, imputaciones y cierres.
     *
     * @return servicio de caja
     */
    public CajaService caja() {
        return caja;
    }

    /**
     * Servicio de reportes y exportaciones.
     *
     * @return servicio de reportes
     */
    public ReporteService reportes() {
        return reportes;
    }

    /**
     * Servicio de administracion de usuarios y roles.
     *
     * @return servicio de gestion de usuarios
     */
    public UsuarioService gestionUsuarios() {
        return usuariosService;
    }

    /**
     * Servicio de respaldo y restauracion de la base de datos.
     *
     * @return servicio de respaldos
     */
    public BackupService respaldos() {
        return respaldos;
    }

    /**
     * Servicio del tarifario con vigencia de precios.
     *
     * @return servicio de tarifario
     */
    public TarifarioService tarifario() {
        return tarifarios;
    }

    /**
     * Servicio de presupuestos, aceptacion y consentimiento.
     *
     * @return servicio de presupuestos
     */
    public PresupuestoService presupuestos() {
        return presupuestos;
    }

    /**
     * Servicio de enmiendas de presupuestos ya aceptados.
     *
     * @return servicio de enmiendas
     */
    public EnmiendaService enmiendas() {
        return enmiendas;
    }

    /**
     * Servicio de ejecucion de tratamientos y sesiones clinicas.
     *
     * @return servicio de ejecucion
     */
    public EjecucionService ejecucion() {
        return ejecucion;
    }

    /**
     * Servicio de trabajos de laboratorio asociados a la ejecucion.
     *
     * @return servicio de laboratorio
     */
    public LaboratorioService laboratorio() {
        return laboratorio;
    }

    /**
     * Sesion del usuario autenticado, con su rol activo.
     *
     * @return sesion actual
     */
    public SesionActual sesion() {
        return sesion;
    }

    /**
     * Autorizador de acciones por rol, ligado a la sesion actual.
     * <p>
     * La interfaz lo usa solo para habilitar o deshabilitar controles; la
     * decision que manda es la que cada servicio vuelve a exigir.
     *
     * @return autorizador de la sesion actual
     */
    public Autorizador autorizador() {
        return autorizador;
    }

    /**
     * DAO de usuarios, expuesto para tareas de soporte y diagnostico.
     *
     * @return DAO de usuarios
     */
    public UsuarioDAO usuarios() {
        return usuarioDAO;
    }

    /**
     * DAO de roles, expuesto para tareas de soporte y diagnostico.
     *
     * @return DAO de roles
     */
    public RolDAO roles() {
        return rolDAO;
    }
}
