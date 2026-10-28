# F0 — Línea base y punto de retorno

**Fecha:** 2026-10-28 · **Curso:** 27503 Curso Integrador I · **Proyecto:** Dentrix
**Objetivo:** congelar el estado actual (git + BD + configuración) y medir la línea base
para que cada fase posterior se valide contra ella, sin tocar código de producción.

---

## 1. Punto de retorno

| Nivel | Artefacto | Estado |
|---|---|---|
| Git | Tag anotado `respaldo-pre-flujo-2026-10-28` en `57ddd0b` | Creado |
| Git | Rama `feature/flujo-atencion` desde ese tag | Creada y activa |
| BD | `Programa/backups/dentrix_pre_flujo_20261028.dump` (formato custom) | 375 446 bytes |
| Config | `Programa/backups/config_pre_flujo_20261028.properties` (local, `backups/` está ignorado) | Copiado |

**Corrección al plan de `delta.md`:** la rama **no** se creó desde `dev` porque `dev` está
totalmente contenido en `rama/apf3` y no tiene los ~30 commits del APF3. La base correcta es
`rama/apf3` (`57ddd0b`).

**Cómo volver:**

```bat
git reset --hard respaldo-pre-flujo-2026-10-28
```

```bat
pg_restore -h localhost -p 5432 -U <usuario> -d dentrix --clean --if-exists ^
  --no-owner --no-privileges backups\dentrix_pre_flujo_20261028.dump
```

Los 5 archivos sin seguimiento de `docs/informe/` se dejaron intactos (no afectan código).

---

## 2. Línea base Java (`mvn -B test`)

| Métrica | Valor |
|---|---|
| Pruebas ejecutadas | **113** |
| Fallos | **0** |
| Errores | **0** |
| Omitidas | **2** (`CapturasAppTest`, `CapturasValidacionTest`, intencionales) |
| Resultado | **BUILD SUCCESS** |

Log completo: `Programa/target/f0_mvn_test.log` (ignorado por git).
Entorno: `JAVA_HOME=C:\Program Files\Java\jdk-25`, Maven 3.9.16.

> `ESTADO_PROYECTO.md` decía 71 pruebas; el número real es **113**.

---

## 3. Línea base SQL (`sql/pruebas/01…08`)

| Script | Resultado |
|---|---|
| `01_prueba_plan_presupuesto.sql` | Nominal (los `ERROR` son casos negativos esperados) |
| `02_prueba_enmienda_y_cobro.sql` | Corregido en F0.1 (ver abajo) |
| `03_prueba_tarifario.sql` | Nominal |
| `04_prueba_presupuesto_borrador.sql` | Nominal |
| `05_prueba_ejecucion.sql` | Nominal |
| `06_prueba_laboratorio.sql` | Nominal |
| `07_prueba_agenda.sql` | Nominal |
| `08_prueba_comprobante.sql` | Nominal |

**Fallo de `02` (preexistente, corregido en F0.1):** el caso E imputaba `30.00` asumiendo
saldo 30, pero tras la imputación de `50.00` del caso A el saldo real del ítem es **15.88**
(el comentario del caso D también estaba desactualizado). E fallaba, la transacción quedaba
abortada y arrastraba F–J.

**Corrección aplicada (solo script de prueba, sin tocar negocio):** el caso E ahora imputa
`v_saldo_item.saldo` (el saldo real) dentro de un `SAVEPOINT se` con `ROLLBACK TO SAVEPOINT se`
posterior, de modo que un fallo no aborte el resto. Resultado: `imputado = 65.88`, `saldo = 0.00`,
y la suite `01…08` queda nominal.

---

## 4. Estructura de la BD

| Objeto | Conteo |
|---|---|
| Tablas | **39** |
| Vistas | **14** |
| Triggers | **103** |

> `AGENTS.md` dice 72 triggers; el conteo real en `information_schema` es **103**.

### Filas exactas al momento del dump

