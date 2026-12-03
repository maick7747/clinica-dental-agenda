import os
import subprocess
from PIL import Image, ImageDraw, ImageFont
from pygments import highlight
from pygments.lexers import JavaLexer, XmlLexer, BashLexer
from pygments.formatters import ImageFormatter

BASE = os.path.dirname(os.path.abspath(__file__))
PROG = os.path.normpath(os.path.join(BASE, "..", "..", ".."))
F_TITULO = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 30)
F_SUB = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 22)
F_MONO = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 15)
F_MONO_B = ImageFont.truetype("C:/Windows/Fonts/consolab.ttf", 15)
AZUL = (31, 58, 95)
BLANCO = (255, 255, 255)
GRIS = (238, 242, 247)


def leer(ruta, desde=None, hasta=None):
    try:
        with open(ruta, encoding="utf-8") as f:
            lineas = f.read().splitlines()
    except UnicodeDecodeError:
        with open(ruta, encoding="cp1252", errors="replace") as f:
            lineas = f.read().splitlines()
    if desde is None:
        return "\n".join(lineas)
    return "\n".join(lineas[desde - 1:hasta])


def git_show(commit, ruta, desde=None, hasta=None):
    r = subprocess.run(["git", "show", f"{commit}:{ruta}"], cwd=PROG,
                       capture_output=True, text=True, encoding="utf-8")
    lineas = r.stdout.splitlines()
    if desde is None:
        return "\n".join(lineas)
    return "\n".join(lineas[desde - 1:hasta])


def code_panel(texto, lenguaje, desde, titulo, subtitulo="", ancho=None, font_size=12):
    lexer = {"java": JavaLexer(), "xml": XmlLexer(), "bash": BashLexer()}[lenguaje]
    fmt = ImageFormatter(line_numbers=True, line_number_start=desde,
                         font_name="Consolas", font_size=font_size,
                         line_pad=2, image_pad=14, style="monokai",
                         line_number_bg="#1e1e1e", line_number_fg="#8a8a8a",
                         line_number_separator=True)
    data = highlight(texto, lexer, fmt)
    tmp = os.path.join(BASE, "_tmp_code.png")
    with open(tmp, "wb") as f:
        f.write(data)
    img = Image.open(tmp).convert("RGB")
    os.remove(tmp)
    barra = 62
    ancho = max(img.width, int(F_SUB.getlength(titulo)) + 30,
                int(F_SUB.getlength(subtitulo)) + 30 if subtitulo else 0)
    lienzo = Image.new("RGB", (ancho, img.height + barra), BLANCO)
    d = ImageDraw.Draw(lienzo)
    d.rectangle([0, 0, ancho, barra], fill=AZUL)
    d.text((12, 6), titulo, fill="white", font=F_SUB)
    if subtitulo:
        d.text((12, 34), subtitulo, fill=(205, 218, 235), font=F_SUB)
    lienzo.paste(img, (0, barra))
    if ancho:
        alto = int(lienzo.height * ancho / lienzo.width)
        lienzo = lienzo.resize((ancho, alto), Image.LANCZOS)
    return lienzo


def apilar(paneles, gap=16):
    ancho = max(p.width for p in paneles)
    alto = sum(p.height for p in paneles) + gap * (len(paneles) - 1)
    out = Image.new("RGB", (ancho, alto), GRIS)
    y = 0
    for p in paneles:
        out.paste(p, (0, y))
        y += p.height + gap
    return out


def unir(paneles, gap=22):
    alto = max(p.height for p in paneles)
    ancho = sum(p.width for p in paneles) + gap * (len(paneles) - 1)
    out = Image.new("RGB", (ancho, alto), GRIS)
    x = 0
    for p in paneles:
        out.paste(p, (x, 0))
        x += p.width + gap
    return out


