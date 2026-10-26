# 7. Alternativas de solución

Se evaluaron tres alternativas con criterios derivados del requisito académico de programar en Java al menos el cincuenta por ciento del código, de la operación —una sede, dos consultorios y una caja— y del plazo de dieciocho semanas: lenguaje, persistencia, dependencia de red, costo y control del dato clínico.

- **Alternativa A. Escritorio con JavaFX:** cliente nativo con JavaFX 25.0.1 y FXML sobre JDK 25, Maven y PostgreSQL 18 local. Concentra el cien por ciento del código en Java y separa vista, controlador y acceso a datos con MVC.
- **Alternativa B. Web con Spring Boot y React:** backend Java y cliente en navegador, con base de datos en la nube. Cumple el requisito en el servidor, pero exige internet permanente y un costo mensual de infraestructura.
- **Alternativa C. Web con PHP y MySQL:** desarrollo sobre hospedaje compartido. Su costo inicial es bajo, aunque no utiliza Java y ofrece menor control de las transacciones concurrentes.

[[TABLA:Comparación de alternativas]]

| Criterio | A: escritorio JavaFX | B: web Spring Boot y React | C: web PHP y MySQL |
| --- | --- | --- | --- |
| Código Java | 100 % | 60 %, solo en el servidor | 0 %; incumple el requisito |
| Persistencia | PostgreSQL 18 local | PostgreSQL en la nube | MySQL local o remoto |
| Dependencia de red | Opera sin internet | Requiere internet y servidor | Requiere servidor y hospedaje |
| Costo operativo | Sin pago recurrente | Alto, mensual | Medio, anual |
| Complejidad y plazo | Media, una sola tecnología | Alta, dos ecosistemas | Baja, fuera del curso |
| Control del dato clínico | Total, en el establecimiento | Delegado al proveedor | Compartido con el proveedor |
| Decisión | Seleccionada | Descartada por plazo y costo | Rechazada por el requisito |

Se seleccionó la alternativa A porque el centro trabaja en un solo local y no requiere acceso remoto: opera sin internet, no paga servidores y conserva la historia clínica dentro del establecimiento, conforme a la Ley 29733. JavaFX sostiene además la separación entre vista, controlador y DAO que se verifica en el código construido —13 controladores, 14 servicios y 21 interfaces DAO— y la validación en vivo. La alternativa B se descartó por plazo y costo recurrente; la C, por incumplir el requisito de lenguaje y ofrecer menor robustez transaccional. La decisión resuelve la continuidad operativa: el sistema atiende aunque falle la red y su costo no crece con el número de pacientes.

# 8. Levantamiento de información

## 8.1 Técnicas e instrumentos

Se aplicaron entrevistas semiestructuradas a los dos odontólogos y al personal de recepción y caja, observación directa con cronometraje de la búsqueda de fichas y revisión documental de fichas, odontogramas, cuadernos de caja, comprobantes y tarifas. Los instrumentos fueron el guion de entrevista, la ficha de observación y una matriz que vincula cada hallazgo con una regla y un requerimiento.

## 8.2 Hallazgos

- El centro atiende entre 8 y 12 pacientes diarios entre ambos consultorios, con dos profesionales en paralelo y una sola persona en recepción y caja.
- Localizar una historia clínica en el archivo físico demanda en promedio 2.5 minutos, y hasta 3 cuando la carpeta está mal ubicada.
- La ortodoncia se cobra en cuotas de S/ 100.00 mensuales, sin registro que relacione la cuota con la sesión; los cobros por Yape y Plin son cerca del 50 % y exigen anotar el número de operación.
- El odontograma se dibuja a mano, sin notación FDI ni fecha, y el presupuesto se comunica verbalmente, sin constancia de lo aceptado ni de los riesgos informados.

## 8.3 Reglas de negocio

