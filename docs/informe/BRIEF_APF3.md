# BRIEF — Informe APF3 (versión grande, 15 secciones)

Documento de trabajo para redactar `Informe_APF3_Dentrix.docx`. No se entrega: es la guía
común para que las tres partes del informe mantengan el mismo tono, datos y formato.

## 1. Portada (la arma el generador)
- Lema: «Año de la Esperanza y el Fortalecimiento de la Democracia».
- Escuela Profesional de Ingeniería de Sistemas e Informática.
- Asignatura: Integrador I: Sistemas - Software (27503).
- Proyecto: Sistema de Gestión de Atención Odontológica para el Centro Odontológico Dentrix.
- Autor: VICENTE GUADALUPE, Maick Fernando (U24232526). **Trabajo individual.**
- Docente: Ing. TASA CANTANZARO, María Elena.
- Perú — 2026.

## 2. Datos verificados (no cambiar)
- Stack: JavaFX 25.0.1 + FXML, JDK 25, Maven, PostgreSQL 18, paquete `pe.edu.utp.dentrix`.
- BD real: base `dentrix`, esquema `dentrix`: **39 tablas, 14 vistas, 72 triggers**.
- Código: **13 controladores, 14 servicios, 21 interfaces DAO + 22 implementaciones, 36 modelos,
  9 DTO, 6 utilidades, 4 clases de configuración, 9 clases en `ui` + 2 en `ui.validacion`, 1 excepción**.
- Pruebas: **113 ejecutadas + 2 omitidas** (capturas), 35 clases de prueba, JUnit 5.
- Librerías y uso real:
  - Apache POI 5.3.0 → `util/ReportesExcel` (M8, 4 hojas).
  - Google Guava 33.4.0-jre → `Csv.fila` (Joiner) y `Csv.campos` (Splitter).
  - Apache Commons-lang3 3.17.0 → `Validaciones` y `Csv.campo`.
  - Logback 1.5.16 → `logback.xml`, `DentrixApp`, `ConexionBD` (consola + archivo rotativo).
  - jBCrypt 0.4 → `PasswordUtil`; HikariCP 6.3.3; driver PostgreSQL 42.7.4.
- Repo: `https://github.com/maick7747/clinica-dental-agenda` (privado). Rama `rama/apf3`,
  tag `apf3-base` en `e4b4586`, PR #1 hacia `dev`. Ciclos ROJO/VERDE de F1–F3 en el historial.
- Fases cerradas: F0 registro, F1 Git/Logback/Javadoc, F2 validación en vivo V1–V6, F3 POI + Guava.
- Procesos: P1 pacientes/agenda, P2 atención clínica, P3 plan/presupuesto/consentimiento,
  P4 ejecución/laboratorio, P5 cobro/comprobante, P6 cierre de caja (14/13/14/14/14/13 pasos).
- Prototipos: M2 panel, M3 recepción, M4 pacientes, M5 agenda, M6 ficha, M7 caja, M7.1 cierre,
  M8 reportes, M9.1 usuarios, M9.2.1 tarifario, M9.2.2 CIE-10, M9.3 datos; nuevas M10 presupuesto,
  M11 ejecución, M12 espera/recordatorios, M13 laboratorio.
- Roles (M9.1): Administrador, Odontólogo, Recepción (incluye caja). Paciente/tutor: actor externo.
- Seguridad: BCrypt, sesión y rol (`SesionActual`), PreparedStatement, validación en vivo,
  `config.properties` fuera del repositorio, auditoría append-only, triggers y CHECK.
- Invariantes: comprobante ≠ pago ≠ imputación · saldo del ítem calculado (`v_saldo_item`) ·
  precio congelado al aceptar · nada pasa a P4 sin aceptación + consentimiento (R7) ·
  hallazgo append-only · nada se borra: se anula con motivo.
- Fuera de alcance v3 (declararlo, no ocultarlo): nota de crédito, reversos/devoluciones,
  anticipos y saldo a favor, convenios/EPS, comisión de tarjeta, multi-sede, CDR.
