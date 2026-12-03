# -*- coding: utf-8 -*-
"""Genera el diagrama de despliegue de Dentrix en formato draw.io y su PNG.

Uso (desde Programa/):
    py -3 docs/gen_despliegue_drawio.py

Salidas en docs/diagramas/:
    07_despliegue.drawio   fuente editable para draw.io / diagrams.net
    07_despliegue.png      render de la MISMA geometria (para el informe)

El PNG se dibuja con PIL usando las coordenadas exactas del .drawio, para que
el informe y el archivo editable no se contradigan. Si se edita el .drawio a
mano, hay que exportar el PNG desde draw.io (Archivo > Exportar como > PNG);
este script queda como generador de la version base.

Contenido: red local > puesto de trabajo (device) > JVM (executionEnvironment)
> artefacto JAR > componente Dentrix con los 13 modulos M1-M13 agrupados por rol,
mas el servidor de base de datos con PostgreSQL 18 (DBMS).
"""
import os
from xml.sax.saxutils import escape

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "diagramas")
DRAWIO = os.path.join(OUT, "07_despliegue.drawio")
PREVIEW = os.path.join(OUT, "07_despliegue.png")

CANVAS_W, CANVAS_H = 1370, 925

# ---------------------------------------------------------------- estilos
S = {
    "lan": "swimlane;html=1;startSize=40;rounded=0;collapsible=0;fillColor=#e6edf4;"
           "swimlaneFillColor=#f4f7fa;strokeColor=#8ea3b8;fontColor=#33475b;fontSize=12;",
    "device": "shape=cube;whiteSpace=wrap;html=1;boundedLbl=1;backgroundOutline=1;"
              "darkOpacity=0.05;darkOpacity2=0.1;size=9;fillColor=#ffffff;strokeColor=#2f4358;"
              "fontColor=#1f2d3a;fontSize=11;verticalAlign=top;spacingTop=4;",
    "jvm": "shape=cube;whiteSpace=wrap;html=1;boundedLbl=1;backgroundOutline=1;"
           "darkOpacity=0.05;darkOpacity2=0.1;size=8;fillColor=#f8fafc;strokeColor=#5b7c99;"
           "fontColor=#1f2d3a;fontSize=11;verticalAlign=top;spacingTop=2;",
    "comp": "shape=component;whiteSpace=wrap;html=1;align=center;verticalAlign=top;"
            "spacingTop=7;fillColor=#ffffff;strokeColor=#3f6b8f;fontColor=#1f2d3a;fontSize=11;",
    "group": "swimlane;html=1;startSize=22;rounded=0;collapsible=0;fillColor=#f2f5f9;"
             "swimlaneFillColor=#fdfefe;strokeColor=#9db0c2;fontColor=#42586e;fontSize=10;",
    "module": "shape=component;html=1;whiteSpace=wrap;align=center;verticalAlign=middle;"
              "spacingLeft=0;spacingRight=4;fontSize=10;fillColor=#ffffff;"
              "strokeColor=#5b7c99;fontColor=#1f2d3a;",
    "artifact": "shape=note;html=1;whiteSpace=wrap;size=12;align=center;verticalAlign=middle;"
                "fontSize=10;fillColor=#ffffff;strokeColor=#5b7c99;fontColor=#1f2d3a;",
    "dbms": "shape=cube;whiteSpace=wrap;html=1;boundedLbl=1;backgroundOutline=1;"
            "darkOpacity=0.05;darkOpacity2=0.1;size=8;fillColor=#fffdf8;strokeColor=#a8763e;"
            "fontColor=#5c3d1a;fontSize=11;verticalAlign=top;spacingTop=2;",
    "legend": "rounded=0;html=1;align=left;verticalAlign=top;spacingLeft=10;spacingTop=8;"
              "whiteSpace=wrap;fillColor=#fbfcfd;strokeColor=#8ea3b8;fontSize=10;fontColor=#33475b;",
    "edge_tcp": "edgeStyle=orthogonalEdgeStyle;rounded=0;html=1;endArrow=open;endFill=0;"
                "strokeColor=#2f4358;strokeWidth=1.5;fontSize=10;labelBackgroundColor=#ffffff;"
                "fontColor=#1f2d3a;",
    "edge_manifest": "edgeStyle=orthogonalEdgeStyle;rounded=0;html=1;dashed=1;endArrow=open;"
                     "endFill=0;strokeColor=#5b7c99;fontSize=10;labelBackgroundColor=#ffffff;"
                     "fontColor=#1f2d3a;",
}

