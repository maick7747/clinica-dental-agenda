import os
import re
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

BASE = os.path.dirname(os.path.abspath(__file__))
DOCX = os.path.join(BASE, "Informe_APF3_Dentrix_v2.docx")
EV = os.path.join(BASE, "evidencias")

doc = Document(DOCX)

# ---------------------------------------------------------------- utilidades
def sombrear(celda, color):
    tcPr = celda._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), color)
    tcPr.append(shd)


def repetir_cabecera(fila):
    trPr = fila._tr.get_or_add_trPr()
    tblHeader = OxmlElement("w:tblHeader")
    tblHeader.set(qn("w:val"), "true")
    trPr.append(tblHeader)


def no_partir(fila):
    trPr = fila._tr.get_or_add_trPr()
    cantSplit = OxmlElement("w:cantSplit")
    cantSplit.set(qn("w:val"), "true")
    trPr.append(cantSplit)


def anchos(tabla, valores):
    tabla.autofit = False
    for fila in tabla.rows:
        for i, celda in enumerate(fila.cells):
            celda.width = Cm(valores[i])
    for i, col in enumerate(tabla.columns):
        col.width = Cm(valores[i])


def texto_celda(celda, texto, size=9, bold=False, color=None):
    celda.text = ""
    p = celda.paragraphs[0]
    p.paragraph_format.space_after = Pt(1)
    p.paragraph_format.space_before = Pt(1)
    run = p.add_run(texto)
    run.font.size = Pt(size)
    run.bold = bold
    if color:
        run.font.color.rgb = color


def tabla(titulo, encabezados, filas, valores, size=9, nota=None):
    global TAB
    cap = doc.add_paragraph()
    cap.paragraph_format.keep_with_next = True
    cap.paragraph_format.space_before = Pt(10)
    cap.paragraph_format.space_after = Pt(4)
    r = cap.add_run(f"Tabla {TAB}. ")
    r.bold = True
    r.font.size = Pt(10)
    r2 = cap.add_run(titulo)
    r2.italic = True
    r2.font.size = Pt(10)

    t = doc.add_table(rows=1, cols=len(encabezados))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    hdr = t.rows[0]
    repetir_cabecera(hdr)
    no_partir(hdr)
    for i, h in enumerate(encabezados):
        texto_celda(hdr.cells[i], h, size=size, bold=True, color=RGBColor(0xFF, 0xFF, 0xFF))
        sombrear(hdr.cells[i], "1F3864")
    for fila in filas:
        row = t.add_row()
        no_partir(row)
        for i, valor in enumerate(fila):
            texto_celda(row.cells[i], str(valor), size=size)
    anchos(t, valores)
    if nota:
        p = doc.add_paragraph(nota, style="EstiloNotasTablasAPA")
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(6)
    TAB += 1
    return t


def figura(clave, leyenda, ancho=16.0):
    global FIG
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.keep_with_next = True
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(2)
    p.add_run().add_picture(os.path.join(EV, clave + ".png"), width=Cm(ancho))
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap.paragraph_format.space_after = Pt(8)
    r = cap.add_run(f"Figura {FIG}. ")
    r.bold = True
    r.font.size = Pt(9.5)
    r2 = cap.add_run(leyenda)
    r2.italic = True
    r2.font.size = Pt(9.5)
    FIG += 1


def parrafo(texto):
    p = doc.add_paragraph(texto)
    p.paragraph_format.space_after = Pt(6)
    return p


def vineta(texto):
    p = doc.add_paragraph(texto, style="List Bullet")
    return p


def insertar_antes(ancla, texto):
    for p in doc.paragraphs:
        if p.text.strip().startswith(ancla):
            nuevo = p.insert_paragraph_before(texto)
            nuevo.style = doc.styles["Normal"]
            return True
    return False


# ---------------------------------------------------------------- numeracion
FIG = 1
TAB = 1
for p in doc.paragraphs:
    m = re.match(r"Figura (\d+)\.", p.text.strip())
    if m:
        FIG = max(FIG, int(m.group(1)) + 1)
    m = re.match(r"Tabla (\d+)\.", p.text.strip())
    if m:
        TAB = max(TAB, int(m.group(1)) + 1)
print("Siguiente figura", FIG, "siguiente tabla", TAB)

