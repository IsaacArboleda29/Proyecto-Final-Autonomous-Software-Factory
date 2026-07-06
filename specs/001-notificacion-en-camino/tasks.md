---

description: "Task list for: Mensaje automático al cliente al salir el técnico"
---

# Tasks: Mensaje automático al cliente al salir el técnico

**Input**: Design documents from `/specs/001-notificacion-en-camino/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/openapi.yaml, quickstart.md

**Tests**: Incluidas — la constitución del proyecto (Principio II, BDD obligatorio en
unit/integración/funcional) hace que las pruebas no sean opcionales para esta historia.

**Organization**: Tareas agrupadas por historia de usuario (US1, US2, US3 de spec.md)
para permitir implementación y prueba independiente de cada una.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Puede ejecutarse en paralelo (archivos distintos, sin dependencias pendientes)
- **[Story]**: US1, US2 o US3, según spec.md
- Cada tarea incluye la ruta de archivo exacta

## Path Conventions

Módulo Gradle único, Clean Architecture por paquete (ver `plan.md` → Project Structure):

- `src/main/java/org/ups/ticketsoporte/enroutenotification/{domain,application,infrastructure}/`
- `src/main/resources/db/migration/` (esquema y datos precargados, Flyway)
- `src/test/java/org/ups/ticketsoporte/enroutenotification/{domain,application,infrastructure,functional}/`
- `src/test/resources/features/` (Gherkin para Cucumber)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Herramientas de build y esquema de base de datos requeridos por la constitución y por el plan, que aún no están en el proyecto

- [X] T001 Añadir el plugin JaCoCo en `build.gradle`, con `jacocoTestCoverageVerification` (regla: línea por clase > 80%, línea global ≥ 80%) enlazado a la tarea `check` (Principio V)
- [X] T002 Añadir `openapi-generator-gradle-plugin` en `build.gradle`, configurado para generar interfaces de servidor y DTOs desde `src/main/resources/openapi/openapi.yaml` (Principio IV)
- [X] T003 [P] Añadir dependencias de Cucumber (`io.cucumber:cucumber-java`, `io.cucumber:cucumber-spring`, `io.cucumber:cucumber-junit-platform-engine`) como `testImplementation` en `build.gradle`
- [X] T004 [P] Copiar `specs/001-notificacion-en-camino/contracts/openapi.yaml` a `src/main/resources/openapi/openapi.yaml` como entrada del generador
- [X] T005 Añadir la dependencia Flyway (`org.springframework.boot:spring-boot-starter-flyway`) en `build.gradle`, y desactivar `spring.jpa.hibernate.ddl-auto` (`validate`) en `src/main/resources/application.yaml` para que el esquema lo gestione Flyway (research.md §8)
- [X] T006 [P] Crear la migración `src/main/resources/db/migration/V1__create_job_table.sql` con el esquema mínimo de `job` (id, status, technician_id, customer_phone nullable, customer_channel, business_name) según `data-model.md`
- [X] T007 [P] Crear la migración `src/main/resources/db/migration/V2__create_dispatch_notification_table.sql` con el esquema de `dispatch_notification` (según `data-model.md`), incluyendo un índice sobre (`job_id`, `dispatched_at`) para soportar eficientemente la consulta de ventana deslizante de 60 s (research.md §4) — sin restricción única por bloque de tiempo fijo
- [X] T008 [P] Crear la migración `src/main/resources/db/migration/V3__create_message_template_version_table.sql` con el esquema de `message_template_version` según `data-model.md`
- [X] T009 Crear la migración `src/main/resources/db/migration/V4__seed_data.sql` con los datos precargados de `quickstart.md`: un `job` `SCHEDULED` con teléfono, uno `SCHEDULED` sin teléfono, uno `COMPLETED`, y una versión activa inicial de la plantilla `technician-en-route` (depende de T006, T007, T008)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Puertos, entidades base y adapters compartidos que TODAS las historias necesitan

**⚠️ CRITICAL**: Ninguna historia de usuario puede empezar hasta completar esta fase

- [X] T010 Crear el esqueleto de paquetes `org.ups.ticketsoporte.enroutenotification.{domain,application,infrastructure}` (vacíos, con `package-info.java` si aplica) en `src/main/java/org/ups/ticketsoporte/enroutenotification/`
- [X] T011 Definir el puerto `NotificationChannelPort` (método `send(NotificationMessage)`) en `src/main/java/org/ups/ticketsoporte/enroutenotification/domain/NotificationChannelPort.java`
- [X] T012 [P] Definir el puerto `DispatchNotificationRepository` (guardar, buscar por `jobId` con `dispatchedAt` dentro de una ventana relativa de tiempo) en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/DispatchNotificationRepository.java`
- [X] T013 [P] Definir el puerto `MessageTemplateRepository` (buscar versión activa, guardar nueva versión, listar historial) en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/MessageTemplateRepository.java`
- [X] T014 Crear entidades JPA y repositorios Spring Data para `DispatchNotification` y `MessageTemplateVersion` (mapeadas contra el esquema creado por las migraciones Flyway T007/T008, sin `ddl-auto`) en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/persistence/`
- [X] T015 Implementar un adapter de `NotificationChannelPort` para desarrollo/test (sin proveedor real) en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/messaging/LocalNotificationChannelAdapter.java` (research.md §1)
- [X] T016 Configurar el runner de Cucumber (JUnit Platform Suite) y una clase base de step definitions con contexto Spring Boot en `src/test/java/org/ups/ticketsoporte/enroutenotification/functional/CucumberSpringConfiguration.java` y `RunCucumberTest.java`
- [X] T017 [P] Definir el puerto `JobRepository` (`findById(jobId)` con estado/técnico/teléfono/canal/nombre del negocio; `updateStatus(jobId, status)` con lock pesimista de fila) en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/JobRepository.java`, con un adapter JPA mínimo contra la tabla `job` creada por T006 en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/persistence/JobJpaRepository.java` — `Job` no existe aún como código (research.md §7); este puerto es propiedad de esta feature y evita bloquear la historia en un bounded context externo inexistente

**Checkpoint**: Fundación lista — las historias de usuario pueden empezar en paralelo

---

## Phase 3: User Story 1 - Cliente recibe aviso de salida del técnico (Priority: P1) 🎯 MVP

**Goal**: El cliente recibe un único mensaje (WhatsApp o SMS) con nombre del técnico, hora
estimada de llegada y nombre del negocio cuando el técnico marca "voy en camino";
duplicados por doble toque en ≤60 s no generan un segundo mensaje.

**Independent Test**: Ejecutar el Escenario 1 y 2 de `quickstart.md` (usando el trabajo
precargado `{jobScheduledWithPhone}`); verificar mensaje único y contenido mínimo requerido.

### Tests for User Story 1

- [X] T018 [P] [US1] Feature Gherkin con los 3 Acceptance Scenarios de US1 (envío, contenido mínimo, idempotencia) en `src/test/resources/features/en_route_notification.feature`
- [X] T019 [P] [US1] Step definitions del feature anterior en `src/test/java/org/ups/ticketsoporte/enroutenotification/functional/EnRouteNotificationSteps.java`
- [X] T020 [P] [US1] Unit test de `DispatchEnRouteNotificationUseCase` (envío exitoso + idempotencia con dos toques a pocos segundos de distancia, incluyendo un caso que cruce un límite de minuto/bloque de reloj) en `src/test/java/org/ups/ticketsoporte/enroutenotification/application/DispatchEnRouteNotificationUseCaseTest.java`
- [X] T021 [P] [US1] Integration test de persistencia de `DispatchNotification` y de la consulta de ventana deslizante (`dispatchedAt` dentro de los últimos 60 s) bajo el lock de `Job` en `src/test/java/org/ups/ticketsoporte/enroutenotification/infrastructure/persistence/DispatchNotificationRepositoryIntegrationTest.java`

### Implementation for User Story 1

- [X] T022 [P] [US1] Implementar la entidad de dominio `DispatchNotification` (campos y enum `result` de `data-model.md`) en `src/main/java/org/ups/ticketsoporte/enroutenotification/domain/DispatchNotification.java`
- [X] T023 [P] [US1] Implementar la entidad de dominio `MessageTemplateVersion` en `src/main/java/org/ups/ticketsoporte/enroutenotification/domain/MessageTemplateVersion.java`
- [X] T024 [US1] Implementar `DispatchEnRouteNotificationUseCase` (valida estado del trabajo, resuelve plantilla activa, compone mensaje, invoca `NotificationChannelPort`, persiste el resultado) en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/DispatchEnRouteNotificationUseCase.java` (depende de T011-T015, T017, T022-T023)
- [X] T025 [US1] Implementar `DispatchNotificationController` (`POST /api/jobs/{jobId}/dispatch-notifications`, `GET .../latest`) usando las interfaces generadas por openapi-generator en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/web/DispatchNotificationController.java` (depende de T002, T024)
- [X] T026 [US1] Implementar la idempotencia como ventana deslizante real (research.md §4, revisado): dentro de la misma transacción que adquiere el lock pesimista de fila sobre el `Job` (vía `JobRepository`, T017), consultar si existe un `DispatchNotification` con `dispatchedAt` dentro de los 60 s previos al instante actual antes de crear uno nuevo — apoyado en el índice creado por T007, sin depender de un índice único por bloque de tiempo fijo — en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/DispatchEnRouteNotificationUseCase.java` (depende de T017, T024)
- [X] T027 [US1] Conectar la transición de estado del `Job` (`SCHEDULED` → `EN_ROUTE`) al resultado `SENT` dentro de `DispatchEnRouteNotificationUseCase`, usando el mismo lock adquirido en T026 (depende de T017, T024)

