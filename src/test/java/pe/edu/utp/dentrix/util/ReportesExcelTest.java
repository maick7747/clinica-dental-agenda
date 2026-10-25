package pe.edu.utp.dentrix.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.PaneInformation;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.edu.utp.dentrix.dto.KpiMes;
import pe.edu.utp.dentrix.dto.ProductividadOdontologo;
import pe.edu.utp.dentrix.dto.RankingTratamiento;
import pe.edu.utp.dentrix.dto.SaldoPaciente;

class ReportesExcelTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 10, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 10, 31);

    private static KpiMes kpi() {
        return new KpiMes(DESDE, HASTA, 12, 9, 3, new BigDecimal("25.00"),
                new BigDecimal("1500.50"), new BigDecimal("800.25"),
                new BigDecimal("400.15"), new BigDecimal("100.10"),
                new BigDecimal("200.00"));
    }

    private static List<ProductividadOdontologo> productividad() {
        return List.of(
                new ProductividadOdontologo(1, "Dra. Ana Torres", 6, 1, new BigDecimal("900.50")),
                new ProductividadOdontologo(2, "Dr. Luis Ramos", 3, 2, new BigDecimal("600.00")));
    }

    private static List<SaldoPaciente> saldos() {
        return List.of(
                new SaldoPaciente(1, "HC-0001", "Perez, Ana", new BigDecimal("250.75"), 2),
                new SaldoPaciente(2, "HC-0002", "Gomez, Luis", new BigDecimal("100.00"), 1));
    }

    private static List<RankingTratamiento> ranking() {
        return List.of(
                new RankingTratamiento("TRAT-05", "Endodoncia", 4, new BigDecimal("840.00")),
                new RankingTratamiento("TRAT-01", "Consulta", 10, new BigDecimal("500.00")));
    }

    private static XSSFWorkbook libroCompleto() throws IOException {
        byte[] bytes = ReportesExcel.generar(DESDE, HASTA, kpi(), productividad(), saldos(), ranking());
        return new XSSFWorkbook(new ByteArrayInputStream(bytes));
    }

    private static double valorNumerico(Sheet hoja, String etiqueta) {
        for (int i = 0; i <= hoja.getLastRowNum(); i++) {
            Row fila = hoja.getRow(i);
            if (fila == null) {
                continue;
            }
            Cell celdaEtiqueta = fila.getCell(0);
            if (celdaEtiqueta != null && etiqueta.equals(celdaEtiqueta.getStringCellValue())) {
                Cell celdaValor = fila.getCell(1);
                assertNotNull(celdaValor, "falta el valor de " + etiqueta);
                return celdaValor.getNumericCellValue();
            }
        }
        fail("no se encontro la etiqueta " + etiqueta);
        return Double.NaN;
    }

    private static void sinCeldasFormula(Sheet hoja) {
        for (int i = 0; i <= hoja.getLastRowNum(); i++) {
            Row fila = hoja.getRow(i);
            if (fila == null) {
                continue;
            }
            for (int j = 0; j < fila.getLastCellNum(); j++) {
                Cell celda = fila.getCell(j);
                if (celda != null) {
                    assertTrue(celda.getCellType() != CellType.FORMULA,
                            "no se permiten formulas en " + hoja.getSheetName() + " fila " + i);
                }
            }
        }
    }

    private static void comprobarPeriodo(Sheet hoja) {
        Row fila = hoja.getRow(0);
        assertNotNull(fila, "falta la fila del periodo en " + hoja.getSheetName());
        StringBuilder texto = new StringBuilder();
        for (int j = 0; j < fila.getLastCellNum(); j++) {
            Cell celda = fila.getCell(j);
            if (celda != null) {
                texto.append(celda.getStringCellValue()).append(' ');
            }
        }
        String contenido = texto.toString();
        assertTrue(contenido.contains("01/10/2026"), "falta la fecha desde en " + hoja.getSheetName());
        assertTrue(contenido.contains("31/10/2026"), "falta la fecha hasta en " + hoja.getSheetName());
    }

    @Test
    @DisplayName("el libro tiene cuatro hojas en el orden del contrato")
    void libroTieneCuatroHojasEnElOrdenDelContrato() throws IOException {
        try (XSSFWorkbook libro = libroCompleto()) {
            assertEquals(4, libro.getNumberOfSheets());
            assertEquals("INDICADORES", libro.getSheetName(0));
            assertEquals("PRODUCTIVIDAD", libro.getSheetName(1));
            assertEquals("SALDOS", libro.getSheetName(2));
            assertEquals("RANKING", libro.getSheetName(3));
        }
    }

    @Test
    @DisplayName("los indicadores reflejan el KpiMes")
    void indicadoresReflejanElKpiMes() throws IOException {
        try (XSSFWorkbook libro = libroCompleto()) {
            Sheet hoja = libro.getSheetAt(0);
            assertEquals(1500.50, valorNumerico(hoja, "Recaudado"), 0.001);
            assertEquals(800.25, valorNumerico(hoja, "Efectivo"), 0.001);
            assertEquals(400.15, valorNumerico(hoja, "Yape"), 0.001);
            assertEquals(100.10, valorNumerico(hoja, "Plin"), 0.001);
            assertEquals(200.00, valorNumerico(hoja, "Tarjeta"), 0.001);
            assertEquals(12.0, valorNumerico(hoja, "Citas"), 0.001);
            assertEquals(9.0, valorNumerico(hoja, "Atendidas"), 0.001);
            assertEquals(3.0, valorNumerico(hoja, "Faltas"), 0.001);
            assertEquals(25.00, valorNumerico(hoja, "No-show %"), 0.001);
        }
    }

    @Test
    @DisplayName("productividad tiene cabecera y montos numericos")
    void productividadTieneCabeceraYMontosNumericos() throws IOException {
        try (XSSFWorkbook libro = libroCompleto()) {
            XSSFSheet hoja = (XSSFSheet) libro.getSheetAt(1);
            Row cabecera = hoja.getRow(2);
            assertNotNull(cabecera, "falta la fila de cabecera");
            assertEquals("Odontologo", cabecera.getCell(0).getStringCellValue());
            assertEquals("Atendidas", cabecera.getCell(1).getStringCellValue());
            assertEquals("Faltas", cabecera.getCell(2).getStringCellValue());
            assertEquals("Recaudado", cabecera.getCell(3).getStringCellValue());

            Row datos = hoja.getRow(3);
            assertNotNull(datos, "falta la primera fila de datos");
            assertEquals("Dra. Ana Torres", datos.getCell(0).getStringCellValue());
            assertEquals(6.0, datos.getCell(1).getNumericCellValue(), 0.001);
            assertEquals(1.0, datos.getCell(2).getNumericCellValue(), 0.001);
            Cell recaudado = datos.getCell(3);
            assertEquals(CellType.NUMERIC, recaudado.getCellType());
            assertEquals(900.50, recaudado.getNumericCellValue(), 0.001);
            assertTrue(recaudado.getCellStyle().getDataFormatString().contains("#,##0.00"),
                    "el recaudado debe tener formato #,##0.00");

            PaneInformation panel = hoja.getPaneInformation();
            assertNotNull(panel, "la hoja debe tener panel congelado");
            assertEquals(3, panel.getHorizontalSplitTopRow());
            assertTrue(hoja.getCTWorksheet().isSetAutoFilter(), "la hoja debe tener autofiltro");
            sinCeldasFormula(hoja);
        }
    }

    @Test
    @DisplayName("saldos tiene historia clinica, paciente, saldo y documentos")
    void saldosTieneHistoriaClinicaPacienteSaldoYDocumentos() throws IOException {
        try (XSSFWorkbook libro = libroCompleto()) {
            Sheet hoja = libro.getSheetAt(2);
            Row cabecera = hoja.getRow(2);
            assertNotNull(cabecera, "falta la fila de cabecera");
            assertEquals("HC", cabecera.getCell(0).getStringCellValue());
            assertEquals("Paciente", cabecera.getCell(1).getStringCellValue());
            assertEquals("Saldo", cabecera.getCell(2).getStringCellValue());
            assertEquals("Documentos", cabecera.getCell(3).getStringCellValue());

            Row datos = hoja.getRow(3);
            assertNotNull(datos, "falta la primera fila de datos");
            assertEquals("HC-0001", datos.getCell(0).getStringCellValue());
            assertEquals("Perez, Ana", datos.getCell(1).getStringCellValue());
            Cell saldo = datos.getCell(2);
            assertEquals(CellType.NUMERIC, saldo.getCellType());
            assertEquals(250.75, saldo.getNumericCellValue(), 0.001);
            assertTrue(saldo.getCellStyle().getDataFormatString().contains("#,##0.00"),
                    "el saldo debe tener formato #,##0.00");
            assertEquals(2.0, datos.getCell(3).getNumericCellValue(), 0.001);
        }
    }

    @Test
    @DisplayName("ranking tiene codigo, tratamiento, unidades y monto")
    void rankingTieneCodigoTratamientoUnidadesYMonto() throws IOException {
        try (XSSFWorkbook libro = libroCompleto()) {
            Sheet hoja = libro.getSheetAt(3);
            Row cabecera = hoja.getRow(2);
            assertNotNull(cabecera, "falta la fila de cabecera");
            assertEquals("Codigo", cabecera.getCell(0).getStringCellValue());
            assertEquals("Tratamiento", cabecera.getCell(1).getStringCellValue());
            assertEquals("Unidades", cabecera.getCell(2).getStringCellValue());
            assertEquals("Monto", cabecera.getCell(3).getStringCellValue());

            Row datos = hoja.getRow(3);
            assertNotNull(datos, "falta la primera fila de datos");
            assertEquals("TRAT-05", datos.getCell(0).getStringCellValue());
            assertEquals("Endodoncia", datos.getCell(1).getStringCellValue());
            assertEquals(4.0, datos.getCell(2).getNumericCellValue(), 0.001);
            Cell monto = datos.getCell(3);
            assertEquals(CellType.NUMERIC, monto.getCellType());
            assertEquals(840.00, monto.getNumericCellValue(), 0.001);
            assertTrue(monto.getCellStyle().getDataFormatString().contains("#,##0.00"),
                    "el monto debe tener formato #,##0.00");
        }
    }

    @Test
    @DisplayName("listas vacias dejan solo la cabecera y el periodo va primero")
    void listasVaciasDejanSoloLaCabeceraYElPeriodoVaPrimero() throws IOException {
        byte[] bytes = ReportesExcel.generar(DESDE, HASTA, kpi(), List.of(), List.of(), List.of());
        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            for (int i = 1; i <= 3; i++) {
                Sheet hoja = libro.getSheetAt(i);
                assertEquals(2, hoja.getLastRowNum(),
                        "solo deben quedar periodo, blanco y cabecera en " + hoja.getSheetName());
                comprobarPeriodo(hoja);
            }
            comprobarPeriodo(libro.getSheetAt(0));
        }
    }
}
