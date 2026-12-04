---
name: ktc-kmp-full-stack
description: Architecture, coding standards, and dependency, UDF, Compose, animation, navigation, Koin, contract, fake-server, backend and testing decisions for a full-stack Kotlin app in one Kotlin Toolchain repo (YAML project.yaml/module.yaml, formerly Amper). It has a Kotlin Multiplatform + Compose Multiplatform client (Android, iOS, desktop), a multiplatform DTO contract module, an in-memory Ktor fake server, and Spring Boot WebFlux + coroutines microservices (Kafka via Spring Cloud Stream, R2DBC/Postgres, Redis, JWT). Use whenever you write, refactor, review or test code on either side: adding a feature, module, screen, ViewModel, use case, endpoint, DTO, websocket event, Kafka event, service or migration, wiring Koin, Room, Ktor, Navigation 3, Spring, R2DBC or messaging, or updating the fake server, knowledge base or diagrams. Apply it even when the user doesn't mention architecture or standards.
---

# KTC KMP Full Stack: Decisions and Standards

One repository, one build (Kotlin Toolchain), three parts joined by one contract:

```
<app>-common  (KMP: DTOs, requests, responses, websocket events, Json configs)
   ├── <frontend>/…   KMP + Compose client (feature-sliced Clean Architecture, Koin, Nav 3, Room 3, Ktor)
   ├── <app>-fake-server   in-memory Ktor backend with seeded data, for running the app locally
   └── <backend>/…    Spring Boot WebFlux + coroutines microservices (controller → domain ← data, Kafka, R2DBC, Redis)
```

Every rule is a numbered decision (`D-AREA-nn`) with its reason; `DECISIONS.md` lists them all on one page. Distilled
from a production-style messaging app (Howzapp); "Ref:" names its classes as examples. The project's own notes
(`CLAUDE.md`, `AGENTS.md`, README) override this skill. Never relax the dependency rules on either side.

## Workflow

1. **Detect.** Read the agent notes, `project.yaml`, `libs.versions.toml`, `ktc-templates/`, and for the change at hand
   the nearest client feature end to end, the contract files it uses, the matching service's four modules and the fake
   server's package for that area. Match names.
2. **Decide which parts change.** A new or changed endpoint/event goes **contract → server → fake server → client →
   docs** (D-CONTRACT-06).
3. **Load the references for the task:**

| Task | Read |
|---|---|
| Modules, templates (client and server), commands | `references/build-and-modules.md` |
| Client layers, use cases, repositories, outbox, observers | `references/architecture.md` |
| Kotlin style, backing fields, errors, coroutines, naming | `references/coding-standards.md` |
| Library choices and wrapping, platform engines, versions | `references/dependencies.md` |
| Koin | `references/koin.md` |
| ViewModels, UI state, events, text fields, saved state | `references/udf-and-state.md` |
| Composables, design system, adaptive layout, previews | `references/compose-api.md` |
| Animations | `references/animations.md` |
| Navigation 3 | `references/navigation.md` |
| Client Room, network, tokens, websocket sync, paging | `references/data-and-sync.md` |
| DTOs, routes, websocket events, change order, fake server | `references/contract-and-fake-server.md` |
| Services, layers, errors, security, messaging, persistence, realtime, backend tests | `references/backend-architecture.md` |
| Spring code details (adapters, `@HttpExchange`, security DSL, Stream, serialization, tests) | `references/spring/overview.md` and its files |
| Tests on the client | `references/testing.md` |
| Knowledge base, todos, diagrams, `CLAUDE.md` | `references/docs-and-diagrams.md` |

4. **Bootstrap a new project** from `assets/`: client and server `ktc-templates/`, `libs.versions.toml` (client +
   server entries), `project.yaml`, `module-yaml/` (client layers and the four service layers), `code/` helpers,
   `CLAUDE.md.template`. Package names are `com.example.app`; rename them.
5. **Verify** every touched module: `./kotlin build -m <module>`, `./kotlin test -m <module> -p jvm` (client),
   `./kotlin test -m <service>-service-<layer>` (server), the fake server's tests if it changed. Don't run Docker or launch
   apps unless asked; infrastructure tests are for CI.
6. **Update docs** in the same change (feature knowledge base, `knowledge-base/backend.md`, `knowledge-base/fake-server.md`,
   todos, diagrams), then **report** the commands, results and what was not verified.

## The rules that matter most

**Contract**
1. The contract module is the only definition of DTOs, requests, responses, websocket events and `Json` configs; no copies. (D-CONTRACT-01)
2. Contract change order: contract → server → fake server → client → docs; additive changes only, unless coordinated. (D-CONTRACT-06/07)
3. Websocket events are triggers; consumers on both sides skip unknown types. (D-CONTRACT-05, D-BE-08)

**Client**
4. Seven modules per feature; `presentation-impl`/`domain-impl` see only `domain-api`. (D-ARCH-01/02)
5. Local-first: the DB is the source of truth; user content goes through an outbox with idempotent `localBatchId`s. (D-UDF-01, D-ARCH-08)
6. ViewModels `combine(…).stateIn(WhileSubscribed(5_000))`, `@Immutable` state, `TextFieldState` in `SavedStateHandle`, explicit backing fields. (D-UDF-03/07, D-CODE-01)
7. Koin annotations + compiler plugin, `@Provided` across modules; navigator from `LocalAppNavigator`. (D-KOIN-01..09)
8. Look and motion from `AppThemeProvider`; previews for every component and every screen state, rendered by a test. (D-UI-05/10, D-ANIM-01/02)

**Backend**
9. Four modules per service; `controller → domain ← data`; domain has no web/persistence/messaging/JSON types; ArchUnit per service. (D-BE-03/04)
10. Errors are `DomainException` kinds with stable codes mapped once to `ApiProblem`; hidden resources answer 404. (D-BE-06)
11. Events in envelopes, declared once in `platform-messaging`; consumers idempotent; projections instead of hot-path calls. (D-BE-02/08)
12. R2DBC SQL portable to H2 so data tests use the real migrations without Docker. (D-BE-09/12)

**Docs**
13. Knowledge base, fake-server doc, todos and module diagrams change with the code. (D-DOC-01..03)
