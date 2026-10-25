package pe.edu.utp.dentrix.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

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
 * datos. Cada hoja congela las tres primeras filas y lleva autofiltro sobre la
 * cabecera; no se escriben formulas, solo valores.
 */
public final class ReportesExcel {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String FORMATO_MONTO = "#,##0.00";
    private static final String FORMATO_ENTERO = "0";
    private static final String FORMATO_PORCENTAJE = "0.00";

    private static final String HOJA_INDICADORES = "INDICADORES";
    private static final String HOJA_PRODUCTIVIDAD = "PRODUCTIVIDAD";
    private static final String HOJA_SALDOS = "SALDOS";
    private static final String HOJA_RANKING = "RANKING";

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
        try (XSSFWorkbook libro = new XSSFWorkbook();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            CellStyle cabecera = crearEstiloCabecera(libro);
            CellStyle monto = crearEstiloNumerico(libro, FORMATO_MONTO);
            CellStyle entero = crearEstiloNumerico(libro, FORMATO_ENTERO);
            CellStyle porcentaje = crearEstiloNumerico(libro, FORMATO_PORCENTAJE);

            hojaIndicadores(libro, desde, hasta, kpi, cabecera, monto, entero, porcentaje);
            hojaProductividad(libro, desde, hasta, oVacio(productividad), cabecera, monto, entero);
            hojaSaldos(libro, desde, hasta, oVacio(saldos), cabecera, monto, entero);
            hojaRanking(libro, desde, hasta, oVacio(ranking), cabecera, monto, entero);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el libro Excel", e);
        }
    }

    private static void hojaIndicadores(XSSFWorkbook libro, LocalDate desde, LocalDate hasta,
            KpiMes kpi, CellStyle cabecera, CellStyle monto, CellStyle entero, CellStyle porcentaje) {
        Sheet hoja = libro.createSheet(HOJA_INDICADORES);
        prepararHoja(hoja, desde, hasta, cabecera, "INDICADOR", "VALOR");
        filaValor(hoja, 3, "Recaudado", valor(kpi.recaudado()), monto);
        filaValor(hoja, 4, "Efectivo", valor(kpi.efectivo()), monto);
        filaValor(hoja, 5, "Yape", valor(kpi.yape()), monto);
        filaValor(hoja, 6, "Plin", valor(kpi.plin()), monto);
        filaValor(hoja, 7, "Tarjeta", valor(kpi.tarjeta()), monto);
        filaValor(hoja, 8, "Citas", (double) kpi.citas(), entero);
        filaValor(hoja, 9, "Atendidas", (double) kpi.atendidas(), entero);
        filaValor(hoja, 10, "Faltas", (double) kpi.faltas(), entero);
        filaValor(hoja, 11, "No-show %", valor(kpi.noShowPct()), porcentaje);
        hoja.setColumnWidth(0, 5000);
        hoja.setColumnWidth(1, 4000);
        finalizarHoja(hoja, 11);
    }

    private static void hojaProductividad(XSSFWorkbook libro, LocalDate desde, LocalDate hasta,
            List<ProductividadOdontologo> productividad, CellStyle cabecera, CellStyle monto,
            CellStyle entero) {
        Sheet hoja = libro.createSheet(HOJA_PRODUCTIVIDAD);
        prepararHoja(hoja, desde, hasta, cabecera, "Odontologo", "Atendidas", "Faltas", "Recaudado");
        int indice = 3;
        for (ProductividadOdontologo item : productividad) {
            Row fila = hoja.createRow(indice++);
            escribirTexto(fila, 0, item.nombre());
            escribirNumero(fila, 1, (double) item.atendidas(), entero);
            escribirNumero(fila, 2, (double) item.faltas(), entero);
            escribirNumero(fila, 3, valor(item.recaudado()), monto);
        }
        hoja.setColumnWidth(0, 6500);
        hoja.setColumnWidth(1, 3200);
        hoja.setColumnWidth(2, 2800);
        hoja.setColumnWidth(3, 4200);
        finalizarHoja(hoja, indice - 1);
    }

    private static void hojaSaldos(XSSFWorkbook libro, LocalDate desde, LocalDate hasta,
            List<SaldoPaciente> saldos, CellStyle cabecera, CellStyle monto, CellStyle entero) {
        Sheet hoja = libro.createSheet(HOJA_SALDOS);
        prepararHoja(hoja, desde, hasta, cabecera, "HC", "Paciente", "Saldo", "Documentos");
        int indice = 3;
        for (SaldoPaciente item : saldos) {
            Row fila = hoja.createRow(indice++);
            escribirTexto(fila, 0, item.codigoHc());
            escribirTexto(fila, 1, item.nombre());
            escribirNumero(fila, 2, valor(item.saldo()), monto);
            escribirNumero(fila, 3, (double) item.documentos(), entero);
        }
        hoja.setColumnWidth(0, 4200);
        hoja.setColumnWidth(1, 9500);
        hoja.setColumnWidth(2, 4200);
        hoja.setColumnWidth(3, 3800);
        finalizarHoja(hoja, indice - 1);
    }

    private static void hojaRanking(XSSFWorkbook libro, LocalDate desde, LocalDate hasta,
            List<RankingTratamiento> ranking, CellStyle cabecera, CellStyle monto, CellStyle entero) {
        Sheet hoja = libro.createSheet(HOJA_RANKING);
        prepararHoja(hoja, desde, hasta, cabecera, "Codigo", "Tratamiento", "Unidades", "Monto");
        int indice = 3;
        for (RankingTratamiento item : ranking) {
            Row fila = hoja.createRow(indice++);
            escribirTexto(fila, 0, item.codigo());
            escribirTexto(fila, 1, item.nombre());
            escribirNumero(fila, 2, (double) item.unidades(), entero);
            escribirNumero(fila, 3, valor(item.monto()), monto);
        }
        hoja.setColumnWidth(0, 3600);
        hoja.setColumnWidth(1, 7500);
        hoja.setColumnWidth(2, 3200);
        hoja.setColumnWidth(3, 4200);
        finalizarHoja(hoja, indice - 1);
    }

    private static void prepararHoja(Sheet hoja, LocalDate desde, LocalDate hasta,
            CellStyle estiloCabecera, String... titulos) {
        Row periodo = hoja.createRow(0);
        escribirTexto(periodo, 0, "Periodo: " + desde.format(FORMATO_FECHA)
                + " al " + hasta.format(FORMATO_FECHA));
        hoja.createRow(1);
        crearCabecera(hoja, estiloCabecera, titulos);
    }

    private static void crearCabecera(Sheet hoja, CellStyle estilo, String... titulos) {
        Row fila = hoja.createRow(2);
        for (int i = 0; i < titulos.length; i++) {
            Cell celda = fila.createCell(i);
            celda.setCellValue(titulos[i]);
            celda.setCellStyle(estilo);
        }
    }

    private static void filaValor(Sheet hoja, int indice, String etiqueta, double valor,
            CellStyle estilo) {
        Row fila = hoja.createRow(indice);
        escribirTexto(fila, 0, etiqueta);
        escribirNumero(fila, 1, valor, estilo);
    }

    private static void escribirTexto(Row fila, int columna, String texto) {
        fila.createCell(columna).setCellValue(texto == null ? "" : texto);
    }

    private static void escribirNumero(Row fila, int columna, double valor, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor);
        celda.setCellStyle(estilo);
    }

    private static void finalizarHoja(Sheet hoja, int ultimaFila) {
        hoja.createFreezePane(0, 3);
        hoja.setAutoFilter(new CellRangeAddress(2, Math.max(2, ultimaFila), 0, 3));
    }

    private static CellStyle crearEstiloCabecera(XSSFWorkbook libro) {
        Font fuente = libro.createFont();
        fuente.setBold(true);
        CellStyle estilo = libro.createCellStyle();
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return estilo;
    }

    private static CellStyle crearEstiloNumerico(XSSFWorkbook libro, String formato) {
        CellStyle estilo = libro.createCellStyle();
        estilo.setDataFormat(libro.createDataFormat().getFormat(formato));
        return estilo;
    }

    private static double valor(BigDecimal numero) {
        return numero == null ? 0.0 : numero.doubleValue();
    }

    private static <T> List<T> oVacio(List<T> lista) {
        return lista == null ? List.of() : lista;
    }
}
