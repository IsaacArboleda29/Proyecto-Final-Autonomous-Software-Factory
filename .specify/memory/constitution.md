<!--
Sync Impact Report
Version change: 1.0.0 → 1.0.1
Modified principles:
  - I. Clean Architecture (Robert C. Martin) — clarified that Spring wiring/transaction
    annotations (@Service, @Component, @Transactional) are permitted directly on
    use-case classes as a narrow, explicit exception; everything else (JPA, HTTP types,
    Spring Data repositories, direct framework API calls) remains forbidden in the
    use-case layer. Non-semantic clarification of existing intent, discovered while
    implementing US-03 (001-notificacion-en-camino), where the alternative (manual
    @Configuration wiring + a hand-rolled transaction port) was rejected as YAGNI-violating
    ceremony with no real isolation benefit for a single-module service.
Added sections: N/A
Removed sections: N/A
Templates requiring updates:
  - .specify/templates/plan-template.md ⚠ pending (add Constitution Check gates for architecture layering, contract-first API design, coverage thresholds)
  - .specify/templates/spec-template.md ⚠ pending (ensure functional/BDD scenario format expectations referenced)
  - .specify/templates/tasks-template.md ⚠ pending (add task categories for OpenAPI contract generation, layered architecture tasks, coverage verification tasks)
  - .specify/templates/checklist-template.md ⚠ pending (no changes required at this time)
Follow-up TODOs: none
-->

# ticketsoporte-service Constitution

## Core Principles

### I. Clean Architecture (Robert C. Martin)
The system MUST be organized following Robert C. Martin's Clean Architecture: concentric
layers of Entities (domain), Use Cases (application), Interface Adapters (controllers,
presenters, gateways), and Frameworks & Drivers (Spring Boot, JPA, web, external
services). Dependencies MUST point strictly inward — outer layers depend on inner
layers, never the reverse. The domain layer MUST NOT import framework, persistence, or
delivery-mechanism types (e.g., no JPA annotations, Spring MVC/HTTP types, no calls to
Spring APIs). The use-case (application) layer follows the same rule for business logic,
with one narrow, explicit exception: Spring *wiring and transaction-demarcation*
annotations (`@Service`, `@Component`, `@Transactional`) MAY be used directly on use-case
classes, because they configure object lifecycle/transaction boundaries rather than
coupling business rules to a framework API — the use-case code itself still only calls
domain types and its own ports, never a framework API. Anything beyond that (JPA
annotations, HTTP types, Spring Data repository interfaces, calls to Spring beans other
than through constructor-injected ports) remains forbidden in the use-case layer.
Boundaries between layers MUST be expressed as interfaces (ports) implemented by outer
layers (adapters), enabling the domain to be tested and reasoned about independently of
infrastructure.
Rationale: Isolating business rules from frameworks and I/O keeps the domain stable,
testable, and replaceable as infrastructure evolves, and prevents architectural erosion
as the codebase grows. Forbidding `@Service`/`@Transactional` outright would force
artificial indirection (manual `@Configuration` bean wiring, a hand-rolled transaction
port) for no practical isolation benefit in a single-module Spring Boot service — that
complexity is exactly what Principle III (YAGNI) warns against.

### II. BDD Testing Discipline (Unit, Integration, Functional)
All behavior MUST be specified and verified using Behavior-Driven Development (BDD),
expressed in Given-When-Then form, across three test levels:
- Unit tests: verify domain entities and use cases in isolation, with adapters
  (persistence, external services) replaced by test doubles.
- Integration tests: verify interface adapters and framework integrations (repositories,
  messaging, external clients) against real or containerized dependencies.
- Functional tests: verify end-to-end behavior through the system's public API/contract,
  validating acceptance criteria from the user's perspective.
Test scenarios MUST be written before or alongside implementation and MUST map directly
to acceptance criteria in the feature spec. Tests are the executable definition of
"done"; a feature without passing tests at all three levels is not complete.
Rationale: BDD keeps tests aligned with business intent and readable by non-engineers,
while the three-level pyramid ensures both fast feedback (unit) and confidence in real
integrations and user-facing behavior (integration/functional).

