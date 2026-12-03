---
titulo: Sistema de gestión de la calidad y aseguramiento del software (ISO 9001:2026)
autores: Maick Fernando Vicente Guadalupe (U24232526)
curso: Curso Integrador I: Sistemas Software (27503)
tipo: Proyecto final — Capítulo 16 |
ciudad: Chilca, Perú — 2026
logo: utp_logo.png
portada: true
---

# Sistema de gestión de la calidad y aseguramiento del software

Este capítulo documenta el sistema de gestión de la calidad (SGC) con el que se planificó, verificó, validó y liberó Dentrix, el sistema de gestión para el Centro Odontológico Dentrix. No se declara una certificación: se demuestra la alineación del proyecto con los requisitos de la norma y se presentan las evidencias que permiten auditarlo. La fuente de verdad son el repositorio de código, la base de datos, la suite de pruebas y los registros de decisiones del proyecto; el capítulo los ordena según las cláusulas 4 a 10 de ISO 9001:2026 y cierra con el reporte de pruebas de seguridad solicitado en la semana 14.

## Objeto, alcance y marco normativo

El SGC cubre el ciclo de vida completo del aplicativo: levantamiento de requisitos, diseño, construcción, verificación, validación, liberación, respaldo y mantenimiento. Su objeto es asegurar tres resultados verificables: que el dato clínico no se pierda ni se altere, que el dinero se pueda reconstruir desde el comprobante hasta la imputación y que cada rol acceda solo a lo que le corresponde.

El alcance funcional comprende los seis procesos del negocio —pacientes y agenda (P1), atención clínica (P2), plan, presupuesto y consentimiento (P3), ejecución de sesiones y laboratorio (P4), cobro y comprobante (P5) y cierre de caja (P6)— y los módulos M2 a M13 de la aplicación JavaFX. Quedan fuera del alcance, de forma declarada y no olvidada, la facturación electrónica ante SUNAT, la gestión de planillas, la multi-sede, la nota de crédito, los reversos y devoluciones, los anticipos y el saldo a favor, los convenios con EPS, la comisión de tarjeta y los estados de comprobante ENVIADO y OBSERVADO. La exclusión es de alcance, no de cláusulas: el SGC se aplica a todo lo que el producto hace.

La versión vigente de ISO 9001 es la de 2026, publicada el 16 de setiembre de 2026, que sustituye a ISO 9001:2015 y mantiene la transición de certificados hasta setiembre de 2029. La guía ISO/IEC/IEEE 90003:2018 sigue vigente y confirmada en 2025, pero fue redactada para ISO 9001:2015; se usa como guía de interpretación para software y se declara esa correspondencia. Para la calidad del producto se adopta ISO/IEC 25010:2023 y para la documentación de pruebas ISO/IEC/IEEE 29119-3:2021. El detalle se presenta en la tabla 16.1.

Tabla 16.1. Marco normativo del SGC

| Norma | Edición | Uso en el proyecto | Precisión |
|---|---|---|---|
| ISO 9001 | 2026 | Requisitos del SGC y estructura del capítulo | Publicada el 16-09-2026; sustituye a 9001:2015, con transición hasta 2029 |
| ISO/IEC/IEEE 90003 | 2018 | Guía para aplicar ISO 9001 al software | Redactada para 9001:2015; vigente y confirmada en 2025 |
| ISO/IEC 25010 | 2023 | Modelo de calidad del producto y métricas | Sustituye a 25010:2011; nueve características |
| ISO/IEC/IEEE 29119-3 | 2021 | Plantillas de documentación de pruebas | Usada en el reporte de seguridad |
| ISO/IEC/IEEE 12207 | 2017 | Procesos del ciclo de vida del software | Referencia para el mapa de procesos |
| OWASP Top 10 y ASVS | 2021 y 5.0.0 | Catálogo técnico de controles de seguridad | Referencia técnica, no norma ISO |
| NTS 139, NTS 188 y Ley 29733 | Vigentes | Requisitos legales del dato clínico | Se citan en el SRS y en las reglas de la base de datos |

Nota. Elaboración propia. La tabla distingue la norma de requisitos (9001) de las guías y modelos que se usan para interpretarla y medirla.

## Contexto de la organización

El Centro Odontológico Dentrix es un establecimiento privado de salud bucal en Chilca, con un solo local, dos consultorios y atención de 8 a 12 pacientes diarios. Dos odontólogos propietarios atienden en paralelo; una persona de recepción cubre admisión, agenda y caja. Los pacientes llegan por referidos, por tránsito del local y por continuidad de tratamientos. La operación convive con tres exigencias externas: la NTS 139-MINSA/2018/DGAIN obliga a una historia clínica única, legible, fechada, firmada y conservada; la NTS 188-MINSA/DGIESP-2022 exige odontograma inicial y de evolución en notación FDI; y la Ley 29733 califica los datos de salud como sensibles.

El problema interno es la fragmentación: cada profesional conserva su ficha, lo económico se anota aparte y la historia se reconstruye con varios soportes. El entorno externo añade competencia de consultorios cercanos, urgencias y tratamientos por sesiones. Esa combinación justifica un sistema que imponga el flujo con reglas, no solo pantallas.

Tabla 16.2. Partes interesadas y sus requisitos

| Parte interesada | Necesidad | Requisito o expectativa | Seguimiento |
|---|---|---|---|
| Odontólogos propietarios | Historia única, trazable y completa | Ficha, odontograma, diagnóstico, evolución y firma | Revisión por hitos y validación de prototipos |
| Recepción y caja | Agenda sin cruces y cobro exacto | Citas, admisión, comprobante, pago y cierre | Pruebas de caja y validación V4 |
| Pacientes y tutores | Atención clara y precios conocidos | Presupuesto, aceptación, consentimiento y comprobante | Recorrido de 18 pasos y encuesta de aceptación |
| Laboratorio externo | Órdenes claras y trazabilidad | Orden, recepción, control y lote | Módulo M13 y pruebas de laboratorio |
| SUNAT | Comprobante válido cuando se habilite | Serie, correlativo y datos fiscales | Fuera del alcance de esta versión |
| Docente y universidad | Evidencia del proceso y del producto | Informe, repositorio, pruebas y exposición | Rúbrica del curso y revisión del capítulo |
| Proveedores de software | Uso correcto de librerías | Versiones, licencias y compatibilidad | Inventario del pom.xml y pruebas |

Nota. Elaboración propia a partir de la investigación del negocio, los procesos P1 a P6 y el SRS.

El alcance del SGC se verificó contra los seis procesos y contra los roles reales. El Administrador tiene control total, configura el tarifario y autoriza excepciones; el Odontólogo gobierna la ficha clínica, el plan y las firmas, pero solo consulta la agenda y no accede a caja; la Recepción gestiona pacientes, agenda, admisión, cobro y comprobante, y no accede a la ficha clínica. El paciente o tutor es un actor externo que firma la aceptación y el consentimiento. Esta separación no es un adorno: se aplica en el menú y, desde el 4 de noviembre de 2026, también en los servicios mediante el autorizador.

## Sistema de gestión y enfoque a procesos