**Checkpoint**: User Story 1 funcional y probable de forma independiente

---

## Phase 4: User Story 2 - PO/gerente edita el texto del mensaje sin depender de un despliegue (Priority: P2)

**Goal**: El PO/gerente actualiza el texto de la plantilla activa y ve el cambio reflejado
en el siguiente envío, sin despliegue de código; el historial de versiones queda visible.

**Independent Test**: Ejecutar el Escenario 4 de `quickstart.md`: editar la plantilla,
repetir un envío de US1 y confirmar el nuevo texto; consultar el historial.

### Tests for User Story 2

- [X] T028 [P] [US2] Feature Gherkin con los 2 Acceptance Scenarios de US2 (edición sin redeploy, historial visible) en `src/test/resources/features/message_template_management.feature`
- [X] T029 [P] [US2] Step definitions del feature anterior en `src/test/java/org/ups/ticketsoporte/enroutenotification/functional/MessageTemplateSteps.java`
- [X] T030 [P] [US2] Unit test de `UpdateMessageTemplateUseCase` (crea nueva versión, no sobrescribe) en `src/test/java/org/ups/ticketsoporte/enroutenotification/application/UpdateMessageTemplateUseCaseTest.java`
- [X] T031 [P] [US2] Integration test de resolución de versión activa (`activeFrom <= now`, máxima versión) en `src/test/java/org/ups/ticketsoporte/enroutenotification/infrastructure/persistence/MessageTemplateRepositoryIntegrationTest.java`

