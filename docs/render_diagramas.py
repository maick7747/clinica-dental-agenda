# -*- coding: utf-8 -*-
"""Renderiza los diagramas UML del informe APF3 con estilo Visual Paradigm.

Uso:
    py -3 docs/render_diagramas.py [nombre ...]

Cada .puml de docs/diagramas se envia al servidor publico de PlantUML con el
bloque de estilo compartido (no se repite en los fuentes). Los PNG quedan al
lado del .puml. Requiere internet; valida la sintaxis antes de descargar.
"""
import importlib.util
import os
import shutil
import subprocess
import sys
import tempfile

BASE = os.path.dirname(os.path.abspath(__file__))
DIAGRAMAS = os.path.join(BASE, "diagramas")
RENDER_PUML = r"C:\Users\maick\.config\opencode\skills\word-edicion-estructural\render_puml.py"
JAR = r"C:\Users\maick\.m2\repository\net\sourceforge\plantuml\plantuml\1.2025.4\plantuml-1.2025.4.jar"
JAVA = r"C:\Program Files\Java\jdk-25\bin\java.exe"
DOT = r"C:\Program Files\Graphviz\bin\dot.exe"

_spec = importlib.util.spec_from_file_location("rp", RENDER_PUML)
rp = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(rp)

ESTILO = r"""skinparam style strictuml
skinparam dpi 150
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam packageStyle rectangle
skinparam classAttributeIconSize 0
skinparam legendBackgroundColor #FFFFFF
skinparam legendBorderColor #8496B0
skinparam legendFontColor #1A1A1A
skinparam roundcorner 3
skinparam ArrowColor #4C5B6B
skinparam ArrowThickness 1
skinparam classBorderColor #8496B0
skinparam classBackgroundColor #FFFFFF
skinparam classFontColor #1A1A1A
skinparam HeaderFontColor #1F3864
skinparam classAttributeFontColor #1A1A1A
skinparam classHeaderBackgroundColor #DCE6F2
skinparam classHeaderFontColor #1F3864
skinparam packageBorderColor #8496B0
skinparam packageBackgroundColor #FFFFFF
skinparam packageFontColor #1F3864
skinparam componentBorderColor #8496B0
skinparam componentBackgroundColor #FFFFFF
skinparam componentFontColor #1F3864
skinparam interfaceBorderColor #1F3864
skinparam interfaceBackgroundColor #FFFFFF
skinparam usecaseBorderColor #1F3864
skinparam usecaseBackgroundColor #F7F9FC
skinparam usecaseFontColor #1A1A1A
skinparam actorBorderColor #1F3864
skinparam actorBackgroundColor #FFFFFF
skinparam noteBackgroundColor #FFFDF5
skinparam noteBorderColor #B9A25A
skinparam rectangleBackgroundColor #FFFFFF
skinparam rectangleBorderColor #8496B0
skinparam rectangleFontColor #1F3864
skinparam nodeBorderColor #8496B0
skinparam nodeBackgroundColor #F7F9FC
skinparam artifactBorderColor #8496B0
skinparam artifactBackgroundColor #FFFFFF
skinparam sequenceLifeLineBorderColor #9EA9B8
skinparam sequenceParticipantBorderColor #1F3864
skinparam sequenceParticipantBackgroundColor #F7F9FC
skinparam sequenceParticipantFontColor #1F3864
skinparam sequenceArrowColor #4C5B6B
skinparam activityBorderColor #1F3864
skinparam activityBackgroundColor #F7F9FC
skinparam activityDiamondBorderColor #1F3864
skinparam activityDiamondBackgroundColor #FFFDF5
skinparam stateBorderColor #1F3864
skinparam stateBackgroundColor #F7F9FC
skinparam stereotypeFontColor #1F3864
hide empty members
"""


def preparar(texto):
    texto = texto.replace("\ufeff", "")
    lineas = texto.splitlines()
    if not lineas or not lineas[0].strip().lower().startswith("@startuml"):
        raise ValueError("el archivo debe empezar con @startuml")
    return lineas[0] + "\n" + ESTILO + "\n".join(lineas[1:])


def render_local(nombre, texto, salida):
    """Renderiza con el jar local (determinista, sin limite de tamano)."""
    if not (os.path.isfile(JAR) and os.path.isfile(JAVA)):
        return False, "sin jar local de PlantUML"
    trabajo = tempfile.mkdtemp(prefix="puml_")
    fuente = os.path.join(trabajo, nombre + ".puml")
    with open(fuente, "w", encoding="utf-8", newline="\n") as f:
        f.write(texto)
    entorno = dict(os.environ)
    if os.path.isfile(DOT):
        entorno["GRAPHVIZ_DOT"] = DOT
    proceso = subprocess.run(
        [JAVA, "-Djava.awt.headless=true", "-DPLANTUML_LIMIT_SIZE=8192",
         "-jar", JAR, "-tpng", fuente],
        capture_output=True, text=True, encoding="utf-8", errors="replace", env=entorno)
    png = os.path.splitext(fuente)[0] + ".png"
    if proceso.returncode == 0 and os.path.isfile(png):
        shutil.move(png, salida)
        shutil.rmtree(trabajo, ignore_errors=True)
        return True, "OK -> %s (%d bytes)" % (salida, os.path.getsize(salida))
    shutil.rmtree(trabajo, ignore_errors=True)
    detalle = (proceso.stdout or proceso.stderr or "sin salida").strip()
    return False, detalle[-300:]


def main(nombres):
    archivos = sorted(n for n in os.listdir(DIAGRAMAS) if n.endswith(".puml"))
    if nombres:
        archivos = [n for n in archivos if os.path.splitext(n)[0] in nombres]
    fallos = 0
    for archivo in archivos:
        ruta = os.path.join(DIAGRAMAS, archivo)
        original = open(ruta, encoding="utf-8-sig").read().replace("\ufeff", "")
        with open(ruta, "w", encoding="utf-8", newline="\n") as f:
            f.write(original)
        texto = preparar(original)
        salida = os.path.join(DIAGRAMAS, os.path.splitext(archivo)[0] + ".png")
        ok, mensaje = render_local(os.path.splitext(archivo)[0], texto, salida)
        if not ok:
            temporal = os.path.join(tempfile.gettempdir(), "diagrama_render.puml")
            with open(temporal, "w", encoding="utf-8", newline="\n") as f:
                f.write(texto)
            ok, mensaje = rp.render(temporal, salida)
            mensaje = "servidor: " + mensaje
        print(("OK   " if ok else "FALLO") + " " + archivo + " -> " + mensaje)
        if not ok:
            fallos += 1
    return 1 if fallos else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