Las treinta reglas se agruparon por dominio. R1 a R3 protegen la capacidad de la agenda: dos citas del mismo sillón no se solapan, un odontólogo no atiende dos pacientes a la vez y toda atención se vincula a paciente, profesional habilitado y sede. R4 a R6 gobiernan el dinero: no se cierra caja con pagos sin comprobante, todo pago se imputa y el saldo es calculado, nunca editable. R7 a R12 cubren el acto clínico: sin presupuesto aceptado y consentimiento firmado no se inicia tratamiento, el odontograma es append-only, la evolución firmada se enmienda y la historia es única por persona, con conservación de cinco años activa y quince pasiva según la NTS 139-MINSA.

R13 a R16 regulan comprobantes y terceros: el número emitido no se reutiliza, no se factura con convenio vencido y la comisión se congela al devengarse. R17 a R19 exigen cerrar el plan con estado explícito y no entregar prótesis sin orden recibida y control registrado. R20 a R22 exigen autorizador para el descuento, precio del tarifario vigente y prohibición de borrado físico. R23 a R27 recomiendan sobreagendamiento limitado, tolerancia de inasistencia, recordatorios, recall y lista de espera; R28 a R30 son políticas configurables de anticipo, confirmación telefónica y tolerancia de descuadre. El levantamiento dejó siete documentos de investigación, seis mapas de proceso y evidencia fotográfica de las fichas.

# 9. Requerimientos del sistema (SRS - IEEE 830)

La especificación sigue la estructura del estándar IEEE 830 —propósito, alcance, definiciones, referencias y descripción general— y añade los requerimientos con prioridad y trazabilidad. Cada uno se vincula con una regla de negocio y con el módulo que lo implementa, de modo que la verificación se haga sobre el aplicativo y no sobre el documento.

## 9.1 Requerimientos funcionales

[[TABLA:Requerimientos funcionales]]

| Código | Requerimiento | Descripción | Prioridad |
| --- | --- | --- | --- |
| RF-01 | Inicio de sesión | Credenciales cifradas y privilegios por rol | Alta |
| RF-02 | Registro de pacientes | Padrón con código único y control de duplicados | Alta |
| RF-03 | Ficha y odontograma | Hallazgos FDI, diagnóstico CIE-10 y evolución | Alta |
| RF-04 | Gestión de citas | Cupos por sillón y profesional sin superposición | Alta |
| RF-05 | Control de tratamientos | Avance del ítem, abono y saldo pendiente | Alta |
| RF-06 | Reportes de ingresos | Recaudación por periodo, medio y odontólogo | Media |
| RF-07 | Búsqueda e historial | Atenciones pasadas por paciente o diagnóstico | Media |
| RF-08 | Presupuesto versionado | Ítems por fase con precio congelado al aceptar | Alta |
| RF-09 | Aceptación y consentimiento | Decisión total o parcial, rechazo y firma | Alta |
| RF-10 | Ejecución de sesiones | Registrar lo ejecutado y el avance del ítem | Alta |
| RF-11 | Laboratorio y lote | Orden, control de recepción y trazabilidad | Media |
| RF-12 | Tarifario con vigencia | Versiones de precio sin alterar lo aceptado | Media |
| RF-13 | Enmienda del plan | Modificar un plan vigente con deltas justificados | Media |
| RF-14 | Comprobante y pago | Borrador, numeración, pago e imputación | Alta |
| RF-15 | Cierre de caja | Arqueo, diferencia justificada y acta | Alta |
| RF-16 | Espera y recordatorios | Cola priorizada y registro del aviso | Media |
| RF-17 | Reportes en Excel | Indicadores, producción, saldos y ranking | Media |
| RF-18 | Auditoría y anulación | Registro append-only y anulación con motivo | Alta |

## 9.2 Requerimientos no funcionales

[[TABLA:Requerimientos no funcionales]]