ISO 9001:2026 exige entender la organización como un sistema de procesos interrelacionados. Dentrix se organiza en cuatro grupos. Los procesos estratégicos definen el rumbo, los riesgos y los objetivos. Los procesos operativos forman la cadena de valor que va del paciente a la caja. Los procesos de apoyo proveen requisitos, desarrollo, pruebas, infraestructura y documentación. Los procesos de mejora recogen la auditoría, las no conformidades y la mejora continua. La figura 16.1 y la tabla 16.3 muestran la relación.


![Figura 16.1. Mapa de procesos del SGC de Dentrix y su relación con las cláusulas de ISO 9001:2026.](figuras/fig_procesos.png)

Tabla 16.3. Procesos, entradas, salidas e indicadores

| Proceso | Entradas | Salidas | Indicador |
|---|---|---|---|
| Dirección y planificación | Contexto, partes interesadas, riesgos | Política, objetivos, plan por fases | Objetivos cumplidos y riesgos residuales |
| P1 Pacientes y agenda | Datos del paciente, disponibilidad | Paciente, cita, admisión, espera | Citas sin cruces y pacientes identificados |
| P2 Atención clínica | Motivo, examen, hallazgos | Ficha, odontograma, diagnóstico | Ficha firmada y hallazgos trazables |
| P3 Plan y consentimiento | Diagnóstico, tarifario vigente | Presupuesto, aceptación, consentimiento | Ítems aceptados y consentimiento firmado |
| P4 Ejecución y laboratorio | Plan aceptado, sesión, insumos | Evolución, control, orden, lote | Sesiones firmadas y consumo trazable |
| P5 Cobro y comprobante | Acto prestado, saldo del ítem | Comprobante, pago, imputación | Saldo calculado y boleta emitida |
| P6 Cierre de caja | Abonos del turno, fondo | Arqueo, diferencia, acta | Diferencia dentro de tolerancia |
| Apoyo | Requisitos, código, pruebas, librerías | Producto, evidencia, documentación | Suite en verde y documentos controlados |
| Mejora | Auditoría, incidentes, métricas | Acciones correctivas y backlog | No conformidades cerradas |

Nota. Elaboración propia. Cada proceso tiene un dueño identificable y una salida verificable; las reglas R1 a R30 de la investigación sostienen las decisiones.

El enfoque a procesos se apoya en dos ideas. La primera es que cada salida tiene un criterio de aceptación: una cita no está bien si se cruza, un presupuesto no está bien si su precio no está congelado, un pago no está bien si supera el saldo del ítem. La segunda es que el riesgo se gestiona en el proceso donde nace: la agenda controla el solape con una exclusión GiST, la caja controla el correlativo con un bloqueo de serie y la ficha controla la identidad del paciente con un bloqueo de historia clínica.

## Liderazgo, política y roles

La dirección del proyecto la ejerce el responsable del producto con el patrocinador de la clínica, el Dr. Juan Vallejos, director médico y propietario. La docente del curso actúa como revisora académica y el repositorio conserva las decisiones. Esa dirección se tradujo en una política de calidad verificable, no en un eslogan:

> En Dentrix la calidad significa que el dato clínico no se pierda ni se altere, que el dinero se pueda reconstruir y que cada rol acceda solo a lo que le corresponde. Por eso, en la operación clínica y financiera nada se borra: se anula con motivo; ningún ítem pasa a ejecución sin aceptación y consentimiento; el precio se congela al aceptar; un pago no supera el saldo del ítem; toda decisión sensible queda auditada; las credenciales se almacenan con BCrypt y las consultas son parametrizadas.

La política se despliega en siete compromisos: cumplir los requisitos legales del dato clínico; mantener una sola historia por paciente; impedir el borrado de evidencia; separar comprobante, pago e imputación; conservar el precio aceptado; exigir autorización por rol; y medir la calidad con pruebas y auditoría. Cada compromiso tiene una regla, un control y una prueba asociada.

Tabla 16.4. Roles, responsabilidades y autoridades

| Rol | Responsabilidad | Autoridad | Evidencia |
|---|---|---|---|
| Patrocinador | Aprobar alcance, prioridades y aceptación | Decide sobre el negocio y los recursos | Acta de constitución y revisión por la dirección |
| Dirección del proyecto | Planificar, priorizar, aceptar entregables | Aprueba cambios y liberaciones | Plan por fases y registro de decisiones |
| Desarrollo y QA | Diseñar, construir, probar y documentar | Propone y ejecuta la solución técnica | Commits, pruebas y Javadoc |
| Odontólogo | Atención, diagnóstico, plan y firmas | Gobierna la ficha clínica; agenda solo consulta | Matriz de acceso y servicios con autorizador |
| Recepción y caja | Pacientes, agenda, admisión y cobro | Cobra y cierra caja; no accede a ficha clínica | Matriz de acceso y pruebas V4 |
| Paciente o tutor | Recibir información y decidir | Firma aceptación y consentimiento | Firma simulada con hash |
| Docente | Revisar el proceso y el producto | Observa y califica | Rúbrica e informe |

Nota. Elaboración propia a partir de la matriz M9.1 y de las reglas de negocio R1 a R30.

La autoridad por rol dejó de ser un acuerdo verbal. El paquete seguridad define la matriz de acciones y el autorizador la aplica en modo fail-closed: sin sesión activa se deniega todo y cada servicio vuelve a exigir el permiso antes de tocar la base. La interfaz usa el mismo autorizador solo para habilitar o deshabilitar controles. Esta decisión cerró un defecto real: Recepción podía abrir la ficha clínica desde la sala de espera; hoy la acción se bloquea y se explica el motivo.

## Planificación

La planificación del SGC se apoya en el enfoque basado en riesgos de la cláusula 6.1, en objetivos medibles de la cláusula 6.2 y en el control de cambios de la cláusula 6.3. El proyecto no inventó un registro de riesgos decorativo: usó los riesgos reales que aparecieron en la auditoría técnica del 22 de octubre de 2026 y en la revisión de seguridad posterior. La escala es probabilidad de 1 a 5 por impacto de 1 a 5; el nivel inicial y el residual se comparan después del control.

Tabla 16.5. Matriz de riesgos y acciones preventivas