# ---------------------------------------------------------------- punteros
insertar_antes("12.2 Recorrido del paciente",
               "La evidencia visual completa de los dieciséis módulos, con capturas de la aplicación "
               "y comparativas antes/después, se presenta en el Anexo I.1.")
insertar_antes("13. Modelo de base de datos",
               "Los conteos de tablas, vistas y disparadores, los hashes BCrypt y la auditoría se "
               "verifican en el Anexo I.4.")
insertar_antes("15. Seguridad en el sistema",
               "El detalle de cada librería, con su clase, método, línea de código y prueba, se presenta "
               "en el Anexo I.2; los ciclos TDD y las capturas de Git, en el Anexo I.3.")
insertar_antes("Referencias",
               "Los artefactos de verificación —suite de pruebas, base de datos y libro Excel— se reúnen "
               "en el Anexo I.4.")
insertar_antes("Anexo G. Checklist de la rúbrica",
               "La evidencia ampliada de commits, rama, etiqueta y PR se presenta en el Anexo I.3.")

# ---------------------------------------------------------------- Anexo I
doc.add_page_break()
doc.add_heading("Anexo I. Evidencias de construcción", level=1)
parrafo("Este anexo reúne la evidencia verificable del trabajo realizado: capturas de la aplicación en "
        "ejecución, extractos de código con su ubicación exacta, salida real de la suite, conteos de la "
        "base de datos e historial de Git. No reemplaza el análisis de las secciones 12 a 15; lo respalda "
        "con artefactos reproducibles. Las capturas se generaron el 26 de octubre de 2026 con la "
        "aplicación y la base de demostración; los extractos corresponden a la rama rama/apf3 "
        "(commit 57ddd0b) y las pruebas se ejecutaron con Maven y JUnit 5.")

# I.1 ---------------------------------------------------------------
doc.add_heading("I.1 Evidencia de la interfaz gráfica", level=2)
parrafo("La tabla 27 relaciona cada módulo comprometido con su captura, su prueba automatizada y el "
        "proceso que soporta. Las figuras 32 a 39 muestran la aplicación en ejecución y las correcciones "
        "de interfaz que se documentaron en la sección 12; no son maquetas: son capturas del árbol JavaFX "
        "y de los prototipos HTML que se usaron para acordar cada pantalla.")

tabla("Módulos, evidencia y estado de implementación",
      ["Código", "Módulo", "Evidencia en este informe", "Prueba o proceso", "Estado"],
      [
          ["M1", "Acceso y seguridad", "Figura 39 (validación del login)", "LoginFxmlTest, PasswordUtilTest", "Implementado"],
          ["M2", "Panel de control", "Figura 32", "DashboardFxmlTest", "Implementado"],
          ["M3", "Recepción y asistencia", "Figuras 32 y 35", "SalaEsperaFxmlTest", "Implementado"],
          ["M4", "Pacientes y tutor", "Figuras 32 y 35", "PacientesFxmlTest", "Implementado"],
          ["M5", "Agenda y cupos", "Figuras 32 y 36", "AgendaFxmlTest, AgendaFxmlCargaTest", "Implementado"],
          ["M6", "Ficha clínica", "Figuras 32, 33 y 36", "FichaClinicaFxmlTest", "Implementado"],
          ["M7", "Caja y cobro", "Figuras 32 y 37", "CajaFxmlTest", "Implementado"],
          ["M7.1", "Cierre de caja", "Figura 37 (prototipo; diálogo dentro de M7)", "CajaServiceTest", "Implementado"],
          ["M8", "Reportes", "Figura 33", "ReportesFxmlTest, ReportesExcelTest", "Implementado"],
          ["M9.1", "Usuarios y roles", "Figura 34", "UsuariosFxmlTest", "Implementado"],
          ["M9.2.1", "Tarifario con vigencia", "Figura 34", "TarifarioServiceTest, ConfiguracionFxmlTest", "Implementado"],
          ["M9.2.2", "Catálogo CIE-10", "Figura 34", "CatalogoServiceTest, ConfiguracionFxmlTest", "Implementado"],
          ["M9.3", "Datos de la clínica", "Figura 34", "ConfiguracionFxmlTest", "Implementado"],
          ["M10", "Presupuesto y aceptación", "Figuras 33 y 38", "PresupuestoFxmlTest, PresupuestoServiceTest", "Implementado"],
          ["M11", "Ejecución por sesiones", "Figuras 33 y 38", "EjecucionFxmlTest, EjecucionServiceTest", "Implementado"],
          ["M12", "Espera y recordatorios", "Figura 38 (pestañas en M5 y prototipo)", "AgendaExtraServiceTest", "Implementado dentro de M5"],
          ["M13", "Laboratorio y lote", "Figura 38 (botón en M11 y prototipo)", "LaboratorioServiceTest", "Implementado dentro de M11"],
      ],
      [1.5, 3.7, 4.7, 4.0, 2.6], size=8.5,
      nota="Nota. Elaboración propia. «Implementado dentro de Mx» indica que el módulo vive como pestaña o "
           "diálogo de otra pantalla, tal como se declara en la sección 12.")