| Código | Atributo | Especificación | Medición |
| --- | --- | --- | --- |
| RNF-01 | Seguridad | BCrypt, sesión con rol, consultas parametrizadas y secretos fuera del repositorio | Cero contraseñas en claro |
| RNF-02 | Rendimiento | Búsquedas, asistencia, comprobante y agregados en red local | Menos de 2 segundos |
| RNF-03 | Usabilidad | Flujos breves con validación en vivo y mensaje por campo | Máximo 3 clics |
| RNF-04 | Portabilidad | JVM en Windows 10 y 11, con exportación a Excel y CSV | Equipos del centro |
| RNF-05 | Tecnología | Java en su totalidad, capas MVC y DAO, principios SOLID | 100 % del código |
| RNF-06 | Integridad y respaldo | ACID, restricciones, disparadores y copia en .sql | Cero registros huérfanos |
| RNF-07 | Trazabilidad | Auditoría append-only, historial de estados y saldo calculado | Anulación con motivo y autor |
| RNF-08 | Mantenibilidad | JUnit 5, Javadoc y separación de responsabilidades | 113 pruebas y 2 omitidas |

El cumplimiento se verificó con 113 pruebas, 2 omitidas de forma intencional en 36 clases, y con la validación en vivo de los formularios. La base real sostiene la especificación con 39 tablas, 14 vistas y 72 disparadores, de modo que los criterios de aceptación se comprueban sobre el sistema.

# 10. Operaciones, actividades y procesos del sistema

La jerarquía se organiza en tres niveles: la operación elemental, que el usuario ejecuta de forma atómica; la actividad, que agrupa operaciones con un propósito; y el proceso, que encadena actividades entre roles. Así, cada pantalla tiene un responsable y cada regla un punto de control.

## 10.1 Operaciones elementales

[[TABLA:Operaciones elementales]]

| N° | Operación | Actividad |
| --- | --- | --- |
| 01 | Buscar paciente y validar historia previa | A1 |
| 02 | Registrar paciente, tutor y pagador | A1 |
| 03 | Abrir episodio y sellar hallazgo | A2 |
| 04 | Codificar diagnóstico principal y secundarios | A2 |
| 05 | Armar ítems del presupuesto por fase | A3 |
| 06 | Registrar aceptación y consentimiento | A3 |
| 07 | Consultar disponibilidad y agendar | A4 |
| 08 | Registrar llegada o inasistencia | A4 |
| 09 | Ejecutar la sesión y firmar evolución | A5 |
| 10 | Consumir lote y ordenar laboratorio | A5 |
| 11 | Armar borrador y numerar comprobante | A6 |
| 12 | Registrar pago e imputar al ítem | A6 |
| 13 | Cerrar turno con arqueo y acta | A7 |
| 14 | Exportar reporte y respaldo | A7 |

## 10.2 Actividades

[[TABLA:Actividades y operaciones]]

| Código | Actividad | Operaciones |
| --- | --- | --- |
| A1 | Admisión y padrón | 01 y 02 |
| A2 | Atención clínica y diagnóstico | 03 y 04 |
| A3 | Plan, presupuesto y consentimiento | 05 y 06 |
| A4 | Agenda y admisión del día | 07 y 08 |
| A5 | Ejecución y laboratorio | 09 y 10 |
| A6 | Cobro y comprobante | 11 y 12 |
| A7 | Cierre y gestión | 13 y 14 |

## 10.3 Procesos

[[TABLA:Procesos del sistema]]

| Proceso | Nombre | Pasos | Inicio y fin | Reglas |
| --- | --- | --- | --- | --- |
| P1 | Pacientes y agenda | 14 | Contacto a paciente en sala | R1, R2, R3, R10, R24, R27 |
| P2 | Atención clínica | 13 | Paciente en sala a atención firmada | R3, R8, R9, R12, R26 |
| P3 | Plan y consentimiento | 14 | Diagnóstico a plan aceptado | R7, R12, R20, R21, R22 |
| P4 | Ejecución y laboratorio | 14 | Ítem aceptado a plan cerrado | R7, R9, R17, R18, R19 |
| P5 | Cobro y comprobante | 14 | Prestación a saldo y caja | R4, R5, R6, R13, R21 |
| P6 | Cierre de caja | 13 | Turno abierto a acta emitida | R4, R14, R22, R30 |

P1 registra una historia por persona y convierte el contacto en paciente sentado en sala. P2 documenta hallazgos, diagnóstico y evolución firmada. P3 traduce el diagnóstico en ítems con precio congelado y registra aceptación y consentimiento. P4 registra lo ejecutado por sesión, el lote y el control del laboratorio. P5 emite el comprobante por acto prestado, registra el pago y calcula el saldo. P6 concilia los medios de pago, cuenta el efectivo y emite el acta.

