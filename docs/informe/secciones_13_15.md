# 13. Modelo de base de datos (PostgreSQL)

## 13.1 Evolución del modelo y agrupación por dominio

La persistencia reside en la base dentrix, esquema dentrix, sobre PostgreSQL 18. El modelo v2 cerró en **14 tablas** —trece entidades y la tabla de unión ficha_diagnostico— y las migraciones aditivas de octubre de 2026 llevaron la versión v3 a **39 tablas**, **14 vistas** y **72 triggers**. Los scripts 02 a 20 agregan tablas, tipos, restricciones y disparadores sin rehacer el núcleo; las 25 tablas nuevas responden a procesos ya aprobados. Las migraciones se aplicaron con respaldo .dump y verificación de conteos.

Las 39 tablas se agrupan en ocho dominios que siguen la secuencia del negocio: seguridad, parámetros y auditoría; pacientes y agenda; historia clínica; catálogo y precios; plan y presupuesto; ejecución; laboratorio; y cobranza y caja. El eje es presupuesto_item, que nace en el plan y avanza por aceptación, ejecución, facturación e imputación sin cambiar de identidad.

[[TABLA:Tablas por dominio]]

| Dominio | Tablas | N.º |
| --- | --- | --- |
| Seguridad, parámetros y auditoría | rol, usuario, consultorio, configuracion, auditoria | 5 |
| Pacientes y agenda | paciente, cita, cita_historial, lista_espera, recordatorio, consentimiento_datos | 6 |
| Historia clínica | ficha_clinica, ficha_diagnostico, historial_diagnostico_principal, hallazgo_dental, diagnostico_cie10 | 5 |
| Catálogo y precios | tratamiento, tarifario, tarifario_item | 3 |
| Plan, presupuesto y consentimiento | presupuesto, presupuesto_item, aceptacion, consentimiento, enmienda, enmienda_item | 6 |
| Ejecución clínica | ejecucion_item, evolucion, control_post, cierre_plan | 4 |
| Laboratorio e insumos | insumo, lote_insumo, consumo_lote, orden_laboratorio, control_laboratorio | 5 |
| Cobranza y caja | pago, comprobante_item, imputacion, plan_tratamiento, cierre_caja | 5 |

Nota. Elaboración propia. Los ocho dominios suman 39 tablas.

## 13.2 Vistas, disparadores e integridad

Las catorce vistas son proyecciones de lectura: seis nacieron para reportes y ocho para el plan, el precio, las sesiones y la trazabilidad, de modo que la interfaz no recalcula por su cuenta. La integridad se impone con unicidad, columnas generadas, una exclusión GiST que impide solapar citas por consultorio, odontólogo y paciente, y un índice único parcial que factura cada ítem una sola vez.

Los **72 triggers** se reparten en siete familias: seis del esquema original, veinticuatro de presupuesto, enmienda y tarifario, uno de imputación, doce de ejecución, doce de laboratorio, cinco de agenda y doce de comprobante y auditoría. Bloquean el borrado, congelan lo firmado y rechazan transiciones inválidas.

[[TABLA:Vistas y reglas de integridad]]

| Vista o familia de disparadores | Elementos | Qué resuelve |
| --- | --- | --- |
| Cartera | v_saldos_paciente, v_saldo_item | Saldo por paciente y por ítem sobre el monto neto |
| Panel | v_kpis_dashboard, v_no_show | Citas, recaudado, deudores y ausentismo |
| Producción | v_ranking_tratamientos, v_productividad_odontologo | Unidades cobradas y atenciones por profesional |
| Ingresos | v_ingresos_mes | Recaudación por mes y modalidad |
| Plan vigente | v_plan_tratamiento, v_plan_vigente, v_enmienda_resumen | Ítems vigentes, estado derivado y deltas |
| Apoyo operativo | v_precio_vigente, v_sesiones_item, v_consumo_trazable, v_ordenes_abiertas | Precio a la fecha, sesiones, lote y órdenes |
| Base original (6) | diagnóstico único, derivación, abono, saldo, recálculo, fondo | Reglas de ficha, cobro y arqueo |
| Presupuesto, enmienda y tarifa (24) | no borrado, inmutabilidad, R7, R20, R21, numeración y firma | Oferta aceptada, precio congelado y enmienda |
| Imputación (1) | imputacion_valida | El pago no supera el saldo del ítem |
| Ejecución (12) | sesión, evolución, control y cierre | Sesión n de m, firma y cierre del plan |
| Laboratorio (12) | lote, consumo, orden y calidad | Trazabilidad del insumo y entrega |
| Agenda (5) | cita_historial, reprogramación, no borrado | Conserva la cita original y registra el cambio |
| Comprobante y auditoría (12) | detalle, emisión, anulación, bitácora | Numera al emitir, anula con motivo y audita |

