package pe.edu.utp.dentrix.ui;

/**
 * Vocabulario único de los estados de cita para TODA la UI.
 * Si se agrega un estado nuevo en la BD, se agrega SOLO aquí.
 */
public final class EstadoCita {

    /** Etiqueta visible y clase CSS de un estado de cita. */
    public record Datos(String etiqueta, String claseCss) { }

    private EstadoCita() { }

    public static Datos de(String estado) {
        if (estado == null || estado.isBlank()) {
            return new Datos("—", "badge-estado-gris");
        }
        switch (estado) {
            case "PENDIENTE":    return new Datos("Pendiente",    "badge-estado-gris");
            case "CONFIRMADA":   return new Datos("Confirmada",   "badge-estado-info");
            case "EN_SALA":      return new Datos("En sala",      "badge-estado-sala");
            case "EN_ATENCION":  return new Datos("En atención",  "badge-estado-info");
            case "ATENDIDA":     return new Datos("Atendido",     "badge-estado-atendido");
            case "FALTO":        return new Datos("No asistió",   "badge-estado-falto");
            case "CANCELADA":    return new Datos("Cancelada",    "badge-estado-gris");
            case "REPROGRAMADA": return new Datos("Reprogramada", "badge-estado-sala");
            case "BLOQUEADA":    return new Datos("Bloqueada",    "badge-estado-gris");
            default:             return new Datos(estado, "badge-estado-gris");
        }
    }
}
