# -*- coding: utf-8 -*-
"""Genera el informe APF3 (version grande) a partir de los markdown de docs/informe.

Uso:
    py -3 docs/generar_informe_apf3.py

Salida:
    docs/informe/Informe_APF3_Dentrix.docx  (y una copia en la raiz del proyecto)
"""
import os
import re
import shutil

from docx import Document
from docx.enum.section import WD_ORIENT, WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

BASE = os.path.dirname(os.path.abspath(__file__))
RAIZ = os.path.dirname(BASE)
PROYECTO = os.path.dirname(RAIZ)
INFORME = os.path.join(BASE, "informe")
DIAGRAMAS = os.path.join(BASE, "diagramas")
CAPTURAS = os.path.join(BASE, "capturas_app")
PROTOTIPOS = os.path.join(PROYECTO, "prototipos_html", "_capturas")
IMAGENES = os.path.join(PROYECTO, "imagenes")
SALIDA = os.path.join(INFORME, "Informe_APF3_Dentrix.docx")

AZUL = "1F3864"
AZUL_CLARO = "DCE6F2"
GRIS_BORDE = "B4C0CF"
GRIS_TEXTO = "595959"

FIGURAS = {
    "casos_uso": ("diagramas", "01_casos_uso.png"),
    "casos_uso_recepcion": ("diagramas", "01b_casos_uso_recepcion.png"),
    "paquetes": ("diagramas", "02_paquetes.png"),
    "componentes": ("diagramas", "03_componentes.png"),
    "clases": ("diagramas", "04_clases_dominio.png"),
    "secuencia_cobro": ("diagramas", "05_secuencia_cobro.png"),
    "estados": ("diagramas", "06_estados_comprobante.png"),
    "despliegue": ("diagramas", "07_despliegue.png"),
    "actividad_cobro": ("diagramas", "08_actividad_cobro.png"),
    "der_core": ("diagramas", "09_der_core.png"),
    "der_clinico": ("diagramas", "10_der_clinico.png"),
    "der_cobranza": ("diagramas", "11_der_cobranza.png"),
    "lean_canvas": ("imagenes", "LeanCanvas_Dentrix.png"),
    "bpmn": ("imagenes", "BPMN_Proceso_Dentrix.png"),
    "gantt": ("imagenes", "Project_imgen.png"),
    "app_m2": ("capturas", "M2_panel_control.png"),
    "app_m3": ("capturas", "M3_sala_espera.png"),
    "app_m8": ("capturas", "M8_reportes.png"),
    "app_m9_1": ("capturas", "M9.1_usuarios.png"),
    "app_m9_cfg": ("capturas", "M9.2_M9.3_configuracion.png"),
    "app_m9_datos": ("capturas", "M9.3_datos_clinica.png"),
    "javadoc_index": ("capturas", "F1_javadoc_index.png"),
    "javadoc_clase": ("capturas", "F1_javadoc_clase.png"),
    "validacion_v3": ("capturas", "V3_pacientes_validacion.png"),
    "validacion_v4": ("capturas", "V4_caja_validacion.png"),
    "validacion_v5": ("capturas", "V5_agenda_validacion.png"),
    "validacion_v6": ("capturas", "V6_ficha_plan_validacion.png"),
    "antes_m3": ("prototipos", ("antes", "M3.png")),
    "antes_m4": ("prototipos", ("antes", "M4.png")),
    "antes_m5": ("prototipos", ("antes", "M5.png")),
    "antes_m6": ("prototipos", ("antes", "M6.png")),
    "antes_m7": ("prototipos", ("antes", "M7.png")),
    "antes_m7_1": ("prototipos", ("antes", "M7.1.png")),
    "antes_m9_2_1": ("prototipos", ("antes", "M9.2.1.png")),
    "despues_m3": ("prototipos", ("despues", "M3.png")),
    "despues_m4": ("prototipos", ("despues", "M4.png")),
    "despues_m5": ("prototipos", ("despues", "M5.png")),
    "despues_m6": ("prototipos", ("despues", "M6.png")),
    "despues_m7": ("prototipos", ("despues", "M7.png")),
    "despues_m7_1": ("prototipos", ("despues", "M7.1.png")),
    "despues_m9_2_1": ("prototipos", ("despues", "M9.2.1.png")),
    "nueva_m10": ("prototipos", ("despues", "M10.png")),
    "nueva_m11": ("prototipos", ("despues", "M11.png")),
    "nueva_m12": ("prototipos", ("despues", "M12.png")),
    "nueva_m13": ("prototipos", ("despues", "M13.png")),
    "boceto_login": ("bocetos", "01_login.png"),
    "boceto_panel": ("bocetos", "02_panel.png"),
    "boceto_recepcion": ("bocetos", "03_recepcion.png"),
    "boceto_pacientes": ("bocetos", "04_pacientes.png"),
    "boceto_agenda": ("bocetos", "05_agenda.png"),
    "boceto_odontograma": ("bocetos", "06_odontograma.png"),
    "boceto_caja": ("bocetos", "07_caja.png"),
    "boceto_reportes": ("bocetos", "08_reportes.png"),
}