# ---------------------------------------------------------------- celdas
V = []   # vertices: (id, value, style, parent, x, y, w, h)
E = []   # aristas


def node(cid, value, style, parent, x, y, w, h):
    V.append(dict(id=cid, value=value, style=style, parent=parent,
                  x=x, y=y, w=w, h=h))


def link(cid, value, style, parent, source, target):
    E.append(dict(id=cid, value=value, style=style, parent=parent,
                  source=source, target=target))


# --- zona de red
node("lan", "«network»<br><b>Red local de la clínica</b><br>"
            "<span style='font-size:10px'>zona interna · sin exposición a Internet</span>",
     S["lan"], "1", 20, 20, 1330, 735)

# --- puesto de trabajo
node("pc", "«device»<br><b>Puesto de trabajo · 1..3 · Windows 11 Pro</b>",
     S["device"], "lan", 30, 55, 700, 656)

node("jvm", "«executionEnvironment» &nbsp;<b>JVM 25 · OpenJFX 25</b>",
     S["jvm"], "pc", 25, 52, 650, 522)

node("jar", "«artifact»<br><b>dentrix-desktop.jar</b>",
     S["artifact"], "jvm", 20, 42, 250, 40)

node("comp", "«component» &nbsp;<b>Dentrix · 13 módulos (M1–M13)</b>",
     S["comp"], "jvm", 20, 116, 610, 390)

node("gA", "Comunes a todo puesto", S["group"], "comp", 16, 38, 281, 108)
node("gB", "Recepción y caja", S["group"], "comp", 16, 160, 281, 222)
node("gC", "Odontología", S["group"], "comp", 313, 38, 281, 184)
node("gD", "Administración", S["group"], "comp", 313, 236, 281, 108)

MODULES = [
    ("m1", "gA", "M1 · Inicio de sesión"),
    ("m2", "gA", "M2 · Consola principal"),
    ("m3", "gB", "M3 · Recepción y asistencia"),
    ("m4", "gB", "M4 · Pacientes"),
    ("m5", "gB", "M5 · Agenda y citas"),
    ("m7", "gB", "M7 · Caja y facturación"),
    ("m12", "gB", "M12 · Lista de espera"),
    ("m6", "gC", "M6 · Ficha clínica"),
    ("m10", "gC", "M10 · Presupuesto y consentimiento"),
    ("m11", "gC", "M11 · Ejecución de sesión"),
    ("m13", "gC", "M13 · Laboratorio y lote"),
    ("m8", "gD", "M8 · Reportes"),
    ("m9", "gD", "M9 · Configuración y tarifario"),
]
cnt = {}
for mid, gid, txt in MODULES:
    n = cnt.get(gid, 0)
    node(mid, txt, S["module"], gid, 8, 28 + n * 38, 265, 34)
    cnt[gid] = n + 1

node("cfg", "«deploymentSpec»<br><b>config.properties</b><br>(cadena de conexión y credenciales)",
     S["artifact"], "pc", 25, 590, 320, 48)
node("log", "«artifact»<br><b>logs/dentrix.log</b><br>(Logback, rotativo)",
     S["artifact"], "pc", 360, 590, 320, 48)

# --- servidor
node("srv", "«device»<br><b>Servidor de base de datos · Windows Server / Linux</b>",
     S["device"], "lan", 880, 255, 430, 275)

node("pg", "«DBMS» &nbsp;<b>PostgreSQL 18</b>", S["dbms"], "srv", 20, 46, 250, 125)
node("bd", "«artifact»<br><b>base dentrix · esquema dentrix</b><br>39 tablas · 14 vistas · 72 triggers",
     S["artifact"], "pg", 15, 45, 220, 55)

node("bak", "«artifact»<br><b>backups/dentrix_*.dump</b><br>(pg_dump, formato custom)",
     S["artifact"], "srv", 20, 195, 190, 55)
node("pgcfg", "«deploymentSpec»<br><b>postgresql.conf · pg_hba.conf</b><br>(5432 solo desde la LAN)",
     S["artifact"], "srv", 220, 195, 190, 55)

