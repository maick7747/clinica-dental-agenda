# 1. Introducción

Los establecimientos odontológicos de pequeña escala sostienen buena parte de su operación en registros manuales que limitan la continuidad clínica y el control económico. Este documento presenta el proyecto del Sistema de Gestión de Atención Odontológica para el Centro Odontológico Dentrix, de Chilca, Huancayo, y expone la justificación, el diagnóstico, los objetivos y el alcance de una solución de escritorio construida con JavaFX, PostgreSQL y arquitectura en capas.

El propósito es documentar cómo se pasa de una operación en papel a un aplicativo que integra el registro del paciente, la agenda, la ficha con odontograma, el presupuesto, la ejecución por sesiones y el cobro con comprobante. Esta primera parte cubre seis secciones: introducción, contexto de la empresa, problema e impacto, objetivos, alcance y Lean Canvas; las siguientes desarrollan alternativas, requerimientos, procesos, gestión, interfaz, datos, arquitectura y seguridad.

La metodología siguió cuatro etapas: análisis del negocio con entrevistas y observación directa; diseño de procesos, modelo relacional y prototipos; construcción incremental con ciclos de prueba y refactorización; y verificación con pruebas automatizadas y validación en vivo. Cada decisión se contrastó con la normativa sanitaria y con la evidencia del levantamiento.

El orden va de lo general a lo particular: la empresa y su entorno, el problema y sus causas, los objetivos y el límite del alcance, y el modelo de negocio que el sistema sostiene.

# 2. Análisis del contexto de la empresa

## 2.1 Descripción de la empresa

El Centro Odontológico Dentrix es un establecimiento privado de salud bucal con atención presencial en un único local de Chilca. Ofrece procedimientos simples —profilaxis, curaciones con resina, extracciones— y tratamientos prolongados —endodoncia, prótesis, implantes, blanqueamiento y ortodoncia con brackets—. La atención la realizan dos odontólogos propietarios, cada uno con un consultorio propio, mientras la recepción, la admisión y la caja son atendidas por personal administrativo. Los pacientes llegan por referidos, tránsito del local y continuidad de tratamientos.

## 2.2 Misión y visión

La misión es proteger y restablecer la salud bucal de la población de Chilca con tratamientos oportunos, legibles y transparentes, en una atención accesible que admita pagos parciales. La visión proyecta al centro como una alternativa reconocida en la provincia por la variedad de servicios, la puntualidad de las citas y la confiabilidad de su información clínica.

## 2.3 Objetivos estratégicos

Los objetivos estratégicos son cuatro: captar pacientes por referidos y visibilidad local, fidelizar al paciente recurrente, diversificar especialidades en el mismo local y sostener el pago fraccionado sin perder control de los saldos. Los tres primeros exigen orden operativo; el cuarto, trazabilidad del dinero.

## 2.4 Entorno interno y externo

En el entorno interno destacan una recepción con sala de espera, dos consultorios, un archivo físico y una caja que opera con efectivo y billeteras digitales. La limitación central es la falta de un registro compartido: cada profesional conserva su ficha y lo económico se anota aparte, de modo que la historia se reconstruye con varios soportes y, a veces, con la memoria del paciente.

En el entorno externo influyen pacientes de todas las edades con urgencias o tratamientos por sesiones, la competencia de consultorios cercanos y un marco normativo exigente. La NTS 139-MINSA/2018/DGAIN exige historia única, legible, fechada y firmada, con conservación de cinco años activa y quince pasiva; la NTS 188-MINSA/DGIESP-2022 exige odontograma inicial y de evolución en notación FDI; y la Ley 29733 califica los datos de salud como sensibles. Al no existir manuales de servicio, el sistema debe imponer el flujo con reglas.

## 2.5 Planes de la empresa

El centro no prevé abrir sedes ni ampliar su infraestructura. Su plan se concentra en ordenar la operación: presupuesto antes de tratar, recordatorios para reducir ausencias, cobro contra prestación ejecutada y cierre de caja con arqueo. La digitalización es una mejora de gestión, no una expansión.

# 3. Identificación del problema

## 3.1 Problema general

La información clínica y económica del centro se produce en soportes dispersos —cuadernos, fichas impresas, mensajería y acuerdos verbales— que no comparten identificadores ni secuencia. Por ello el historial no se reconstruye con certeza, la agenda no refleja la capacidad real de sillones y profesionales, y el saldo depende de un cálculo manual que nadie audita.