[[FIGURA:bpmn|BPMN 2.0 del recorrido clínico y del cobro (P1–P5)]]

El diagrama se divide en dos paneles. El superior (P1–P3) sigue al paciente desde que llega o contacta: la compuerta **¿Tiene cita?** separa la admisión de una cita de mostrador; tras el diagnóstico, **¿Requiere tratamiento?** decide entre el alta y la elaboración del plan; y **¿Acepta el plan?** separa el rechazo de la aceptación firmada. El inferior (P4–P5) cubre la ejecución: **¿Requiere laboratorio?** deriva la orden y su control; **¿Plan completo?** decide entre agendar otra sesión o cerrar el plan con recall; y **¿Pago total?** separa el saldo pendiente del cierre de caja. Así el BPMN refleja las decisiones de P1, P2, P3, P4 y P5, no solo el cobro.

[[FIGURA:actividad_cobro|Actividad UML del cobro y la imputación]]

La actividad UML del cobro detalla la interacción entre interfaz, controlador y base de datos. Identifica el origen —plan, sesión, venta directa o cuota—, carga líneas con precio congelado, aplica descuento solo con autorizador, calcula base e impuesto y arma el borrador. Al confirmar se asigna serie y correlativo; luego se registra el pago, se imputa y se recalcula el saldo. Si el documento ya fue emitido, la corrección solo procede por anulación con motivo. El dinero deja así de depender de una anotación: cada pago tiene documento, cada documento tiene ítem y cada ítem tiene saldo verificable.

# 11. Gestión del proyecto (PMBOK 7.ª ed.)

## 11.1 Acta de constitución e interesados

- **Nombre del proyecto:** Sistema de Gestión de Atención Odontológica para el Centro Odontológico Dentrix.
- **Patrocinador (Sponsor):** Dr. Juan Vallejos (Director Médico y Propietario).
- **Director de Proyecto (Project Manager):** Marc Anthony Berrocal Bernaola.
- **Justificación técnica:** reemplazar el soporte de papel por un sistema de escritorio nativo en Java con base de datos relacional PostgreSQL, eliminando la duplicidad de registros y asegurando la integridad de las historias clínicas y de los cobros.
- **Objetivos cuantificables:** reducir el tiempo de búsqueda y admisión de pacientes a menos de 2 segundos.
- **Objetivos cuantificables:** eliminar el 100 % de los cruces de citas en la agenda entre el Consultorio 01 y el Consultorio 02.
- **Objetivos cuantificables:** conciliar el 100 % de los cobros en efectivo y pagos por Yape/Plin al cierre de cada turno.
- **Criterios de éxito:** aceptación formal del aplicativo por parte de los odontólogos propietarios tras completar las pruebas de software.
- **Riesgos identificados:** resistencia inicial al uso del odontograma digital por costumbre al formato físico, mitigable mediante capacitación técnica guiada.

[[TABLA:Aprobaciones formales del Project Charter]]
| Rol en el Proyecto | Nombre y Apellidos | Representación | Firma de Aprobación |
| --- | --- | --- | --- |
| Patrocinador (Sponsor) | Dr. Juan Vallejos | Director Médico - Centro Dentrix | |
| Director de Proyecto | Marc Anthony Berrocal Bernaola | Estudiante / Líder de Proyecto | |

Nota. Formalización de gobernanza y compromisos del proyecto según PMBOK.

## 11.2 Estructura de desglose del trabajo y cronograma

[[TABLA:EDT del proyecto]]

