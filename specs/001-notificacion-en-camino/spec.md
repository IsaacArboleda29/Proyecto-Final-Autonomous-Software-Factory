# Feature Specification: Mensaje automático al cliente al salir el técnico

**Feature Branch**: `001-notificacion-en-camino`

**Created**: 2026-07-05

**Status**: Draft

**Input**: User description: "US-03 · Mensaje automático al cliente al salir · épica E-01 · 5 pts — Como cliente residencial, quiero recibir un mensaje automático cuando el técnico salga hacia mi casa, para saber que el servicio está en curso y a qué hora estimada llega. Incluye plantilla de mensaje versionada (editable por PO/gerente sin redeploy), envío por el canal que el cliente ya usa (WhatsApp o SMS), manejo de error visible al gerente cuando falta el teléfono del cliente, e idempotencia ante doble toque de 'voy en camino' en ≤60s. Origen: us:US-03, r:R-02, r:R-04, r:R-09; pains: ventana-tiempo-amplia, espera-sin-informacion."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Cliente recibe aviso de salida del técnico (Priority: P1)

Un cliente residencial con un trabajo agendado quiere saber, en el momento en que el
técnico sale hacia su casa, que el servicio está en marcha y a qué hora aproximada
llegará, sin tener que llamar o preguntar.

**Why this priority**: Es el valor central de la historia y resuelve directamente los
dolores "ventana de tiempo amplia" y "espera sin información". Sin este flujo no hay
historia; el resto (plantilla editable, manejo de errores, idempotencia) son refuerzos
sobre este flujo base.

**Independent Test**: Se puede probar de forma aislada creando un trabajo agendado con
teléfono de cliente cargado, haciendo que el técnico pulse "voy en camino" y verificando
que el cliente recibe un único mensaje con nombre del técnico, hora estimada de llegada
y nombre del negocio, por el canal (WhatsApp o SMS) configurado para ese cliente.

**Acceptance Scenarios**:

1. **Given** un trabajo agendado con teléfono del cliente cargado, **When** el técnico
   pulsa "voy en camino", **Then** el cliente recibe un mensaje con la hora estimada de
   llegada por el canal que ya usa (WhatsApp o SMS).
2. **Given** que el cliente recibió el mensaje, **When** lo abre, **Then** el mensaje
   muestra al menos: nombre del técnico, hora estimada de llegada y nombre del negocio.
3. **Given** un trabajo agendado, **When** el técnico pulsa "voy en camino" dos veces en
   un lapso de 60 segundos o menos, **Then** el cliente recibe un único mensaje (no
   duplicado).

---

### User Story 2 - PO/gerente edita el texto del mensaje sin depender de un despliegue (Priority: P2)

El PO o el gerente necesita ajustar el copy del mensaje enviado a clientes (tono,
redacción, datos incluidos dentro de lo permitido) sin pedirle a desarrollo que haga un
redeploy, y necesita poder ver qué versión de texto estaba activa en un momento dado.

**Why this priority**: Habilita iteración de negocio sobre el mensaje (pruebas de copy,
corrección de errores de redacción) de forma independiente del ciclo de desarrollo. Es
valioso por sí solo aunque la historia 1 ya esté funcionando con una plantilla por
defecto.

**Independent Test**: Se puede probar de forma aislada editando el texto de la plantilla
activa desde la herramienta de gestión, confirmando que un nuevo envío usa el texto
actualizado sin ningún cambio de código ni despliegue, y confirmando que la versión
anterior queda visible en el historial.

**Acceptance Scenarios**:

1. **Given** una plantilla de mensaje activa, **When** el PO o gerente edita su texto y
   guarda el cambio, **Then** el siguiente mensaje enviado usa el texto actualizado sin
   requerir un despliegue.
2. **Given** que se guardó un cambio de texto, **When** se consulta el historial de la
   plantilla, **Then** las versiones anteriores permanecen visibles con su fecha de
   vigencia.

---

### User Story 3 - Gerente ve con claridad cuando un envío no pudo realizarse (Priority: P3)

El gerente necesita enterarse, de forma explícita y no silenciosa, cuando un trabajo no
pudo notificar al cliente porque falta el teléfono cargado, para poder corregir el dato
o avisar al cliente por otro medio.

**Why this priority**: Evita que fallos de envío pasen desapercibidos y protejan la
confianza del cliente y del negocio. Depende de que exista el flujo de envío (Historia 1)
pero es una capa de visibilidad que se puede construir y probar por separado.

**Independent Test**: Se puede probar de forma aislada creando un trabajo sin teléfono de
cliente cargado, haciendo que el técnico pulse "voy en camino", y verificando que el
panel de gestión (US-06) muestra un error claro asociado a ese trabajo, sin que el
sistema falle silenciosamente.

**Acceptance Scenarios**:

1. **Given** un trabajo agendado sin teléfono del cliente cargado, **When** el técnico
   pulsa "voy en camino", **Then** el sistema no envía ningún mensaje y registra un error
   claro visible en el panel del gerente (US-06), identificando el trabajo afectado y la
   causa.

---

### Edge Cases

- El técnico pulsa "voy en camino" dos veces en ≤ 60 s: se envía un único mensaje al
  cliente (ver Historia 1, escenario 3).