SECCIONES = ("secciones_1_6.md", "secciones_7_12.md", "secciones_13_15.md")
TOTAL_TABLAS = [0]
TOTAL_FIGURAS = [0]
SECCION_ACTUAL = [None]


# ---------------------------------------------------------------- utilidades XML
def sombrear(celda, color):
    tc_pr = celda._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), color)
    tc_pr.append(shd)


def bordes_tabla(tabla, color=GRIS_BORDE):
    tbl_pr = tabla._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for borde in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement("w:" + borde)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "4")
        el.set(qn("w:color"), color)
        borders.append(el)
    tbl_pr.append(borders)


def repetir_cabecera(fila):
    tr_pr = fila._tr.get_or_add_trPr()
    cab = OxmlElement("w:tblHeader")
    cab.set(qn("w:val"), "true")
    tr_pr.append(cab)


def no_partir_fila(fila):
    tr_pr = fila._tr.get_or_add_trPr()
    el = OxmlElement("w:cantSplit")
    tr_pr.append(el)


def campo(parrafo, instruccion, texto=""):
    run = parrafo.add_run()
    ini = OxmlElement("w:fldChar")
    ini.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = instruccion
    sep = OxmlElement("w:fldChar")
    sep.set(qn("w:fldCharType"), "separate")
    t = OxmlElement("w:t")
    t.text = texto
    fin = OxmlElement("w:fldChar")
    fin.set(qn("w:fldCharType"), "end")
    for el in (ini, instr, sep, t, fin):
        run._r.append(el)


def borde_inferior(parrafo, color=GRIS_BORDE):
    p_pr = parrafo._p.get_or_add_pPr()
    pbdr = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "4")
    bottom.set(qn("w:color"), color)
    pbdr.append(bottom)
    p_pr.append(pbdr)


# ---------------------------------------------------------------- estilos
def configurar_estilos(doc):
    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(12)
    normal.font.color.rgb = RGBColor(0x1A, 0x1A, 0x1A)
    pf = normal.paragraph_format
    pf.line_spacing = 1.5
    pf.space_after = Pt(6)
    pf.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    pf.widow_control = True

    for nivel, tamano in ((1, 15), (2, 13), (3, 12)):
        estilo = doc.styles["Heading %d" % nivel]
        estilo.font.name = "Times New Roman"
        estilo.font.size = Pt(tamano)
        estilo.font.bold = True
        estilo.font.color.rgb = RGBColor(0x1F, 0x38, 0x64)
        estilo.paragraph_format.keep_with_next = True
        estilo.paragraph_format.space_before = Pt(14 if nivel == 1 else 10)
        estilo.paragraph_format.space_after = Pt(8 if nivel == 1 else 4)
        estilo.paragraph_format.line_spacing = 1.15


def configurar_seccion(seccion, horizontal=False):
    if horizontal:
        seccion.orientation = WD_ORIENT.LANDSCAPE
        seccion.page_width = Cm(27.94)
        seccion.page_height = Cm(21.59)
        seccion.left_margin = seccion.right_margin = Cm(2.5)
        seccion.top_margin = seccion.bottom_margin = Cm(2.2)
    else:
        seccion.orientation = WD_ORIENT.PORTRAIT
        seccion.page_width = Cm(21.59)
        seccion.page_height = Cm(27.94)
        seccion.left_margin = seccion.right_margin = Cm(3.0)
        seccion.top_margin = seccion.bottom_margin = Cm(2.5)