Nota. Elaboración propia con base en los scripts 01 a 20. Las familias de disparadores suman 72.

## 13.3 Decisiones de modelado y verificación

Cuatro decisiones explican el esquema. El **precio congelado** usa un tarifario versionado: el precio vive en tarifario_item, sube con una versión fechada y se copia al ítem al aceptar; la columna precio de tratamiento queda como legado oculto. La **enmienda** no reescribe el presupuesto: registra deltas AGREGAR o ANULAR y solo firmar_enmienda() mueve el encabezado, reparte el descuento y aplica el cambio; no se anula un ítem pagado ni ejecutado. La **imputación topada** impide anticipos: imputacion_valida() compara cada pago con el saldo del ítem y rechaza el exceso. El criterio **append-only** bloquea el borrado en tablas sensibles, anula con motivo y guarda el estado anterior y posterior en JSONB; además, comprobante, pago e imputación son objetos distintos y el saldo siempre se calcula.

La verificación incluyó casos duros: una boleta de dos líneas recalculó su monto en S/ 150,00; un abono de S/ 10 sobre S/ 160 dejó saldo de S/ 150,00 y estado PARCIAL; y se rechazaron la facturación sin derivación aceptada, el Yape sin número de operación y un segundo diagnóstico principal. Los ocho guiones de sql/pruebas ejecutan sus casos con ROLLBACK.

Se declaran cuatro brechas. Las 32 líneas históricas de plan_tratamiento no se migraron porque 29 ya estaban cobradas y 17 pagos no tienen detalle de ítem. hallazgo_dental guarda el estado vigente por pieza, no un historial, por lo que el append-only se cumple en la auditoría y en el historial del diagnóstico principal, pero no en una tabla de evolución del odontograma. El README todavía indica 14 tablas y el nombre dentrix_db. Y quedan fuera de alcance la nota de crédito, los reversos, los anticipos, los convenios, la comisión de tarjeta, la operación multi-sede y el CDR.

[[FIGURA:der_core|Modelo entidad-relación del núcleo de identidad, pacientes, agenda y ficha]]
[[HORIZONTAL]]

El modelo físico se presenta en tres vistas parciales que comparten las claves de paciente, ficha y presupuesto, por lo que pueden leerse como un solo diagrama.

[[FIGURA:der_clinico|Modelo entidad-relación del bloque clínico, la ejecución y el laboratorio]]
[[FIGURA:der_cobranza|Modelo entidad-relación del bloque de cobranza, precios, agenda y auditoría]]

[[VERTICAL]]

# 14. Arquitectura del sistema

## 14.1 Capas y componentes

El aplicativo es un cliente de escritorio JavaFX 25.0.1 con vistas FXML sobre JDK 25, construido con Maven y conectado a PostgreSQL 18 por JDBC con un pool HikariCP. Se organiza en doce paquetes bajo pe.edu.utp.dentrix y suma **13 controladores**, **14 servicios**, **21 interfaces DAO con 22 implementaciones**, **36 modelos**, 9 DTO, 6 utilidades, 4 clases de configuración, 9 clases de interfaz con 2 de validación y una excepción de dominio.

