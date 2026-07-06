# Data Model: Mensaje automático al cliente al salir el técnico

## Job (Trabajo)

Asumido conceptualmente como preexistente en el negocio, pero sin código propio
en el repositorio a la fecha de este plan. Esta historia define y es dueña de
un puerto mínimo `JobRepository` (ver `research.md` §7) con solo los campos y
operaciones que necesita — no un modelo completo de `Job`. Si en el futuro
surge un bounded context de `Job` más amplio, este modelo reducido se
reemplaza por una referencia a él sin cambiar el caso de uso.

| Campo | Tipo | Notas |
|---|---|---|
| id | identificador | clave del trabajo |
| status | enum: `SCHEDULED`, `EN_ROUTE`, `COMPLETED`, `CANCELLED` | transición a `EN_ROUTE` disparada por esta historia; el evento "voy en camino" solo es válido si `status == SCHEDULED` (FR-009) |
| technicianId | identificador | referencia al técnico asignado |
| customerPhone | string, opcional | ausente ⇒ FR-007 |
| customerChannel | enum: `WHATSAPP`, `SMS` | resuelto por R-09, fuera del alcance de esta historia |
| businessName | string | nombre del negocio a mostrar en el mensaje |

## DispatchNotification (Notificación de salida)

Registro de un intento de aviso "voy en camino" para un trabajo (FR-003, FR-007, FR-008).

| Campo | Tipo | Notas |
|---|---|---|
| id | identificador | |
| jobId | identificador | FK a Job |
| technicianName | string | copiado en el momento del envío (no referencia viva) |
| estimatedArrivalTime | timestamp | provisto/confirmado por el técnico al disparar el evento (ver Assumptions en spec.md) |
| channel | enum: `WHATSAPP`, `SMS` | canal usado |
| templateVersionId | identificador | FK a MessageTemplateVersion, versión vigente al momento del disparo (FR-006) |
| result | enum: `SENT`, `SKIPPED_NO_PHONE`, `FAILED_CHANNEL`, `REJECTED_INVALID_STATE` | resultado del intento |
| failureReason | string, opcional | detalle legible para el gerente cuando `result != SENT` (FR-007, FR-008) |
| dispatchedAt | timestamp | momento del disparo, usado para la ventana de idempotencia |

**Regla de idempotencia (revisado, ver `research.md` §4)**: no puede existir
más de un `DispatchNotification` con `result != REJECTED_INVALID_STATE` para
el mismo `jobId` con `dispatchedAt` dentro de una ventana *deslizante* de 60
segundos relativa al intento anterior (FR-003) — no un bloque de tiempo fijo
alineado al reloj, que dejaría pasar duplicados cuyos toques caen en bloques
distintos. Se refuerza adquiriendo un lock pesimista de fila sobre el `Job`
(vía `JobRepository`, ver más abajo) antes de consultar y crear el registro,
dentro de la misma transacción, evitando condiciones de carrera entre toques
casi simultáneos.

**Transición de estado relacionada**: al registrar un `DispatchNotification`
con `result == SENT`, el `Job` asociado transiciona de `SCHEDULED` a
`EN_ROUTE`, bajo el mismo lock de fila usado para la comprobación de
idempotencia.

## MessageTemplateVersion (Plantilla de mensaje)

| Campo | Tipo | Notas |
|---|---|---|
| id | identificador | |
| templateKey | string | identifica la plantilla (p. ej. `technician-en-route`) |
| content | string | texto con placeholders: `{technicianName}`, `{estimatedArrivalTime}`, `{businessName}` |
| version | entero | incremental por `templateKey` |
| activeFrom | timestamp | inicio de vigencia |
| createdBy | string | PO/gerente que hizo el cambio (FR-005) |

**Regla**: la versión activa para un `templateKey` en el instante `t` es la de
mayor `version` cuyo `activeFrom <= t` (FR-006). El historial completo
(todas las versiones) se conserva y es consultable (FR-005, SC-005).

## Relaciones

```
Job (1) ────< (0..N) DispatchNotification >──── (1) MessageTemplateVersion
```

- Un `Job` puede tener múltiples intentos de `DispatchNotification` a lo largo
  del tiempo (por ejemplo, un intento rechazado seguido de uno exitoso tras
  corregir el teléfono), pero como máximo uno "vigente" por ventana de 60 s.
- Cada `DispatchNotification` referencia exactamente la versión de plantilla
  usada en ese envío, preservando trazabilidad histórica aunque la plantilla
  cambie después (FR-006, SC-005).