def encabezado_y_pie(seccion):
    cabecera = seccion.header
    cabecera.is_linked_to_previous = False
    ancho = seccion.page_width.cm - seccion.left_margin.cm - seccion.right_margin.cm
    p = cabecera.paragraphs[0]
    p.text = ""
    p.paragraph_format.tab_stops.add_tab_stop(Cm(ancho), WD_TAB_ALIGNMENT.RIGHT)
    r = p.add_run("Curso Integrador I: Sistemas Software (27503)")
    r.font.name = "Times New Roman"
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor(0x59, 0x59, 0x59)
    r = p.add_run("\tAPF3 — Dentrix")
    r.font.name = "Times New Roman"
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor(0x59, 0x59, 0x59)
    borde_inferior(p)

    pie = seccion.footer
    pie.is_linked_to_previous = False
    p = pie.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Página ")
    r.font.name = "Times New Roman"
    r.font.size = Pt(9)
    campo(p, "PAGE", "1")
    r = p.add_run(" de ")
    r.font.name = "Times New Roman"
    r.font.size = Pt(9)
    campo(p, "NUMPAGES", "1")


def nueva_seccion(doc, horizontal):
    seccion = doc.add_section(WD_SECTION.NEW_PAGE)
    configurar_seccion(seccion, horizontal)
    seccion.different_first_page_header_footer = False
    seccion.header.is_linked_to_previous = True
    seccion.footer.is_linked_to_previous = True


# ---------------------------------------------------------------- bloques
def texto_negritas(parrafo, texto, tamano=None, color=None, italica=False):
    partes = texto.split("**")
    for i, parte in enumerate(partes):
        if not parte:
            continue
        run = parrafo.add_run(parte)
        run.bold = i % 2 == 1
        run.italic = italica
        run.font.name = "Times New Roman"
        if tamano:
            run.font.size = Pt(tamano)
        if color:
            run.font.color.rgb = RGBColor.from_string(color)


def limpiar(texto):
    texto = texto.replace("\ufeff", "").replace("`", "")
    texto = texto.replace("<br>", " ").replace("<br/>", " ").replace("<br />", " ")
    texto = re.sub(r"\s+", " ", texto).strip()
    return texto


def titulo(doc, texto, nivel, salto=True):
    p = doc.add_heading(texto, level=nivel)
    if salto:
        p.paragraph_format.page_break_before = True
    for run in p.runs:
        run.font.name = "Times New Roman"
    SECCION_ACTUAL[0] = texto
    return p


def parrafo(doc, texto, estilo=None):
    p = doc.add_paragraph(style=estilo)
    texto_negritas(p, limpiar(texto))
    return p


def vineta(doc, texto):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.left_indent = Cm(0.75)
    p.paragraph_format.first_line_indent = Cm(-0.4)
    p.paragraph_format.line_spacing = 1.15
    p.paragraph_format.space_after = Pt(3)
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    texto_negritas(p, limpiar(texto))