| ID | Riesgo | P×I | Control implementado | Residual | Estado |
|---|---|---|---|---|---|
| R-01 | Credenciales de base de datos dentro del JAR | 4×5=20 | .gitignore, plantilla sin clave real y pendiente de externalizar la configuración | 12 | Abierto |
| R-02 | Bypass de rol llamando al servicio | 4×5=20 | Autorizador fail-closed en diez servicios y seis pruebas de matriz | 4 | Cerrado |
| R-03 | Inyección SQL | 3×5=15 | 180 usos de PreparedStatement y cero de Statement; revisión estática | 3 | Mitigado |
| R-04 | Historia, boleta o sesión duplicadas por concurrencia | 3×4=12 | Bloqueos de asesoría, FOR UPDATE, ON CONFLICT y pruebas de concurrencia | 4 | Cerrado |
| R-05 | Pérdida de datos clínicos | 3×5=15 | pg_dump con relectura, respaldos fechados y auditoría append-only | 5 | Mitigado |
| R-06 | Descuento no autorizado | 3×4=12 | Rol Administrador en el servicio; función dormida y botón retirado de la interfaz | 4 | Cerrado |
| R-07 | Falsos verdes por pruebas contra la base viva | 3×4=12 | Suite de 141 casos y declaración de los 2 omitidos; pendiente aislar con mocks | 8 | Abierto |
| R-08 | Clases grandes y AppContext como localizador | 3×3=9 | Deuda declarada; splits y traducción de errores en el backlog | 9 | Abierto |
| R-09 | Bloqueo de cuenta ajeno con tres intentos fallidos | 3×3=9 | Ventana de quince minutos; revisar política de desbloqueo | 6 | Abierto |
| R-10 | Enumeración de usuarios por el estado INACTIVO | 3×3=9 | Unificar el mensaje de error del login | 6 | Abierto |

Nota. Elaboración propia. El riesgo residual se calcula después del control; los riesgos abiertos tienen acción en el plan de mejora.

Los objetivos de calidad se redactaron con métrica, meta y evidencia. No se aceptan objetivos que no se puedan medir. La tabla 16.6 resume el resultado a la fecha de cierre de este capítulo: los objetivos técnicos están cumplidos, el objetivo de pruebas aisladas sigue pendiente y el de rendimiento no tiene línea base porque el producto aún no opera en la clínica.

Tabla 16.6. Objetivos de calidad y resultado

| Objetivo | Métrica | Meta | Resultado | Estado |
|---|---|---|---|---|
| Consultas parametrizadas | Porcentaje de PreparedStatement | 100 % | 180 de 180; cero Statement | Cumplido |
| Contraseñas no reversibles | Porcentaje de BCrypt | 100 % | 3 de 3 usuarios; cero en texto plano | Cumplido |
| Suite de pruebas en verde | Casos y fallos | Cero fallos | 141 casos, 139 ejecutados, 2 omitidos | Cumplido |
| Esquema íntegro | Tablas, vistas y disparadores | 39, 14 y 72 | 39, 14 y 72 verificados por prueba | Cumplido |
| Trazabilidad de requisitos | RF con prueba o evidencia | 100 % de los críticos | 18 RF mapeados en la matriz de trazabilidad | Cumplido |
| Pruebas unitarias aisladas | Servicios con mocks | Al menos una por servicio | Cero; deuda declarada | Pendiente |
| Tiempo de búsqueda de paciente | Segundos | Menos de 2 s | Sin línea base medida | Pendiente |
| Disponibilidad en operación | Porcentaje | 99 % en piloto | No aplica: aún no hay piloto | No aplica |

Nota. Elaboración propia. Los resultados se obtuvieron de la suite, de la base dentrix y del análisis estático; lo no medido se declara, no se estima.

El control de cambios sigue un circuito simple. Todo cambio nace de una regla, un defecto o una decisión; se registra en el historial de decisiones del proyecto; se implementa en una rama; se prueba; se revisa contra el efecto en los datos existentes; y se libera con un commit descriptivo. Los cambios que afectan un presupuesto aceptado no se hacen editando: se hacen con una enmienda firmada. Los cambios que afectan un diagnóstico principal no se duplican: se corrigen con motivo y constancia. Los cambios de esquema se aplican con scripts numerados y respaldo previo.

## Apoyo

Los recursos del SGC son personas, infraestructura, ambiente, conocimiento y herramientas de seguimiento. El equipo es pequeño: una persona desarrolla y prueba, el patrocinador valida el negocio y la docente revisa el proceso. La infraestructura es un equipo Windows con JDK 25, JavaFX 25.0.1, PostgreSQL 18, Maven 3.9.16 y HikariCP 6.3.3. El ambiente de prueba es una base local con datos de demo y respaldos fechados; el ambiente de producción no se declara porque el producto aún no se despliega en la clínica.

La cláusula 7.1.5 exige recursos de seguimiento y medición. En software no hay instrumentos físicos que calibrar; los recursos son herramientas versionadas. La tabla 16.7 las identifica y la 16.8 relaciona las competencias con su evidencia.

Tabla 16.7. Recursos de seguimiento y medición

| Recurso | Versión | Para qué se usa | Control |
|---|---|---|---|
| JUnit 5 | 5.11.4 | Pruebas automatizadas | Dependencia del pom.xml y reporte de Surefire |
| Maven Surefire | 3.x | Ejecución y conteo de la suite | mvn -B test en cada cierre de fase |
| PostgreSQL | 18 | Verificación de esquema y datos | psql y prueba de conexión |
| Git | 2.x | Trazabilidad de cambios | Commits, ramas, etiquetas y PR |
| PlantUML | 1.2025.4 | Diagramas UML y BPMN | Fuente .puml versionada |
| Apache POI | 5.3.0 | Verificación del libro Excel | Prueba ReportesExcelTest |

Nota. Elaboración propia. Las versiones se toman del pom.xml y de las herramientas instaladas en el equipo de desarrollo.

Tabla 16.8. Competencias y evidencia

| Competencia | Evidencia | Brecha o acción |
|---|---|---|
| Java y JavaFX | Aplicación completa con 153 archivos de producción | Mantener actualización a JavaFX 25 |
| SQL y PostgreSQL | 39 tablas, 14 vistas, 72 disparadores y pruebas SQL | Profundizar en planes de ejecución |
| UML y BPMN | 12 diagramas y dos paneles BPMN | Ninguna para el alcance actual |
| Pruebas y TDD | Ciclos ROJO y VERDE documentados | Incorporar mocks y cobertura |
| Calidad e ISO | Este capítulo y la auditoría interna | Formación formal en auditoría |
| Git y Maven | 44 commits y construcción reproducible | Ninguna para el alcance actual |

Nota. Elaboración propia. La competencia se demuestra con el artefacto, no con una declaración.

La toma de conciencia se asegura con tres documentos que se leen al iniciar cada sesión de trabajo: AGENTS.md, que fija las reglas que no se negocian; ESTADO_PROYECTO.md, que conserva el estado y la bitácora; y el propio capítulo, que explica el porqué. La comunicación interna usa el repositorio y el pull request como canal formal; la validación con el negocio se hace en las entregas y en la revisión de prototipos. La comunicación con el paciente se limita a la información del presupuesto, el consentimiento y el comprobante.

La información documentada se controla con código, versión, responsable, medio y retención. La tabla 16.9 resume los documentos principales. La historia clínica se conserva según la NTS 139: cinco años activa y quince pasiva; el código y la documentación técnica se conservan mientras el producto exista. Los respaldos se guardan en backups con fecha y formato custom de pg_dump, y se verifica su relectura.

Tabla 16.9. Control de la información documentada

