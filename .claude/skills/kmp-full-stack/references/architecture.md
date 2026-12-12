# Architecture (feature-sliced Clean Architecture for KMP)

Decision records `D-ARCH-nn`. The dependency rule is never relaxed; flag violations instead of copying them.

## D-ARCH-01: Seven modules per feature

**Decision.** Every business feature is split into up to seven modules, each with one job:

| Module | Holds | Public to |
|---|---|---|
| `<f>-db` | Room entities, DAOs, relations, type converters, stored models | `data`, `root-database` |
| `<f>-domain-api` | domain models, repository **ports**, use case / task / observer **interfaces**, events, product rules (`XxxRules`) | everyone (the feature's public face) |
| `<f>-domain-impl` | `Default*` use cases, tasks, observers, the domain Koin module | `di` only |
| `<f>-data` | remote API (`XxxApi` + `RemoteXxxApi`), `XxxApiRoutes`, local repository, `XxxRepositoryImpl`, mappers, sync manager, upload tasks | `di` only |
| `<f>-presentation-api` | typed `@Serializable` routes, screen entry interfaces (`IXxxScreen`) | other features' navigation, the app shell |
| `<f>-presentation-impl` | ViewModels, screens, components, UI models, UI mappers, preview fixtures, Koin navigation module | `di` only |
| `<f>-di` | one `@Module(includes = …)` + `val <f>FeatureConfiguration = koinConfiguration { … }` | `root-di` |

A feature without UI (ref: `users`) has no presentation modules. A feature without local storage has no `db`.

**Why.** `api`/`impl` splits make the public surface small: other features compile against interfaces only, and an
implementation change recompiles nothing outside the feature. `di` is the only module that sees all of a feature.

## D-ARCH-02: The dependency rule

```
presentation-impl ──► domain-api ◄── domain-impl
        │                 ▲
        ▼                 │
presentation-api        data ──► db
```

| Module | May depend on | Must not depend on |
|---|---|---|
| `domain-api` | `core-domain`, other features' `domain-api`, coroutines | Ktor, Room, Compose, Koin, any `data`/`db`/`presentation` |
| `domain-impl` | own `domain-api`, other `domain-api`s, `core-utils`; Koin **annotations** | `data`, `db`, presentation, network/DB libraries |
| `data` | own `domain-api` (exported), own `db`, `core-database`, `core-network-*`, `infra-sync-api`, the contract module | presentation, Compose, other features' `*-impl` |
| `db` | Room, serialization | domain, data, presentation |
| `presentation-api` | `core-navigation` (exported), serialization | data, db, domain-impl, domain models (route args are primitives/ids/enums) |
| `presentation-impl` | own `presentation-api`, `domain-api`s, `core-presentation`, `core-ui-*`, `core-files` | `data`, `db`, `domain-impl`, Ktor, Room |
| `di` | all of its own feature's modules | other features' internals |

**Accepted exception:** Koin annotations (`@Factory`, `@Singleton`, `@Provided`, `@InjectedParam`) in `domain-impl` and
`data`. They are compile-time wiring metadata. Do not extend the exception to anything else.

**Cross-feature rule.** Feature A uses B only through `B-domain-api` (ports, models, use cases) and `B-presentation-api`
(routes, screen interfaces). Never through B's `impl`, `data` or `db`.

## D-ARCH-03: Shared code by kind, not by feature

| Group | Purpose | Examples |
|---|---|---|
| `core/` | technical capabilities, each behind a small API in its own vocabulary | `core-domain` (`AppConnectionState`, `ErrorCode`, `DomainResult`, `FileUploadProgress`), `core-network-http` (`NetworkClient`, `SafeNetworkRequest`), `core-database` (`Database`), `core-navigation`, `core-presentation` (design system), `core-ui-media`, `core-ui-camera`, `core-files`, `core-session`, `core-qualifiers`, `core-utils` |
| `base/` | the concrete implementation that combines core APIs with a library | `base-network` (Ktor), `base-session` (DataStore) |
| `infra/` | long-running infrastructure, `api`/`impl` split | `infra-sync-api` (`SyncManager`), `infra-sync-impl` (websocket + network + session) |
| `root/` | composition root, sees every feature | `root-di` (Koin app + `SyncCoordinator`), `root-database` (the one Room database), `root-navigation` (`Nav3App`, scenes) |
| `shared` | the app's common entry: `App()` composable, auth gate, tabs, `initKoin` wrapper | |
| `app/*` | thin platform launchers | `MainActivity`, `<App>Application`, desktop `main` |

**Rule.** Only `root/*`, `shared` and `app/*` may depend on many features. Adding a feature = one line in each of
`root-di`, `root-database` (if it has a `db`) and `shared` (routes/tabs), never edits to other features.

## D-ARCH-04: Use cases: one operation, interface + `Default*`

**Decision.** One use case per operation, `operator fun invoke`. Interface in `domain-api` (`CreateStatusUseCase`),
implementation `internal class DefaultCreateStatusUseCase` in `domain-impl` annotated `@Factory`.

- Observation returns `Flow<T>`; commands are `suspend` and return `Result<T>`, `Boolean`, `Unit` or a sealed result
  (`CreateStatusResult.Queued(id) | AlreadyInProgress`).
- Business rules and validation live in the use case (`require(text.length <= StatusRules.MaxTextLength) { "…" }`), not
  in the ViewModel and not in the DAO. Exact limits live in one `XxxRules` object in `domain-api`.
- Use cases depend on ports only, plus an injected `Clock` and id generator with production defaults.
- KDoc on the interface states the contract, including what throws (`@throws IllegalArgumentException for …`).

**Why.** An interface per use case lets ViewModel tests pass an `object : XxxUseCase { … }` without a mocking library and
keeps `presentation-impl` free of `domain-impl`.

## D-ARCH-05: Tasks and observers

- A **task** (`XxxTask`) is a reusable multi-step unit of domain work invoked by use cases or observers
  (`StatusOutboxProcessTask`: upload → create → complete, with retries, then FAILED). Plain classes may be constructed
  directly by the observer that runs them.
- An **observer** (`XxxObserver` interface in `domain-api`, `DefaultXxxObserver` `@Singleton` in `domain-impl`) has one
  method `observe()` that `launchIn`s a flow on the app `CoroutineScope`. Observers update repositories, never the UI.
- Naming by direction: `…UpstreamObserver` pushes local changes to the server; `…SyncTriggerObserver` pulls when the
  server says so; `…ExpiryObserver`, `SessionEndedObserver`, `MediaDownloadObserver` react to time or state.

## D-ARCH-06: One `SyncCoordinator` starts all background work

**Decision.** `root-di` has `@Singleton class SyncCoordinator(@Provided …observers)` whose `start()` calls each observer's
`observe()` in a fixed order. `initKoin` calls `koin.get<SyncCoordinator>().start()` right after `startKoin`.
`SessionEndedObserver` starts **first** so a forced sign-out wipes data before anything syncs it again.

**Why.** Features never start themselves; the root is the only place that knows the full list and the order.

## D-ARCH-07: Repositories are local-first ports

**Decision.** The port (`StatusRepository`) lives in `domain-api` and speaks domain models only. The adapter
(`StatusRepositoryImpl`, `@Singleton(binds = [StatusRepository::class])`) in `data` composes a local repository
(`StatusLocalRepository` over DAOs + `Database`) and a remote API (`StatusApi` over `SafeNetworkRequest`), and maps
DTOs/entities at the boundary.

- `observe*()` reads from the database. A network fetch writes to the database; the UI updates from the flow.
  Never render a network response directly.
- `fetch*()` returns `Result<…>` of domain models; `save*()` stores them. The use case or task orchestrates
  fetch-then-save, so the repository stays a thin adapter.
- Group port methods by concern with comment headers (`// --- Statuses (local) ---`, `// --- Statuses (server) ---`).

## D-ARCH-08: User-created content goes through an outbox

**Decision.** Anything the user creates that must survive offline, process death or failure is written first as an
outbox row with a status (`PENDING`, `FAILED`, …) and an upload progress, then sent by an upstream observer while
connected. Retry and discard are explicit use cases (`RetryFailedStatusUseCase`, `DiscardFailedStatusUseCase`). The UI
shows the pending row from the outbox flow.

- Server writes are idempotent on a client-generated `localBatchId`; the outbox entry id is that id.
- Personal changes that may be overwritten (star, vote, reaction, delete-for-me) are queued as one pending action per
  (message, kind) and applied optimistically to the local row; a refusal drops the action and re-fetches the row.
- Changes that need the server's answer (edit, delete for everyone) are online-only and report a typed error.

## D-ARCH-09: Realtime and sync through infra

**Decision.** The websocket, network availability and session are combined once in `infra-sync-impl`
(`SyncManager<Incoming, Outgoing>`: `connectionStatus`, `incomingFlow`, `send`, `retry`). Each feature has its own
`XxxSyncManager` port in `domain-api` that exposes only its events and an `AppConnectionState`; the `data` adapter
filters the shared `incomingFlow` for the feature's events. Server pushes are *triggers* (`status.sync_trigger`) that
make the client pull; they are not the data.

## D-ARCH-10: Navigation is typed and owned by the feature

**Decision.** Routes are `@Serializable sealed interface XxxRoute : AppNavKey` in `presentation-api`, with primitive
arguments. Screens are exposed as interfaces (`IStatusViewerScreen` with a `@Composable operator fun invoke(...)`)
implemented in `presentation-impl` (`@Factory internal class IStatusViewerScreenImpl`). The feature binds routes to
screens in its own Koin navigation module. Details in `navigation.md`.

## D-ARCH-11: The composition root owns the app shell

**Decision.** `shared/App()` applies the theme, observes the auth state and chooses: sign-in flow, profile setup, or the
tabbed `Nav3App` keyed by user id (signing in as someone else gets a fresh back stack). The list of tabs and the
registration of every feature's route serializers (`subclassesOfSealed<ChatRoute>()`) live there.

## D-ARCH-12: Platform capabilities behind contracts

**Decision.** Camera, media playback, voice recording, video editing, file picking and permissions are `core-ui-*`
modules with a common contract and per-platform engines. See `dependencies.md` (D-DEP-05).

## Checklist before finishing a change

1. Any framework import in `domain-*` other than Koin annotations? Reject.
2. Does `presentation-impl` import `data`, `db`, Ktor or Room? Reject.
3. Every new port has exactly one adapter, bound with `binds = [Port::class]`?
4. New background work is an observer started by `SyncCoordinator`?
5. Module dependencies changed → `settings.gradle.kts` + both diagrams updated?