def tabla(doc, filas, titulo_tabla=None):
    if not filas:
        return
    TOTAL_TABLAS[0] += 1
    numero = TOTAL_TABLAS[0]
    cap = doc.add_paragraph()
    cap.paragraph_format.keep_with_next = True
    cap.paragraph_format.space_before = Pt(8)
    cap.paragraph_format.space_after = Pt(4)
    r = cap.add_run("Tabla %d. " % numero)
    r.bold = True
    r.font.name = "Times New Roman"
    r.font.size = Pt(10)
    if titulo_tabla:
        r = cap.add_run(limpiar(titulo_tabla))
        r.italic = True
        r.font.name = "Times New Roman"
        r.font.size = Pt(10)

    columnas = max(len(f) for f in filas)
    tabla_doc = doc.add_table(rows=len(filas), cols=columnas)
    tabla_doc.style = "Table Grid"
    tabla_doc.alignment = WD_TABLE_ALIGNMENT.CENTER
    tabla_doc.autofit = True
    bordes_tabla(tabla_doc)
    tamano = 9 if columnas <= 4 else (8.5 if columnas == 5 else 8)

    for i, fila in enumerate(filas):
        fila_doc = tabla_doc.rows[i]
        no_partir_fila(fila_doc)
        for j in range(columnas):
            celda = fila_doc.cells[j]
            texto = limpiar(fila[j]) if j < len(fila) else ""
            celda.text = ""
            p = celda.paragraphs[0]
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_after = Pt(0)
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            texto_negritas(p, texto, tamano=tamano)
            if i == 0:
                sombrear(celda, AZUL)
                for run in p.runs:
                    run.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)
                    run.bold = True
            elif i % 2 == 0:
                sombrear(celda, "F2F5FA")
    repetir_cabecera(tabla_doc.rows[0])

    cabecera = [limpiar(c).lower() for c in filas[0]]
    if columnas == 2:
        anchos = [0.34, 0.66]
    elif columnas == 3:
        anchos = [0.22, 0.39, 0.39]
    elif columnas == 4 and any(("descripci" in c or "especifica" in c) for c in cabecera):
        pos = [i for i, c in enumerate(cabecera) if ("descripci" in c or "especifica" in c)][0]
        anchos = [0.11, 0.21, 0.44, 0.24] if pos == 2 else [0.11, 0.24, 0.17, 0.48]
    elif columnas == 4:
        anchos = [0.12, 0.30, 0.29, 0.29]
    elif columnas == 5 and any(("descripci" in c or "especifica" in c) for c in cabecera):
        anchos = [0.09, 0.21, 0.42, 0.10, 0.18]
    elif columnas == 5 and any("commit" in c for c in cabecera):
        anchos = [0.10, 0.30, 0.13, 0.13, 0.34]
    elif columnas == 5:
        anchos = [0.11, 0.25, 0.25, 0.15, 0.24]
    else:
        anchos = [1.0 / columnas] * columnas
    ancho_total = Cm(15.5 if not es_horizontal() else 22.5)
    for j, proporcion in enumerate(anchos):
        for fila_doc in tabla_doc.rows:
            fila_doc.cells[j].width = Cm(ancho_total.cm * proporcion)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def es_horizontal():
    return doc_actual[0].sections[-1].orientation == WD_ORIENT.LANDSCAPE


def ruta_figura(clave):
    tipo, valor = FIGURAS[clave]
    if tipo == "diagramas":
        return os.path.join(DIAGRAMAS, valor)
    if tipo == "capturas":
        return os.path.join(CAPTURAS, valor)
    if tipo == "bocetos":
        return os.path.join(INFORME, "bocetos", valor)
    if tipo == "imagenes":
        return os.path.join(IMAGENES, valor)
    return os.path.join(PROTOTIPOS, valor[0], valor[1])


def figura(doc, clave, leyenda):
    TOTAL_FIGURAS[0] += 1
    numero = TOTAL_FIGURAS[0]
    ruta = ruta_figura(clave)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.keep_with_next = True
    if not os.path.isfile(ruta):
        r = p.add_run("[Falta la figura: %s]" % clave)
        r.bold = True
        r.font.color.rgb = RGBColor(0xC0, 0x00, 0x00)
    else:
        with Image.open(ruta) as imagen:
            ancho_px, alto_px = imagen.size
        horizontal = es_horizontal()
        ancho_max = 22.8 if horizontal else 15.4
        alto_max = 15.5 if horizontal else 19.5
        ancho = ancho_max
        alto = ancho * alto_px / ancho_px
        if alto > alto_max:
            alto = alto_max
            ancho = alto * ancho_px / alto_px
        p.add_run().add_picture(ruta, width=Cm(ancho))

    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap.paragraph_format.space_after = Pt(12)
    r = cap.add_run("Figura %d. " % numero)
    r.bold = True
    r.font.name = "Times New Roman"
    r.font.size = Pt(9.5)
    r = cap.add_run(limpiar(leyenda))
    r.italic = True
    r.font.name = "Times New Roman"
    r.font.size = Pt(9.5)


def tabla_markdown(doc, lineas, titulo_tabla):
    filas = []
    for linea in lineas:
        celdas = [c.strip() for c in linea.strip().strip("|").split("|")]
        if all(re.fullmatch(r":?-{2,}:?", c) for c in celdas if c):
            continue
        filas.append(celdas)
    if filas:
        tabla(doc, filas, titulo_tabla)