| Documento | Código o versión | Responsable | Medio | Retención |
|---|---|---|---|---|
| SRS y reglas de negocio | investigacion/02 y SRS IEEE 830 | Dirección del proyecto | Repositorio | Permanente |
| Procesos P1 a P6 | .md y .mmd sincronizados | Dirección del proyecto | Repositorio | Permanente |
| Esquema de base de datos | sql/01 a sql/20 | Desarrollo | Repositorio y base | Permanente |
| Código fuente | Repositorio Git | Desarrollo | GitHub | Permanente |
| Suite de pruebas | 141 casos en 36 clases | Desarrollo | Repositorio y reporte | Permanente |
| Javadoc | docs/javadoc/apidocs | Desarrollo | Repositorio | Permanente |
| Informe APF3 | Informe_APF3_Dentrix_v2.docx | Dirección del proyecto | Repositorio y PDF | Permanente |
| Registro de decisiones | ESTADO_PROYECTO.md | Dirección del proyecto | Repositorio | Permanente |
| Respaldos de base | dentrix_pre_*.dump | Desarrollo | backups | Según política de la clínica |
| Historia clínica | Registros de la base | Odontólogo | Base dentrix | 5 años activa y 15 pasiva |

Nota. Elaboración propia. La retención clínica se toma de la NTS 139-MINSA/2018/DGAIN.

## Operación

La planificación operacional se ejecutó por fases: F0 registro de la consigna y la rúbrica; F1 fundación técnica con Git, Logback y Javadoc; F2 validación en vivo de los formularios V1 a V6; F3 librerías con uso real; F4 coherencia entre documento y código; y F5 preparación de la sustentación. Cada fase cerró con la suite en verde y un commit propio. Esa secuencia evitó reajustar pasos anteriores y dejó un historial auditable.

Los requisitos se levantaron con el estándar IEEE 830. El SRS contiene 18 requerimientos funcionales (RF-01 a RF-18) y 8 requerimientos no funcionales (RNF-01 a RNF-08), cada uno con prioridad y vínculo con una regla de negocio. La revisión de requisitos se hizo con el patrocinador y con la operación real; los cambios se registraron como decisiones. La tabla 16.10 presenta una muestra de requisitos con su criterio de aceptación y su verificación.

Tabla 16.10. Requisitos y criterios de aceptación

| RF | Criterio de aceptación | Verificación | Evidencia |
|---|---|---|---|
| RF-01 Inicio de sesión | La clave nunca se guarda en claro y el rol limita las vistas | Autenticación y autorizador | PasswordUtilTest y AutorizadorTest |
| RF-03 Ficha y odontograma | Hallazgo FDI, diagnóstico CIE-10 y evolución firmada | Servicio y FXML de ficha | FichaClinicaServiceTest y captura M6 |
| RF-04 Gestión de citas | No hay dos citas solapadas por consultorio, odontólogo ni paciente | Exclusión GiST y servicio de agenda | AgendaServiceTest y pruebas SQL 07 |
| RF-08 Presupuesto versionado | El precio se congela al aceptar y no cambia si sube el tarifario | Servicio y disparadores | PresupuestoServiceTest y pruebas SQL 01 |
| RF-09 Aceptación y consentimiento | Sin aceptación y consentimiento no se ejecuta el ítem | Regla R7 y firma con hash | PresupuestoServiceTest y pruebas SQL 02 |
| RF-14 Comprobante y pago | El pago se imputa al saldo del ítem y no lo supera | Imputación FIFO y tope | CajaServiceTest y pruebas SQL 02 |
| RF-15 Cierre de caja | La diferencia se explica si supera la tolerancia | Consolidación y arqueo | CajaServiceTest y pruebas SQL 08 |
| RF-18 Auditoría y anulación | Nada se borra: se anula con motivo y autor | Disparadores y servicio | CajaServiceTest y pruebas SQL 08 |

Nota. Elaboración propia. Los criterios se redactaron como resultados observables, no como adjetivos.

## Diseño y desarrollo

El diseño recibió como entradas los 18 RF, los 8 RNF, las reglas R1 a R30, los seis procesos, la NTS 139, la NTS 188, la Ley 29733 y las restricciones tecnológicas del curso: Java en su totalidad, JavaFX, PostgreSQL y Maven. La salida del diseño es un conjunto de artefactos coherentes: arquitectura por capas, modelo de datos, diagramas UML y BPMN, prototipos HTML, SRS y plan de pruebas. La figura 16.2 muestra la arquitectura por capas.


![Figura 16.2. Paquetes y capas de Dentrix: presentación, control, servicio, DAO y modelo.](figuras/fig_arquitectura.png)

La revisión del diseño se hizo con una auditoría técnica el 22 de octubre de 2026. No fue una revisión de escritorio: se leyó el código, se midieron las clases y se buscaron reglas duplicadas. La tabla 16.11 resume los hallazgos y su disposición. La auditoría detectó un defecto real en el cierre de caja —los totales del sistema quedaban en cero— y una duplicación de la validación FDI en cuatro lugares con criterios distintos. Ambos se corrigieron y se probaron.

Tabla 16.11. Revisión del diseño y disposición de hallazgos

| Hallazgo | Evidencia | Disposición | Estado |
|---|---|---|---|
| Servicios con demasiadas responsabilidades | CajaService 610 líneas, AgendaService 538, FichaClinicaService 365 | Splits aplazados y declarados como deuda | Abierto |
| FDI validado en cuatro lugares con reglas distintas | Ficha, presupuesto, enmienda y caja | Se unificó en util/PiezaFdi y en el CHECK de la base | Cerrado |
| Reglas de negocio filtradas a la interfaz | Caja usaba tratamiento.precio; ejecución replicaba R7 | Se movió la decisión al servicio | Cerrado |
| Cierre de caja no sumaba los pagos | efectivoSistema, billeterasSistema y totalSistema en cero | Cálculo en CajaService y prueba de arqueo | Cerrado |
| Control de rol solo en la interfaz | Recepción podía abrir la ficha desde sala de espera | Autorizador fail-closed en servicios y bloqueo en la pantalla | Cerrado |

Nota. Elaboración propia a partir de la auditoría del 22 de octubre de 2026 registrada en ESTADO_PROYECTO.md.

La verificación respondió a la pregunta de si se construyó bien el producto. Se usó TDD con JUnit 5 y se llegó a 141 casos en 36 clases: 139 ejecutados y 2 omitidos de forma intencional porque generan capturas o el guion de la demostración. La tabla 16.12 resume las clases con más casos y la figura 16.3 muestra el resultado de la suite. Los ciclos ROJO y VERDE están en el historial: por ejemplo, CsvTest se escribió antes de la implementación y falló con una excepción; después se implementó con Commons Lang3 y pasó. Lo mismo ocurrió con las dieciocho reglas de validación, con la validación en vivo y con el libro Excel.

Tabla 16.12. Verificación: clases de prueba con más casos