## 3.2 Problemas específicos

- **PE01. Registro y localización:** la búsqueda en el archivo consume tiempo de recepción y el paciente nuevo se registra en hojas sueltas sin control de duplicados.
- **PE02. Historia incompleta:** el odontograma se dibuja a mano, sin fecha ni notación estándar, y los hallazgos no se comparan con los anteriores.
- **PE03. Agenda sin capacidad:** las citas se acuerdan por llamada, mensajería o de palabra, sin verificar la superposición de rangos del mismo sillón o profesional.
- **PE04. Prestación sin aceptación:** el costo se comunica verbalmente y el tratamiento inicia sin aceptación ni consentimiento firmado.
- **PE05. Cobro sin trazabilidad:** los montos se anotan en un cuaderno y el pago no se vincula al acto ejecutado, por lo que el saldo y el arqueo no cuadran.

## 3.3 Proceso actual

El recorrido empieza en recepción, donde se identifica al paciente y se busca su carpeta; si no existe, se escriben sus datos a mano. La cita se anota en una libreta o se acuerda por mensajería, sin bloqueo de cruces. En el consultorio el odontólogo examina, dibuja los hallazgos en una plantilla impresa, redacta diagnóstico y receta, e informa el costo verbalmente. En caja se revisan notas sueltas, se calcula el monto, se anota el abono y se entrega un recibo simple. Ningún punto relaciona hallazgo, presupuesto, sesión ejecutada y pago.

## 3.4 Impacto en los procesos

El efecto se aprecia en la operación y en el resultado económico.

[[TABLA:Causas e impacto en los procesos]]

| Proceso actual | Causa raíz | Impacto operativo | Consecuencia en el negocio |
| --- | --- | --- | --- |
| Admisión y registro | Búsqueda manual en archivadores | Espera en recepción y registro incompleto | Historia fragmentada |
| Agenda de citas | Citas por llamada, mensajería o de palabra | Cruces de horario y sillón ocioso | Pérdida de cupos e ingresos |
| Ficha y odontograma | Dibujo a mano, sin notación ni fecha | Hallazgos ilegibles y sin evolución | Riesgo clínico y acto sin sustento |
| Presupuesto | Costo verbal o en hoja suelta | Tratamiento sin aceptación firmada | Cobros no reconocidos y reclamos |
| Cobro y caja | Montos en cuaderno, sin imputación | Saldo de memoria y arqueo tardío | Descuadre y pérdida de liquidez |

# 4. Objetivos del proyecto

## 4.1 Objetivo general

Desarrollar un sistema de escritorio en JavaFX con persistencia en PostgreSQL y arquitectura en capas que centralice el registro, la agenda, la ficha con odontograma, el presupuesto con aceptación y consentimiento, la ejecución por sesiones y el cobro con comprobante, para que el centro disponga de un historial único y un saldo verificable.

## 4.2 Objetivos específicos

- Especificar requerimientos funcionales y no funcionales bajo IEEE 830, con trazabilidad hacia las reglas R1–R30 y los procesos P1–P6.
- Modelar los procesos en BPMN 2.0 y UML de actividad, asignando responsable y registro a cada paso.
- Diseñar e implementar un esquema relacional normalizado que aplique la integridad mediante restricciones, vistas y disparadores.
- Construir los módulos M1–M13 en JavaFX con MVC, DAO y principios SOLID, con validación en vivo.
- Verificar el comportamiento con pruebas JUnit 5 y validación en vivo, con respuestas menores a dos segundos y cero contraseñas en texto plano.
- Declarar brechas y exclusiones de la versión para que el alcance evaluado coincida con el construido.

# 5. Alcance del aplicativo

## 5.1 Alcance funcional

El aplicativo cubre seis procesos encadenados: P1, registro, admisión y agenda; P2, atención clínica con evolución, odontograma y diagnóstico codificado; P3, plan, presupuesto, aceptación y consentimiento; P4, ejecución por sesiones y laboratorio; P5, cobro con comprobante, pago e imputación; y P6, cierre de caja con arqueo y acta. La tabla resume los módulos que los soportan.

[[TABLA:Módulos del sistema]]

