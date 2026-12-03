# Evidencias del APF3 — versión 2 del informe

Esta carpeta y el archivo `Informe_APF3_Dentrix_v2.docx` documentan la corrección del
informe con evidencia verificable. **El DOCX original (`Informe_APF3_Dentrix.docx`) no se
modificó**: su hash se conserva y el respaldo previo está en
`_respaldo/Informe_APF3_Dentrix_20261026_antes_v2.docx`.

## Qué contiene la v2

- **84 páginas, 51 figuras y 30 tablas** (29 numeradas + la tabla de aprobaciones).
- **Anexo I. Evidencias de construcción**, después del Anexo H:
  - **I.1 Interfaz gráfica:** tabla 26 (17 módulos → captura → prueba → estado) y figuras
    32–39 (app M2–M11, configuración M9, antes/después M3–M9.2.1, M10–M13 y V3–V6).
  - **I.2 Librerías y código:** tabla 27 (librería → clase/método → línea → prueba →
    seguridad) y figuras 40–45 (`pom.xml`, Guava, POI, Commons, Logback y DAO).
  - **I.3 TDD y Git:** tabla 28 (10 ciclos ROJO/VERDE con hash y fecha) y figuras 46–49
    (código ROJO/VERDE, `git log --graph`, PR #1 y salida de `mvn -B clean test`).
  - **I.4 Base, Excel y trazabilidad:** figuras 50–51 y tabla 29 (RF-01…RF-18 → módulo →
    prueba → commit).
- Párrafos de enlace en §12, §13, §15 y Anexo F; Anexo G actualizado con las referencias
  a I.1–I.4.

## De dónde salió cada evidencia

| Evidencia | Archivo / comando |
|---|---|
| Capturas de la app | `evidencias/app/M2…M11.png` (generadas con `CapturasAppTest`) |
| Pantallas M9.1–M9.3 | `docs/capturas_app/M9*.png` |
| Antes/después y M10–M13 | `prototipos_html/_capturas/antes|despues/` |
| Código y librerías | `evidencias/fig_codigo_*.png`, `fig_tdd_rojo_verde.png` |
| Git y PR | `evidencias/git/` + `fig_git_log.png`, `fig_git_pr.png` |
| Suite | `evidencias/mvn_test.txt` + `fig_mvn_test.png` |
| Base de datos | `evidencias/bd_conteos.txt` + `fig_bd.png` |
| Excel | `docs/ejemplos/reporte_demo.xlsx` + `fig_excel_demo.png` |

## Reproducir

1. Las capturas de la app se regeneran con:
   `mvn -B test -Dtest=CapturasAppTest -Dcapturas.dir=docs/informe/evidencias/app`
   (requiere `config.properties` y la base `dentrix`).
2. Las figuras de código/Git se regeneran con `py -3 docs/informe/evidencias/generar_codigo.py`.
3. La base y el Excel, con `generar_bd.py` y `generar_excel.py`.
4. El Anexo I se insertó con `py -3 docs/informe/insertar_evidencias_v2.py` sobre una
   copia limpia del DOCX original. **No volver a ejecutarlo sobre la v2 final**: duplicaría
   el anexo. Después de editar, actualizar campos/TOC con
   `py -3 docs/informe/actualizar_pdf_v2.py`.

## Regla de oro

No ejecutar `docs/generar_informe_apf3.py` sobre la v2 sin sincronizar antes las ediciones
manuales del DOCX (§11.1 con PM y tabla de aprobaciones, TOC, Anexo H y este Anexo I).