| Código | Paquete de trabajo | Entregable | Duración |
| --- | --- | --- | --- |
| 1.1 | Acta y análisis del contexto | Charter y diagnóstico del negocio | 5 días |
| 2.1 | Levantamiento y reglas R1–R30 | Matriz de hallazgos y reglas | 4 días |
| 2.2 | Especificación SRS | RF-01 a RF-18 y RNF-01 a RNF-08 | 4 días |
| 3.1 | Modelado BPMN y UML | Procesos P1–P6 y diagramas | 6 días |
| 3.2 | Diseño de la base PostgreSQL | 39 tablas, 14 vistas y 72 disparadores | 6 días |
| 3.3 | Prototipado UX/UI | Dieciséis pantallas de M2 a M13 | 5 días |
| 4.1 | Construcción JavaFX MVC y DAO | 13 controladores, 14 servicios y 21 interfaces DAO | 15 días |
| 4.2 | Librerías Java y exportación | Excel de cuatro hojas y utilidades | 5 días |
| 5.1 | Pruebas y seguridad | 113 pruebas, 2 omitidas y validación | 6 días |
| 6.1 | Despliegue y documentación | Aplicativo, Javadoc e informe | 4 días |

El cronograma se elaboró en Microsoft Project sobre dieciocho semanas, del 10 de agosto al 8 de diciembre de 2026, con hitos en las semanas 4, 8, 12 y 18. Los paquetes 1 a 3 concentran análisis y diseño; el 4, la construcción; el 5, la verificación; y el 6, el cierre. La ruta crítica pasó por la base de datos y por los módulos de presupuesto y caja.

[[FIGURA:gantt|Cronograma del proyecto en Microsoft Project]]

## 11.3 Riesgos

- **Resistencia al odontograma digital:** se mitiga con un registro por pieza y cara que reproduce la lectura del formato físico y con capacitación guiada.
- **Curva de aprendizaje de JavaFX y las capas:** se mitiga con ciclos cortos de prueba y refactorización y con separación estricta de responsabilidades.
- **Datos incompletos en la base de demostración:** se mitiga con un conjunto de prueba, respaldos previos y pruebas dentro de transacciones revertidas.
- **Dependencia de un único autor:** se mitiga con historial de versiones frecuente, Javadoc y un estado del proyecto que registra decisiones y brechas.
- **Crecimiento del alcance:** se controla con la declaración explícita de lo excluido: nota de crédito, anticipos, convenios y operación multi-sede.

# 12. Prototipado de interfaz de usuario (UX/UI)

El prototipo reúne pantallas navegables que reproducen la operación real, con identidad sobria y contraste suficiente para un mostrador con luz variable. Se partió de doce módulos base, del M2 al M9.3, y se añadieron cuatro pantallas nuevas, del M10 al M13, para los procesos que el prototipo inicial no representaba. Las dieciséis pantallas respetan los roles de M9.1, de modo que no ofrecen acciones que el rol no puede ejecutar.

[[TABLA:Módulos y alcance de la interfaz]]

| Código | Módulo | Alcance |
| --- | --- | --- |
| M2 | Panel de control | Indicadores del día, agenda y accesos |
| M3 | Recepción y asistencia | Sala de espera y tolerancia de llegada |
| M4 | Pacientes | Padrón, tutor y anulación con motivo |
| M5 | Agenda | Cupos por sillón y duración por tipo |
| M6 | Ficha clínica | Odontograma FDI, CIE-10 y evolución |
| M7 | Caja | Borrador, pago, imputación y saldo |
| M7.1 | Cierre de caja | Arqueo, tolerancia y acta |
| M8 | Reportes | Recaudación, producción y exportación |
| M9.1 | Usuarios | Cuentas, roles y matriz de permisos |
| M9.2.1 | Tarifario | Versiones, vigencia y afectación |
| M9.2.2 | Catálogo CIE-10 | Consulta de diagnósticos frecuentes |
| M9.3 | Datos y respaldo | Parámetros y copia en .sql |
| M10 | Presupuesto | Aceptación parcial, consentimiento y enmienda |
| M11 | Ejecución | Sesiones, avance y cierre del plan |
| M12 | Espera y recordatorios | Cola priorizada y registro del aviso |
| M13 | Laboratorio | Orden, conformidad y lote |

Los diseños dibujados a mano que se usaron para acordar la estructura de estas pantallas se conservan en el **Anexo H**.

## 12.1 Correcciones antes y después