La arquitectura se ordena en capas con dependencia descendente: presentación reúne vistas, controladores y componentes; negocio, los servicios que ejecutan los casos de uso; persistencia, los DAO con SQL y transacciones; dominio, modelos y DTO; transversal, utilidades y excepción; e infraestructura, configuración, pool y sesión. La vista no contiene SQL, el dominio no conoce a las demás capas y solo la persistencia abre conexiones. El cableado ocurre en un punto: AppContext construye los DAO, inyecta dependencias y expone catorce servicios, mientras TareasFX traslada el trabajo pesado a un hilo de fondo para no bloquear la interfaz.

[[FIGURA:paquetes|Arquitectura por capas y dependencias entre paquetes]]
[[FIGURA:componentes|Diagrama de componentes y dependencias del sistema]]

## 14.2 MVC y patrón DAO

El patrón MVC separa declaración, comportamiento y dato. El controlador valida el formato, invoca al servicio y refresca la tabla; no calcula saldos ni decide reglas. El servicio coordina el caso de uso y el DAO traduce el modelo a SQL. Esa división permitió agregar la validación en vivo a seis pantallas sin tocar la lógica de negocio.

[[TABLA:Componentes del patrón MVC]]

| Capa | Componentes | Responsabilidad | Evidencia |
| --- | --- | --- | --- |
| Modelo | model (36), dto (9) | Representar tablas y proyecciones | Presupuesto, PresupuestoItem, Pago, KpiDia |
| Vista | 13 FXML, ui (9), ui.validacion (2) | Declarar controles, dibujar el odontograma y mostrar errores | agenda.fxml, OdontogramaView, CampoValidado |
| Controlador | controller (13) | Traducir eventos, validar formato, delegar y refrescar | CajaController, PresupuestoController |
| Servicio | service (14) | Ejecutar el caso de uso y ordenar las reglas | CajaService, PresupuestoService |

Nota. Elaboración propia. El servicio no pertenece al MVC estricto, pero se incluye porque concentra la lógica que el controlador no debe tener.

El patrón DAO aplica una interfaz por agregado y su implementación JDBC. Las 21 interfaces permiten depender de un contrato, y las 22 implementaciones concentran consultas parametrizadas, transacciones y traducción de errores. Una de ellas, ReporteDAOImpl, no tiene interfaz porque solo lee vistas de reportes; se declara como asimetría menor.

[[TABLA:Interfaces DAO e implementaciones]]

| Interfaz | Implementación | Datos que atiende |
| --- | --- | --- |
| RolDAO | RolDAOImpl | rol |
| UsuarioDAO | UsuarioDAOImpl | usuario |
| ConsultorioDAO | ConsultorioDAOImpl | consultorio |
| ConfiguracionDAO | ConfiguracionDAOImpl | configuracion |
| PacienteDAO | PacienteDAOImpl | paciente |
| CitaDAO | CitaDAOImpl | cita, cita_historial |
| AgendaExtraDAO | AgendaExtraDAOImpl | lista_espera, recordatorio, consentimiento_datos |
| FichaClinicaDAO | FichaClinicaDAOImpl | ficha_clinica |
| FichaDiagnosticoDAO | FichaDiagnosticoDAOImpl | ficha_diagnostico, historial_diagnostico_principal |
| HallazgoDentalDAO | HallazgoDentalDAOImpl | hallazgo_dental |
| DiagnosticoCie10DAO | DiagnosticoCie10DAOImpl | diagnostico_cie10 |
| TratamientoDAO | TratamientoDAOImpl | tratamiento |
| TarifarioDAO | TarifarioDAOImpl | tarifario, tarifario_item |
| PresupuestoDAO | PresupuestoDAOImpl | presupuesto, presupuesto_item, aceptacion, consentimiento |
| EnmiendaDAO | EnmiendaDAOImpl | enmienda, enmienda_item |
| PlanTratamientoDAO | PlanTratamientoDAOImpl | plan_tratamiento |
| PagoDAO | PagoDAOImpl | pago, imputacion |
| ComprobanteDAO | ComprobanteDAOImpl | comprobante_item, documento |
| CierreCajaDAO | CierreCajaDAOImpl | cierre_caja |
| EjecucionDAO | EjecucionDAOImpl | ejecucion_item, evolucion, control_post, cierre_plan |
| LaboratorioDAO | LaboratorioDAOImpl | insumo, lote_insumo, consumo_lote, orden_laboratorio, control_laboratorio |

