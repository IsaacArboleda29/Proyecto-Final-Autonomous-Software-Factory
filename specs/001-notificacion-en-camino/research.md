# Research: Mensaje automático al cliente al salir el técnico

## 1. Canal de envío (WhatsApp / SMS)

- **Decision**: Definir un puerto de dominio `NotificationChannelPort` (Clean
  Architecture, Principio I) con un método `send(NotificationMessage)`. La
  selección del proveedor concreto (p. ej. Twilio, Meta Cloud API, o un gateway
  interno ya usado por la organización) se resuelve en un adapter de
  infraestructura, configurado por canal (`WHATSAPP`, `SMS`) vía propiedades de
  Spring (`spring.config` / `application.yaml`), sin que el dominio ni el caso de
  uso conozcan el proveedor.
- **Rationale**: La especificación (US-03) asume que el canal preferente del
  cliente ya está determinado (R-09) y solo necesita ser usado, no
  seleccionado. Aislar el proveedor detrás de un puerto cumple el Principio I
  (dependencias apuntan hacia adentro) y permite cambiar de proveedor sin tocar
  casos de uso ni dominio.
- **Alternatives considered**: Integrar un SDK de proveedor directamente en el
  caso de uso — rechazado por violar Clean Architecture y por acoplar la
  historia a una decisión de proveedor que no forma parte de su alcance.

## 2. Estrategia de pruebas BDD (Principio II)

- **Decision**: JUnit 5 + AssertJ para tests unitarios y de integración,
  nombrados y estructurados en Given-When-Then (secciones `// given`, `// when`,
  `// then` o métodos `given...when...then...`). Para tests funcionales, usar
  Cucumber (`io.cucumber:cucumber-java`, `io.cucumber:cucumber-junit-platform-engine`)
  ejecutando los escenarios Gherkin ya presentes en `spec.md` contra la capa de
  API vía `spring-boot-starter-webmvc-test` (MockMvc) o un cliente HTTP contra un
  contexto Spring Boot completo.
- **Rationale**: Los criterios de aceptación de la historia ya están redactados
  en Gherkin; reutilizarlos como features de Cucumber para las pruebas
  funcionales evita traducir el lenguaje de negocio a código de test y cumple
  directamente el Principio II. JUnit5+AssertJ es suficiente para unit/
  integración sin añadir dependencias adicionales innecesarias (YAGNI).
- **Alternatives considered**: Spock (Groovy) — rechazado por introducir un
  lenguaje/runtime adicional sin necesidad, dado que el proyecto es 100% Java.

## 3. Persistencia

- **Decision**: Spring Data JPA con entidades en la capa de infraestructura
  (adapters de persistencia), mapeando a los agregados de dominio mediante
  interfaces de repositorio (puertos) definidas en la capa de aplicación. H2 se
  mantiene como base de datos para desarrollo/test (ya configurada en el
  proyecto); el motor de producción no está definido por esta historia y queda
  fuera de su alcance (JPA lo hace intercambiable sin tocar dominio/casos de
  uso).
- **Rationale**: Consistente con la infraestructura ya presente en
  `build.gradle` (`spring-boot-starter-data-jpa`, H2) y con el Principio I
  (persistencia como detalle reemplazable).

## 4. Mecanismo de idempotencia (FR-003, ventana de 60 s)