| Clase de prueba | Casos | Qué verifica | Requisito o regla |
|---|---|---|---|
| ValidacionesTest | 18 | Reglas de formato y presencia | RNF-03 y validación en vivo |
| CajaServiceTest | 14 | Cobro, imputación, cierre y anulación | RF-14, RF-15 y RF-18 |
| PresupuestoServiceTest | 10 | Creación, aceptación, rechazo y consentimiento | RF-08 y RF-09 |
| TarifarioServiceTest | 8 | Vigencia, solape e inmutabilidad del precio | RF-12 |
| CsvTest | 8 | Escapado y parseo de CSV | RF-17 |
| AutorizadorTest | 6 | Matriz de roles y fail-closed | RF-01 y RNF-01 |
| EnmiendaServiceTest | 6 | Deltas, firma y recálculo del neto | RF-13 |
| EjecucionServiceTest | 6 | Sesión, evolución, control y cierre | RF-10 y RF-11 |
| PacienteServiceTest | 6 | Alta, DNI, duplicados y reactivación | RF-02 |
| ReportesExcelTest | 6 | Cuatro hojas, montos y formatos | RF-17 |

Nota. Elaboración propia. La suite completa es de 141 casos; la tabla muestra las clases con mayor cantidad y no reemplaza el reporte completo.


![Figura 16.3. Salida de mvn -B test: 141 casos, cero fallos y dos omitidos intencionales.](figuras/fig_pruebas.png)

La validación respondió a la pregunta de si se construyó el producto correcto. Se probó la interfaz con escenarios reales y con datos de demo: inicio de sesión, registro de paciente, agenda, presupuesto, ficha, caja y cierre. La validación en vivo V1 a V6 dejó mensajes por campo y borde de error; el recorrido de 18 pasos del paciente nuevo se usó como guion de aceptación. La tabla 16.13 resume los escenarios. La validación formal con los odontólogos en la clínica queda como acción del siguiente ciclo; en esta versión se validó con prototipos, datos de demo y revisión académica.

Tabla 16.13. Validación con escenarios de negocio

| Escenario | Entrada | Resultado esperado | Evidencia |
|---|---|---|---|
| Inicio de sesión correcto | Usuario y clave válidos | Entra al panel con el menú del rol | Captura V3 |
| Inicio de sesión incorrecto | Clave errónea | Mensaje de error sin revelar datos | Prueba de autenticación |
| Paciente con DNI inválido | DNI de tres dígitos | Error de formato y campo marcado | Captura V3 |
| Agenda con hora inválida | Hora 09:0 | Error de formato y campo marcado | Captura V5 |
| Presupuesto con pieza inválida | Pieza fuera de FDI | Error de pieza y campo marcado | Captura V5 |
| Ficha sin pieza | Guardar hallazgo sin pieza | Error y campo marcado | Captura V6 |
| Cobro por encima del saldo | Monto mayor al saldo del ítem | Bloqueo y mensaje de negocio | CajaServiceTest |
| Cierre con diferencia | Contado distinto al sistema | Exige motivo si supera la tolerancia | CajaServiceTest |

Nota. Elaboración propia. Las capturas V3 a V6 están en docs/capturas_app y se generaron con la aplicación real.

El control de cambios del diseño se apoya en cuatro reglas. Un presupuesto aceptado no se edita: se enmienda con deltas y firma. Un diagnóstico principal no se duplica: se corrige con motivo y constancia. Un cambio de esquema se aplica con script numerado y respaldo. Un cambio de alcance se registra en el historial de decisiones y se refleja en el informe. La enmienda, la corrección del diagnóstico y la unidad de trabajo transaccional son ejemplos de cambios que modificaron el diseño sin romper los invariantes.

## Proveedores externos, producción y liberación

La cláusula 8.4 obliga a controlar los procesos, productos y servicios externos. En Dentrix los proveedores externos son las librerías y la base de datos. No se compran servicios de nube ni se subcontrata desarrollo. La evaluación del proveedor considera madurez, licencia, compatibilidad, soporte y riesgo de seguridad; el control es la versión fijada en el pom.xml, la prueba que la usa y la documentación de la API. La tabla 16.14 es el inventario.

Tabla 16.14. Proveedores externos y control

| Librería | Versión | Uso real | Licencia | Control |
|---|---|---|---|---|
| JavaFX | 25.0.1 | Interfaz y FXML | GPL con Classpath Exception | Versión fijada y pruebas de carga FXML |
| PostgreSQL JDBC | 42.7.4 | Acceso a datos | BSD-2-Clause | Versión fijada y ConexionBDTest |
| HikariCP | 6.3.3 | Pool de conexiones | Apache-2.0 | Versión fijada y cierre del pool |
| Guava | 33.4.0-jre | Joiner y Splitter en CSV | Apache-2.0 | CsvTest de ocho casos |
| Commons Lang3 | 3.17.0 | Validaciones y escapado | Apache-2.0 | ValidacionesTest y CsvTest |
| Apache POI | 5.3.0 | Libro Excel de reportes | Apache-2.0 | ReportesExcelTest de seis casos |
| Logback | 1.5.16 | Registro rotativo | EPL-1.0 y LGPL-2.1 | logback.xml y verificación en ejecución |
| jBCrypt | 0.4 | Hash de contraseñas | ISC | PasswordUtilTest y prueba de login |
| JUnit 5 | 5.11.4 | Pruebas automatizadas | EPL-2.0 | Suite de 141 casos |

Nota. Elaboración propia. Las licencias se declaran según la ficha del proveedor; el control principal es la versión fijada y la prueba que demuestra su uso.

La producción del software se controla con configuración, trazabilidad y preservación. La configuración vive en Git con ramas main, dev, rama/apf3 y feature/flujo-atencion; los cambios se hacen en commits pequeños y descriptivos, con etiquetas en los hitos. La trazabilidad une requisito, regla, prueba y evidencia. La propiedad del cliente son los datos clínicos y financieros: se protegen con roles, BCrypt, auditoría, respaldo y una retención documentada. La preservación se apoya en respaldos fechados y en la relectura del archivo generado. El servicio posterior a la entrega se planifica como mantenimiento correctivo y evolutivo en el ciclo F6.

La liberación tiene un checklist verificable. No se libera si la suite falla, si el Javadoc no compila, si el respaldo no se generó o si el README no coincide con la realidad. La tabla 16.15 recoge el checklist y la evidencia. La versión de trabajo quedó en el commit 6598ff9, con la etiqueta apf3-base en el hito anterior y el pull request #1 como evidencia de revisión.

Tabla 16.15. Checklist de liberación

| Actividad | Criterio | Evidencia | Estado |
|---|---|---|---|
| Suite completa | Cero fallos y omisiones justificadas | 141 casos, 0 fallos, 2 omitidos | Cumplido |
| Esquema verificado | 39 tablas, 14 vistas y 72 disparadores | ConexionBDTest | Cumplido |
| Javadoc | Generación sin errores | docs/javadoc/apidocs | Cumplido |
| Respaldo | pg_dump con relectura | backups/dentrix_pre_flujo_20261028.dump | Cumplido |
| Documentación | README e informe alineados | Repositorio y PDF | Cumplido |
| Seguridad | Reporte de pruebas y hallazgos declarados | Sección de pruebas de seguridad | Cumplido con brechas |
| Etiqueta y commit | Hito identificable | apf3-base y 6598ff9 | Cumplido |

Nota. Elaboración propia. El checklist se ejecuta antes de cada entrega y no se sustituye por una declaración verbal.