figura("fig_ui_principal",
       "Pantallas principales de la aplicación: panel de control, recepción, pacientes, agenda, ficha clínica y caja.")
parrafo("La figura 32 cubre el recorrido diario de recepción y consultorio: el panel resume citas, sala, "
        "recaudación y saldos; recepción marca la asistencia; pacientes conserva el padrón y el tutor; "
        "agenda bloquea cruces; la ficha integra odontograma, diagnóstico y evolución; y caja separa "
        "borrador, pago e imputación.")

figura("fig_ui_clinico",
       "Pantallas de apoyo clínico y de gestión: diagnóstico CIE-10, presupuesto, ejecución y reportes.")
parrafo("La figura 33 muestra los módulos que traducen el acto clínico en dinero y seguimiento: el "
        "diagnóstico CIE-10 con la pieza FDI, el presupuesto aceptado con precio congelado, la ejecución "
        "por sesiones con control post y el reporte con exportación a Excel y CSV.")

figura("fig_ui_config", "Usuarios, tarifario, CIE-10 y datos fiscales de la clínica.", ancho=12.4)
parrafo("La figura 34 reúne la configuración sensible: la matriz RBAC de M9.1, el tarifario con vigencia "
        "y el catálogo CIE-10 de M9.2, y los datos fiscales y horarios de M9.3. El acceso a esta pantalla "
        "queda reservado al Administrador.")

figura("fig_ui_antes_despues_1",
       "Recepción y pacientes: antes y después de las correcciones de interfaz.")
figura("fig_ui_antes_despues_2",
       "Agenda y ficha clínica: antes y después de las correcciones de interfaz.")
figura("fig_ui_antes_despues_3",
       "Caja, cierre y tarifario: antes y después de las correcciones de interfaz.")
parrafo("Las figuras 35 a 37 conservan la comparación antes/después de los siete módulos corregidos: la "
        "falta con tolerancia y motivo (M3), la anulación con motivo y el tutor (M4), la duración por tipo "
        "(M5), el hallazgo enmendable (M6), el borrador sin número (M7), la tolerancia de arqueo (M7.1) y "
        "el IGV con vigencia (M9.2.1).")

figura("fig_ui_nuevos",
       "Módulos nuevos: presupuesto, ejecución, espera/recordatorios y laboratorio.")
figura("fig_ui_validacion",
       "Validación en vivo: login, caja, presupuesto y ficha clínica.")
parrafo("La figura 38 presenta los cuatro módulos que no existían en el prototipo inicial y la figura 39 "
        "la validación en vivo de las fases V3 a V6: el campo se marca al salir o al guardar, el mensaje "
        "aparece bajo el control y la regla se revalida mientras se escribe.")

# I.2 ---------------------------------------------------------------
doc.add_heading("I.2 Evidencia de librerías y código", level=2)
parrafo("Las cuatro librerías de la rúbrica se usan en código de producción, no solo en pruebas. La tabla "
        "28 indica la clase, el método y la línea exacta; las figuras 40 a 45 muestran el extracto "
        "correspondiente y la prueba que lo respalda. Las versiones se fijan en el pom.xml y no se "
        "resuelven por rango.")