# --- leyenda
node("leg", "«network» zona de red · «device» equipo físico · «executionEnvironment» plataforma de ejecución · "
            "«DBMS» gestor de base de datos · «artifact» unidad desplegada · «deploymentSpec» archivo de "
            "configuración · «manifest» el artefacto materializa el componente"
            "<br>—<br>"
            "El mismo JAR se instala en los 1..3 puestos: los 13 módulos viajan juntos y el rol (M9.1) decide "
            "cuáles abre cada usuario (Recepción sin ficha clínica, Odontología sin caja). Todos los módulos "
            "comparten una sola base <b>dentrix</b>. No hay sistemas externos integrados: SUNAT, pasarelas de "
            "pago y mensajería quedan fuera del alcance v3.",
     S["legend"], "1", 20, 775, 1330, 130)

# --- aristas
link("e_tcp", "«TCP/IP»<br>JDBC :5432",
     S["edge_tcp"] + "exitX=1;exitY=0.5;exitDx=0;exitDy=0;entryX=0;entryY=0.5;entryDx=0;entryDy=0;",
     "lan", "jvm", "pg")
link("e_man", "«manifest»",
     S["edge_manifest"] + "exitX=0.5;exitY=1;exitDx=0;exitDy=0;entryX=0.2;entryY=0;entryDx=0;entryDy=0;",
     "lan", "jar", "comp")

# ---------------------------------------------------------------- .drawio
xml = ['<mxfile host="app.diagrams.net" type="device">',
       '  <diagram id="despliegue-dentrix" name="Despliegue · Dentrix">',
       '    <mxGraphModel dx="1400" dy="900" grid="0" gridSize="10" guides="1" tooltips="1" '
       'connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="1400" '
       'pageHeight="900" math="0" shadow="0">',
       '      <root>',
       '        <mxCell id="0" />',
       '        <mxCell id="1" parent="0" />']

for c in V:
    xml.append('        <mxCell id="%s" value="%s" style="%s" vertex="1" parent="%s">'
               % (c["id"], escape(c["value"], {'"': "&quot;"}),
                  escape(c["style"], {'"': "&quot;"}), c["parent"]))
    xml.append('          <mxGeometry x="%d" y="%d" width="%d" height="%d" as="geometry" />'
               % (c["x"], c["y"], c["w"], c["h"]))
    xml.append('        </mxCell>')

for c in E:
    xml.append('        <mxCell id="%s" value="%s" style="%s" edge="1" parent="%s" source="%s" target="%s">'
               % (c["id"], escape(c["value"], {'"': "&quot;"}),
                  escape(c["style"], {'"': "&quot;"}), c["parent"], c["source"], c["target"]))
    xml.append('          <mxGeometry relative="1" as="geometry" />')
    xml.append('        </mxCell>')

xml += ['      </root>', '    </mxGraphModel>', '  </diagram>', '</mxfile>']

with open(DRAWIO, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(xml) + "\n")
print("drawio  ->", DRAWIO, os.path.getsize(DRAWIO), "bytes")

# ---------------------------------------------------------------- PNG
from PIL import Image, ImageDraw, ImageFont

F, FB = r"C:\Windows\Fonts\arial.ttf", r"C:\Windows\Fonts\arialbd.ttf"


def font(size, bold=False):
    return ImageFont.truetype(FB if bold else F, size)


KIND = {"lan": "network", "pc": "device", "srv": "device", "jvm": "jvm",
        "comp": "comp", "gA": "group", "gB": "group", "gC": "group", "gD": "group",
        "pg": "dbms", "leg": "legend"}
for _id, _g, _t in MODULES:
    KIND[_id] = "module"
for _id in ("jar", "cfg", "log", "bd", "bak", "pgcfg"):
    KIND[_id] = "artifact"

CONTAINER = {"network", "device", "jvm", "comp", "group", "dbms"}
STYLE = {
    "network": ("#f4f7fa", "#e6edf4", "#8ea3b8", 40),
    "device": ("#ffffff", "#eef2f7", "#2f4358", 40),
    "jvm": ("#f8fafc", "#e8eef5", "#5b7c99", 30),
    "comp": ("#ffffff", "#e4ebf3", "#3f6b8f", 28),
    "group": ("#fdfefe", "#f2f5f9", "#9db0c2", 22),
    "dbms": ("#fffdf8", "#fdf3e6", "#a8763e", 34),
}

img = Image.new("RGB", (CANVAS_W, CANVAS_H), "white")
d = ImageDraw.Draw(img)

by_id = {c["id"]: c for c in V}
ABS = {}
for c in V:
    px, py = ABS.get(c["parent"], (0, 0))
    ABS[c["id"]] = (px + c["x"], py + c["y"])