Siete módulos se corrigieron porque permitían acciones contrarias a las reglas. En M3, la falta podía marcarse apenas pasaba la hora: quien llegaba diez minutos tarde figuraba como ausente y el sillón quedaba libre. Ahora la acción se llama «No asistió», permanece bloqueada hasta cumplir quince minutos y exige un motivo, con lo que se respeta la tolerancia de R24. En M4, el ícono de eliminación borraba al paciente y con él su historia; ahora la acción es «Anular» con motivo y el formulario incorpora tutor y responsable de pago. En M5, los bloques fijos de cuarenta y cinco minutos tapaban la cita siguiente; ahora se elige la hora de inicio, el sistema calcula el fin según el tipo y un paciente sin evaluar solo se agenda como consulta.

[[FIGURA:antes_m3|Pantalla de recepción antes de la corrección: la falta se marcaba sin tolerancia]]

[[FIGURA:despues_m3|Pantalla de recepción corregida: tolerancia de quince minutos y motivo]]

En M6, «Borrar» eliminaba un hallazgo y «Aceptar» derivaba el plan a caja sin firma; ahora el hallazgo se enmienda con fecha y el plan pasa a un presupuesto versionado con precio congelado. En M7, un solo botón cobraba y numeraba; ahora se guarda un borrador sin número, la emisión asigna el correlativo y la anulación exige motivo. En M7.1, se mostraba diferencia cero aunque faltara dinero; ahora declara tolerancia de S/ 1.00 y pide motivo y autorizador. En M9.2.1, el tarifario afirmaba que los servicios eran inafectos al IGV; ahora declara el 18 % y el precio tiene vigencia, de modo que un cambio abre versión nueva sin alterar lo aceptado.

[[FIGURA:nueva_m10|Pantalla nueva de presupuesto, aceptación y consentimiento]]

## 12.2 Recorrido del paciente en dieciocho pasos

El recorrido se documentó con un paciente ficticio sin historial, lo que permite verificar la interfaz en estado cero. El paso inicial muestra los permisos por rol. Los pasos 1 a 4 desarrollan P1: entra la llamada, se da de alta al paciente con control de duplicados, se agenda la consulta y se registra la llegada. El paso 5 es P2: el odontólogo atiende y diagnostica. Los pasos 6 y 7 cubren P3: presupuesto y decisión del paciente. Los pasos 8 a 13 y 15 recorren P4: sesiones, laboratorio y cierre del plan. Los pasos 10, 14 y 16 cubren P5 y P6: cobro de la sesión, cierre del pago y cierre de caja. El paso 17 muestra el estado final, con historia, plan cerrado, saldo en cero y comprobantes emitidos. Cada paso indica qué ingresa, qué guarda el sistema y qué no puede hacer el rol activo; así, la ficha no permite cobrar ni la caja diagnosticar.

[[FIGURA:app_m8|Pantalla de reportes con exportación a Excel y CSV]]

## 12.3 Validación en vivo

La validación se ejecutó en seis iteraciones sobre la aplicación real: reglas con desarrollo guiado por pruebas, campo validado y formulario con mensaje por campo, y aplicación sucesiva en acceso y pacientes, usuarios y caja, agenda y presupuesto, configuración y ficha clínica. En cada una se escribió primero la prueba y se comprobó el fallo antes de implementar.

La validación modificó decisiones: la prueba del acceso detectó el mensaje «La clave es obligatorio», que se reemplazó por una formulación neutra; se corrigió el estilo del campo con foco y se habilitó el ajuste de línea. En la ficha se retiró el asterisco del motivo y del examen, porque el guardado parcial es válido y el sistema no modela episodios.

[[FIGURA:validacion_v6|Validación en vivo de la ficha clínica: diagnóstico y pieza del odontograma]]

El resultado es una interfaz que impide el error antes de enviarlo: el campo marca el problema al salir y lo revalida mientras se escribe, y las reglas de negocio permanecen en la base. La suite cerró con 113 pruebas, 2 omitidas de forma intencional, y las capturas quedaron como evidencia: la usabilidad se demuestra, no se afirma.
