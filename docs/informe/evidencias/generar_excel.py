import os
import win32com.client as win32
import pymupdf
from PIL import Image, ImageDraw, ImageFont

BASE = os.path.dirname(os.path.abspath(__file__))
XLSX = os.path.normpath(os.path.join(BASE, "..", "..", "ejemplos", "reporte_demo.xlsx"))
PDF = os.path.join(BASE, "excel_demo.pdf")
OUT = os.path.join(BASE, "fig_excel_demo.png")

excel = win32.DispatchEx("Excel.Application")
excel.Visible = False
excel.DisplayAlerts = False
try:
    wb = excel.Workbooks.Open(XLSX)
    for ws in wb.Worksheets:
        ws.PageSetup.Orientation = 2
        ws.PageSetup.Zoom = False
        ws.PageSetup.FitToPagesWide = 1
        ws.PageSetup.FitToPagesTall = 1
    wb.ExportAsFixedFormat(0, PDF)
    wb.Close(False)
finally:
    excel.Quit()

doc = pymupdf.open(PDF)
paginas = []
for i, page in enumerate(doc):
    pix = page.get_pixmap(dpi=190)
    img = Image.frombytes("RGB", (pix.width, pix.height), pix.samples)
    paginas.append(img)
doc.close()

# Recortar cada hoja a su contenido (fondo blanco) y normalizar ancho
def recortar(img):
    gris = img.convert("L")
    mascara = gris.point(lambda p: 255 if p < 245 else 0)
    caja = mascara.getbbox()
    if not caja:
        return img
    margen = 30
    x0, y0, x1, y1 = caja
    x0 = max(0, x0 - margen); y0 = max(0, y0 - margen)
    x1 = min(img.width, x1 + margen); y1 = min(img.height, y1 + margen)
    return img.crop((x0, y0, x1, y1))

ancho = 1400
normalizadas = []
for img in paginas[:4]:
    img = recortar(img)
    alto = int(img.height * ancho / img.width)
    normalizadas.append(img.resize((ancho, alto), Image.LANCZOS))

etiquetas = ["INDICADORES", "PRODUCTIVIDAD", "SALDOS", "RANKING"]
font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 30)
barra = 48
celdas = []
for img, et in zip(normalizadas, etiquetas):
    lienzo = Image.new("RGB", (ancho, img.height + barra), "white")
    d = ImageDraw.Draw(lienzo)
    d.rectangle([0, 0, ancho, barra], fill=(31, 58, 95))
    d.text((16, 8), et, fill="white", font=font)
    lienzo.paste(img, (0, barra))
    celdas.append(lienzo)

gap = 24
filas = [celdas[0:2], celdas[2:4]]
alto_filas = [max(c.height for c in fila) for fila in filas]
total_w = ancho * 2 + gap
total_h = sum(alto_filas) + gap
salida = Image.new("RGB", (total_w, total_h), (238, 242, 247))
y = 0
for fila, alto in zip(filas, alto_filas):
    for j, c in enumerate(fila):
        salida.paste(c, (j * (ancho + gap), y))
    y += alto + gap
salida.save(OUT)
print("OK", OUT, salida.size)