def rich_lines(value):
    """devuelve [(texto, negrita, tam)] de un label con <br>/<b>/<span>"""
    out = []
    for ln in value.split("<br>"):
        size = 10 if "<span" in ln else 11
        txt = ln.replace("<span style='font-size:10px'>", "").replace("</span>", "")
        txt = txt.replace("<b>", "").replace("</b>", "").replace("&nbsp;", " ").strip()
        out.append((txt, "<b>" in ln, size))
    return out


def wrap(text, fnt, maxw):
    words, lines, cur = text.split(), [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if d.textlength(t, font=fnt) <= maxw:
            cur = t
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


# 1) contenedores (los padres ya vienen antes que los hijos en V)
for c in V:
    k = KIND[c["id"]]
    if k not in CONTAINER:
        continue
    x, y = ABS[c["id"]]
    fill, band, stroke, hs = STYLE[k]
    d.rectangle([x, y, x + c["w"], y + c["h"]], fill=fill, outline=stroke, width=2)
    d.rectangle([x, y, x + c["w"], y + hs], fill=band, outline=stroke, width=2)
    lines = rich_lines(c["value"])
    tot = sum(13 for _ in lines)
    cy = y + (hs - tot) / 2 + 6
    for i, (txt, bold, size) in enumerate(lines):
        d.text((x + c["w"] / 2, cy + i * 13), txt, font=font(size, bold),
               fill="#1f2d3a", anchor="mm")

# 2) hojas: modulos y artefactos
for c in V:
    k = KIND[c["id"]]
    if k in CONTAINER or k == "legend":
        continue
    x, y = ABS[c["id"]]
    d.rectangle([x, y, x + c["w"], y + c["h"]], fill="white", outline="#5b7c99", width=1)
    if k == "module":
        d.rectangle([x - 3, y + 6, x + 4, y + 12], fill="white", outline="#5b7c99")
        d.rectangle([x - 3, y + 18, x + 4, y + 24], fill="white", outline="#5b7c99")
        d.text((x + 12, y + c["h"] / 2), c["value"], font=font(10), fill="#1f2d3a", anchor="lm")
    else:
        d.line([x + c["w"] - 12, y, x + c["w"] - 12, y + 12], fill="#5b7c99")
        d.line([x + c["w"] - 12, y + 12, x + c["w"], y + 12], fill="#5b7c99")
        lines = rich_lines(c["value"])
        tot = len(lines) * 12
        cy = y + (c["h"] - tot) / 2 + 6
        for i, (txt, bold, size) in enumerate(lines):
            d.text((x + c["w"] / 2, cy + i * 12), txt, font=font(10, bold),
                   fill="#1f2d3a", anchor="mm")

# 3) aristas
jv, pv = by_id["jvm"], by_id["pg"]
jx, jy = ABS["jvm"]
sx, sy = ABS["pg"]
y_line = jy + jv["h"] / 2
y_pg = sy + pv["h"] / 2
d.line([jx + jv["w"], y_line, sx, y_line], fill="#2f4358", width=2)
if abs(y_line - y_pg) > 1:
    d.line([sx, y_line, sx, y_pg], fill="#2f4358", width=2)
mx = (jx + jv["w"] + sx) / 2
d.rectangle([mx - 45, y_line - 28, mx + 45, y_line - 2], fill="white")
d.text((mx, y_line - 22), "«TCP/IP»", font=font(10), fill="#1f2d3a", anchor="mm")
d.text((mx, y_line - 10), "JDBC :5432", font=font(10), fill="#1f2d3a", anchor="mm")

ax, ay = ABS["jar"]
cx, cy = ABS["comp"]
d.line([ax + 125, ay + 40, ax + 125, cy], fill="#5b7c99", width=1)
d.text((ax + 131, (ay + 40 + cy) / 2), "«manifest»", font=font(10), fill="#1f2d3a", anchor="lm")

# 4) leyenda
lx, ly = ABS["leg"]
d.rectangle([lx, ly, lx + 1330, ly + 130], fill="#fbfcfd", outline="#8ea3b8", width=2)
f10 = font(10)
yy = ly + 12
for para in by_id["leg"]["value"].split("<br>"):
    if para.strip() == "—":
        d.line([lx + 10, yy + 3, lx + 1320, yy + 3], fill="#c8d3de")
        yy += 9
        continue
    clean = para.replace("<b>", "").replace("</b>", "")
    for ln in wrap(clean, f10, 1300):
        d.text((lx + 10, yy), ln, font=f10, fill="#33475b")
        yy += 13

img.save(PREVIEW)
print("png     ->", PREVIEW, os.path.getsize(PREVIEW), "bytes")
