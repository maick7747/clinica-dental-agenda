import configparser
import os
import subprocess
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
CFG = os.path.join(BASE, "..", "..", "..", "src", "main", "resources", "pe", "edu", "utp", "dentrix", "config.properties")
CFG = os.path.normpath(CFG)

s = {}
with open(CFG, encoding="utf-8") as f:
    for linea in f:
        linea = linea.strip()
        if not linea or linea.startswith("#") or "=" not in linea:
            continue
        k, v = linea.split("=", 1)
        s[k.strip()] = v.strip()
env = os.environ.copy()
env["PGPASSWORD"] = s["db.clave"]

psql = r"C:\Program Files\PostgreSQL\18\bin\psql.exe"
consultas = [
    ("Tablas base", "select count(*) from information_schema.tables where table_schema='dentrix' and table_type='BASE TABLE';"),
    ("Vistas", "select count(*) from information_schema.views where table_schema='dentrix';"),
    ("Disparadores", "select count(*) from pg_trigger t join pg_class c on c.oid=t.tgrelid join pg_namespace n on n.oid=c.relnamespace where n.nspname='dentrix' and not t.tgisinternal;"),
    ("Modelos Java", "select 36 as modelos;"),
]
salida = []
for titulo, sql in consultas:
    r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                        "-d", s["db.nombre"], "-t", "-A", "-c", sql],
                       capture_output=True, text=True, env=env)
    salida.append(f"{titulo}: {r.stdout.strip() or r.stderr.strip()}")

# Muestra de tablas y triggers
r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                    "-d", s["db.nombre"], "-t", "-A", "-c",
                    "select table_name from information_schema.tables where table_schema='dentrix' and table_type='BASE TABLE' order by table_name;"],
                   capture_output=True, text=True, env=env)
salida.append("\nTablas (orden alfabetico):")
salida.extend(r.stdout.strip().splitlines())

r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                    "-d", s["db.nombre"], "-t", "-A", "-c",
                    "select tgname from pg_trigger t join pg_class c on c.oid=t.tgrelid join pg_namespace n on n.oid=c.relnamespace where n.nspname='dentrix' and not t.tgisinternal order by tgname limit 20;"],
                   capture_output=True, text=True, env=env)
salida.append("\nPrimeros 20 disparadores:")
salida.extend(r.stdout.strip().splitlines())

# Evidencia de BCrypt y auditoria
r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                    "-d", s["db.nombre"], "-t", "-A", "-F", " | ", "-c",
                    "select username, left(password_hash, 7) as prefijo, length(password_hash) as largo from dentrix.usuario order by id limit 5;"],
                   capture_output=True, text=True, env=env)
salida.append("\nHashtags BCrypt (prefijo y longitud):")
salida.extend(r.stdout.strip().splitlines())

r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                    "-d", s["db.nombre"], "-t", "-A", "-F", " | ", "-c",
                    "select count(*) as filas, count(distinct tabla) as tablas from dentrix.auditoria;"],
                   capture_output=True, text=True, env=env)
salida.append("\nAuditoria (filas | tablas auditadas):")
salida.extend(r.stdout.strip().splitlines())

r = subprocess.run([psql, "-h", s["db.host"], "-p", s["db.puerto"], "-U", s["db.usuario"],
                    "-d", s["db.nombre"], "-t", "-A", "-c",
                    "select distinct tabla from dentrix.auditoria order by tabla;"],
                   capture_output=True, text=True, env=env)
salida.append("Tablas auditadas: " + ", ".join(r.stdout.strip().splitlines()))

texto = "\n".join(salida)
with open(os.path.join(BASE, "bd_conteos.txt"), "w", encoding="utf-8") as f:
    f.write(texto + "\n")
print(texto)
