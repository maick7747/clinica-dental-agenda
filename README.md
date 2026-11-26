# Dentrix — Sistema de Gestión Clínica

Proyecto del curso **Integrador I (UTP)**: aplicación **JavaFX + PostgreSQL** para la
gestión integral de un centro odontológico (12 pantallas base y 4 nuevas; ver el informe APF3 en `docs/informe/`).

Repo: `https://github.com/maick7747/clinica-dental-agenda` (privado; APF3 individual).
IDE: **Apache NetBeans**.
Informe APF3: `docs/informe/Informe_APF3_Dentrix.docx` · Javadoc: `docs/javadoc/apidocs/index.html`.

---

## 1. Identidad del proyecto

| Campo | Valor |
|---|---|
| groupId | `pe.edu.utp.dentrix` |
| artifactId | `dentrix-dental` |
| Paquete raíz | `pe.edu.utp.dentrix` |
| Clase principal | `pe.edu.utp.dentrix.DentrixApp` |
| Base de datos | PostgreSQL 18, base `dentrix`, esquema `dentrix` (39 tablas, 14 vistas, 72 triggers) |
| JDK | 25 (cumple RNF-04: JVM 17+) |
| UI | JavaFX 25 + FXML (Scene Builder) |

**JavaFX, no Swing.** Decisión del 06/10 conservada en el APF3 (ver `Comparativa-Swing/COMPARATIVA.md`
en la carpeta del proyecto): estética actual, separación vista/lógica y tecnología vigente.
El prototipo Swing `AgendaFrame` quedó de referencia en `demos/agenda-swing/`
(fuera de `src`: no se compila con Maven).

---

## 2. Requisitos (instalar una sola vez)

| Software | Versión | Descarga |
|---|---|---|
| JDK | **25** | https://www.oracle.com/java/technologies/downloads/ (o Adoptium Temurin 25) |
| Apache NetBeans | **25 o superior** | https://netbeans.apache.org/download/ |
| Scene Builder | **26.0.0** (Gluon) | https://gluonhq.com/products/scene-builder/ |
| PostgreSQL | **15 o superior** | https://www.postgresql.org/download/windows/ |
| Git | última estable | https://git-scm.com/download/win |

---

## 3. Instalación paso a paso (desde cero)

### Paso 1 — Instalar el JDK 25
1. Instala el JDK 25 (ruta típica: `C:\Program Files\Java\jdk-25`).
2. Verifica en terminal: `java -version` → debe decir `25.x`.

### Paso 2 — Instalar Git y configurarte
1. Instala Git (siguiente, siguiente…).
2. Configura tu identidad (una sola vez):
   ```
   git config --global user.name "Tu Nombre"
   git config --global user.email "tu@correo.com"
   ```

### Paso 3 — Clonar el proyecto
1. Clona el repositorio con la cuenta del autor: `git clone https://github.com/maick7747/clinica-dental-agenda.git`

### Paso 4 — Registrar el JDK 25 en NetBeans
`Tools → Java Platforms → Add Platform…` → `Java Standard Edition` → carpeta
`C:\Program Files\Java\jdk-25` → nombre `JDK 25` → `Finish`.

### Paso 5 — Instalar el soporte JavaFX y enlazar Scene Builder
1. `Tools → Plugins → Available Plugins` → busca `JavaFX` → instala **JavaFX Kit**
   → reinicia el IDE.
2. `Tools → Options → Java → JavaFX` → `Scene Builder Home` → el `.exe` de Scene Builder.

### Paso 6 — Maven con JDK 25
`Tools → Options → Java → Maven → Execution` → JDK por defecto = **JDK 25**.
Sin esto falla con `release version 25 not supported`.