def terminal(texto, titulo, subtitulo="", font_size=14, ancho=1700, max_lineas=None):
    lineas = texto.splitlines()
    if max_lineas:
        lineas = lineas[:max_lineas]
    f = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", font_size)
    fb = ImageFont.truetype("C:/Windows/Fonts/consolab.ttf", font_size)
    alto_linea = font_size + 8
    barra = 62
    ancho_texto = max((f.getlength(l) for l in lineas), default=800)
    ancho = max(int(ancho_texto) + 40, 900) if ancho is None else max(ancho, int(ancho_texto) + 40)
    alto = barra + len(lineas) * alto_linea + 24
    img = Image.new("RGB", (ancho, alto), (18, 22, 28))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, ancho, barra], fill=AZUL)
    d.text((14, 6), titulo, fill="white", font=F_SUB)
    if subtitulo:
        d.text((14, 34), subtitulo, fill=(205, 218, 235), font=F_SUB)
    y = barra + 10
    for linea in lineas:
        color = (220, 224, 232)
        fnt = f
        if "(ROJO)" in linea:
            color = (255, 120, 120)
            fnt = fb
        elif "(VERDE)" in linea:
            color = (120, 230, 150)
            fnt = fb
        elif "BUILD SUCCESS" in linea or "Tests run: 113" in linea:
            color = (120, 230, 150)
            fnt = fb
        elif linea.startswith("*"):
            color = (240, 200, 90)
        d.text((16, y), linea[:240], fill=color, font=fnt)
        y += alto_linea
    return img


# 1. pom.xml
pom = code_panel(leer(os.path.join(PROG, "pom.xml"), 31, 61), "xml", 31,
                 "pom.xml", "Guava, Commons Lang3, POI y Logback", font_size=18)
pom.save(os.path.join(BASE, "fig_codigo_pom.png"))

# 2. Guava: produccion (dos extractos) + prueba
csv_a = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\Csv.java"), 20, 24),
                   "java", 20, "Csv.java · 20-24", "Splitter de Guava", font_size=13)
csv_b = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\Csv.java"), 58, 67),
                   "java", 58, "Csv.java · 58-67", "Joiner de Guava", font_size=13)
csv_prod = apilar([csv_a, csv_b])
csv_test = code_panel(leer(os.path.join(PROG, r"src\test\java\pe\edu\utp\dentrix\util\CsvTest.java"), 40, 58),
                      "java", 40, "CsvTest.java · 40-58", "Pruebas de fila, comillas y huecos", font_size=13)
unir([csv_prod, csv_test]).save(os.path.join(BASE, "fig_codigo_guava.png"))

# 3. POI
poi = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\ReportesExcel.java"), 61, 83),
                 "java", 61, "ReportesExcel.java · 61-83", "XSSFWorkbook y las cuatro hojas", font_size=15)
poi.save(os.path.join(BASE, "fig_codigo_poi.png"))

# 4. Commons
val_a = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\Validaciones.java"), 34, 50),
                   "java", 34, "Validaciones.java · 34-50", "StringUtils de Commons Lang3", font_size=13)
val_b = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\Validaciones.java"), 60, 67),
                   "java", 60, "Validaciones.java · 60-67", "Telefono con trimToEmpty", font_size=13)
val = apilar([val_a, val_b])
csvc = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\util\Csv.java"), 38, 46),
                  "java", 38, "Csv.java · 38-46", "Escapado con containsAny/replace", font_size=13)
unir([val, csvc]).save(os.path.join(BASE, "fig_codigo_commons.png"))

# 5. Logback
logcfg = code_panel(leer(os.path.join(PROG, r"src\main\resources\logback.xml"), 14, 35), "xml", 14,
                    "logback.xml · 14-35", "Rotacion por tamano y fecha", font_size=13)
logtail = terminal(leer(os.path.join(BASE, "git", "logback_tail.txt")), "logs/dentrix.log",
                   "Salida real de la aplicacion", font_size=12, max_lineas=14)
logcfg.save(os.path.join(BASE, "fig_codigo_logback.png"))

# 6. DAO
dao_a = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\dao\PacienteDAO.java"), 9, 23),
                   "java", 9, "PacienteDAO.java · 9-23", "Contrato DAO", font_size=13)
dao_b = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\dao\PacienteDAO.java"), 35, 51),
                   "java", 35, "PacienteDAO.java · 35-51", "Operaciones del agregado", font_size=13)
dao_i = apilar([dao_a, dao_b])
dao_e = code_panel(leer(os.path.join(PROG, r"src\main\java\pe\edu\utp\dentrix\dao\impl\PacienteDAOImpl.java"), 94, 109),
                   "java", 94, "PacienteDAOImpl.java · 94-109", "PreparedStatement y try-with-resources", font_size=13)
unir([dao_i, dao_e]).save(os.path.join(BASE, "fig_codigo_dao.png"))

# 7. TDD ROJO / VERDE
rojo = code_panel(git_show("4611404", "src/test/java/pe/edu/utp/dentrix/util/CsvTest.java", 10, 37),
                  "java", 10, "4611404 · ROJO", "CsvTest antes de la implementacion", font_size=16)