- Brechas declaradas: RBAC granular de M9.1; KPIs de M8/M2 que el servicio no devuelve;
  M5 la fila no edita la cita (se usa Reprogramar); M4 el motivo de anulación sí se persiste;
  M12 vive dentro de Agenda.

## 3. Estructura y reparto (15 secciones + referencias + anexos)
Cada parte escribe su archivo; el generador los concatena en orden.

### Parte 1 → `docs/informe/secciones_1_6.md` (~1.800 palabras)
1. **Introducción** (250): propósito, alcance del documento, metodología (análisis → diseño →
   construcción → pruebas), organización.
2. **Análisis del contexto de la empresa** (450): descripción del centro odontológico, misión,
   visión, objetivos estratégicos, entorno interno/externo, planes. Puede apoyarse en APF1/APF2.
3. **Identificación del problema** (350): problema general, específicos, proceso actual
   (registro manual, agenda, ficha, cobro), impacto operativo/económico. Tabla de causas/impacto.
4. **Objetivos del proyecto** (200): general y 6 específicos medibles.
5. **Alcance del aplicativo** (350): funcional (6 procesos, M2–M13), no funcional, usuarios,
   fuera de alcance v3.
6. **Modelo de negocio (Lean Canvas)** (250 + tabla): 9 bloques; figura `[[FIGURA:lean_canvas|...]]`.

### Parte 2 → `docs/informe/secciones_7_12.md` (~2.100 palabras)
7. **Alternativas de solución** (350): JavaFX de escritorio (elegida), web Spring Boot/React,
   web PHP/MySQL; tabla comparativa; justificación.
8. **Levantamiento de información** (300): técnicas (entrevista, observación, revisión documental),
   hallazgos y reglas R1–R30; evidencia.
9. **Requerimientos del sistema (SRS - IEEE 830)** (250 + 2 tablas): RF-01…RF-18 (los 7 de APF1
   más presupuesto, consentimiento, ejecución, laboratorio, tarifario, enmienda, comprobante/pago,
   cierre, espera/recordatorios, reportes Excel, auditoría) y RNF-01…RNF-08.
10. **Operaciones, actividades y procesos del sistema** (400 + tablas): operaciones elementales,
    actividades, los 6 procesos P1–P6, BPMN 2.0 del flujo de cobro (`[[FIGURA:bpmn|...]]`) y
    actividad UML de cobro (`[[FIGURA:actividad_cobro|...]]`).
11. **Gestión del proyecto (PMBOK 7.ª ed.)** (350 + tabla): acta/resumen del charter, interesados,
    WBS con paquetes 1–6, cronograma y figura `[[FIGURA:gantt|...]]`, riesgos.
12. **Prototipado de interfaz de usuario (UX/UI)** (450 + figuras): 12 módulos base + 4 nuevos;
    correcciones (antes/después) y porqué; recorrido del paciente en 18 pasos; validación en vivo
    (F2). Figuras: `antes_m3`, `despues_m3`, `nueva_m10`, `app_m8`, `validacion_v6`.

### Parte 3 → `docs/informe/secciones_13_15.md` (~1.700 palabras)
13. **Modelo de base de datos (PostgreSQL)** (450 + tablas y figuras): evolución v2 → v3,
    39 tablas agrupadas por dominio, diccionario resumido (tabla por grupo), 14 vistas y 72
    triggers, integridad. Figuras: `[[FIGURA:der_core|...]]`, `[[FIGURA:der_clinico|...]]`,
    `[[FIGURA:der_cobranza|...]]` (en secciones horizontales).
14. **Arquitectura del sistema** (700 + tablas y figuras): capas (`[[FIGURA:paquetes|...]]`),
    componentes (`[[FIGURA:componentes|...]]`), MVC (tabla), DAO (tabla de 21 interfaces),
    SOLID (tabla con ejemplos reales), TDD (ciclos ROJO/VERDE con hashes), recursos Java
    (tabla librería→uso→evidencia), Javadoc (`[[FIGURA:javadoc_index|...]]`), modelo de clases
    (`[[FIGURA:clases|...]]`), secuencia de cobro (`[[FIGURA:secuencia_cobro|...]]`) y estados
    (`[[FIGURA:estados|...]]`).
