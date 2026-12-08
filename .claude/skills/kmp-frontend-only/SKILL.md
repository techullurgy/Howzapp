---
name: kmp-frontend-only
description: Architecture, coding standards, and dependency, UDF, Compose, animation, navigation, Koin and testing decisions for a Kotlin Multiplatform + Compose Multiplatform app (Android, iOS, desktop) built with Gradle (Kotlin DSL build scripts, convention plugins in build-logic/). Use whenever you create, extend, refactor, review or test such a client. That includes adding a feature, module, screen, ViewModel, use case, repository, Room entity, API call, navigation route, Koin definition, animation or preview, changing build.gradle.kts/settings.gradle.kts/libs.versions.toml, or wiring Ktor, Room, Koin, Navigation 3, Coil, Media3, CameraX or DataStore. Apply it even when the user doesn't mention architecture or standards.
---

# KMP Frontend: Decisions and Standards

A client-only Kotlin Multiplatform app: Compose Multiplatform UI, feature-sliced Clean Architecture, Koin annotations
with the compiler plugin, Navigation 3, Room 3, Ktor, built with Gradle. Every rule is a numbered decision
(`D-AREA-nn`) with its reason; `DECISIONS.md` lists them all on one page. Distilled from a production-style messaging
app (Howzapp); "Ref:" names its classes as examples.

The project's own notes (`CLAUDE.md`, `AGENTS.md`, README) override this skill. Never relax the dependency rule
(D-ARCH-02); flag violations instead of copying them.

## Workflow

1. **Detect.** Read the agent notes, `settings.gradle.kts`, one feature's `build.gradle.kts` files, `libs.versions.toml`, and the
   nearest existing feature end to end (domain-api → domain-impl → data → presentation-impl → di). Match its names.
2. **Load the references for the task:**

| Task | Read |
|---|---|
| Modules, `build.gradle.kts`, templates, commands, adding a module | `references/build-and-modules.md` |
| Layers, feature slicing, use cases, repositories, outbox, observers, composition root | `references/architecture.md` |
| Style, backing fields, visibility, errors, coroutines, naming | `references/coding-standards.md` |
| Libraries, wrapping, platform `expect`/`actual` engines, versions | `references/dependencies.md` |
| Koin annotations, modules, scopes, qualifiers, DSL exceptions | `references/koin.md` |
| ViewModels, UI state, events, text fields, saved state, component ViewModels | `references/udf-and-state.md` |
| Composables, design system, adaptive layout, lists, previews, package layout | `references/compose-api.md` |
| Motion tokens, which animation API, shared elements | `references/animations.md` |
| Routes, navigator, tabs, scenes | `references/navigation.md` |
| Room, network, session/tokens, websocket sync, paging, uploads | `references/data-and-sync.md` |
| Tests at every layer, preview render tests | `references/testing.md` |
| Knowledge base, todos, module diagrams, `CLAUDE.md` | `references/docs-and-diagrams.md` |

3. **Bootstrap a new project** from `assets/`: `build-logic/`, `libs.versions.toml`, `settings.gradle.kts`,
   `build-scripts/sample-*.build.gradle.kts` (one per layer), `code/` (navigation core, network and database ports, design-system
   motion helpers, `AppPreview`, `ScreenPreview`, `ScreenPreviewParameterProvider`, `ScreenPreviewsRenderTest`) and
   `CLAUDE.md.template`. Package names are `com.example.app`; rename them.
4. **Verify** with `./gradlew :<module>:compileKotlinJvm` and `./gradlew :<module>:jvmTest` for every touched module. Don't
   launch the app unless asked.
5. **Update docs** in the same change (feature knowledge base, todo, diagrams), then **report** the commands you ran,
   their results, and what you did not verify.

## Frontend-only: the backend is external

The server is not in this repo. Keep its wire types in one KMP module of plain `@Serializable` DTOs (requests,
responses, websocket events, the shared `Json` configuration). Only `data`, `base-network` and `infra-sync-impl` depend
on it. Each feature keeps its paths in an `XxxApiRoutes` object whose KDoc names method, request and response. Map DTOs
to domain models in `data`. When the backend changes a contract, change that module first, then the feature's API,
mappers and tests. An in-memory fake backend for local runs is optional; if the project has one, keep it in step with
the DTO module.

## The rules that matter most

1. Seven modules per feature; `presentation-impl` and `domain-impl` see only `domain-api`; only `di`/`root` see everything. (D-ARCH-01/02)
2. Each library has one owning module behind a port in your own vocabulary; no Ktor/Room types outside it. (D-DEP-02/03)
3. The database is the source of truth; network results are written to it, the UI observes it; user content goes through an outbox. (D-UDF-01, D-ARCH-07/08)
4. Use cases are interfaces + `Default*` `@Factory` impls; inject `Clock` and id generators; rethrow `CancellationException`. (D-ARCH-04, D-CODE-04/05)
5. ViewModels: `combine(…).stateIn(viewModelScope, WhileSubscribed(5_000), Initial)`, `@Immutable` UI state, `on<Event>()` handlers, one-off effects through a `Channel`. (D-UDF-02..05)
6. Explicit backing fields, never `_name`; `internal` by default. (D-CODE-01/02)
7. `TextFieldState` owned by the ViewModel and saved in `SavedStateHandle`. (D-UDF-07)
8. Koin annotations + compiler plugin; `@Provided` for cross-module dependencies; DSL only for navigation, close hooks, platform factories. (D-KOIN-01..07)
9. Typed `@Serializable` routes in `presentation-api`; entries bound per feature; navigator from `LocalAppNavigator`, never Koin. (D-NAV-02..04)
10. All look and motion from `AppThemeProvider`; animations snap when motion is disabled or in inspection mode. (D-UI-05, D-ANIM-01/02)
11. Stateless `XxxScreenContent` + same-file previews + a screen preview listing every state, rendered by a test. (D-UI-01/10, D-TEST-05)
12. Knowledge base, todos and module diagrams change with the code. (D-DOC-01..03)