tabla("Librerías: uso, evidencia y consideración de seguridad",
      ["Librería", "Versión", "Clase y método", "Línea", "Prueba", "Seguridad"],
      [
          ["Google Guava", "33.4.0-jre", "Csv.PARTIDOR y Csv.fila", "22-23, 58-66", "CsvTest (8 casos)", "Solo utilidades de texto; sin reflexión ni ejecución dinámica."],
          ["Apache POI", "5.3.0", "ReportesExcel.generar y finalizarHoja", "61-83, 196-199", "ReportesExcelTest (6)", "Libro sin fórmulas; evita inyección y cierra recursos con try-with-resources."],
          ["Commons Lang3", "3.17.0", "Validaciones y Csv.campo", "34-50, 60-67, 38-46", "ValidacionesTest (18), CsvTest", "Solo StringUtils; sin deserialización ni carga de clases."],
          ["Logback", "1.5.16", "logback.xml, DentrixApp y ConexionBD", "14-35; 23/40/57; 45/59/82/84", "Ejecución real (logs/dentrix.log)", "No registra claves; rotación de 5 MB y 7 días."],
          ["jBCrypt", "0.4", "PasswordUtil.generar y verificar", "29, 43", "PasswordUtilTest (2)", "Hash $2a$10$ con sal; nunca texto plano."],
          ["HikariCP", "6.3.3", "ConexionBD", "71-79", "ConexionBDTest", "Pool de cinco conexiones y timeout de 10 s."],
          ["Driver PostgreSQL", "42.7.4", "ConexionBD y DAO", "66-82", "Suite completa", "PreparedStatement con marcadores en todos los DAO."],
      ],
      [2.5, 1.8, 4.1, 2.4, 3.0, 2.7], size=8.5,
      nota="Nota. Elaboración propia a partir del pom.xml, de las clases citadas y de las pruebas de la suite.")

figura("fig_codigo_pom",
       "Dependencias de la rúbrica declaradas en el pom.xml, con versión fija.", ancho=9.0)
figura("fig_codigo_guava",
       "Google Guava en Csv.java (Splitter y Joiner) y su prueba CsvTest.java.")
figura("fig_codigo_poi",
       "Apache POI en ReportesExcel.java: libro, cuatro hojas, panel congelado y formatos.")
figura("fig_codigo_commons",
       "Apache Commons Lang3 en Validaciones.java y en el escapado de Csv.java.")
figura("fig_codigo_logback",
       "Logback: configuración de rotación y salida real del archivo logs/dentrix.log.", ancho=16.2)
figura("fig_codigo_dao",
       "Patrón DAO: contrato PacienteDAO y su implementación con PreparedStatement.")
parrafo("La figura 40 prueba que las versiones están fijadas; las figuras 41 a 44 muestran el uso real de "
        "Guava, POI, Commons y Logback; la figura 45 evidencia el contrato DAO y el uso de "
        "PreparedStatement con try-with-resources. Ninguna librería procesa datos del usuario sin la "
        "validación previa de la capa de interfaz y de la base.")

# I.3 ---------------------------------------------------------------
doc.add_heading("I.3 Evidencia de TDD y control de versiones", level=2)
parrafo("El repositorio acumula 41 commits entre el 6 y el 26 de octubre de 2026; 33 corresponden al "
        "APF3. La tabla 29 resume los diez ciclos TDD y la figura 47 muestra el grafo completo de la rama "
        "de trabajo. Cada ciclo tiene un commit de prueba (ROJO) y uno de implementación (VERDE), con "
        "fecha y autor verificables en GitHub.")