Las salidas no conformes se tratan antes de liberar. Una salida no conforme puede ser un defecto, un dato inconsistente, una prueba fallida o una funcionalidad que se revierte. La regla es no ocultarla: se registra, se analiza la causa y se corrige o se declara. La tabla 16.16 resume las salidas no conformes más relevantes y su tratamiento.

Tabla 16.16. Salidas no conformes y tratamiento

| ID | Salida no conforme | Tratamiento | Verificación | Estado |
|---|---|---|---|---|
| NC-01 | El cierre de caja no sumaba los pagos | Cálculo en Java y prueba de arqueo | CajaServiceTest | Cerrado |
| NC-02 | FDI validado con criterios distintos | Unificación en PiezaFdi y CHECK de base | Pruebas de ficha y presupuesto | Cerrado |
| NC-03 | Recepción podía abrir la ficha clínica | Autorizador fail-closed y bloqueo en pantalla | AutorizadorTest y prueba de sala | Cerrado |
| NC-04 | Credenciales dentro del JAR | Declarada; pendiente externalizar la configuración | Revisión de seguridad | Abierto |
| NC-05 | La vista «Hoy» duplicaba la lógica de los módulos | Reversión y decisión de no repetirla | Suite y registro de decisión | Cerrado |

Nota. Elaboración propia. Una salida no conforme no se borra: se documenta y se trata.

## Evaluación del desempeño

La cláusula 9.1 exige medir el desempeño. Dentrix usa el modelo de calidad de producto de ISO/IEC 25010:2023, que organiza la calidad en nueve características. La tabla 16.17 presenta una métrica por característica, el resultado y la evidencia. Cuando no hay medición, se declara; no se inventa un resultado.

Tabla 16.17. Métricas de calidad del producto (ISO/IEC 25010:2023)

| Característica | Métrica | Resultado | Evidencia o estado |
|---|---|---|---|
| Adecuación funcional | RF críticos con prueba | 18 de 18 mapeados | Matriz de trazabilidad y suite |
| Eficiencia de desempeño | Búsqueda de paciente menor a 2 s | Sin línea base | Pendiente de medición en piloto |
| Compatibilidad | Windows 10 y 11 con PostgreSQL 18 | Probado en el equipo de desarrollo | Falta matriz de equipos |
| Capacidad de interacción | Validación en vivo y mensaje por campo | V1 a V6 cerrados | Capturas V3 a V6 |
| Fiabilidad | Fallos de la suite y rollback | 0 fallos; rollback probado | UnidadDeTrabajoTest y casos de uso |
| Seguridad | Consultas parametrizadas y BCrypt | 180 de 180 y 3 de 3 | Análisis estático y consulta a la base |
| Mantenibilidad | Capas, interfaces y Javadoc | 21 interfaces DAO y Javadoc | Arquitectura y sitio Javadoc |
| Flexibilidad | Configuración y portabilidad | JDK 25 y PostgreSQL 18 | Falta externalizar credenciales |
| Seguridad clínica | Reglas R7, R22 y precio congelado | Implementadas y probadas | Pruebas de presupuesto y caja |

Nota. Elaboración propia. La tabla usa las nueve características de ISO/IEC 25010:2023; las celdas sin medida se declaran como pendientes.

La auditoría interna se realizó el 22 de octubre de 2026. Fue una autoevaluación técnica: el responsable del proyecto auditó el código y la base con una lista de comprobación. Esa condición se declara para no atribuirle una independencia que no tuvo. La tabla 16.18 resume los hallazgos. La auditoría fue útil: encontró el defecto del cierre de caja, la duplicación del FDI y las reglas filtradas a la interfaz, y esos hallazgos se convirtieron en acciones correctivas.

Tabla 16.18. Hallazgos de la auditoría interna

| ID | Hallazgo | Evidencia | Acción | Estado |
|---|---|---|---|---|
| A-01 | Servicios con demasiadas responsabilidades | Conteo de líneas y dependencias | Splits en el backlog | Abierto |
| A-02 | FDI duplicado en cuatro lugares | Reglas distintas en ficha, presupuesto, enmienda y caja | Unificación en PiezaFdi | Cerrado |
| A-03 | Cierre de caja sin totales | efectivoSistema, billeterasSistema y totalSistema en cero | Cálculo en Java y prueba | Cerrado |
| A-04 | Reglas de negocio en la interfaz | Caja usaba tratamiento.precio; ejecución replicaba R7 | Decisión movida al servicio | Cerrado |
| A-05 | Traducción de errores por texto | Búsqueda de «R7» y «R22» en el mensaje | Pendiente traducir por SQLSTATE | Abierto |
| A-06 | Control de rol solo en la interfaz | Recepción abría la ficha desde sala de espera | Autorizador en servicios | Cerrado |
| A-07 | Pruebas dependientes de la base viva | 30 de 36 clases usan la base | Pendiente mocks e interfaces | Abierto |

Nota. Elaboración propia a partir de la auditoría del 22 de octubre de 2026. La autoevaluación se declara como limitación.

La revisión por la dirección del proyecto se registró el 25 de octubre de 2026. Sus entradas fueron la auditoría, los objetivos, los riesgos, la suite y el estado del informe. Sus salidas fueron decisiones concretas, no una lista de buenos deseos. La tabla 16.19 las resume.

Tabla 16.19. Decisiones de la revisión por la dirección

| Decisión | Fundamento | Responsable | Estado |
|---|---|---|---|
| Cerrar la validación en vivo V1 a V6 | Los formularios no validaban al salir del campo | Desarrollo | Cumplido |
| Usar POI, Guava, Commons y Logback con uso real | La rúbrica evalúa librerías, no solo dependencias | Desarrollo | Cumplido |
| Producir el informe APF3 con UML, BPMN y anexos | La coherencia documento-código era una brecha | Dirección | Cumplido |
| Trabajar el APF3 de forma individual | Decisión académica y de autoría | Dirección | Cumplido |
| Preparar la sustentación de diez minutos | La rúbrica evalúa la oralidad | Dirección | Pendiente |
| Aplazar splits y traducción de errores al ciclo F6 | No cambian el comportamiento y añaden clases | Dirección | Aplazado |

Nota. Elaboración propia. Las decisiones se tomaron con la evidencia de la auditoría y del estado del proyecto.

## Mejora

La mejora continua se alimenta de cuatro fuentes: la auditoría interna, los defectos de las pruebas, los incidentes de la operación simulada y la revisión por hitos del proyecto. No se espera a que un problema sea grave para registrarlo. La tabla 16.20 recoge las no conformidades y acciones correctivas con su causa raíz, y la tabla 16.21 el backlog de mejora.

Tabla 16.20. No conformidades y acciones correctivas