15. **Seguridad en el sistema** (450 + tablas): BCrypt, RBAC (matriz por módulo), PreparedStatement,
    validaciones en tres capas, auditoría y trazabilidad, gestión de secretos, pruebas de
    seguridad. Tabla de práctica insegura vs segura.

### Referencias (las escribe el generador; sugiere 6–8 fuentes propias del curso)
PMBOK 7.ª ed.; IEEE 830; NTS 139-MINSA; Ley 29733; SUNAT (comprobantes); documentación oficial
de JavaFX, Apache POI, Guava, Logback; Bass, Clements & Kazman (software architecture).

## 4. Sintaxis markdown aceptada por el generador
- `# Título` = Heading 1 (numerado por ti), `##` Heading 2, `###` Heading 3.
- Un párrafo por línea, sin saltos manuales; separa párrafos con una línea en blanco.
- `- ` para viñetas.
- Tablas con pipes:
  `| Col A | Col B |` / `| --- | --- |` / filas. Pon `[[TABLA:Título corto]]` en la línea
  anterior para que el generador numere «Tabla N. Título».
- Negrita: `**texto**` (solo negrita; evita itálicas y código salvo nombres de archivo).
- Figuras: `[[FIGURA:clave|Leyenda de la figura]]` en su propia línea. El generador pone
  «Figura N. Leyenda» y ajusta el ancho.
- Secciones apaisadas: `[[HORIZONTAL]]` antes y `[[VERTICAL]]` después del bloque de figuras.
- No escribas índices, portada, encabezados de página ni numeración de figuras/tablas.

## 5. Claves de figuras disponibles
`lean_canvas`, `bpmn`, `gantt`, `casos_uso`, `casos_uso_recepcion`, `paquetes`, `componentes`,
`clases`, `secuencia_cobro`, `estados`, `despliegue`, `actividad_cobro`, `der_core`,
`der_clinico`, `der_cobranza`, `javadoc_index`, `javadoc_clase`, `app_m2`, `app_m3`, `app_m8`,
`app_m9_1`, `app_m9_cfg`, `app_m9_datos`, `validacion_v3`, `validacion_v4`, `validacion_v5`,
`validacion_v6`, `antes_m3`…`antes_m9_2_1`, `despues_m3`…`despues_m9_2_1`, `nueva_m10`…`nueva_m13`.

## 6. Fuentes para leer (solo las que necesites)
- `C:\Users\maick\AppData\Local\Temp\opencode\apf3\apf1.txt` (informe APF1 completo, texto).
- `C:\Users\maick\AppData\Local\Temp\opencode\apf3\apf1_tablas.md` (RF/RNF y tablas del APF1).
- `C:\Users\maick\AppData\Local\Temp\opencode\apf3\apf2.txt` (PDF del avance de la semana 8).
- `Programa\README.md`, `Programa\pom.xml`, `Programa\src\main\java\pe\edu\utp\dentrix\`.
- `ESTADO_PROYECTO.md` §2–§8, `procesos\P1…P6.md`, `investigacion\02…` y `SECCION_13_BD.md`.
- `prototipos_html\` (HTML y capturas), `Programa\docs\diagramas\` (PNG del informe).

## 7. Reglas de redacción
- Español académico, impersonal, en tercera persona; sin «yo» ni «nosotros».
- No inventar funciones ni cifras: si algo no está en el repositorio, se declara como brecha.
- Cita reglas como «R7» o «R22» y normas como «NTS 139-MINSA» o «Ley 29733».
- No menciones a los integrantes anteriores ni copies el documento del compañero.
- Cada sección debe cerrar con una idea de valor (qué problema resuelve y cómo se evidencia).
