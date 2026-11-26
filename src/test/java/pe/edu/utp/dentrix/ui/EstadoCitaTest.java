package pe.edu.utp.dentrix.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class EstadoCitaTest {

    @Test void atendiDA_se_muestra_como_atendido() {
        assertEquals("Atendido", EstadoCita.de("ATENDIDA").etiqueta());
    }
    @Test void falto_se_muestra_como_no_asistio() {
        assertEquals("No asistió", EstadoCita.de("FALTO").etiqueta());
    }
    @Test void reprogramada_tiene_etiqueta() {
        assertEquals("Reprogramada", EstadoCita.de("REPROGRAMADA").etiqueta());
    }
    @Test void estado_desconocido_no_explota() {
        assertEquals("ESTADO_RARO", EstadoCita.de("ESTADO_RARO").etiqueta());
    }
}
