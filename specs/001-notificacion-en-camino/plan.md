# Implementation Plan: Mensaje automático al cliente al salir el técnico

**Branch**: `001-notificacion-en-camino` | **Date**: 2026-07-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-notificacion-en-camino/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command. See `.specify/templates/plan-template.md` for the execution workflow.

## Summary

Al pulsar "voy en camino" sobre un trabajo agendado, el técnico dispara el
envío de un mensaje automático (WhatsApp o SMS, según el canal ya usado por el
cliente) con su nombre, la hora estimada de llegada y el nombre del negocio.
El envío es idempotente ante doble toque en ≤60 s, usa una plantilla de texto
versionada editable por el PO/gerente sin redeploy, y registra un error
explícito (no silencioso) cuando falta el teléfono del cliente o el canal
rechaza el envío. Técnicamente: un caso de uso de aplicación orquesta un
puerto de dominio hacia el canal de mensajería y un repositorio de
plantillas/notificaciones, expuesto vía dos recursos HTTP contract-first
(disparo del evento y gestión de plantilla), siguiendo Clean Architecture.

## Technical Context

**Language/Version**: Java 25 (toolchain ya configurado en `build.gradle`)

**Primary Dependencies**: Spring Boot 4.1.0 (`spring-boot-starter-webmvc`,
`spring-boot-starter-data-jpa`), Lombok, H2 (dev/test). A añadir para esta
historia: plugin JaCoCo (Gradle), `openapi-generator-gradle-plugin`, Cucumber
(`cucumber-java`, `cucumber-junit-platform-engine`) para pruebas funcionales,
Flyway (`org.springframework.boot:spring-boot-starter-flyway`) para versionar el esquema y precargar
datos (ver `research.md` §2, §6 y §8).

**Storage**: Relacional vía Spring Data JPA; H2 para desarrollo/test (ya
configurado); motor de producción no definido por esta historia (fuera de
alcance, ver `research.md` §3). El esquema (tablas `job`, `dispatch_notification`,
`message_template_version`) y los datos de prueba precargados se gestionan con
migraciones Flyway versionadas en `src/main/resources/db/migration`, no con
`ddl-auto` de Hibernate (research.md §8).

**Testing**: JUnit 5 + AssertJ (unit e integración, estructurados
Given-When-Then) y Cucumber sobre los escenarios Gherkin del spec (funcional/
aceptación), con cobertura verificada por JaCoCo (Principio V).

**Target Platform**: Servicio backend Spring Boot (contenedor Linux).

**Project Type**: Servicio web único (Gradle single-module), organizado en
capas de Clean Architecture dentro del mismo módulo.

**Performance Goals**: Sin SLA de throughput específico dado el volumen de un
negocio de servicio residencial; el aviso debe reflejarse para el cliente en
el orden de segundos tras el toque del técnico (alineado a SC-001), no
milisegundos garantizados.

**Constraints**: El proveedor real de WhatsApp/SMS no está definido por esta
historia (ver `research.md` §1); se aísla detrás de un puerto para no
bloquear el diseño. La ventana de idempotencia es de 60 s deslizantes,
relativa al intento anterior, no un bloque de tiempo fijo (FR-003, ver
`research.md` §4).

**Scale/Scope**: Alcance de una sola historia (US-03): 2 recursos HTTP, 3
entidades de datos nuevas (`DispatchNotification`, `MessageTemplateVersion` y
su historial), más un puerto mínimo `JobRepository` (lectura y actualización
de estado) propio de esta historia, ya que `Job` no existe aún en el
repositorio (research.md §7).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación | Estado |
|---|---|---|
| I. Clean Architecture | Diseño usa `NotificationChannelPort` y repositorios como puertos de dominio/aplicación, implementados por adapters de infraestructura (JPA, mensajería). Controladores HTTP y JPA quedan en Frameworks & Drivers. | PASS |
| II. BDD (unit/integración/funcional) | Unit+integración en JUnit5/AssertJ Given-When-Then; funcional en Cucumber directamente sobre los escenarios Gherkin del spec. | PASS |
| III. SOLID/YAGNI/DRY | Selección de proveedor de mensajería y motor de BD explícitamente diferida (no sobre-diseñada); idempotencia resuelta con una verificación de ventana deslizante bajo el lock de fila ya necesario para `Job`, sin infraestructura de locks distribuida adicional. | PASS |
| IV. API-First (OpenAPI) | Contrato en `contracts/openapi.yaml` definido antes de la implementación; server stubs se generan con `openapi-generator` (a añadir al build, ver Technical Context). | PASS |
| V. Cobertura (JaCoCo ≥80%) | Requiere añadir el plugin JaCoCo con `jacocoTestCoverageVerification`, aún no presente en `build.gradle`. No es una violación de principio, es trabajo de setup pendiente para esta historia. | PASS (con tarea de setup registrada en Phase 2) |