### Paso 7 — Base de datos (una sola vez por persona)
1. Crea la base `dentrix` (o usa la existente) y su esquema `dentrix`.
2. Aplica en orden los scripts de `sql/`. El núcleo v2 son 14 tablas y las migraciones v3 completan **39 tablas, 14 vistas y 72 triggers** (detalle en `ESTADO_PROYECTO.md`):
   ```
   psql -U postgres -f sql/01_schema_v2.sql
   psql -U postgres -f sql/02_datos_prueba_v2.sql
   psql -U postgres -f sql/03_optimizacion_rendimiento.sql
   ```
   `03` agrega indices de rendimiento, trigramas para la busqueda de
   pacientes y califica las funciones trigger (idempotente).
   Al final deben imprimirse los avisos `CASO 1 OK` … `CASO 6 OK` y
   `==== LOS 6 CASOS DUROS PASARON ===`.
3. Crea tu usuario de BD y dale acceso al esquema `dentrix`.
4. (Opcional, migración v3) Si vas a trabajar el flujo de plan y presupuesto:
   ```
   psql -U postgres -d dentrix -f sql/02_schema_v3_plan_presupuesto.sql
   ```
   Es **aditivo**: agrega `presupuesto`, `presupuesto_item`, `aceptacion`,
   `consentimiento` e `imputacion`, más las vistas `v_saldo_item` y
   `v_plan_tratamiento`. No modifica las 14 tablas del núcleo v2. Los scripts
   `03` a `20` completan el esquema v3 sobre la base real. Documentado en
   `Anexo_v3_plan_presupuesto.docx` y en
   `procesos/P3_plan_presupuesto_consentimiento.md`.

### Paso 8 — Configuración local (no se sube al repo)
1. Copia `config.properties.example` a
   `src/main/resources/pe/edu/utp/dentrix/config.properties`.
2. Completa `db.usuario` y `db.clave` con TU usuario local.
3. Ese archivo está en `.gitignore`: **nunca** se sube (RNF-01 / seguridad).

### Paso 9 — Abrir y correr
1. `File → Open Project` → carpeta `dentrix-dental` → `Open`.
2. Clic derecho en `dentrix-dental` → `Set as Main Project`.
3. Pulsa **F6**: `nbactions.xml` ya mapea el Run a `javafx:run`.
4. Para diseñar pantallas: doble clic en los FXML de
   `src/main/resources/pe/edu/utp/dentrix/fxml/` → se abren en Scene Builder.

---

## 4. Estructura del proyecto (arquitectura en capas)

```
dentrix-dental/
├── pom.xml
├── nbactions.xml                     # F6 → javafx:run
├── config.properties.example         # plantilla de conexión (sin secretos)
├── sql/                              # 01_schema_v2.sql (núcleo v2) + migraciones v3 hasta 39 tablas
│                                     # + 02_schema_v3_plan_presupuesto.sql (aditivo, plan/consentimiento)
├── docs/modelo_er.md                 # modelo ER con trazabilidad módulo → RF
├── demos/agenda-swing/               # prototipo Swing de referencia (no se compila)
└── src/
    ├── main/java/pe/edu/utp/dentrix/
    │   ├── DentrixApp.java           # arranque de la aplicación
    │   ├── config/                   # AppConfig + ConexionBD (pool HikariCP)
    │   ├── model/                    # 36 modelos de dominio
    │   ├── dao/                      # 21 interfaces DAO
    │   ├── dao.impl/                 # 22 implementaciones JDBC (únicas con SQL)
    │   ├── service/                  # reglas de negocio
    │   ├── controller/               # controllers FXML
    │   ├── dto/                      # 9 records para reportes y cobro
    │   ├── util/                     # Validaciones, Csv, ReportesExcel, PasswordUtil, PiezaFdi
    │   └── excepcion/                # DentrixException
    ├── main/resources/pe/edu/utp/dentrix/
    │   ├── fxml/                     # vistas (.fxml)
    │   └── config.properties         # LOCAL, no se sube
    └── test/java/pe/edu/utp/dentrix/ # pruebas JUnit 5
```

**Regla de dependencias (SOLID):**
`controller → service → dao (interfaz) → dao.impl`. La vista nunca toca SQL ni JDBC;
`dao.impl` es la única capa que conoce PostgreSQL.