## 14.3 Principios SOLID y ciclos TDD

Los cinco principios se verifican en decisiones concretas y no en una declaración de intenciones.

[[TABLA:Principios SOLID y su evidencia en el código]]

| Principio | Aplicación | Evidencia |
| --- | --- | --- |
| Responsabilidad única | El escapado CSV salió del controlador a Csv; la notación FDI se unificó en PiezaFdi | Commit b90284e y corrección de las cuatro validaciones de pieza |
| Abierto y cerrado | El tarifario agrega versiones sin modificar el cobro; M10 a M13 se añadieron como servicios y DAO nuevos | Scripts 02 y 12 a 16, y servicios de presupuesto, ejecución y laboratorio |
| Sustitución de Liskov | Toda implementación JDBC respeta el contrato de su interfaz | 21 interfaces y 22 implementaciones |
| Segregación de interfaces | Se prefieren contratos pequeños por agregado antes que un DAO único | dao y dao.impl |
| Inversión de dependencias | Los servicios reciben DAO por constructor; AppContext cablea y ConexionBD centraliza el pool | Constructores de CajaService y PresupuestoService |

Nota. Deuda declarada: tres servicios superan las 580 líneas —CajaService ronda las 860 y ocho dependencias— y la traducción de errores SQL se repite en varios servicios.

El desarrollo siguió ciclos ROJO y VERDE visibles en el historial. CsvTest se escribió antes de la implementación (4611404, ROJO) y se resolvió con Commons Lang3 (7798a7a, VERDE); las dieciocho reglas de validación siguieron el mismo orden (1fbf5c8 y f6b2d8e). La validación en vivo encadenó cinco pares: CampoValidado y Formulario (c0add7d y bfe4982), login y pacientes (84b728b y 37202cc), usuarios y caja (4907905 y e2085bf), agenda, presupuesto y configuración (e9bbb48 y cbd2019) y ficha clínica (99123a0 y 7e4e692). En recursos, el libro Excel se escribió primero con un stub que lanzaba excepción (68b920a) y luego con Apache POI (41a0871); Guava repitió el patrón en Csv.fila y Csv.campos (a99bfed y 264a28c), y la interfaz de exportación cerró con ed72154 y 67b767f. El rojo se reconstruyó ejecutando el estado con la excepción antes de commitear. La suite final reporta **113 pruebas, 2 omitidas de forma intencional**, y las omitidas generan capturas, no validan reglas.

## 14.4 Recursos, documentación y modelos

Cada librería tiene un uso localizable y una prueba o artefacto que lo respalda; la versión se fija en el pom.xml y la evidencia se reproduce con Maven.

[[TABLA:Librerías, versiones y uso real en el código]]

| Librería | Versión | Uso real | Evidencia |
| --- | --- | --- | --- |
| JavaFX controls y FXML | 25.0.1 | Vistas y componentes de escritorio | 13 FXML y clases ui |
| Driver PostgreSQL | 42.7.4 | Conexión JDBC al esquema dentrix | ConexionBD y DAO |
| HikariCP | 6.3.3 | Pool de cinco conexiones, espera de 10 s | ConexionBD y ConexionBDTest |
| Apache POI | 5.3.0 | Libro Excel de cuatro hojas | ReportesExcel y ReportesExcelTest |
| Google Guava | 33.4.0-jre | Joiner y Splitter del CSV | Csv.fila y Csv.campos, CsvTest |
| Commons Lang3 | 3.17.0 | Reglas de validación y escapado | Validaciones y Csv.campo, ValidacionesTest |
| Logback | 1.5.16 | Consola y archivo rotativo de 5 MB, siete días | logback.xml, DentrixApp, ConexionBD |
| jBCrypt | 0.4 | Hash y verificación con coste 10 | PasswordUtil y PasswordUtilTest |
| JUnit Jupiter | 5.11.4 | Pruebas automatizadas y capturas | 113 ejecutadas y 2 omitidas |