verde = code_panel(git_show("7798a7a", "src/main/java/pe/edu/utp/dentrix/util/Csv.java", 12, 20),
                   "java", 12, "7798a7a · VERDE", "Implementacion minima", font_size=16)
unir([rojo, verde]).save(os.path.join(BASE, "fig_tdd_rojo_verde.png"))

# 8. git log graph (solo APF3)
log = leer(os.path.join(BASE, "git", "git_log_graph.txt"))
lineas = log.splitlines()
# primeras 33 lineas = rama/apf3
log_apf3 = "\n".join(lineas[:33])
terminal(log_apf3, "git log --graph --decorate rama/apf3",
         "33 commits del APF3 con ciclos ROJO/VERDE visibles", font_size=13).save(
    os.path.join(BASE, "fig_git_log.png"))

# 9. Ficha del PR
import json
with open(os.path.join(BASE, "git", "pr1.json"), encoding="utf-8") as f:
    pr = json.load(f)
with open(os.path.join(BASE, "git", "gh_user.json"), encoding="utf-8") as f:
    user = json.load(f)

def ficha_pr():
    ancho, alto = 1700, 700
    img = Image.new("RGB", (ancho, alto), BLANCO)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, ancho, 90], fill=AZUL)
    d.text((24, 16), "GitHub · Pull request #1", fill="white", font=F_TITULO)
    d.text((24, 52), "Datos consultados con gh api el 2026-10-26", fill=(205, 218, 235), font=F_SUB)
    y = 120
    lineas = [
        ("Repositorio", "maick7747/clinica-dental-agenda  (privado)"),
        ("Titulo", pr["title"]),
        ("Estado", pr["state"] + "   ·   base: dev   ←   head: rama/apf3"),
        ("Autor", f'{user["login"]} ({user["name"]})   ·   creado: {pr["createdAt"][:10]}'),
        ("Cambios", f'{pr["changedFiles"]} archivos   ·   +{pr["additions"]} / -{pr["deletions"]}'),
        ("Commits", "33 commits (rama/apf3 sobre dev)"),
        ("Etiqueta", "apf3-base → e4b4586   ·   rama/apf3 → 57ddd0b"),
        ("Cuenta", "41 commits de maick <fbmaick@gmail.com>"),
        ("URL", pr["url"]),
    ]
    for et, valor in lineas:
        d.text((30, y), et, fill=(90, 100, 115), font=F_SUB)
        d.text((230, y), valor, fill=(20, 30, 45), font=F_SUB)
        y += 52
    d.rectangle([24, 620, ancho - 24, 622], fill=(210, 218, 228))
    d.text((30, 640), "Evidencia de control de versiones: repositorio privado, rama de trabajo, PR y etiqueta de base.",
           fill=(70, 80, 95), font=F_SUB)
    return img

ficha_pr().save(os.path.join(BASE, "fig_git_pr.png"))

# 10. mvn test
resumen = [
    "[INFO] Running pe.edu.utp.dentrix.util.ReportesExcelTest",
    "[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- ReportesExcelTest",
    "[WARNING] Tests run: 113, Failures: 0, Errors: 0, Skipped: 2",
    "[INFO] BUILD SUCCESS",
]
terminal("\n".join(resumen), "mvn -B clean test",
         "Lineas seleccionadas de la salida real (2026-10-26)", font_size=24, ancho=1000).save(
    os.path.join(BASE, "fig_mvn_test.png"))

# 11. BD
lineas_bd = leer(os.path.join(BASE, "bd_conteos.txt")).splitlines()
resumen_bd = lineas_bd[:5]
for l in lineas_bd:
    if l.startswith("Hashtags") or ("$2a$" in l):
        resumen_bd.append(l.replace("Hashtags", "Hashes"))
for l in lineas_bd:
    if l.startswith("Auditoria"):
        resumen_bd.append("")
        resumen_bd.append(l)
        idx = lineas_bd.index(l)
        resumen_bd.extend(lineas_bd[idx + 1:idx + 4])
        break
terminal("\n".join(resumen_bd), "PostgreSQL 18 · esquema dentrix",
         "Conteos reales, hashes BCrypt y auditoria", font_size=24, ancho=1400).save(
    os.path.join(BASE, "fig_bd.png"))

print("OK figuras de codigo/git")