| Código | Módulo | Función principal | Proceso |
| --- | --- | --- | --- |
| M1 | Acceso y seguridad | Autenticación y privilegios por rol | Transversal |
| M2 | Panel de control | Indicadores del día y accesos | Transversal |
| M3 | Recepción y asistencia | Sala de espera y marcación de asistencia | P1 |
| M4 | Pacientes | Padrón, tutor y responsable de pago | P1 |
| M5 | Agenda | Cupos por sillón, reprogramación y espera | P1 |
| M6 | Ficha clínica | Evolución, odontograma FDI y CIE-10 | P2 |
| M7 | Caja | Comprobante, pago, imputación y saldo | P5 |
| M7.1 | Cierre de caja | Arqueo, tolerancia y acta | P6 |
| M8 | Reportes | Recaudación, producción y cartera | P5 y P6 |
| M9.1 | Usuarios | Cuentas, roles y estado de acceso | Transversal |
| M9.2.1 | Tarifario | Precios versionados y vigencia | P3 |
| M9.2.2 | Catálogo CIE-10 | Consulta de diagnósticos bucodentales | P2 |
| M9.3 | Datos y respaldo | Parámetros y copia de la base | Transversal |
| M10 | Presupuesto | Ítems, aceptación y consentimiento | P3 |
| M11 | Ejecución | Sesiones y avance del plan | P4 |
| M12 | Espera y recordatorios | Cola de espera y avisos de cita | P1 |
| M13 | Laboratorio | Orden, recepción y conformidad | P4 |

## 5.2 Alcance no funcional

El sistema exige cifrado de contraseñas, control por rol y consultas parametrizadas; respuestas inferiores a dos segundos en red local; flujos breves con validación inmediata; ejecución sobre Windows con Java; y confiabilidad transaccional con respaldo descargable y auditoría. Nada se borra: toda anulación exige motivo y deja rastro.

## 5.3 Usuarios y roles

Se definen tres roles. El Administrador controla configuración, tarifario, usuarios y cierre. El Odontólogo accede a ficha, presupuesto, ejecución y laboratorio, y consulta la agenda sin modificarla. La Recepción, que incluye la caja, gestiona pacientes, agenda, admisión, cobro y comprobante, sin acceso al detalle clínico. El paciente o tutor es actor externo: firma aceptación y consentimiento, pero no opera el sistema.

## 5.4 Fuera del alcance de la versión

Quedan fuera de la versión la nota de crédito, los reversos y devoluciones, los anticipos y el saldo a favor, los convenios con EPS o empresas, la comisión de tarjeta, la operación multi-sede y la emisión electrónica con CDR. También se excluyen el inventario por lotes, la planilla y el portal de autoservicio. Se declaran para que el alcance evaluado coincida con el construido.

# 6. Modelo de negocio (Lean Canvas)

El Lean Canvas se elaboró desde la perspectiva del negocio odontológico y no desde la venta del aplicativo: describe cómo el centro genera valor, quién paga y qué sostiene la operación.

[[TABLA:Lean Canvas de Dentrix]]

| Bloque | Contenido |
| --- | --- |
| Problema | Historia dispersa, agenda sin capacidad y cobro sin trazabilidad; hoy se usan cuaderno, ficha impresa y mensajería |
| Segmentos de clientes | Familias con niños, adultos en ortodoncia o rehabilitación, adultos mayores con prótesis y pacientes referidos |
| Propuesta de valor única | Un expediente único con hallazgo, plan aceptado y saldo, para continuar el tratamiento sin depender del papel |
| Solución | Padrón y agenda con bloqueo de cruces, ficha con odontograma, presupuesto con consentimiento, sesiones y caja con comprobante |
| Canales | Recepción presencial, referidos, mensajería para recordatorios y visibilidad del local |
| Fuentes de ingreso | Actos clínicos, ortodoncia en cuotas, tratamientos con laboratorio y abonos parciales |
| Estructura de costos | Alquiler, honorarios, insumos, laboratorio y operación del sistema: equipos, respaldo y mantenimiento |
| Métricas clave | Tiempo de localización de la historia, citas atendidas, presupuestos aceptados, saldo por paciente y diferencia de arqueo |
| Ventaja injusta | No hay ventaja difícil de imitar; la ventaja es operativa y se acumula con el historial y la disciplina de registro |

La propuesta se concentra en la previsibilidad: el paciente conoce el costo antes de iniciar el tratamiento y sigue su avance y su saldo; el odontólogo ve el hallazgo anterior y el plan vigente en una sola vista; la recepción cobra contra un ítem ejecutado.

[[FIGURA:lean_canvas|Lean Canvas del centro odontológico Dentrix]]
