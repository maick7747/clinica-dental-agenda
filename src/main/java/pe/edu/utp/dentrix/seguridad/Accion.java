package pe.edu.utp.dentrix.seguridad;

import java.util.Set;

/**
 * Acciones del sistema que requieren control de acceso por rol.
 * <p>
 * Cada accion declara los codigos de rol que pueden ejecutarla. La fuente de
 * los roles es la matriz de M9.1: ADMINISTRADOR, ODONTOLOGO y RECEPCION.
 */
public enum Accion {

    FICHA_VER("ver la ficha clinica", "ADMINISTRADOR", "ODONTOLOGO"),
    FICHA_EDITAR("editar la ficha clinica", "ADMINISTRADOR", "ODONTOLOGO"),
    PLAN_CLINICO_EDITAR("editar el plan clinico", "ADMINISTRADOR", "ODONTOLOGO"),
    FICHA_DERIVAR("derivar la ficha", "ADMINISTRADOR", "ODONTOLOGO"),

    PRESUPUESTO_VER("ver presupuestos", "ADMINISTRADOR", "ODONTOLOGO", "RECEPCION"),
    PRESUPUESTO_CREAR("crear presupuestos", "ADMINISTRADOR", "ODONTOLOGO"),
    PRESUPUESTO_EDITAR("editar presupuestos", "ADMINISTRADOR", "ODONTOLOGO"),
    PRESUPUESTO_PRESENTAR("presentar presupuestos", "ADMINISTRADOR", "RECEPCION"),
    PRESUPUESTO_DECIDIR("aceptar o rechazar presupuestos", "ADMINISTRADOR", "RECEPCION"),
    PRESUPUESTO_DESCARTAR("descartar presupuestos", "ADMINISTRADOR", "ODONTOLOGO"),
    CONSENTIMIENTO_FIRMAR("firmar consentimientos", "ADMINISTRADOR", "ODONTOLOGO"),
    DESCUENTO_APLICAR("aplicar descuentos", "ADMINISTRADOR"),
    ENMIENDA_GESTIONAR("gestionar enmiendas", "ADMINISTRADOR", "ODONTOLOGO"),

    SESION_VER("ver sesiones clinicas", "ADMINISTRADOR", "ODONTOLOGO"),
    SESION_ABRIR("abrir sesiones clinicas", "ADMINISTRADOR", "ODONTOLOGO"),
    SESION_FIRMAR("firmar sesiones clinicas", "ADMINISTRADOR", "ODONTOLOGO"),
    SESION_ENMENDAR("enmendar evoluciones", "ADMINISTRADOR", "ODONTOLOGO"),
    SESION_ANULAR("anular sesiones clinicas", "ADMINISTRADOR", "ODONTOLOGO"),
    CONTROL_GESTIONAR("gestionar controles post", "ADMINISTRADOR", "ODONTOLOGO"),
    PLAN_CERRAR("cerrar planes de tratamiento", "ADMINISTRADOR", "ODONTOLOGO"),

    CAJA_VER("ver caja", "ADMINISTRADOR", "RECEPCION"),
    CAJA_COBRAR("cobrar", "ADMINISTRADOR", "RECEPCION"),
    CAJA_ANULAR("anular cobros", "ADMINISTRADOR", "RECEPCION"),
    CIERRE_CAJA("gestionar el cierre de caja", "ADMINISTRADOR", "RECEPCION"),

    TARIFARIO_VER("ver el tarifario", "ADMINISTRADOR", "ODONTOLOGO", "RECEPCION"),
    TARIFARIO_GESTIONAR("gestionar el tarifario", "ADMINISTRADOR"),

    USUARIO_VER("ver usuarios", "ADMINISTRADOR"),
    USUARIO_GESTIONAR("gestionar usuarios", "ADMINISTRADOR"),

    AGENDA_VER("ver la agenda", "ADMINISTRADOR", "ODONTOLOGO", "RECEPCION"),
    AGENDA_GESTIONAR("gestionar la agenda", "ADMINISTRADOR", "RECEPCION"),
    ATENCION_INICIAR("iniciar la atencion clinica", "ADMINISTRADOR", "ODONTOLOGO"),
    ATENCION_FINALIZAR("finalizar la atencion clinica", "ADMINISTRADOR", "ODONTOLOGO"),
    ADMISION_GESTIONAR("gestionar la admision del paciente", "ADMINISTRADOR", "RECEPCION"),
    ESPERA_GESTIONAR("gestionar la lista de espera", "ADMINISTRADOR", "RECEPCION"),
    RECORDATORIO_GESTIONAR("gestionar recordatorios", "ADMINISTRADOR", "RECEPCION"),
    CONSENTIMIENTO_DATOS("gestionar el consentimiento de datos", "ADMINISTRADOR", "RECEPCION"),

    LABORATORIO_GESTIONAR("gestionar laboratorio e insumos", "ADMINISTRADOR", "ODONTOLOGO"),

    // Acceso a PANTALLAS del shell: gate de navegacion de la UI.
    SALA_VER("ver la sala de espera", "ADMINISTRADOR", "ODONTOLOGO", "RECEPCION"),
    PACIENTES_VER("ver la pantalla de pacientes", "ADMINISTRADOR", "RECEPCION"),
    EJECUCION_VER("ver la ejecucion de sesiones", "ADMINISTRADOR", "ODONTOLOGO"),
    REPORTES_VER("ver reportes", "ADMINISTRADOR"),
    CONFIG_VER("ver la configuracion", "ADMINISTRADOR"),

    PACIENTE_VER("ver pacientes", "ADMINISTRADOR", "ODONTOLOGO", "RECEPCION"),
    PACIENTE_GESTIONAR("gestionar pacientes", "ADMINISTRADOR", "RECEPCION");

    private final String descripcion;
    private final Set<String> roles;

    Accion(String descripcion, String... roles) {
        this.descripcion = descripcion;
        this.roles = Set.of(roles);
    }

    public String descripcion() {
        return descripcion;
    }

    public boolean permite(String codigoRol) {
        return codigoRol != null && roles.contains(codigoRol);
    }
}