- **Decision (revisado)**: FR-003 exige una ventana *deslizante* de 60 s
  relativa al último toque real ("si el técnico marca 'voy en camino' más de
  una vez ... dentro de una ventana de 60 segundos"), no un bloque de tiempo
  fijo/alineado al reloj. La implementación anterior basada en un índice único
  sobre un bloque calendario de 60 s ("bucket") queda descartada: dos toques a
  5 s de distancia que caen en bloques distintos (p. ej. `:58` y el `:03`
  siguiente) no serían detectados como duplicados, violando FR-003/SC-002. En
  su lugar: dentro de una transacción, con un lock pesimista por `jobId`
  (adquirido sobre la fila del `Job`, ver §7 — el mismo lock que ya se
  necesita para la transición de estado), el caso de uso consulta si existe un
  `DispatchNotification` con `dispatchedAt` dentro de los 60 s previos al
  instante actual antes de crear uno nuevo. Si existe, no se crea un nuevo
  registro ni se reenvía el mensaje.
- **Rationale**: El lock por `jobId` sobre la fila de `Job` ya es necesario
  para serializar la transición de estado `SCHEDULED` → `EN_ROUTE` (evitar que
  dos toques concurrentes procesen ambos la transición); reutilizar ese mismo
  lock para la comprobación de la ventana deslizante evita condiciones de
  carrera entre toques casi simultáneos sin introducir un mecanismo de
  bloqueo adicional (YAGNI), y sí modela correctamente la semántica relativa
  de FR-003 en vez de una aproximación por bloques fijos.
- **Alternatives considered**:
  - Índice único por bloque de 60 s alineado al reloj — descartado: no
    implementa la semántica relativa de FR-003 (ver arriba).
  - Lock distribuido (p. ej. Redis) — rechazado por ser una dependencia de
    infraestructura adicional no justificada cuando ya existe un lock a nivel
    de fila disponible en la misma base de datos relacional y la misma
    transacción usada para el `Job`.

## 5. Versionado de plantilla de mensaje (FR-004, FR-005, FR-006)

- **Decision**: Tabla `message_template_version` con `template_key`,
  `content`, `version`, `active_from`, `created_by`, y exactamente una versión
  "activa" por `template_key` en un momento dado (determinada por
  `active_from` más reciente ≤ ahora). El envío resuelve la versión activa en
  el instante en que se dispara el envío y la referencia en el registro de
  notificación (FR-006).
- **Rationale**: Cumple el requisito de historial y de "sin redeploy" (el
  contenido vive en base de datos, editable vía API, no en código fuente).

## 6. Contrato API (Principio IV — API-First)

- **Decision**: La historia expone dos superficies HTTP, ambas contract-first
  vía OpenAPI (`specs/001-notificacion-en-camino/contracts/openapi.yaml`),
  usadas como entrada a `openapi-generator` para el código de servidor
  (interfaces de controlador y DTOs):
  1. `POST /api/jobs/{jobId}/dispatch-notifications` — dispara el evento "voy
     en camino" para un trabajo (idempotente).
  2. `GET/PUT /api/message-templates/{templateKey}` y
     `GET /api/message-templates/{templateKey}/versions` — gestión y consulta
     de historial de la plantilla, para el PO/gerente (Historia 2).
- **Rationale**: Cumple el Principio IV; separa el disparo del evento (acción
  del técnico) de la gestión de plantilla (acción del PO/gerente) como
  recursos independientes y alineados a las historias de usuario 1 y 2.

## 7. Acceso al Job (dependencia externa inexistente en el código actual)

- **Decision**: `spec.md` y `data-model.md` asumen un `Job` ya existente en el
  sistema con estado, técnico asignado y datos de contacto del cliente. A la
  fecha de este plan, `Job` no existe en ningún paquete del repositorio (no
  hay entidad, puerto ni adapter). Para no bloquear esta historia en un
  bounded context que no le pertenece, se define un puerto mínimo
  `JobRepository` (propiedad de esta feature, en
  `enroutenotification.application`) con solo las operaciones que US-03
  necesita: `findById(jobId)` (devuelve estado, técnico, teléfono/canal del
  cliente, nombre del negocio) y `updateStatus(jobId, status)` con lock
  pesimista de fila. Un adapter JPA mínimo lo implementa contra una tabla
  `job` reducida a esos campos.
- **Rationale**: Definir el puerto y un adapter mínimo dentro de esta feature
  (en vez de asumir que "alguien más" ya lo proveerá) hace la historia
  implementable de forma aislada, cumple Clean Architecture (el caso de uso
  depende de una interfaz, no de una tabla concreta) y evita sobre-diseñar un
  módulo compartido de "Job" completo antes de que exista una segunda
  necesidad real (YAGNI). Si en el futuro otra historia introduce un
  bounded context de `Job` más completo, este puerto se re-apunta a él sin
  cambiar el caso de uso.
- **Alternatives considered**: Bloquear esta historia hasta que exista una
  feature de `Job` separada — rechazado porque no hay ninguna referencia a tal
  feature en el backlog disponible y dejaría US-03 sin poder implementarse.

## 8. Esquema de base de datos y datos precargados

- **Decision**: Gestionar el esquema (tablas `job` — reducida, ver §7 —,
  `dispatch_notification`, `message_template_version`) con migraciones Flyway
  versionadas en `src/main/resources/db/migration` (`V1__..sql`, `V2__..sql`,
  ...), en vez de `spring.jpa.hibernate.ddl-auto`. Una migración adicional
  (`V4__seed_data.sql`) precarga datos de ejemplo: un `Job` en estado
  `SCHEDULED` con teléfono cargado (Escenarios 1, 2 y 4 de `quickstart.md`),
  uno en `SCHEDULED` sin teléfono (Escenario 3), uno en `COMPLETED` (Escenario
  5), y una versión activa inicial de la plantilla `technician-en-route`.
- **Rationale**: Un esquema versionado y auditable es más seguro que dejar que
  Hibernate genere el DDL automáticamente (evita drift entre entornos y entre
  ejecuciones de test); los datos precargados permiten ejecutar
  `quickstart.md` y las pruebas de integración/funcionales sin necesitar un
  paso manual de fixtures antes de cada corrida, y hacen explícitos —como
  datos versionados en el propio código— los casos límite ya identificados en
  `spec.md` (falta de teléfono, estado inválido si se agrega un `Job`
  adicional en `COMPLETED`/`CANCELLED`).
- **Alternatives considered**: `schema.sql`/`data.sql` de Spring Boot (sin
  Flyway) — rechazado por no dejar un historial versionado de cambios de
  esquema, lo cual dificulta evolucionar la tabla `job` si más adelante se
  reemplaza por un bounded context externo (ver §7). `ddl-auto: update` —
  rechazado por generar esquemas no reproducibles entre entornos.