Nota. Elaboración propia a partir del pom.xml y de las clases que usan cada dependencia.

La documentación se genera con el plugin de Javadoc 3.11.2 en release 25, sin marca de tiempo y con doclint desactivado; el sitio se publica en docs/javadoc/apidocs/index.html y describe doce paquetes mediante package-info, además de 25 clases y sus métodos públicos. El modelo de clases refleja las 39 tablas con 36 clases: algunas tablas comparten clase —pago representa documento y abono— y algunos modelos son proyecciones de reporte. La secuencia de cobro recorre la boleta desde los ítems cobrables hasta el abono con imputación, y los estados separan el ciclo del documento del ciclo del pago: anular no borra y pagar no renumera.

[[FIGURA:javadoc_index|Sitio Javadoc generado con los doce paquetes del proyecto]]
[[FIGURA:clases|Modelo de clases del dominio Dentrix]]
[[FIGURA:secuencia_cobro|Secuencia de emisión de boleta e imputación del pago]]
[[FIGURA:estados|Estados del comprobante y del pago]]

La arquitectura resuelve un problema verificable: permite cambiar una pantalla sin reescribir reglas y una consulta sin tocar la interfaz. Esa separación se comprueba en las pruebas de carga de FXML, en las pruebas de servicio contra la base real y en la sustitución de implementaciones DAO. También declara sus límites: no hay interfaces de servicio porque no aportaban sustitución real, y los servicios grandes se mantienen como deuda declarada antes que como un refactor a medias.

# 15. Seguridad en el sistema

## 15.1 Autenticación y control de acceso

La seguridad es transversal: protege datos sensibles según la Ley 29733 y la custodia documental de la NTS 139-MINSA con autenticación, autorización, validación, auditoría y respaldo en capas distintas.

Las contraseñas se almacenan con BCrypt, coste 10 y sal por usuario, de modo que dos claves iguales producen hashes distintos; la verificación se delega en la biblioteca. El alta y el cambio de clave exigen ocho caracteres y el servicio bloquea la cuenta quince minutos tras tres intentos fallidos, reactiva el bloqueo vencido y registra el último acceso. La sesión vive en memoria en SesionActual y la clave no se escribe en la bitácora ni en el registro.

La autorización usa tres roles —Administrador, Odontólogo y Recepción— en dos puntos: el menú oculta los módulos no utilizados y algunos servicios verifican la operación. El descuento exige motivo, autorizador identificado y rol Administrador.

[[TABLA:Matriz de acceso por rol]]

| Módulo | Administrador | Odontólogo | Recepción |
| --- | --- | --- | --- |
| Panel de control | Sí | Sí | Sí |
| Sala de espera | Sí | Sí | Sí |
| Pacientes | Sí | No | Sí |
| Agenda | Sí | Sí | Sí |
| Ficha clínica | Sí | Sí | No |
| Caja y cierre | Sí | No | Sí |
| Reportes | Sí | No | No |
| Usuarios | Sí | No | No |
| Configuración y datos | Sí | No | No |
| Presupuesto | Sí | Sí | Sí, vista comercial |
| Ejecución y laboratorio | Sí | Sí | No |

Nota. Elaboración propia.

La matriz declara una brecha: el control es de visibilidad en la interfaz, con verificaciones puntuales en el servicio, no una capa de autorización por operación. Quien invocara el servicio directamente no encontraría todas las barreras, y ninguna prueba recorre la matriz rol por rol.

## 15.2 Protección de datos y consultas

Todas las consultas usan PreparedStatement con marcadores; ninguna concatena valores del usuario. Los DAO cierran recursos con try-with-resources y abren transacción cuando afectan varias tablas, como el abono con imputaciones. Los errores de PostgreSQL se traducen a mensajes de negocio, aunque los disparadores exponen el identificador del registro.