| ID | No conformidad | Causa raíz | Acción correctiva | Verificación | Estado |
|---|---|---|---|---|---|
| NC-01 | Totales del cierre en cero | El alta del cierre insertaba ceros y nadie los recalculaba | Cálculo en CajaService y prueba de arqueo | Suite de caja | Cerrado |
| NC-02 | FDI inconsistente | Cuatro validaciones copiadas con criterios distintos | PiezaFdi y CHECK de la base | Pruebas de ficha y presupuesto | Cerrado |
| NC-03 | Recepción abría la ficha | El control vivía solo en el menú | Autorizador fail-closed y bloqueo en sala | AutorizadorTest | Cerrado |
| NC-04 | Credenciales en el JAR | Archivo de configuración en la carpeta de recursos | Externalizar la configuración | Revisión de seguridad | Abierto |
| NC-05 | Vista «Hoy» duplicaba lógica | Se intentó una pantalla contenedora | Reversión y decisión de barra por módulo | Suite y registro | Cerrado |

Nota. Elaboración propia. La causa raíz se escribe en términos de proceso, no de culpa.

Tabla 16.21. Backlog de mejora continua

| Acción | Beneficio | Prioridad | Estado |
|---|---|---|---|
| Externalizar credenciales y secretos | Elimina el riesgo de clave en el JAR | Alta | Pendiente |
| Agregar pruebas de sesión y timeout | Cierra una brecha de seguridad | Alta | Pendiente |
| Unificar el mensaje de login | Evita enumeración de usuarios | Media | Pendiente |
| Incorporar mocks y pruebas aisladas | Reduce falsos verdes | Media | Pendiente |
| Traducir errores por SQLSTATE | Menos fragilidad que buscar texto | Media | Pendiente |
| Partir Caja, Ficha y Agenda | Baja el acoplamiento | Baja | Pendiente |
| Implementar R27 con OFRECIDO | Mejora la agenda y el hueco liberado | Media | Pendiente |
| Medir tiempos de respuesta | Da línea base a eficiencia | Media | Pendiente |
| Ocultar acciones por rol en la interfaz | Completa la seguridad de la UI | Media | Pendiente |

Nota. Elaboración propia. El backlog se prioriza por riesgo y por impacto en el usuario, no por preferencia técnica.

La tendencia de la suite es la evidencia más simple de mejora: 74 casos al cierre de la auditoría, 113 al cerrar F4, 119 al cerrar el control de rol y 141 al cerrar la unidad de trabajo transaccional. El aumento no es un número: cada tramo agregó pruebas de rollback, concurrencia, autorización y validación. La lección aprendida es que la calidad no se demuestra con una captura, sino con un historial y una suite que se puede volver a ejecutar.

## Reporte de pruebas de seguridad

El tema de la semana 14 es la prueba de seguridad. Este reporte sigue la estructura de ISO/IEC/IEEE 29119-3:2021 y usa como referencia técnica el OWASP Top 10:2021 y el OWASP ASVS 5.0.0. No se declara una auditoría de seguridad externa ni un escaneo automatizado de aplicación; se declaran las pruebas realizadas, el resultado y las brechas. El alcance cubre autenticación, autorización, inyección, criptografía, configuración, registro, auditoría, respaldo y tratamiento de errores.

La estrategia combinó cuatro técnicas. La revisión estática buscó consultas concatenadas, secretos y trazas. Las pruebas unitarias ejercitaron autenticación, hash, autorizador y validaciones. Las pruebas de caja negra recorrieron el login, la ficha, la caja y el cierre con datos de demo. La verificación de base comprobó los hashes almacenados, los conteos del esquema y la auditoría. La tabla 16.22 presenta los casos ejecutados.

Tabla 16.22. Casos de prueba de seguridad

| ID | Control | Técnica | Resultado esperado | Resultado | Evidencia |
|---|---|---|---|---|---|
| ST-01 | Login válido | Caja negra | Entra y muestra el menú del rol | Pasa | Captura V3 |
| ST-02 | Login con clave errónea | Caja negra | Mensaje genérico sin datos | Pasa | AutenticacionServiceTest |
| ST-03 | Bloqueo tras tres intentos | Unitaria | Cuenta bloqueada quince minutos | Pasa | AutenticacionServiceTest |
| ST-04 | Usuario inactivo | Caja negra | No revela el estado antes de la clave | Falla | Revisión de login |
| ST-05 | Recepción abre ficha | Caja negra | Se bloquea y explica el motivo | Pasa | SalaEsperaController |
| ST-06 | Recepción llama al servicio | Unitaria | El autorizador deniega | Pasa | AutorizadorTest |
| ST-07 | Administrador total | Unitaria | Puede todas las acciones | Pasa | AutorizadorTest |
| ST-08 | Inyección SQL estática | Revisión | Cero concatenaciones | Pasa | 180 PreparedStatement, 0 Statement |
| ST-09 | Inyección SQL de entrada | Caja negra | El valor se trata como dato | Pasa | Consultas parametrizadas |
| ST-10 | Hash de contraseña | Unitaria | No contiene la clave y verifica | Pasa | PasswordUtilTest |
| ST-11 | Contraseñas en la base | Consulta | Cero en texto plano | Pasa | 3 de 3 con BCrypt |
| ST-12 | Auditoría append-only | Base | No se puede borrar la bitácora | Pasa | Disparador tr_auditoria_no_delete |
| ST-13 | Respaldo y relectura | Operación | El archivo se genera y se puede leer | Pasa | pg_dump y relectura |
| ST-14 | Secretos en el JAR | Revisión | La clave no viaja en el artefacto | Falla | config.properties en recursos |
| ST-15 | Registro en DEBUG | Revisión | Producción en INFO | Falla | logback.xml |
| ST-16 | Traza de error al usuario | Revisión | Mensaje de negocio, sin pila | Pasa | Traducción de errores |
| ST-17 | Expiración de sesión | Revisión | La sesión caduca por inactividad | Falla | SesionActual en memoria |
| ST-18 | Bloqueo de cuenta ajeno | Análisis | No permite denegar servicio a terceros | Riesgo | Política de tres intentos |

Nota. Elaboración propia. «Pasa» significa que el control se observó; «Falla» significa que la brecha existe y se declara; «Riesgo» significa que el control mitiga pero no elimina.

Los hallazgos se clasificaron por probabilidad e impacto. La tabla 16.23 los resume con la acción propuesta. Los dos primeros son los de mayor prioridad: la clave de base dentro del JAR y la sesión sin expiración. Ninguno de los dos se oculta: se declaran como brechas de la versión y se incluyen en el backlog. Los controles positivos también se declaran: cero consultas concatenadas, cero contraseñas en claro, autorizador fail-closed, auditoría no borrable y respaldo verificado.

Tabla 16.23. Hallazgos de seguridad y acciones

| ID | Hallazgo | Severidad | Acción | Estado |
|---|---|---|---|---|
| F-01 | Credenciales dentro del JAR | Alta | Externalizar la configuración y usar variables de entorno | Abierto |
| F-02 | Sesión sin expiración por inactividad | Media | Agregar temporizador y cierre de sesión | Abierto |
| F-03 | Registro de la aplicación en DEBUG | Baja | Subir a INFO en producción | Abierto |
| F-04 | Bloqueo de cuenta ajeno con tres intentos | Media | Evaluar desbloqueo administrativo y alerta | Abierto |
| F-05 | Enumeración de usuarios por estado inactivo | Media | Unificar el mensaje de error | Abierto |
| F-06 | Ausencia de escaneo automatizado | Media | Incorporar ZAP o SonarQube en el siguiente ciclo | Planificado |

