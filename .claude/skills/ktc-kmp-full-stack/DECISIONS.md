# Decision Index: KTC KMP Full Stack

Every decision in this skill, one line each. Open the reference file for the reason, the rules and examples.

## Build and Modules (Kotlin Toolchain, formerly Amper) (`references/build-and-modules.md`)

- **D-BUILD-01**: The YAML build is the source of truth
- **D-BUILD-02**: Shared configuration lives in templates
- **D-BUILD-03**: One version catalog
- **D-BUILD-04**: Module names are folder names, globally unique, prefixed by group
- **D-BUILD-05**: Kotlin Toolchain source layout
- **D-BUILD-06**: Target platforms and switching them
- **D-BUILD-07**: Module dependency syntax
- **D-BUILD-08**: Adding a module (checklist)
- **D-BUILD-09**: Compiler/processor settings per module
- **D-BUILD-10**: Verification scope
- **D-BUILD-11**: Server templates and modules (full stack)
- **D-BUILD-12**: Contract and fake server modules (full stack)

## Architecture (feature-sliced Clean Architecture for KMP) (`references/architecture.md`)

- **D-ARCH-01**: Seven modules per feature
- **D-ARCH-02**: The dependency rule
- **D-ARCH-03**: Shared code by kind, not by feature
- **D-ARCH-04**: Use cases: one operation, interface + `Default*`
- **D-ARCH-05**: Tasks and observers
- **D-ARCH-06**: One `SyncCoordinator` starts all background work
- **D-ARCH-07**: Repositories are local-first ports
- **D-ARCH-08**: User-created content goes through an outbox
- **D-ARCH-09**: Realtime and sync through infra
- **D-ARCH-10**: Navigation is typed and owned by the feature
- **D-ARCH-11**: The composition root owns the app shell
- **D-ARCH-12**: Platform capabilities behind contracts

## Kotlin Coding Standards (`references/coding-standards.md`)

- **D-CODE-01**: Kotlin 2.4 explicit backing fields; never `_name`
- **D-CODE-02**: `internal` by default
- **D-CODE-03**: One concern per file; packages mirror folders
- **D-CODE-04**: Inject time and identity
- **D-CODE-05**: Errors and results
- **D-CODE-06**: Coroutines
- **D-CODE-07**: Types
- **D-CODE-08**: Naming
- **D-CODE-09**: Comments and KDoc
- **D-CODE-10**: Text fields use `TextFieldState`

## Dependency Decisions (`references/dependencies.md`)

- **D-DEP-01**: Library choices
- **D-DEP-02**: Every library has one owning module
- **D-DEP-03**: Wrap at the edge
- **D-DEP-04**: Two-step core/base split for infrastructure
- **D-DEP-05**: Platform capability pattern (contract → wrapper → engine)
- **D-DEP-06**: Versions and coupled upgrades
- **D-DEP-07**: Adding a dependency

## Koin (annotations + compiler plugin) (`references/koin.md`)

- **D-KOIN-01**: Annotations + compiler plugin, compile-time checked
- **D-KOIN-02**: Which annotation for what
- **D-KOIN-03**: `@Provided` for everything from outside the module
- **D-KOIN-04**: Module structure per feature
- **D-KOIN-05**: Qualifiers as annotations in `core-qualifiers`
- **D-KOIN-06**: Scopes tied to a ViewModel, not to composition
- **D-KOIN-07**: When the DSL is used
- **D-KOIN-08**: Platform modules with `expect`/`actual`
- **D-KOIN-09**: What never comes from Koin
- **D-KOIN-10**: Composables obtain dependencies at the edge

## Unidirectional Data Flow and State (`references/udf-and-state.md`)

- **D-UDF-01**: The database is the single source of truth
- **D-UDF-02**: One immutable `UiState` per screen or component
- **D-UDF-03**: State is derived with `combine` + `stateIn`
- **D-UDF-04**: Events go up as functions; the ViewModel decides
- **D-UDF-05**: One-off effects are a channel, not state
- **D-UDF-06**: Large screens are split into atomic components with their own ViewModels
- **D-UDF-07**: Text input: `TextFieldState` owned by the ViewModel
- **D-UDF-08**: What survives process death
- **D-UDF-09**: Platform wrappers are command/state machines
- **D-UDF-10**: The app shell is a state switch
- **D-UDF-11**: Cross-screen results through a small shared holder

## Compose API Decisions (`references/compose-api.md`)