La validación se reparte en tres capas: la interfaz comprueba formato y presencia con siete reglas —requerido, documento, teléfono, entero, monto, usuario y fecha no futura— y revalida al escribir; el servicio comprueba estado, pertenencia y coherencia; la base impone CHECK, UNIQUE, EXCLUDE, columnas generadas y disparadores.

[[TABLA:Mecanismos de seguridad]]

| Mecanismo | Implementación | Evidencia y límite |
| --- | --- | --- |
| Hash de contraseña | BCrypt con sal y coste 10 | PasswordUtil y dos pruebas; sin política de rotación |
| Bloqueo de cuenta | Tres intentos, quince minutos, reactivación automática | AutenticacionService y su prueba |
| Control por rol | Menú por rol y verificación en servicios sensibles | Matriz de acceso; falta autorización por operación |
| Consultas parametrizadas | PreparedStatement en los DAO | Revisión del código; sin prueba de inyección |
| Validación en vivo | Siete reglas, CampoValidado y Formulario | Capturas V3 a V6 y pruebas de reglas |
| Integridad en la base | CHECK, UNIQUE, EXCLUDE y 72 disparadores | Scripts 01 a 20 y pruebas con ROLLBACK |
| Auditoría | Tabla append-only con estados en JSONB | Seis tablas auditadas; el usuario queda nulo |
| Secretos | config.properties fuera del repositorio | .gitignore y plantilla sin claves |
| Respaldo | pg_dump desde la aplicación y .dump antes de migrar | BackupService y verificación de lectura |

Nota. Elaboración propia. La columna de límite declara lo que el mecanismo no cubre en esta versión.

## 15.3 Auditoría, secretos, respaldo y pruebas

La tabla auditoria registra tabla, operación, identificador, fecha y los estados anterior y posterior en JSONB. Seis tablas sensibles tienen disparadores de auditoría y otro impide borrar la bitácora. El historial de la cita conserva la original y registra la reprogramación con motivo.

config.properties está en .gitignore y su plantilla solo contiene parámetros y una clave de ejemplo. Logback escribe en consola y en archivo rotativo de 5 MB con siete días, sin credenciales. BackupService ejecuta pg_dump, comprueba ruta, código de salida y relectura, y las migraciones mayores dejaron un .dump fechado.

Las pruebas de seguridad son acotadas pero verificables: PasswordUtilTest comprueba que el hash no contiene la clave y que la verificación distingue la correcta; AutenticacionServiceTest cubre el login y el bloqueo tras tres fallos; las pruebas de validación cubren las siete reglas y las pantallas V3 a V6; y ConexionBDTest falla si el esquema no conserva 39 tablas, 14 vistas, 72 disparadores y 36 modelos. Quedan como brecha las pruebas de inyección, la cobertura rol por rol y la identificación del usuario: los disparadores leen dentrix.usuario, pero la capa JDBC no la fija y usuario_id queda nulo.

[[TABLA:Práctica insegura frente a práctica segura]]

| Práctica insegura | Práctica segura aplicada | Dónde se verifica |
| --- | --- | --- |
| Guardar la clave en texto plano | Hash BCrypt con sal por usuario | PasswordUtil y su prueba |
| Concatenar datos en el SQL | PreparedStatement con marcadores | DAO de las 21 interfaces |
| Confiar solo en la pantalla | Tres capas: interfaz, servicio y base | Validaciones, servicios y triggers |
| Borrar filas para corregir | Anular con motivo y bitácora append-only | Disparadores de no borrado y auditoria |
| Dejar credenciales en el repositorio | config.properties ignorado y plantilla sin claves | .gitignore y archivo de ejemplo |
| Un solo rol para todo el personal | Rol en sesión y verificación en servicios sensibles | SesionActual y matriz de acceso |

Nota. Elaboración propia. La comparación resume decisiones aplicadas, no un estándar certificado.

El valor del conjunto es que reduce el riesgo en los dos puntos donde el consultorio perdía control: la clave compartida y el registro alterable. La seguridad no vuelve infalible al sistema, pero acota el acceso por rol, impide destruir el dato clínico y permite reconstruir el dinero desde el documento hasta la imputación.