**Sin `module-info.java`** a propósito: el proyecto corre en modo classpath para no
tropezar con módulos automáticos de POI, Logback y jbcrypt. JavaFX lo resuelve el
plugin Maven solo.

---

## 5. Librerías del proyecto (uso real)

| Librería | Uso en el proyecto |
|---|---|
| PostgreSQL JDBC | conexión a la BD |
| HikariCP | pool de conexiones (reúso de conexiones en lugar de reconectar por consulta) |
| Logback | logging a consola y archivo rotativo `logs/dentrix.log` |
| Guava | `Csv.fila` (Joiner) y `Csv.campos` (Splitter) |
| Apache Commons Lang3 | reglas de `Validaciones` y escapado de `Csv.campo` |
| Apache POI | libro Excel de M8 (`ReportesExcel`, 4 hojas) |
| jbcrypt | hash de contraseñas (RNF-01) |
| JUnit 5 | 113 pruebas (2 omitidas de forma intencional) |

---

## 6. Convenciones de trabajo

El APF3 es **individual**: el código, los datos y la documentación son del autor
(VICENTE GUADALUPE, Maick Fernando). El repositorio conserva las ramas de la etapa
grupal (`main`, `dev`) y la rama de este avance (`rama/apf3`).

**Nombres:** clases `PascalCase`, métodos/variables `camelCase`, tablas y columnas
`snake_case`, constantes en `MAYUSCULA_SNAKE`.

**Commits:** `<Módulo>: <qué hiciste>` — ej. `M7: abonos parciales con saldo por trigger`.

**Prohibido:**
- SQL o JDBC dentro de `controller` o FXML.
- Subir `config.properties`, `.env` o credenciales.
- Editar a mano `docs/javadoc`, `docs/diagramas` o `docs/informe` (se regeneran con sus scripts).
- Clases de más de 400 líneas (partirlas: señal de diseño incorrecto).

---

## 7. Modo de trabajo (rama del avance)

Ramas: `main` (estable) · `dev` (integración) · `rama/apf3` (avance actual).

```bash
# 1. Trae lo último antes de empezar
git checkout rama/apf3
git pull

# 2. La rama del avance ya existe (no se crea de nuevo)

# 3. Trabaja, guarda y sube
git add <archivos del cambio>
git commit -m "Describe tu cambio"
git push -u origin rama/apf3

# 4. En GitHub: PR de rama/apf3 hacia dev (PR #1).
#    El autor revisa el PR y hace el merge.
```

Reglas:
- Nunca subir directo a `main`.
- `pull` en `dev` antes de empezar cada sesión.
- No subir `target/`, `.idea/`, `*.class`, `.env` ni `config.properties`
  (ya están en `.gitignore`).

---

## 8. Vistas FXML

Las pantallas están en `src/main/resources/pe/edu/utp/dentrix/fxml/` (13 archivos):
`login`, `dashboard`, `sala-espera`, `pacientes`, `agenda`, `ficha-clinica`, `caja`,
`presupuesto`, `ejecucion`, `reportes`, `usuarios`, `configuracion` y `menu-principal`.
Se maquetan sobre VBox responsivo; el odontograma y el panel usan posición libre.

---

## 9. Problemas comunes

| Síntoma | Causa | Fix |
|---|---|---|
| `release version 25 not supported` | Maven corre con otro JDK | Paso 6: Maven Execution JDK = 25 |
| No aparece `JavaFX` en Options | Falta el plugin | Paso 5: instalar JavaFX Kit |
| Doble clic al FXML no abre diseñador | Falta Scene Builder Home | Paso 5: registrar el `.exe` |
| `No se encontro .../config.properties` | Falta tu config local | Paso 8: copiar el `.example` |
| `Connection refused` en PostgreSQL | BD caída o mal puerto | Paso 7/8: puerto 5432 y tu usuario |
| `Remote origin already exists` | Ya hay origin | `git remote set-url origin <URL>` |
| El IDE no ve cambios externos | Caché de NetBeans | Clic derecho al proyecto → `Reload POM` |