- **D-UI-01**: Screen = entry impl → VM-bound screen → stateless content
- **D-UI-02**: Collect with lifecycle
- **D-UI-03**: Stability
- **D-UI-04**: Effects
- **D-UI-05**: The design system is the only source of look
- **D-UI-06**: Adaptive layout by width class
- **D-UI-07**: Lists
- **D-UI-08**: Composition locals for cross-cutting context only
- **D-UI-09**: Testability hooks
- **D-UI-10**: Previews
- **D-UI-11**: Presentation package layout
- **D-UI-12**: Images and resources

## Animation Decisions (`references/animations.md`)

- **D-ANIM-01**: Motion is a design token (`AppMotion`)
- **D-ANIM-02**: Animations stand still in previews and tests
- **D-ANIM-03**: Animate in the draw/layer phase
- **D-ANIM-04**: Choose the API by the kind of change
- **D-ANIM-05**: Reusable motion modifiers live in `core-presentation/animation`
- **D-ANIM-06**: Shared elements degrade to no-ops
- **D-ANIM-07**: Screen transitions follow the motion token
- **D-ANIM-08**: Feedback animations carry meaning

## Navigation (Navigation 3 + Koin entries) (`references/navigation.md`)

- **D-NAV-01**: Back stacks are app state; routes are serializable keys
- **D-NAV-02**: Routes live in `presentation-api`
- **D-NAV-03**: Each feature binds its own entries in a Koin navigation module
- **D-NAV-04**: The navigator is a composition local
- **D-NAV-05**: One back stack per top-level tab
- **D-NAV-06**: Scenes and decorators own the chrome
- **D-NAV-07**: Leaving a screen from deep inside
- **D-NAV-08**: Root-owned destinations

## Data, Persistence, Network and Sync (`references/data-and-sync.md`)

- **D-DATA-01**: One Room database, entities owned by features
- **D-DATA-02**: Transactions and wipe through a port
- **D-DATA-03**: HTTP through `SafeNetworkRequest`
- **D-DATA-04**: Route constants per feature
- **D-DATA-05**: Session and tokens
- **D-DATA-06**: Realtime through one websocket
- **D-DATA-07**: Incremental sync with cursors
- **D-DATA-08**: Paging
- **D-DATA-09**: Uploads and downloads
- **D-DATA-10**: Mappers live at the boundary they cross

## The Shared Contract and the Fake Server (`references/contract-and-fake-server.md`)

- **D-CONTRACT-01**: One multiplatform contract module
- **D-CONTRACT-02**: Contract types carry no framework annotations
- **D-CONTRACT-03**: Routes are agreed constants
- **D-CONTRACT-04**: Mostly POST with bodies
- **D-CONTRACT-05**: Websocket events are triggers
- **D-CONTRACT-06**: Change order
- **D-CONTRACT-07**: Compatibility
- **D-FAKE-01**: An in-memory fake backend for running the app locally
- **D-FAKE-02**: Structure
- **D-FAKE-03**: Rules

## Backend Architecture (Spring Boot WebFlux + coroutines microservices) (`references/backend-architecture.md`)

- **D-BE-01**: Stack
- **D-BE-02**: Services own their data
- **D-BE-03**: Four modules per service, shared platform modules
- **D-BE-04**: The dependency rule (enforced by modules and ArchUnit)
- **D-BE-05**: Ports and use cases
- **D-BE-06**: Errors are domain kinds mapped once
- **D-BE-07**: Security
- **D-BE-08**: Messaging
- **D-BE-09**: Persistence
- **D-BE-10**: Realtime scales by instance channels
- **D-BE-11**: Configuration
- **D-BE-12**: Testing per service
- **D-BE-13**: Phased delivery

## Testing Decisions (`references/testing.md`)

- **D-TEST-01**: Tests sit beside the code and mirror its packages
- **D-TEST-02**: What each layer tests
- **D-TEST-03**: Fakes over mocks; mocks only for narrow interactions
- **D-TEST-04**: Coroutines
- **D-TEST-05**: Screen preview render test per presentation module
- **D-TEST-06**: UI test conventions
- **D-TEST-07**: Determinism
- **D-TEST-08**: Architecture rules

## Knowledge Base, Todos, Diagrams and Agent Notes (`references/docs-and-diagrams.md`)

- **D-DOC-01**: One knowledge-base file per feature
- **D-DOC-02**: Todos list open work only
- **D-DOC-03**: Module diagrams are kept current
- **D-DOC-04**: A `CLAUDE.md` (agent notes) at the repo root
- **D-DOC-05**: Reporting