tabla("Ciclos TDD y evidencia en Git",
      ["Ciclo", "Prueba (ROJO)", "Implementación (VERDE)", "Fecha", "Qué demuestra"],
      [
          ["Csv.campo", "4611404", "7798a7a", "23/10 15:31", "5 casos de encomillado; suite 78 + 1."],
          ["Validaciones", "1fbf5c8", "f6b2d8e", "23/10 15:49", "18 casos de formato y presencia; suite 96 + 1."],
          ["CampoValidado y Formulario", "c0add7d", "bfe4982", "23/10 15:59", "6 casos de validación en vivo; suite 102 + 1."],
          ["Login y Pacientes (V3)", "84b728b", "37202cc", "23/10 16:06", "V3 y capturas de validación; suite 104 + 2."],
          ["Usuarios y Caja (V4)", "4907905", "e2085bf", "23/10 16:29", "V4 y capturas de validación; suite 104 + 2."],
          ["Agenda, Presupuesto y Configuración (V5)", "e9bbb48", "cbd2019", "24/10 07:51", "V5 y capturas de validación; suite 104 + 2."],
          ["Ficha clínica (V6)", "99123a0", "7e4e692", "24/10 08:35", "V6 y capturas de odontograma; suite 104 + 2."],
          ["Excel de reportes (POI)", "68b920a", "41a0871", "25/10 10:07", "6 casos de libro y hojas; suite 113."],
          ["Csv con Guava", "a99bfed", "264a28c", "25/10 10:07", "3 casos de fila y campos; suite 113."],
          ["Exportación de M8", "ed72154", "67b767f", "25/10 10:07", "Botones CSV y Excel; suite 113."],
      ],
      [3.4, 2.2, 2.4, 2.5, 5.5], size=8.5,
      nota="Nota. Elaboración propia a partir de git log y de los mensajes de commit. Las horas son locales "
           "(UTC-05:00). La suite completa al cierre es 113 pruebas, 2 omitidas.")

figura("fig_tdd_rojo_verde",
       "Ciclo ROJO/VERDE de Csv: la prueba se escribe antes de la implementación.")
figura("fig_git_log",
       "Historial de la rama rama/apf3 con los 33 commits del APF3 y los ciclos ROJO/VERDE.")
figura("fig_git_pr",
       "Ficha del PR #1: rama, base, autor, cambios, etiqueta y cuenta de GitHub.")
figura("fig_mvn_test",
       "Salida real de mvn -B clean test: 113 pruebas, 2 omitidas y BUILD SUCCESS.")
parrafo("La figura 46 muestra el ciclo ROJO/VERDE sobre el código; la figura 47, el grafo de commits con "
        "los pares de prueba e implementación; la figura 48, el PR #1 con la rama rama/apf3 y la etiqueta "
        "apf3-base; y la figura 49, la salida de Maven con 113 pruebas y BUILD SUCCESS. El PR declara 514 "
        "archivos porque el sitio Javadoc se versiona como anexo; los cambios de código son los que "
        "aparecen en la tabla 29.")
parrafo("El taller de versionamiento se aplicó con estas prácticas, verificables en el repositorio:")
vineta("Rama de trabajo rama/apf3 desde la etiqueta apf3-base (commit e4b4586), con PR #1 hacia dev.")
vineta("Mensajes convencionales (test, feat, refactor, docs, chore) y un commit por ciclo ROJO/VERDE.")
vineta("Etiqueta anotada apf3-base y rama remota sincronizada; el historial completo tiene 41 commits de maick <fbmaick@gmail.com>.")
vineta("config.properties fuera del repositorio y .gitignore para el material de estudio y los logs.")
vineta("Javadoc y README versionados para que la documentación y el código avancen juntos.")

# I.4 ---------------------------------------------------------------
doc.add_heading("I.4 Evidencia de base de datos, Excel y trazabilidad", level=2)
parrafo("La base dentrix respondió a las consultas de verificación con 39 tablas, 14 vistas y 72 "
        "disparadores; los tres usuarios de demostración guardan un hash BCrypt de 60 caracteres con "
        "prefijo $2a$10$, y la auditoría acumula 2 642 filas sobre cinco tablas con movimientos, mientras "
        "los disparadores cubren seis tablas sensibles. La figura 50 conserva la salida real.")

figura("fig_bd",
       "Conteos reales de la base dentrix, hashes BCrypt y filas de auditoría.", ancho=16.2)
figura("fig_excel_demo",
       "Libro Excel de M8 generado desde la base real: indicadores, productividad, saldos y ranking.")

parrafo("La tabla 30 cierra la trazabilidad entre cada requerimiento funcional, el módulo que lo "
        "implementa, la prueba que lo verifica y el commit que lo introduce. Es la matriz que permite "
        "comprobar que la documentación y el código están alineados.")