# ---------------------------------------------------------------- portada e indice
def portada(doc):
    def linea(texto, tamano, negrita=False, espacio=0, color=None, mayusculas=False):
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(espacio)
        p.paragraph_format.line_spacing = 1.0
        r = p.add_run(texto.upper() if mayusculas else texto)
        r.bold = negrita
        r.font.name = "Times New Roman"
        r.font.size = Pt(tamano)
        if color:
            r.font.color.rgb = RGBColor.from_string(color)

    for _ in range(3):
        doc.add_paragraph()
    linea("Año de la Esperanza y el Fortalecimiento de la Democracia", 10, True, 24)
    linea("UNIVERSIDAD TECNOLÓGICA DEL PERÚ", 14, True, 2, AZUL)
    linea("Escuela Profesional de Ingeniería de Sistemas e Informática", 11.5, False, 30)
    linea("ASIGNATURA", 9, True, 2, GRIS_TEXTO)
    linea("Integrador I: Sistemas - Software (27503)", 12, True, 30)
    linea("PROYECTO", 9, True, 2, GRIS_TEXTO)
    linea("Sistema de Gestión de Atención Odontológica", 17, True, 0, AZUL)
    linea("para el Centro Odontológico Dentrix", 17, True, 28, AZUL)
    linea("AVANCE DE PROYECTO FINAL 3", 13, True, 34)
    linea("AUTOR", 9, True, 2, GRIS_TEXTO)
    linea("VICENTE GUADALUPE, Maick Fernando", 13, True, 0)
    linea("Código U24232526", 10.5, False, 26)
    linea("DOCENTE", 9, True, 2, GRIS_TEXTO)
    linea("Ing. TASA CANTANZARO, María Elena", 11.5, False, 40)
    linea("Perú — 2026", 11, True, 0)


def indice(doc):
    p = doc.add_paragraph()
    p.paragraph_format.page_break_before = True
    p.paragraph_format.space_after = Pt(12)
    r = p.add_run("Índice")
    r.bold = True
    r.font.name = "Times New Roman"
    r.font.size = Pt(15)
    r.font.color.rgb = RGBColor.from_string(AZUL)

    p = doc.add_paragraph()
    campo(p, 'TOC \\o "1-3" \\h \\z \\u',
          "El índice se actualiza al abrir el documento (Word lo solicita).")
    p.paragraph_format.space_after = Pt(12)


def resumen(doc):
    titulo(doc, "Resumen ejecutivo", 1, salto=True)
    parrafo(doc, "El Centro Odontológico Dentrix atiende con fichas de papel, una agenda dispersa y un "
                 "cobro que depende de cálculos manuales. El proyecto reemplaza esa operación por un "
                 "sistema de escritorio en JavaFX 25 y PostgreSQL 18 que cubre los seis procesos del "
                 "negocio: pacientes y agenda (P1), atención clínica (P2), plan, presupuesto y "
                 "consentimiento (P3), ejecución y laboratorio (P4), cobro y comprobante (P5) y cierre "
                 "de caja (P6).")
    parrafo(doc, "La solución se apoya en una arquitectura por capas con MVC, DAO y principios SOLID, "
                 "se construyó con ciclos TDD visibles en el historial de Git y usa las cuatro librerías "
                 "de apoyo con un propósito verificable: Apache POI para el libro Excel de reportes "
                 "(M8), Google Guava para el tratamiento de CSV, Apache Commons Lang3 en las reglas de "
                 "validación y Logback para el registro rotativo de la aplicación.")
    parrafo(doc, "El estado del producto al cierre de este avance es: 39 tablas, 14 vistas y 72 "
                 "disparadores en la base de datos; 36 modelos, 21 interfaces DAO con 22 "
                 "implementaciones, 14 servicios y 13 controladores; 12 pantallas base y 4 nuevas; y "
                 "113 pruebas automatizadas, de las cuales 2 se omiten de forma intencional porque "
                 "generan capturas. La documentación técnica se publica con Javadoc y el informe se "
                 "acompaña de diagramas UML 2.5.")
    tabla(doc, [
        ["Indicador", "Valor"],
        ["Tablas / vistas / disparadores", "39 / 14 / 72"],
        ["Modelos de dominio", "36"],
        ["Interfaces DAO / implementaciones", "21 / 22"],
        ["Servicios / controladores", "14 / 13"],
        ["Pantallas (base + nuevas)", "12 + 4"],
        ["Pruebas automatizadas", "113 (2 omitidas)"],
        ["Librerías con uso real", "POI, Guava, Commons Lang3 y Logback"],
        ["Historial Git del APF3", "Rama rama/apf3, tag apf3-base, PR #1"],
    ], "Cifras clave del avance")