- El trabajo no tiene teléfono de cliente cargado: no se envía mensaje y se registra un
  error visible para el gerente (ver Historia 3), nunca un fallo silencioso.
- El canal de envío (WhatsApp o SMS) rechaza o falla el envío por una causa distinta a la
  falta de teléfono (por ejemplo, número inválido o proveedor no disponible): el sistema
  registra el mismo tipo de error visible para el gerente que en el caso de teléfono
  faltante, identificando la causa reportada por el canal.
- El técnico pulsa "voy en camino" para un trabajo que ya fue marcado como finalizado o
  cancelado: el sistema no envía el mensaje y lo registra como error visible para el
  gerente.
- Se edita la plantilla del mensaje mientras un envío está en curso: el envío en curso
  usa la versión de plantilla vigente al momento en que se disparó el envío, no una
  versión guardada después de iniciado.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST enviar un mensaje al cliente cuando el técnico marque
  "voy en camino" sobre un trabajo agendado, usando el canal (WhatsApp o SMS) que el
  cliente ya usa según su información de contacto registrada.
- **FR-002**: El mensaje enviado MUST incluir, como mínimo, el nombre del técnico, la
  hora estimada de llegada y el nombre del negocio.
- **FR-003**: El sistema MUST garantizar que, si el técnico marca "voy en camino" más de
  una vez para el mismo trabajo dentro de una ventana de 60 segundos, se envíe un único
  mensaje al cliente (idempotencia por trabajo y ventana de tiempo).
- **FR-004**: El sistema MUST usar una plantilla de texto versionada para componer el
  mensaje, de forma que el PO o el gerente puedan modificar el copy sin requerir un
  despliegue de código.
- **FR-005**: El sistema MUST conservar el historial de versiones de la plantilla del
  mensaje, incluyendo el texto y el período de vigencia de cada versión.
- **FR-006**: El sistema MUST usar, para cada envío, la versión de la plantilla vigente
  en el momento en que se dispara el envío.
- **FR-007**: Si el trabajo no tiene teléfono del cliente cargado, el sistema MUST
  omitir el envío y registrar un error explícito, visible para el gerente en el panel de
  gestión (US-06), identificando el trabajo y la causa del error.
- **FR-008**: Si el envío es rechazado por el canal (WhatsApp o SMS) por una causa
  distinta a la falta de teléfono, el sistema MUST registrar igualmente un error
  explícito y visible para el gerente, identificando el trabajo y la causa reportada.
- **FR-009**: El sistema MUST rechazar (sin enviar mensaje y registrando el error
  correspondiente) los intentos de marcar "voy en camino" sobre trabajos que no están en
  un estado agendado/activo válido para ese evento.

### Key Entities

- **Trabajo (Job)**: Servicio agendado para un cliente residencial; incluye estado
  (agendado, en camino, finalizado, cancelado), técnico asignado, y datos de contacto
  del cliente (incluyendo teléfono, si está cargado).
- **Notificación de salida**: Registro de un intento de aviso "voy en camino" para un
  trabajo, con resultado (enviado, omitido por falta de teléfono, fallido por el canal),
  canal usado, hora estimada de llegada comunicada, y la versión de plantilla utilizada.
- **Plantilla de mensaje**: Texto configurable usado para componer la notificación;
  versionada, con historial de cambios (texto, autor del cambio, período de vigencia).
- **Técnico**: Persona que presta el servicio; su nombre se incluye en el mensaje.
- **Cliente**: Destinatario de la notificación; tiene un canal de contacto preferente
  (WhatsApp o SMS) y opcionalmente un teléfono cargado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100% de los trabajos agendados con teléfono de cliente cargado generan
  un mensaje al cliente al marcar "voy en camino", entregado por el canal ya usado por
  el cliente.
- **SC-002**: El 0% de los eventos de doble toque de "voy en camino" en una ventana de
  60 segundos generan más de un mensaje al cliente.
- **SC-003**: El 100% de los trabajos sin teléfono cargado (o con envío rechazado por el
  canal) quedan registrados como error visible para el gerente, sin excepciones
  silenciosas.
- **SC-004**: El PO o el gerente pueden actualizar el texto del mensaje y confirmar que
  un envío posterior refleja el cambio, sin ninguna intervención de desarrollo ni
  despliegue de código.
- **SC-005**: El historial de la plantilla permite identificar, para cualquier envío
  pasado, qué versión de texto se usó.

## Assumptions

- La hora estimada de llegada es provista o confirmada por el técnico (o calculada por
  un sistema externo ya existente) en el momento de marcar "voy en camino"; esta
  historia consume ese dato pero no define cómo se calcula.
- El canal preferente del cliente (WhatsApp o SMS) ya está determinado por R-09 y
  disponible como dato del cliente antes de este flujo; esta historia no define cómo se
  selecciona ese canal, solo lo usa.
- El panel de gestión referido en US-06 ya existe o se está construyendo en paralelo
  como el lugar donde se muestran los errores de envío al gerente; esta historia produce
  el registro de error, US-06 lo presenta.
- La ventana de idempotencia es fija en 60 segundos por trabajo, tal como se especifica
  en las notas de refinamiento (R-10).
- Un trabajo solo puede estar en estados "agendado", "en camino", "finalizado" o
  "cancelado"; el evento "voy en camino" solo es válido en estado "agendado".