tabla("Trazabilidad de requerimientos funcionales",
      ["RF", "Requerimiento", "Módulo", "Prueba o evidencia", "Commit"],
      [
          ["RF-01", "Inicio de sesión", "M1", "LoginFxmlTest, PasswordUtilTest, AutenticacionServiceTest", "37202cc"],
          ["RF-02", "Registro de pacientes", "M4", "PacientesFxmlTest, PacienteServiceTest", "37202cc"],
          ["RF-03", "Ficha y odontograma", "M6", "FichaClinicaFxmlTest, FichaClinicaServiceTest", "7e4e692"],
          ["RF-04", "Gestión de citas", "M5", "AgendaFxmlTest, AgendaServiceTest, AgendaFxmlCargaTest", "cbd2019"],
          ["RF-05", "Control de tratamientos", "M7", "CajaFxmlTest, CajaServiceTest", "e2085bf"],
          ["RF-06", "Reportes de ingresos", "M8", "ReportesFxmlTest, ReporteServiceTest", "67b767f"],
          ["RF-07", "Búsqueda e historial", "M4 / M6", "PacienteServiceTest, FichaClinicaServiceTest", "ce47684"],
          ["RF-08", "Presupuesto versionado", "M10", "PresupuestoFxmlTest, PresupuestoServiceTest", "cbd2019"],
          ["RF-09", "Aceptación y consentimiento", "M10", "PresupuestoServiceTest, ConsentimientoDialog", "ce47684"],
          ["RF-10", "Ejecución de sesiones", "M11", "EjecucionFxmlTest, EjecucionServiceTest", "ce47684"],
          ["RF-11", "Laboratorio y lote", "M13", "LaboratorioServiceTest", "ce47684"],
          ["RF-12", "Tarifario con vigencia", "M9.2.1", "TarifarioServiceTest, ConfiguracionFxmlTest", "ce47684"],
          ["RF-13", "Enmienda del plan", "M10", "EnmiendaServiceTest", "ce47684"],
          ["RF-14", "Comprobante y pago", "M7", "CajaServiceTest, ComprobanteServiceTest", "e2085bf"],
          ["RF-15", "Cierre de caja", "M7.1", "CajaServiceTest", "e2085bf"],
          ["RF-16", "Espera y recordatorios", "M12", "AgendaExtraServiceTest", "cbd2019"],
          ["RF-17", "Reportes en Excel", "M8", "ReportesExcelTest, ReportesFxmlTest", "41a0871 / 67b767f"],
          ["RF-18", "Auditoría y anulación", "Transversal", "ConexionBDTest, sql/pruebas/07 y 08", "ce47684"],
      ],
      [1.3, 3.6, 2.0, 5.6, 3.5], size=8.5,
      nota="Nota. Elaboración propia. Las pruebas se ejecutan con mvn -B clean test; los casos SQL corren "
           "con ROLLBACK sobre la base real. El commit indica la integración del módulo, no el único cambio.")

parrafo("Con estos artefactos, cada criterio de la rúbrica tiene una referencia verificable: el diseño se "
        "comprueba en el código y en los ciclos TDD; las librerías, en su clase y su prueba; el control de "
        "versiones, en el grafo y el PR; la interfaz, en las capturas de los dieciséis módulos; y la "
        "construcción, en la suite, la base y el libro Excel. La evidencia no sustituye la explicación "
        "conceptual: la respalda.")

# ---------------------------------------------------------------- checklist
for t in doc.tables:
    if len(t.columns) == 3 and t.rows and t.rows[0].cells[0].text.strip() == "Criterio":
        refs = {
            "Diseño de la solución": "Anexo I.2 (DAO y MVC) e I.3 (TDD).",
            "Uso de recursos Java": "Anexo I.2 (código, pruebas y seguridad).",
            "Control de versiones": "Anexo I.3 (rama, tag, PR y ciclos ROJO/VERDE).",
            "Interfaz gráfica": "Anexo I.1 (16 módulos y validación V3–V6).",
            "Construcción del producto": "Anexo I.4 (BD, Excel y trazabilidad RF).",
            "Sustentación oral": "Anexo I.1–I.2 como apoyo para la demo.",
        }
        for fila in t.rows[1:]:
            criterio = fila.cells[0].text.strip()
            if criterio in refs:
                celda = fila.cells[2]
                p = celda.paragraphs[0]
                run = p.add_run(" " + refs[criterio])
                run.font.size = Pt(9)
        break

doc.save(DOCX)
print("OK ->", DOCX)
print("Figuras nuevas hasta", FIG - 1, "| tablas nuevas hasta", TAB - 1)