No hay violaciones que requieran justificación en Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/001-notificacion-en-camino/
├── plan.md              # This file (/speckit-plan command output)
├── research.md          # Phase 0 output (/speckit-plan command)
├── data-model.md         # Phase 1 output (/speckit-plan command)
├── quickstart.md        # Phase 1 output (/speckit-plan command)
├── contracts/           # Phase 1 output (/speckit-plan command)
│   └── openapi.yaml
└── tasks.md             # Phase 2 output (/speckit-tasks command - NOT created by /speckit-plan)
```

### Source Code (repository root)

```text
src/main/java/org/ups/ticketsoporte/
├── enroutenotification/
│   ├── domain/
│   │   ├── DispatchNotification.java
│   │   ├── MessageTemplateVersion.java
│   │   └── NotificationChannelPort.java        # puerto (interfaz)
│   ├── application/
│   │   ├── DispatchEnRouteNotificationUseCase.java
│   │   ├── UpdateMessageTemplateUseCase.java
│   │   ├── DispatchNotificationRepository.java # puerto (interfaz)
│   │   └── MessageTemplateRepository.java       # puerto (interfaz)
│   └── infrastructure/
│       ├── web/
│       │   ├── DispatchNotificationController.java
│       │   └── MessageTemplateController.java
│       ├── persistence/
│       │   ├── DispatchNotificationJpaRepository.java
│       │   ├── MessageTemplateVersionJpaRepository.java
│       │   └── entities...
│       └── messaging/
│           └── (adapter de canal, según proveedor elegido en implementación)
└── TicketsoporteServiceApplication.java

src/main/resources/openapi/
└── openapi.yaml                                  # copia/fuente para openapi-generator

src/main/resources/db/migration/                   # Flyway (research.md §8)
├── V1__create_job_table.sql                       # esquema mínimo de Job (puerto propio de esta historia)
├── V2__create_dispatch_notification_table.sql     # esquema + índices de DispatchNotification
├── V3__create_message_template_version_table.sql  # esquema de MessageTemplateVersion
└── V4__seed_data.sql                              # datos precargados: job(s) de ejemplo en SCHEDULED
                                                    # (con y sin teléfono), una versión activa de
                                                    # `technician-en-route`, usados por quickstart.md
                                                    # y por las pruebas de integración/funcionales

src/test/java/org/ups/ticketsoporte/enroutenotification/
├── domain/            # unit tests
├── application/        # unit tests (casos de uso, con fakes de los puertos)
├── infrastructure/      # integration tests (persistencia real/contenedorizada)
└── functional/          # Cucumber runner + steps
    └── resources/features/  # .feature (Gherkin, alineado a spec.md)
```

**Structure Decision**: Módulo Gradle único (ya existente); la nueva
funcionalidad se organiza en el paquete de feature
`org.ups.ticketsoporte.enroutenotification` con subpaquetes
`domain` / `application` / `infrastructure`, aplicando Clean Architecture a
nivel de paquete dentro de un mismo proyecto — sin justificarse aún módulos
Gradle separados por capa (YAGNI: no hay necesidad actual de desplegar capas
por separado).

## Complexity Tracking

*Sin violaciones registradas: la tabla se omite porque el Constitution Check no encontró incumplimientos que requieran justificación.*