### Implementation for User Story 2

- [X] T032 [US2] Implementar `UpdateMessageTemplateUseCase` (crea nueva versión activa, conserva historial) en `src/main/java/org/ups/ticketsoporte/enroutenotification/application/UpdateMessageTemplateUseCase.java` (depende de T013, T023)
- [X] T033 [US2] Implementar `MessageTemplateController` (`GET/PUT /api/message-templates/{templateKey}`, `GET .../versions`) en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/web/MessageTemplateController.java` (depende de T002, T032)
- [X] T034 [US2] Implementar la consulta de resolución de versión activa en el adapter de `MessageTemplateRepository` en `src/main/java/org/ups/ticketsoporte/enroutenotification/infrastructure/persistence/` (depende de T014)

**Checkpoint**: User Story 1 y 2 funcionan de forma independiente

---

## Phase 5: User Story 3 - Gerente ve con claridad cuando un envío no pudo realizarse (Priority: P3)

**Goal**: Cuando falta el teléfono del cliente, el canal rechaza el envío, o el trabajo no
está en un estado válido, el sistema no falla en silencio: registra un error explícito
consultable por el gerente.

**Independent Test**: Ejecutar el Escenario 3 y 5 de `quickstart.md` (usando los trabajos
precargados `{jobScheduledNoPhone}` y `{jobCompleted}`); verificar `result` y
`failureReason` vía `GET .../latest`.

### Tests for User Story 3

- [X] T035 [P] [US3] Feature Gherkin con el Acceptance Scenario de US3 (falta de teléfono) más los edge cases de canal fallido y estado inválido en `src/test/resources/features/dispatch_error_visibility.feature`
- [X] T036 [P] [US3] Step definitions del feature anterior en `src/test/java/org/ups/ticketsoporte/enroutenotification/functional/DispatchErrorVisibilitySteps.java`
- [X] T037 [P] [US3] Unit test de manejo de errores de `DispatchEnRouteNotificationUseCase` (`SKIPPED_NO_PHONE`, `FAILED_CHANNEL`, `REJECTED_INVALID_STATE`, con `failureReason` no nulo) — consolidado como casos adicionales en `src/test/java/org/ups/ticketsoporte/enroutenotification/application/DispatchEnRouteNotificationUseCaseTest.java` en vez de un archivo separado, ya que ejercitan el mismo caso de uso que T020

### Implementation for User Story 3

- [X] T038 [US3] Extender `DispatchEnRouteNotificationUseCase` para detectar teléfono faltante y fallos del canal, registrando `result`/`failureReason` sin lanzar una excepción no controlada (FR-007, FR-008) (depende de T024)
- [X] T039 [US3] Extender `DispatchEnRouteNotificationUseCase` para rechazar estados de trabajo inválidos con `REJECTED_INVALID_STATE` (FR-009) (depende de T024)
- [X] T040 [US3] Confirmar que `GET /api/jobs/{jobId}/dispatch-notifications/latest` (T025) expone `failureReason` de forma clara para el consumo del panel del gerente (US-06)

**Checkpoint**: Las tres historias de usuario son funcionales de forma independiente

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Verificación de calidad transversal a las tres historias

- [X] T041 [P] Ejecutar el reporte de cobertura JaCoCo y verificar los umbrales (>80% por clase, ≥80% global); añadir pruebas donde falte cobertura, en cualquier archivo bajo `src/test/java/org/ups/ticketsoporte/enroutenotification/`
- [X] T042 [P] Revisar y actualizar `specs/001-notificacion-en-camino/quickstart.md` si el comportamiento real de los endpoints o los IDs de los datos precargados difieren de lo documentado
- [X] T043 Revisión de código en `src/main/java/org/ups/ticketsoporte/enroutenotification/` para violaciones de SOLID/YAGNI/DRY (un hallazgo: uso de `@Service`/`@Transactional` en los use cases requería aclarar la constitución — ver `constitution.md` v1.0.1)
- [X] T044 Ejecutar manualmente los 5 escenarios de `quickstart.md` de punta a punta contra el servicio levantado

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sin dependencias — puede iniciar de inmediato; dentro de Setup, T006-T008 (creación de tablas) pueden avanzar en paralelo pero T009 (seed data) depende de las tres
- **Foundational (Phase 2)**: depende de Setup — bloquea todas las historias
- **User Stories (Phase 3+)**: todas dependen de Foundational
  - Pueden avanzar en paralelo (si hay capacidad) o en orden de prioridad P1 → P2 → P3
- **Polish (Phase 6)**: depende de que las historias deseadas estén completas

### User Story Dependencies

- **US1 (P1)**: sin dependencia de otras historias
- **US2 (P2)**: técnicamente independiente de US1 (comparte `MessageTemplateVersion` de Foundational, no el flujo de envío); puede probarse aunque US1 no esté implementada usando un envío simulado
- **US3 (P3)**: extiende el mismo `DispatchEnRouteNotificationUseCase` de US1 (T024); requiere que T024 exista antes de T038/T039, por lo que en la práctica se implementa después de US1 aunque conceptualmente es una historia independiente

### Within Each User Story

- Tests antes de la implementación (deben fallar primero)
- Entidades de dominio antes que casos de uso
- Casos de uso antes que controladores
- Historia completa antes de pasar a la siguiente prioridad

### Parallel Opportunities

- T003, T004 (Setup) en paralelo; T006, T007, T008 (migraciones de esquema) en paralelo entre sí, antes de T009 (seed data, secuencial tras ellas)
- T012, T013, T017 (Foundational) en paralelo entre sí (T010, T011, T014, T015, T016 tienen dependencias secuenciales o comparten archivos de configuración)
- Todos los tests marcados [P] dentro de una historia en paralelo
- T022, T023 (entidades de dominio de US1) en paralelo
- Una vez completada Foundational, US1 y US2 pueden trabajarse en paralelo por desarrolladores distintos; US3 requiere T024 de US1 completo

---

## Parallel Example: User Story 1

```bash
# Lanzar en paralelo los tests de User Story 1:
Task: "Feature Gherkin en src/test/resources/features/en_route_notification.feature"
Task: "Unit test de DispatchEnRouteNotificationUseCase en src/test/java/.../application/DispatchEnRouteNotificationUseCaseTest.java"
Task: "Integration test en src/test/java/.../infrastructure/persistence/DispatchNotificationRepositoryIntegrationTest.java"