Nota. Elaboración propia. La severidad combina probabilidad e impacto; las brechas abiertas tienen acción en el backlog.


![Figura 16.4. Matriz de acceso por rol (RBAC) de M9.1: Administrador, Odontólogo y Recepción.](figuras/fig_rbac.png)

El reporte concluye con una valoración equilibrada. La aplicación protege los dos activos que más importan al negocio: el dato clínico y el dinero. Lo hace con autorización en servicios, consultas parametrizadas, BCrypt, auditoría y respaldo. No es un sistema «100 % seguro» y no se presenta como tal: tiene brechas de configuración, sesión y registro que se corregirán en el siguiente ciclo. Esa honestidad es parte del SGC: una no conformidad declarada vale más que una promesa incumplida.

## Conclusiones del capítulo

El SGC de Dentrix está alineado con ISO 9001:2026 y se apoya en evidencias verificables: 39 tablas, 14 vistas, 72 disparadores, 36 modelos, 21 interfaces DAO, 14 servicios, 13 controladores, 17 pantallas y 141 casos de prueba. La alineación no es una certificación; es una forma de trabajar que deja rastro y permite que otra persona audite el producto.

Las fortalezas son la trazabilidad entre requisito, regla, prueba y commit; la integridad del dato clínico y financiero; la autorización fail-closed; la auditoría append-only; y la cultura de declarar las brechas. Las brechas son la configuración de secretos, la sesión sin expiración, el registro en DEBUG, la ausencia de mocks, la falta de línea base de rendimiento y la validación formal con los odontólogos en la clínica.

El siguiente ciclo (F6) debe cerrar esas brechas y mantener lo que funciona: la suite en verde, el respaldo verificado, la revisión por la dirección y la costumbre de convertir cada hallazgo en una acción con dueño y fecha. La calidad no se logra con un capítulo; se logra cuando el capítulo se puede volver a comprobar.

# Referencias

Congreso de la República del Perú. (2011). *Ley N.° 29733, Ley de Protección de Datos Personales*. Diario Oficial El Peruano.

IEEE. (1998). *IEEE Std 830-1998, IEEE Recommended Practice for Software Requirements Specifications*. Institute of Electrical and Electronics Engineers.

International Organization for Standardization. (2017). *ISO/IEC/IEEE 12207:2017, Systems and software engineering — Software life cycle processes*. ISO.

International Organization for Standardization. (2018). *ISO/IEC/IEEE 90003:2018, Software engineering — Guidelines for the application of ISO 9001:2015 to computer software*. ISO.

International Organization for Standardization. (2021). *ISO/IEC/IEEE 29119-3:2021, Software and systems engineering — Software testing — Part 3: Test documentation*. ISO.

International Organization for Standardization. (2023). *ISO/IEC 25010:2023, Systems and software engineering — Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model*. ISO.

International Organization for Standardization. (2026). *ISO 9001:2026, Quality management systems — Requirements*. ISO.

Ministerio de Salud del Perú. (2018). *NTS N.° 139-MINSA/2018/DGAIN, Norma Técnica de Salud para la Gestión de la Historia Clínica* (R.M. N.° 214-2018/MINSA). MINSA.

Ministerio de Salud del Perú. (2022). *NTS N.° 188-MINSA/DGIESP-2022, Norma Técnica de Salud para el Uso del Odontograma* (R.M. N.° 559-2022-MINSA). MINSA.

OWASP Foundation. (2021). *OWASP Top 10:2021*. https://owasp.org/Top10/

OWASP Foundation. (2025). *OWASP Application Security Verification Standard 5.0.0*. https://owasp.org/www-project-application-security-verification-standard/

Project Management Institute. (2021). *A guide to the project management body of knowledge (PMBOK guide)* (7.ª ed.). PMI.

Vicente Guadalupe, M. F. (2026). *Informe APF3 Dentrix* (versión 2) [Documento de trabajo]. Curso Integrador I: Sistemas Software, Universidad Tecnológica del Perú.

Vicente Guadalupe, M. F. (2026). *clinica-dental-agenda* [Repositorio de código]. GitHub. https://github.com/maick7747/clinica-dental-agenda

**Anexo A. Matriz de trazabilidad de requisitos**

Tabla A.1. Trazabilidad entre requerimiento, regla, prueba y evidencia

| RF | Regla o proceso | Prueba o verificación | Evidencia |
|---|---|---|---|
| RF-01 Inicio de sesión | RNF-01 y matriz M9.1 | AutenticacionServiceTest, AutorizadorTest y PasswordUtilTest | Paquete seguridad y commit 6598ff9 |
| RF-02 Registro de pacientes | P1 y R22 | PacienteServiceTest y PacientesFxmlTest | PacienteService y sql/18 |
| RF-03 Ficha y odontograma | P2 y NTS 188 | FichaClinicaServiceTest y FichaClinicaFxmlTest | OdontogramaView y sql/01 |
| RF-04 Gestión de citas | P1 y R24 | AgendaServiceTest, AgendaExtraServiceTest y AgendaFxmlTest | AgendaService y sql/15 |
| RF-05 Control de tratamientos | P3 y P4 | PresupuestoServiceTest y CajaServiceTest | v_saldo_item y sql/02 |
| RF-06 Reportes de ingresos | P5 y P6 | ReporteServiceTest, ReportesExcelTest y ReportesFxmlTest | ReporteService y POI |
| RF-07 Búsqueda e historial | P2 | PacienteServiceTest y FichaClinicaServiceTest | FichaClinicaDAO |
| RF-08 Presupuesto versionado | P3 y R22 | PresupuestoServiceTest y PresupuestoFxmlTest | sql/02 y sql/06 |
| RF-09 Aceptación y consentimiento | R7 y P3 | PresupuestoServiceTest | firmarConsentimiento y sql/02 |
| RF-10 Ejecución de sesiones | P4 | EjecucionServiceTest y EjecucionFxmlTest | sql/12 |
| RF-11 Laboratorio y lote | P4, R18 y R19 | LaboratorioServiceTest | sql/14 |
| RF-12 Tarifario con vigencia | P3 y P5 | TarifarioServiceTest | sql/05 y v_precio_vigente |
| RF-13 Enmienda del plan | P3 y R22 | EnmiendaServiceTest | sql/03, sql/10 y sql/11 |
| RF-14 Comprobante y pago | P5 | CajaServiceTest y ComprobanteServiceTest | sql/16b |
| RF-15 Cierre de caja | P6 | CajaServiceTest | sql/20 y CierreCajaService |
| RF-16 Espera y recordatorios | P1 | AgendaExtraServiceTest | sql/15 |
| RF-17 Reportes en Excel | P5 y P6 | ReportesExcelTest | ReportesExcel y POI |
| RF-18 Auditoría y anulación | R22 y P5 | CajaServiceTest | auditoria, sql/16b y sql/20 |

Nota. Elaboración propia. La matriz une cada requerimiento con la regla que lo gobierna, la prueba que lo verifica y el artefacto donde vive.