| Tabla | Filas | Tabla | Filas |
|---|---:|---|---:|
| aceptacion | 2 | lista_espera | 48 |
| auditoria | 2642 | lote_insumo | 2 |
| cierre_caja | 1 | orden_laboratorio | 0 |
| cierre_plan | 0 | paciente | 11 |
| cita | 76 | pago | 37 |
| cita_historial | 164 | plan_tratamiento | 32 |
| comprobante_item | 2 | presupuesto | 2 |
| configuracion | 1 | presupuesto_item | 6 |
| consentimiento | 2 | recordatorio | 0 |
| consentimiento_datos | 0 | rol | 3 |
| consultorio | 2 | tarifario | 1 |
| consumo_lote | 0 | tarifario_item | 5 |
| control_laboratorio | 0 | tratamiento | 5 |
| control_post | 0 | usuario | 3 |
| diagnostico_cie10 | 6 | enmienda | 0 |
| ejecucion_item | 1 | enmienda_item | 0 |
| evolucion | 1 | historial_diagnostico_principal | 0 |
| ficha_clinica | 8 | ficha_diagnostico | 7 |
| hallazgo_dental | 36 | imputacion | 2 |
| insumo | 3 | | |

---

## 5. Capturas de referencia

Hay **26 PNG** de línea base entre `Programa/docs/capturas_app/` y
`Programa/docs/informe/evidencias/app/` (M2, M3, M4, M5, M6, M6-diag, M7, M8,
M9.1, M9.2/M9.3, M9.3, M10, M11, más las de validación V3–V6 y javadoc).

**Faltan como captura base:** M7.1 (cierre), M12 (espera/recordatorios) y M13
(laboratorio). M7.1 y M13 se revisan dentro de M7/M11; M12 vive dentro de Agenda.

---

## 6. Hallazgos que condicionan el gate

1. **`mvn test` no es idempotente sobre la BD:** deja **+1 cita CANCELADA** y
   **+58 filas de auditoría** (append-only). Por eso el gate de cada fase debe
   **restaurar el dump antes de medir**, o comparar invariantes y no conteos exactos.
2. **Suite SQL `02` corregida en F0.1** (caso E y su comentario estaban desactualizados); ya nominal.
3. **Conteos documentados desfasados:** 71 vs 113 pruebas; 72 vs 103 triggers.
4. **`dev` no sirve como base** del flujo nuevo (no tiene el APF3).

---

## 7. Gate de verificación por fase (obligatorio)

Antes de cerrar **cualquier** fase:

1. Restaurar BD desde `dentrix_pre_flujo_20261028.dump`.
2. `mvn -B test` → 113/113 (0 fallos, 0 errores, 2 skip).
3. Suite SQL `01…08` → sin errores fuera de los casos negativos esperados.
4. `mvn javafx:run` → arranca y el login conecta.
5. `git diff` revisado: sin cambios en zonas protegidas (odontograma M6,
   triggers, cobro/imputación FIFO).
6. Capturas de las pantallas tocadas comparadas contra §5.
7. Restaurar la BD otra vez al terminar (dejar el entorno como se encontró).

Si un paso falla: `git reset --hard` al commit de inicio de fase y restaurar el dump.

---

## 8. Riesgo abierto para F1

30 de 36 archivos de prueba usan BD viva y llaman servicios **sin sesión activa**.
Meter un `Autorizador` en los servicios puede romperlos. Antes de codificar F1 hay que
decidir el modo de prueba (sesión inyectada o `Autorizador` con modo sistema explícito);
no debe quedar como "permisivo por defecto", porque eso anula el control de acceso.

---

## 9. Estado al cierre de F0

- Rama `feature/flujo-atencion` en `57ddd0b`, sin cambios de código.
- BD restaurada al dump: `cita = 76`, `auditoria = 2642`, `presupuesto = 2`, `pago = 37`.
- Este documento es el único artefacto nuevo de F0.
- F0.1: `sql/pruebas/02_prueba_enmienda_y_cobro.sql` corregido (caso E dinámico + savepoint).
  No se tocó código de producción ni la lógica de negocio.