# Lanzar en paralelo las entidades de dominio de User Story 1:
Task: "DispatchNotification en src/main/java/.../domain/DispatchNotification.java"
Task: "MessageTemplateVersion en src/main/java/.../domain/MessageTemplateVersion.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 solamente)

1. Completar Phase 1: Setup
2. Completar Phase 2: Foundational (bloqueante)
3. Completar Phase 3: User Story 1
4. **DETENER Y VALIDAR**: probar User Story 1 de forma independiente (Escenarios 1-2 de quickstart.md)
5. Desplegar/demostrar si está listo

### Incremental Delivery

1. Setup + Foundational → base lista
2. Añadir US1 → probar independientemente → demo (MVP)
3. Añadir US2 → probar independientemente → demo
4. Añadir US3 → probar independientemente → demo
5. Cada historia agrega valor sin romper las anteriores

### Parallel Team Strategy

Con más de un desarrollador:

1. El equipo completa Setup + Foundational en conjunto
2. Una vez lista Foundational:
   - Desarrollador A: User Story 1
   - Desarrollador B: User Story 2 (independiente del flujo de envío de US1)
3. User Story 3 se aborda después de que T024 (US1) esté disponible

---

## Notes

- [P] = archivos distintos, sin dependencias entre sí
- [Story] mapea la tarea a su historia de usuario para trazabilidad
- Verificar que los tests fallan antes de implementar
- Detenerse en cada checkpoint para validar la historia de forma independiente
- Evitar: tareas vagas, conflictos de archivo compartido, dependencias cruzadas entre historias que rompan la independencia
