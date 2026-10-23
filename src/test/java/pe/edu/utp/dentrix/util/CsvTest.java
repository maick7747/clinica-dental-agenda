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
}