# ---------------------------------------------------------------- procesamiento
def procesar_markdown(doc, ruta):
    lineas = open(ruta, encoding="utf-8-sig").read().replace("\ufeff", "").splitlines()
    pendiente_tabla = None
    i = 0
    primera_seccion = False
    recien_vertical = False
    while i < len(lineas):
        linea = lineas[i].rstrip()
        limpia = linea.strip()
        if not limpia:
            i += 1
            continue
        if limpia.startswith("[[TABLA:"):
            pendiente_tabla = limpia[len("[[TABLA:"):].rstrip("]").strip()
            i += 1
            continue
        if limpia.startswith("[[FIGURA:"):
            contenido = limpia[len("[[FIGURA:"):].rstrip("]")
            clave, _, leyenda = contenido.partition("|")
            figura(doc, clave.strip(), leyenda.strip() or clave.strip())
            i += 1
            continue
        if limpia == "[[HORIZONTAL]]":
            nueva_seccion(doc, True)
            i += 1
            continue
        if limpia == "[[VERTICAL]]":
            nueva_seccion(doc, False)
            recien_vertical = True
            i += 1
            continue
        if limpia.startswith("|"):
            bloque = []
            while i < len(lineas) and lineas[i].strip().startswith("|"):
                bloque.append(lineas[i])
                i += 1
            tabla_markdown(doc, bloque, pendiente_tabla)
            pendiente_tabla = None
            continue
        if limpia.startswith("# "):
            titulo(doc, limpia[2:].strip(), 1, salto=not recien_vertical)
            recien_vertical = False
            primera_seccion = False
            i += 1
            continue
        if limpia.startswith("## "):
            titulo(doc, limpia[3:].strip(), 2, salto=False)
            i += 1
            continue
        if limpia.startswith("### "):
            titulo(doc, limpia[4:].strip(), 3, salto=False)
            i += 1
            continue
        if limpia.startswith("- "):
            vineta(doc, limpia[2:])
            i += 1
            continue
        if limpia.lower().startswith("nota."):
            p = doc.add_paragraph()
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(8)
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            r = p.add_run(limpiar(limpia))
            r.italic = True
            r.font.size = Pt(9)
            r.font.name = "Times New Roman"
            i += 1
            continue
        parrafo(doc, limpia)
        i += 1


# ---------------------------------------------------------------- referencias y anexos
def referencias(doc):
    titulo(doc, "Referencias", 1)
    entradas = [
        "Apache Software Foundation. (2025). Apache POI: Java API for Microsoft documents. https://poi.apache.org",
        "Bass, L., Clements, P. y Kazman, R. (2022). Software architecture in practice (4.ª ed.). Addison-Wesley.",
        "Google. (2025). Guava: Google core libraries for Java. https://github.com/google/guava/wiki",
        "IEEE. (1998). IEEE Std 830-1998: Recommended practice for software requirements specifications. IEEE.",
        "Ministerio de Salud del Perú. (2011). Norma Técnica de Salud NTS N.° 139-MINSA/DGSP-V.01, gestión de la historia clínica. MINSA.",
        "OpenJFX. (2025). JavaFX 25 documentation. https://openjfx.io",
        "Perú. (2011). Ley N.° 29733, Ley de protección de datos personales. Diario Oficial El Peruano.",
        "Project Management Institute. (2021). La guía de los fundamentos para la dirección de proyectos (PMBOK Guide, 7.ª ed.). PMI.",
        "QOS.ch. (2025). Logback manual. https://logback.qos.ch/manual",
        "Superintendencia Nacional de Aduanas y de Administración Tributaria. (2024). Comprobantes de pago electrónicos. SUNAT.",
    ]
    for entrada in entradas:
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(1.25)
        p.paragraph_format.first_line_indent = Cm(-1.25)
        p.paragraph_format.line_spacing = 1.15
        p.paragraph_format.space_after = Pt(8)
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        r = p.add_run(entrada)
        r.font.name = "Times New Roman"
        r.font.size = Pt(11)