### III. SOLID, YAGNI & DRY
All code MUST adhere to SOLID principles (Single Responsibility, Open/Closed, Liskov
Substitution, Interface Segregation, Dependency Inversion). Implementations MUST follow
YAGNI: do not build abstractions, configuration options, or extensibility points for
requirements that do not yet exist. Implementations MUST follow DRY: duplicated logic
MUST be consolidated behind a single, well-named abstraction once a real (not
speculative) duplication appears. Premature abstraction to satisfy DRY before a second
concrete use case exists is itself a YAGNI violation and MUST be avoided.
Rationale: These practices keep the codebase maintainable and change-tolerant without
over-engineering, balancing simplicity today against extensibility only when actually
needed.

### IV. API-First with OpenAPI Contracts
Every HTTP API MUST be designed contract-first: an OpenAPI specification MUST be
authored and reviewed before or alongside implementation, and MUST exist for every
exposed API at all times. Server interfaces (controllers/DTOs) and, where applicable,
client stubs MUST be generated from the OpenAPI contract using `openapi-generator`
rather than hand-written and then documented after the fact. Any change to API behavior
MUST begin with a change to the OpenAPI contract; hand-editing generated code is
forbidden — regenerate from the updated contract instead. The contract is the single
source of truth for request/response shapes, status codes, and error models.
Rationale: API-First with generated code from a single contract eliminates drift between
documentation and implementation, enables parallel client/server development, and makes
the API's public commitment explicit and reviewable.

### V. Coverage & Quality Gates (JaCoCo)
Test coverage MUST be measured with JaCoCo on every build. Per-class line coverage MUST
exceed 80%, and global project line coverage MUST be at or above 80%. The build MUST
fail (via JaCoCo coverage verification rules) when either threshold is not met. Coverage
reports MUST be generated on every CI run and MUST be reviewable as build artifacts.
Coverage is a floor, not a target: meeting the threshold with low-value tests (e.g.,
tests without meaningful assertions) does not satisfy Principle II and MUST be treated
as a defect in review.
Rationale: Enforced, automated coverage gates catch untested regressions early, while
tying the threshold to Principle II's BDD discipline prevents gaming the metric with
assertion-free tests.

## Additional Constraints

The project is a Spring Boot service (Java, Gradle). The following technology
commitments apply project-wide:
- Build tool: Gradle, with the JaCoCo plugin configured to enforce the coverage rules in
  Principle V (`jacocoTestCoverageVerification` wired into the `check` lifecycle task).
- API contracts live under version control (e.g., `openapi/` or `src/main/resources/openapi/`)
  and are the input to `openapi-generator` code generation, which MUST run as part of the
  build (not committed as manually maintained generated sources unless explicitly
  isolated and documented as such).
- Persistence, web, and other framework concerns MUST live in the outermost
  (Frameworks & Drivers) layer per Principle I and MUST be swappable without changes to
  domain or use-case code.

## Development Workflow

- Every pull request MUST demonstrate: (a) layering compliance with Clean Architecture,
  (b) BDD-style tests at the appropriate level(s) for the change, (c) an updated OpenAPI
  contract when API behavior changes, and (d) passing JaCoCo coverage gates.
- Code review MUST explicitly check for SOLID/YAGNI/DRY violations and unnecessary
  abstraction or duplication, not just functional correctness.
- Reviewers MUST reject changes that hand-edit `openapi-generator` output or that
  introduce framework types into domain/use-case code.

## Governance

This constitution supersedes conflicting team practices, ad-hoc conventions, or prior
undocumented norms. Amendments MUST be proposed via an updated `constitution.md`,
documenting the change, its rationale, and a migration/compliance plan for existing
code where applicable. Versioning follows semantic versioning: MAJOR for backward
incompatible governance or principle removals/redefinitions, MINOR for new principles
or materially expanded guidance, PATCH for clarifications and non-semantic wording
fixes. All PRs and reviews MUST verify compliance with this constitution; any deviation
MUST be justified in the PR description and tracked as follow-up work. Complexity that
violates YAGNI/DRY/SOLID MUST be justified explicitly or removed.

**Version**: 1.0.1 | **Ratified**: 2026-07-05 | **Last Amended**: 2026-07-05
