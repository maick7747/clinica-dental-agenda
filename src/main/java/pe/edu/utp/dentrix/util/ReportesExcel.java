package pe.edu.utp.dentrix.util;

import java.time.LocalDate;
import java.util.List;

import pe.edu.utp.dentrix.dto.KpiMes;
import pe.edu.utp.dentrix.dto.ProductividadOdontologo;
import pe.edu.utp.dentrix.dto.RankingTratamiento;
import pe.edu.utp.dentrix.dto.SaldoPaciente;

/**
 * Generador del libro Excel del modulo M8 (reportes de gestion).
 * <p>
 * Construye un archivo .xlsx en memoria con cuatro hojas en este orden:
 * INDICADORES, PRODUCTIVIDAD, SALDOS y RANKING. Todas las hojas comparten el
 * mismo layout: la primera fila muestra el periodo, la segunda queda en
 * blanco, la tercera contiene la cabecera y desde la cuarta se escriben los
 * datos.
 */
public final class ReportesExcel {

    private ReportesExcel() {
    }

    /**
     * Genera el libro Excel de M8 con las cuatro hojas del contrato.
     *
     * @param desde         fecha inicial del periodo
     * @param hasta         fecha final del periodo
     * @param kpi           indicadores agregados del mes
     * @param productividad productividad por odontologo
     * @param saldos        saldos pendientes por paciente
     * @param ranking       ranking de tratamientos mas usados
     * @return los bytes del archivo .xlsx listo para descargar
     */
    public static byte[] generar(LocalDate desde, LocalDate hasta,
            KpiMes kpi,
            List<ProductividadOdontologo> productividad,
            List<SaldoPaciente> saldos,
            List<RankingTratamiento> ranking) {
        throw new UnsupportedOperationException("ReportesExcel.generar aun no esta implementado");
    }
}
