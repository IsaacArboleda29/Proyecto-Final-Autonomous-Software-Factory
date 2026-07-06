# Quickstart: Mensaje automático al cliente al salir el técnico

## Prerrequisitos

- JDK 25 (toolchain configurado en `build.gradle`)
- Sin servicios externos reales necesarios para validar localmente: el
  `NotificationChannelPort` (ver `research.md` §1) se ejecuta con un adapter de
  prueba/local en el perfil de desarrollo, no con un proveedor real de
  WhatsApp/SMS.
- Sin fixtures manuales: el esquema y los datos de prueba se cargan
  automáticamente vía Flyway al arrancar (`research.md` §8), incluyendo los
  trabajos de ejemplo usados en los escenarios de abajo.

## Levantar el servicio

```bash
./gradlew bootRun
```

La base de datos H2 embebida se usa por defecto (ver `application.yaml`); las
migraciones Flyway en `src/main/resources/db/migration` crean el esquema y
precargan los datos de ejemplo automáticamente al arrancar.

## Datos precargados (Flyway `V4__seed_data.sql`)

| jobId | Estado | Teléfono cliente | Uso en escenarios |
|---|---|---|---|
| `11111111-1111-1111-1111-111111111111` | `SCHEDULED` | cargado | Escenarios 1, 2 y 4 |
| `22222222-2222-2222-2222-222222222222` | `SCHEDULED` | sin cargar | Escenario 3 |
| `33333333-3333-3333-3333-333333333333` | `COMPLETED` | cargado | Escenario 5 |

Técnico de ejemplo (`technicianId`): `99999999-9999-9999-9999-999999999999`.
Estos IDs son fijos en `V4__seed_data.sql`, por lo que los comandos de abajo
se pueden copiar y ejecutar literalmente.

## Escenario 1 — Cliente recibe aviso de salida (US1, FR-001, FR-002)

1. Usar el trabajo precargado `11111111-1111-1111-1111-111111111111` (`SCHEDULED`, con
   teléfono de cliente cargado).
2. Disparar el evento:

   ```bash
   curl -X POST http://localhost:8080/api/jobs/11111111-1111-1111-1111-111111111111/dispatch-notifications \
     -H "Content-Type: application/json" \
     -d '{"technicianId":"99999999-9999-9999-9999-999999999999","estimatedArrivalTime":"2026-07-05T15:30:00Z"}'
   ```

3. **Resultado esperado**: respuesta `201` con `result: "SENT"`; el mensaje
   entregado por el canal contiene nombre del técnico, hora estimada de
   llegada y nombre del negocio (ver contrato en `contracts/openapi.yaml`).

## Escenario 2 — Idempotencia ante doble toque (FR-003)

1. Repetir el mismo `POST` del Escenario 1 dentro de los 60 segundos
   siguientes al primero, para el mismo `jobId` (`11111111-1111-1111-1111-111111111111`).
2. **Resultado esperado**: no se genera un segundo mensaje al cliente; la
   respuesta refleja el intento ya existente (mismo `DispatchNotification`, no
   uno nuevo).

## Escenario 3 — Falta de teléfono del cliente (US3, FR-007)

1. Usar el trabajo precargado `22222222-2222-2222-2222-222222222222` (`SCHEDULED`, sin
   teléfono de cliente cargado).
2. Disparar el mismo `POST` del Escenario 1 contra `22222222-2222-2222-2222-222222222222`.
3. **Resultado esperado**: `409` con `result: "SKIPPED_NO_PHONE"` y
   `failureReason` describiendo la causa; consultar
   `GET /api/jobs/22222222-2222-2222-2222-222222222222/dispatch-notifications/latest` confirma
   el mismo registro, visible para el panel del gerente (US-06).

## Escenario 4 — Edición de plantilla sin redeploy (US2, FR-004, FR-005, FR-006)

1. Consultar la plantilla activa:
   `GET /api/message-templates/technician-en-route`
2. Crear una nueva versión:

   ```bash
   curl -X PUT http://localhost:8080/api/message-templates/technician-en-route \
     -H "Content-Type: application/json" \
     -d '{"content":"Nuevo texto {technicianName} ... {estimatedArrivalTime} ... {businessName}","createdBy":"po@example.com"}'
   ```

3. Repetir el Escenario 1: el mensaje entregado usa el nuevo texto.
4. `GET /api/message-templates/technician-en-route/versions` muestra ambas
   versiones (SC-005).

## Escenario 5 — Trabajo en estado inválido (FR-009)

1. Usar el trabajo precargado `33333333-3333-3333-3333-333333333333` (`COMPLETED`).
2. Disparar el mismo `POST` del Escenario 1 contra `33333333-3333-3333-3333-333333333333`.
3. **Resultado esperado**: `409` con `result: "REJECTED_INVALID_STATE"`, sin
   envío de mensaje.

## Pruebas automatizadas

- Los escenarios anteriores corresponden 1:1 a los Acceptance Scenarios de
  `spec.md` y a los Gherkin features de Cucumber descritos en `research.md`
  §2; ejecutar `./gradlew test` corre unit, integración y funcionales
  (incluye verificación de cobertura JaCoCo, Principio V de la constitución).
