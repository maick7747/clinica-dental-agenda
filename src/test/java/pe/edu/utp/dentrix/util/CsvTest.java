package pe.edu.utp.dentrix.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvTest {

    @Test
    @DisplayName("un texto simple se deja igual")
    void textoSimpleSinCambios() {
        assertEquals("Perez", Csv.campo("Perez"));
    }

    @Test
    @DisplayName("un nulo se convierte en celda vacia")
    void nuloEsCeldaVacia() {
        assertEquals("", Csv.campo(null));
    }

    @Test
    @DisplayName("el punto y coma obliga a encomillar")
    void puntoYComaSeEncomilla() {
        assertEquals("\"Gomez; Ana\"", Csv.campo("Gomez; Ana"));
    }

    @Test
    @DisplayName("las comillas se duplican dentro del campo encomillado")
    void comillasSeDuplican() {
        assertEquals("\"dijo \"\"hola\"\"\"", Csv.campo("dijo \"hola\""));
    }

    @Test
    @DisplayName("el salto de linea obliga a encomillar")
    void saltoDeLineaSeEncomilla() {
        assertEquals("\"linea1\nlinea2\"", Csv.campo("linea1\nlinea2"));
    }

    @Test
    @DisplayName("fila une los campos con punto y coma y los escapa")
    void filaUneConPuntoYComaYEscapa() {
        assertEquals("Ana;Perez", Csv.fila(java.util.List.of("Ana", "Perez")));
        assertEquals("\"Gomez; Ana\";12", Csv.fila(java.util.List.of("Gomez; Ana", "12")));
    }

    @Test
    @DisplayName("campos respeta las comillas al partir la linea")
    void camposRespetaLasComillas() {
        assertEquals(java.util.List.of("Ana", "Gomez; Ana", "12"), Csv.campos("Ana;\"Gomez; Ana\";12"));
        assertEquals(java.util.List.of("dijo \"hola\"", "7"), Csv.campos("\"dijo \"\"hola\"\"\";7"));
    }

    @Test
    @DisplayName("un campo vacio conserva el hueco")
    void campoVacioConservaElHueco() {
        assertEquals(java.util.List.of("a", "", "c"), Csv.campos("a;;c"));
        assertEquals(3, Csv.campos(";;").size());
        assertEquals("", Csv.campos(";;").get(1));
    }
}
