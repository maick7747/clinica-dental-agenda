import os
from PIL import Image, ImageDraw, ImageFont

BASE = os.path.dirname(os.path.abspath(__file__))
APP = os.path.join(BASE, "app")
CAP = os.path.normpath(os.path.join(BASE, "..", "..", "..", "..", "prototipos_html", "_capturas"))
PRE = os.path.normpath(os.path.join(BASE, "..", "..", "capturas_app"))

F_TITULO = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 34)
F_SUB = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 24)
F_TAG = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 22)

AZUL = (31, 58, 95)
GRIS = (238, 242, 247)
BLANCO = (255, 255, 255)


def cargar(ruta, ancho):
    img = Image.open(ruta).convert("RGB")
    alto = int(img.height * ancho / img.width)
    return img.resize((ancho, alto), Image.LANCZOS)


def panel(img, titulo, subtitulo="", tag="", ancho=900, tag_color=(31, 58, 95)):
    barra = 66 if subtitulo else 38
    lienzo = Image.new("RGB", (ancho, img.height + barra + 8), BLANCO)
    d = ImageDraw.Draw(lienzo)
    d.rectangle([0, 0, ancho, barra], fill=AZUL)
    if subtitulo:
        d.text((14, 4), titulo, fill="white", font=F_TITULO)
        d.text((14, 38), subtitulo, fill=(210, 222, 238), font=F_SUB)
    else:
        d.text((14, 6), titulo, fill="white", font=F_SUB)
    if tag:
        tw = d.textlength(tag, font=F_TAG)
        d.rectangle([ancho - tw - 28, 8, ancho - 10, barra - 6], fill=tag_color)
        d.text((ancho - tw - 19, 10), tag, fill="white", font=F_TAG)
    lienzo.paste(img, (0, barra + 6))
    return lienzo


def grid(celdas, cols, gap=22, fondo=GRIS):
    filas = [celdas[i:i + cols] for i in range(0, len(celdas), cols)]
    alturas = [max(c.height for c in fila) for fila in filas]
    ancho = max(sum(c.width for c in fila) + gap * (len(fila) - 1) for fila in filas)
    total_h = sum(alturas) + gap * (len(filas) - 1)
    salida = Image.new("RGB", (ancho, total_h), fondo)
    y = 0
    for fila, alto in zip(filas, alturas):
        x = 0
        for c in fila:
            salida.paste(c, (x, y))
            x += c.width + gap
        y += alto + gap
    return salida


def app(nombre):
    return os.path.join(APP, nombre + ".png")


def cap(carpeta, nombre):
    return os.path.join(CAP, carpeta, nombre + ".png")


def pre(nombre):
    return os.path.join(PRE, nombre + ".png")


# 1. Pantallas principales
ancho = 880
celdas = [
    panel(cargar(app("M2_panel"), ancho), "M2", "Panel de control", "APP"),
    panel(cargar(app("M3_recepcion"), ancho), "M3", "Recepción y asistencia", "APP"),
    panel(cargar(app("M4_pacientes"), ancho), "M4", "Pacientes y tutor", "APP"),
    panel(cargar(app("M5_agenda"), ancho), "M5", "Agenda y cupos", "APP"),
    panel(cargar(app("M6_ficha"), ancho), "M6", "Ficha clínica y odontograma", "APP"),
    panel(cargar(app("M7_caja"), ancho), "M7", "Caja, cobro y saldo", "APP"),
]
grid(celdas, 2).save(os.path.join(BASE, "fig_ui_principal.png"))

# 2. Pantallas clínicas y de gestión
celdas = [
    panel(cargar(app("M6_ficha_diag"), ancho), "M6", "Diagnóstico CIE-10 y plan", "APP"),
    panel(cargar(app("M10_presupuesto"), ancho), "M10", "Presupuesto y aceptación", "APP"),
    panel(cargar(app("M11_ejecucion"), ancho), "M11", "Ejecución por sesiones", "APP"),
    panel(cargar(app("M8_reportes"), ancho), "M8", "Reportes y exportación", "APP"),
]
grid(celdas, 2).save(os.path.join(BASE, "fig_ui_clinico.png"))

# 3. Configuración y seguridad
ancho = 1320
celdas = [
    panel(cargar(pre("M9.1_usuarios"), ancho), "M9.1", "Usuarios y roles", "APP", ancho=1320),
    panel(cargar(pre("M9.2_M9.3_configuracion"), ancho), "M9.2 / M9.3", "Tarifario, CIE-10 y datos", "APP", ancho=1320),
    panel(cargar(pre("M9.3_datos_clinica"), ancho), "M9.3", "Datos de la clínica", "APP", ancho=1320),
]
grid(celdas, 1).save(os.path.join(BASE, "fig_ui_config.png"))

# 4-6. Antes y después
def par(antes, despues, titulo):
    a = panel(cargar(antes, 860), "ANTES", titulo, "", tag_color=(150, 40, 40))
    d = panel(cargar(despues, 860), "DESPUÉS", titulo, "", tag_color=(20, 110, 90))
    return grid([a, d], 2)


pares1 = [
    par(cap("antes", "M3"), cap("despues", "M3"), "M3 · tolerancia y motivo"),
    par(cap("antes", "M4"), cap("despues", "M4"), "M4 · anulación con motivo"),
]
grid(pares1, 1).save(os.path.join(BASE, "fig_ui_antes_despues_1.png"))

pares2 = [
    par(cap("antes", "M5"), cap("despues", "M5"), "M5 · duración por tipo"),
    par(cap("antes", "M6"), cap("despues", "M6"), "M6 · hallazgo enmendable"),
]
grid(pares2, 1).save(os.path.join(BASE, "fig_ui_antes_despues_2.png"))

pares3 = [
    par(cap("antes", "M7"), cap("despues", "M7"), "M7 · borrador y correlativo"),
    par(cap("antes", "M7.1"), cap("despues", "M7.1"), "M7.1 · tolerancia de arqueo"),
    par(cap("antes", "M9.2.1"), cap("despues", "M9.2.1"), "M9.2.1 · IGV y vigencia"),
]
grid(pares3, 1).save(os.path.join(BASE, "fig_ui_antes_despues_3.png"))

# 7. Módulos nuevos
celdas = [
    panel(cargar(app("M10_presupuesto"), ancho), "M10", "Presupuesto y aceptación", "APP"),
    panel(cargar(app("M11_ejecucion"), ancho), "M11", "Ejecución y laboratorio", "APP"),
    panel(cargar(cap("despues", "M12"), ancho), "M12", "Espera y recordatorios", "PROTOTIPO"),
    panel(cargar(cap("despues", "M13"), ancho), "M13", "Laboratorio y lote", "PROTOTIPO"),
]
grid(celdas, 2).save(os.path.join(BASE, "fig_ui_nuevos.png"))

# 8. Validación en vivo
celdas = [
    panel(cargar(pre("V3_login_validacion"), 880), "V3", "Login: campo y mensaje", "CAPTURA"),
    panel(cargar(pre("V4_caja_validacion"), 880), "V4", "Caja: línea, cobro y abono", "CAPTURA"),
    panel(cargar(pre("V5_presupuesto_validacion"), 880), "V5", "Presupuesto: pieza FDI", "CAPTURA"),
    panel(cargar(pre("V6_ficha_plan_validacion"), 880), "V6", "Ficha: diagnóstico y plan", "CAPTURA"),
]
grid(celdas, 2).save(os.path.join(BASE, "fig_ui_validacion.png"))

print("OK figuras UI")