def anexos(doc):
    titulo(doc, "Anexos", 1)

    titulo(doc, "Anexo A. Diagramas de casos de uso", 2, salto=False)
    parrafo(doc, "Los casos de uso se separaron por grupo de actores para mantener legible la "
                 "trazabilidad con la matriz de roles de M9.1. El primero cubre la gestión clínica "
                 "(Administrador y Odontólogo); el segundo, la recepción, la caja y la firma del "
                 "paciente.")
    figura(doc, "casos_uso", "Casos de uso de la gestión clínica (UML 2.5)")
    figura(doc, "casos_uso_recepcion", "Casos de uso de recepción, caja y agenda (UML 2.5)")

    titulo(doc, "Anexo B. Diagrama de despliegue", 2, salto=False)
    parrafo(doc, "La aplicación se ejecuta como una aplicación de escritorio JavaFX sobre la JVM 25; "
                 "la base de datos PostgreSQL 18 reside en un servidor distinto y se accede por JDBC. "
                 "El archivo de configuración y los respaldos no se versionan.")
    figura(doc, "despliegue", "Despliegue de la aplicación y de la base de datos (UML 2.5)")

    titulo(doc, "Anexo C. Pruebas automatizadas", 2, salto=False)
    parrafo(doc, "La suite se ejecuta con Maven y JUnit 5. Las dos pruebas omitidas no validan "
                 "reglas: generan las capturas de pantalla del informe, por lo que solo corren cuando "
                 "se solicita su directorio de salida.")
    tabla(doc, [
        ["Paquete", "Clases", "Pruebas", "Qué cubre"],
        ["config", "2", "6", "Contexto de la aplicación y conteo de tablas, vistas, disparadores y modelos"],
        ["service", "14", "52", "Reglas de negocio con base real: agenda, caja, ficha, presupuesto, ejecución, laboratorio y reportes"],
        ["ui", "16", "21", "Carga real de los FXML, validación en vivo y capturas (2 omitidas)"],
        ["util", "4", "34", "Validaciones, CSV, Excel y hash de contraseñas"],
        ["Total", "36", "113", "2 omitidas de forma intencional"],
    ], "Distribución de las pruebas por paquete")
    parrafo(doc, "El comando de verificación es **mvn -B clean test** y el informe HTML de cada clase "
                 "queda en **target/surefire-reports/**.")

    titulo(doc, "Anexo D. Documentación Javadoc", 2, salto=False)
    parrafo(doc, "El sitio se genera con **mvn -B clean javadoc:javadoc** y se publica en "
                 "**docs/javadoc/apidocs/index.html**. Documenta 25 clases y los métodos públicos de "
                 "las capas de servicio, DAO, utilidades e interfaz, con la descripción de cada paquete.")
    figura(doc, "javadoc_index", "Índice del sitio Javadoc con los paquetes del proyecto")
    figura(doc, "javadoc_clase", "Javadoc de una clase de servicio")

    titulo(doc, "Anexo E. Excel de reportes (M8)", 2, salto=False)
    parrafo(doc, "El botón **Exportar Excel** genera un libro con cuatro hojas mediante Apache POI. El "
                 "archivo de ejemplo **docs/ejemplos/reporte_demo.xlsx** se generó desde la base real "
                 "y se releyó con POI para comprobar sus valores.")
    tabla(doc, [
        ["Hoja", "Contenido", "Filas del ejemplo"],
        ["INDICADORES", "Periodo, recaudado, efectivo, Yape, Plin, tarjeta, citas, atendidas, faltas y no-show", "9"],
        ["PRODUCTIVIDAD", "Odontólogo, atendidas, faltas y recaudado (montos numéricos #,##0.00)", "2"],
        ["SALDOS", "Historia clínica, paciente, saldo y documentos", "2"],
        ["RANKING", "Código, tratamiento, unidades y monto facturado", "5"],
    ], "Estructura del libro Excel de M8")
    parrafo(doc, "Todas las hojas llevan el periodo en la primera fila, cabecera con relleno, panel "
                 "congelado en la fila 3, autofiltro y ningún cálculo por fórmula.")

    titulo(doc, "Anexo F. Evidencias de control de versiones", 2, salto=False)
    parrafo(doc, "El repositorio es privado y el trabajo es individual. La rama **rama/apf3** parte "
                 "del tag **apf3-base** (commit e4b4586) y se integra a **dev** mediante el PR #1.")
    tabla(doc, [
        ["Commit", "Tipo", "Contenido"],
        ["9877bf0", "F1", "Logging con Logback en arranque y pool"],
        ["4611404 → 7798a7a", "ROJO / VERDE", "Csv.campo con Commons Lang3"],
        ["1fbf5c8 → f6b2d8e", "ROJO / VERDE", "18 reglas de validación"],
        ["c0add7d → bfe4982", "ROJO / VERDE", "CampoValidado y Formulario"],
        ["84b728b → 37202cc", "ROJO / VERDE", "Validación en login y pacientes"],
        ["4907905 → e2085bf", "ROJO / VERDE", "Validación en usuarios y caja"],
        ["e9bbb48 → cbd2019", "ROJO / VERDE", "Validación en agenda, presupuesto y configuración"],
        ["99123a0 → 7e4e692", "ROJO / VERDE", "Validación en la ficha clínica"],
        ["a34682c", "F1", "Javadoc: plugin, package-info y clases principales"],
        ["68b920a → 41a0871", "ROJO / VERDE", "Excel de reportes con Apache POI"],
        ["a99bfed → 264a28c", "ROJO / VERDE", "Csv.fila y Csv.campos con Guava"],
        ["ed72154 → 67b767f", "ROJO / VERDE", "Botones de exportación CSV y Excel en M8"],
        ["3109aae", "Docs", "Javadoc de ReportesExcel y Csv; sitio regenerado"],
        ["9d9c5f1", "Docs", "Excel de ejemplo y captura de M8"],
    ], "Historial representativo del APF3")

    titulo(doc, "Anexo G. Checklist de la rúbrica", 2, salto=False)
    tabla(doc, [
        ["Criterio", "Peso", "Evidencia en este informe"],
        ["Diseño de la solución", "3", "MVC, DAO, SOLID, TDD y seguridad en §14–§15; arquitectura y diagramas UML 2.5"],
        ["Uso de recursos Java", "2", "POI (M8), Guava (CSV), Commons Lang3 (validación) y Logback (logback.xml), con pruebas"],
        ["Control de versiones", "3", "Rama, tag, PR #1 y ciclos ROJO/VERDE en el Anexo F"],
        ["Interfaz gráfica", "6", "12 pantallas base + 4 nuevas, validación en vivo; §12 y capturas"],
        ["Construcción del producto", "4", "39 tablas, 113 pruebas, Javadoc, Excel de ejemplo e informe"],
        ["Sustentación oral", "2", "Demo de M8 y recorrido P1–P6 preparados para la exposición"],
    ], "Cobertura de los criterios de la rúbrica")

    titulo(doc, "Anexo H. Diseños dibujados a mano", 2, salto=False)
    parrafo(doc, "Antes de construir las pantallas se dibujaron a mano los bocetos de los ocho "
                 "módulos base. Se conservan como evidencia del análisis y del prototipado: fijan "
                 "la jerarquía visual, los campos y las acciones principales de cada pantalla.")
    for clave, leyenda in (
            ("boceto_login", "Boceto a mano del inicio de sesión"),
            ("boceto_panel", "Boceto a mano del panel de control"),
            ("boceto_recepcion", "Boceto a mano de recepción y control de asistencia"),
            ("boceto_pacientes", "Boceto a mano del padrón de pacientes"),
            ("boceto_agenda", "Boceto a mano de la agenda"),
            ("boceto_odontograma", "Boceto a mano de la ficha clínica y el odontograma"),
            ("boceto_caja", "Boceto a mano de caja y facturación"),
            ("boceto_reportes", "Boceto a mano de reportes")):
        figura(doc, clave, leyenda)


# ---------------------------------------------------------------- principal
doc_actual = [None]


def main():
    global doc_actual
    doc = Document()
    doc_actual[0] = doc
    configurar_seccion(doc.sections[0], False)
    doc.sections[0].different_first_page_header_footer = True
    configurar_estilos(doc)

    portada(doc)
    indice(doc)
    resumen(doc)

    for nombre in SECCIONES:
        procesar_markdown(doc, os.path.join(INFORME, nombre))

    referencias(doc)
    anexos(doc)

    # encabezado y pie en todas las secciones (las nuevas heredan)
    for seccion in doc.sections:
        encabezado_y_pie(seccion)
    ajustar_campos(doc)
    doc.save(SALIDA)

    copia = os.path.join(PROYECTO, "Informe_APF3_Dentrix.docx")
    shutil.copyfile(SALIDA, copia)
    print("OK ->", SALIDA)
    print("OK ->", copia)
    print("Tablas:", TOTAL_TABLAS[0], "| Figuras:", TOTAL_FIGURAS[0])


def ajustar_campos(doc):
    ajustes = doc.settings.element
    actualizar = OxmlElement("w:updateFields")
    actualizar.set(qn("w:val"), "true")
    ajustes.append(actualizar)


if __name__ == "__main__":
    main()
