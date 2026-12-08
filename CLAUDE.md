# Howzapp – notes for development

## Build tool: Kotlin Toolchain (formerly Amper)

This project is developed with **JetBrains Kotlin Toolchain** (the declarative YAML build tool previously called Amper; renamed in 0.11, June 2026). Treat the YAML configuration as the source of truth.

- `project.yaml` (repo root) lists the active modules. Comment/uncomment entries there to enable or disable modules.
- Each module is configured by its own `module.yaml` (`product:`, `apply:`, `settings:`, `dependencies:`, `dependencies@<platform>:`).
- Shared configuration lives in `ktc-templates/*.module-template.yaml` and is applied with `apply: - //ktc-templates/<name>.module-template.yaml`:
  - `base` – Kotlin version (2.4.21), JDK from `JAVA_HOME`. Every module should apply it (`ktc-templates/add-base-template.sh` adds it to all modules via `yq`).
  - `common`, `cmp` (Compose Multiplatform + resources), `koin`, `mokkery`, `compose-uitest`.
  - Server (`howzapp-new-backend/`): `base-server` (Spring Boot 4.2.0 + Spring Cloud BOM, all-open `spring` preset,
    kotlinx.serialization, `-parameters`, kotlin-reflect, coroutines, test deps) goes on **every** module there, right
    after `base`; then one layer template: `server-domain`, `server-controller`, `server-data` or `server-app`
    (apps that use Kafka also apply `server-kafka`, which carries the binder and a toolchain workaround).
    Spring Boot's version lives in `base-server`, Spring Cloud's in `libs.versions.toml` – bump them together
    (each Spring Cloud release train names the Boot version it is built on).
  - `ktc-templates/add-base-template.sh [folder] [template]` adds a template to every `module.yaml` under a folder
    (default: `base`, whole repo), e.g. `ktc-templates/add-base-template.sh howzapp-new-backend base-server`.
- Library versions come from the root `libs.versions.toml`, referenced as `$libs.<alias>`; Compose deps as `$compose.<name>`.
- Internal module dependencies are relative paths, e.g. `- ../shared`, `- ../root/root-di`.
- Use the `kotlin` CLI (Kotlin Toolchain) or IntelliJ IDEA 2026.1.2+ with the Kotlin Toolchain plugin to build, run and test.

### Commands
Use the checked-in wrapper `./kotlin` (pins the toolchain version, 0.14.x). Module names are folder names (`-m`).
```sh
./kotlin build                                   # whole project; add -m <module> for one module
./kotlin test -m chats-presentation-impl -p jvm  # one module's tests, JVM only
./kotlin test -m <module> --include-classes='com.techullurgy.howzapp.feature.chats.*ViewModelTest'
./kotlin test -m <module> --include-test=com.example.MyTest.myMethod   # one test method (nested class: Outer/Inner.method)
./kotlin check                                   # all checks
./kotlin show modules | dependencies -m <module> | settings   # inspect project/effective config
./kotlin run -m howzapp-fake-server              # local in-memory backend
./kotlin clean
```
Verify changes with builds and JVM tests (`-p jvm`); don't launch the app on any platform unless asked.
`ktc-mode-switcher.sh 1|2` rewrites `product.platforms` of every `kmp/lib` module (1 = android+iOS+jvm, 2 = android+jvm,
which also comments out `iosApp` in `project.yaml`) and deletes all `build/` folders – don't run it unasked.

### Module layout and names
The folder name is the module name (used by `-m`, in `project.yaml` and the diagrams), so every module sits directly
under its group folder and carries the group (or feature) as a prefix, with no deeper nesting:
- Features: `howzapp-frontend/features/<feature>/<feature>-{data,db,domain-api,domain-impl,presentation-api,presentation-impl,di}`,
  e.g. `features/chats/chats-domain-api`.
- Core: `howzapp-frontend/core/core-<name>`; sub-areas join with `-`, e.g. `core/core-ui-media`, `core/core-network-http`.
- Base, infra, root: `base/base-<name>`, `infra/infra-<name>` (e.g. `infra-sync-api`), `root/root-<name>`.
- `shared` and `app/*` keep their names. Kotlin packages are independent of this (e.g. `com.techullurgy.howzapp.feature.chats…`).
- Disabled leftovers (`core/network-old/*`, backend) are not renamed.
- New backend: `howzapp-new-backend/platform/platform-<name>` (shared server modules) and, per service,
  `howzapp-new-backend/<service>/<service>-service-{domain,controller,data,app}` (e.g. `auth/auth-service-data`; the
  `-service` keeps names apart from frontend modules such as `auth-data`, since module names are global).
  Kotlin packages `com.techullurgy.howzapp.server.<service>.{domain,controller,data,…}`.

### When adding a new module
1. Create the folder (named as above) with `src/` (and `test/` if needed) and a `module.yaml` – Kotlin Toolchain layout, not `src/commonMain/kotlin`.
2. Apply `//ktc-templates/base.module-template.yaml` plus any other templates it needs.
3. Register the module path in `project.yaml`.
4. Update the module diagrams (see below).

### Module diagrams (keep them current)
`diagrams/` holds Mermaid drawings of the module structure, built from `project.yaml` and the internal (relative-path)
`dependencies:` of every `module.yaml`:
- `diagrams/module-graph.md` – all modules top-down in parent-folder boxes, one arrow per module dependency.
- `diagrams/module-dependency-trees.md` – one tree per module (the module as root, its whole dependency subtree below).

**Whenever module dependencies change** – a module is added, removed, renamed, moved, enabled/disabled in
`project.yaml`, or a relative-path entry is added/removed/changed in any `module.yaml` (including `exported`) – update
both diagrams in the same change: nodes and arrows (`==>` for `exported`), the per-module colours (each module its own
colour, every arrow coloured like the module it points to, same colours in both files), the `linkStyle` numbers (they
count every link in order, invisible `~~~` ones included), the module/dependency counts in the text, and the contents
table of the trees file. Check that the Mermaid still renders.

### Gradle build (frontend, compat layer)
`howzapp-frontend/settings.gradle.kts` also builds the project with Gradle, derived from the YAML (YAML stays the source of truth):
- Modules come from `project.yaml` (project name = folder name; `howzapp-common` and `howzapp-fake-server` included); every active
  module has a tiny `build.gradle.kts` applying `howzapp.module` from `howzapp-frontend/ktc-build-logic`, which reads `module.yaml` and the applied templates.
- Source sets are mapped, no folders moved: `src`→commonMain, `src@android`→androidMain, `src@jvm`→jvmMain, `src@ios`→iosMain,
  `test`→commonTest, `test@android`→androidHostTest, `test@jvm`→jvmTest, `test@ios`→iosTest.
- The root `libs.versions.toml` is the one catalog for both tools (it also holds Gradle-only entries: plugins, `compose-*`, `ktor`, ...).
  A new `$libs.*`/`$compose.*`/`$ktor.*` reference needs a matching catalog entry (and a case in `HowzappModulePlugin` for new `$compose.*` names).
- iOS targets are declared but never compiled here (Kotlin/Native iOS is disabled on Linux). Use explicit tasks, not `build`/`check`:
  `cd howzapp-frontend && JAVA_HOME=<jdk25> ./gradlew compileKotlinJvm compileAndroidMain :androidApp:assembleDebug :desktopApp:compileKotlin`
  (tests: `compileTestKotlinJvm compileAndroidHostTest`). Needs Gradle 9.6 (wrapper config in `howzapp-frontend/gradle/wrapper`); if downloads
  hit proxy 429s, use `--max-workers=1`. Main dependencies map to `api` (the Toolchain also exposes transitive deps to compilation).
- Module dependency changes still go through `module.yaml`/`project.yaml` and the diagrams, not into the Gradle files.

### Legacy Gradle files
Gradle files (`settings.gradle.kts`, `build.gradle.kts`, `gradlew`, `howzapp-frontend/build-logic` (superseded by `ktc-build-logic`), `gradle/*.versions.toml` (superseded by the root `libs.versions.toml`), `gradle-wrapper-setup.sh`, `howzapp-frontend/module.sh`) are left over from before the migration. Don't use them as the reference for module setup, and don't add new modules to the Gradle settings unless asked.

### Current state
- Active in `project.yaml`: `howzapp-common`, `howzapp-fake-server`, the `howzapp-frontend` modules and the
  `howzapp-new-backend` modules (`howzapp-frontend/robolectric-test-lib` exists but isn't registered).
- `howzapp-new-backend` (active, being built): the Spring Boot WebFlux + coroutines backend that replaces `howzapp-backend`.
  Done: phase 0 (shared `platform-*` modules), phase 1 (auth service, gateway), phase 2 (user service), phase 3 (conversation service, incl. sync), phase 4 (realtime service), phase 5 (media service) and phase 6 (status service): every planned service
  is built; remaining work is in the todo. Architecture, phases and rules:
  `knowledge-base/backend.md`; open work: `todos/todo-backend.md`. Use the `spring-boot-kotlin-clean-architecture`
  skill for it. Don't run Docker locally; tests that need infrastructure use in-memory fakes or are left for CI.
- `howzapp-backend` (old, commented out in `project.yaml`): reference only for logic; not migrated further.
- `howzapp-fake-server` (active): an in-memory Ktor backend with seeded data that implements the `howzapp-common` contract,
  for running the app locally (`./kotlin run -m howzapp-fake-server`). When a contract route, DTO or websocket event
  changes, update it too and `knowledge-base/fake-server.md`.

## Knowledge base (keep it current)

Per-feature documentation lives in `knowledge-base/frontend/feature-<name>.md` (layers: ui / domain / data, API design,
external dependencies, tests); the new backend is described in `knowledge-base/backend.md`. Existing: `feature-conversation.md`, `feature-status.md`, `feature-users.md`, `feature-profile.md`, `feature-auth.md`.
The design system (theme presets, mesh, glass, motion helpers, adaptive widths) is in `knowledge-base/frontend/design-system.md`.

- **Whenever you work on a feature, update its knowledge-base file in the same change if anything it describes changes**
  (modules, use cases/tasks/observers, DB entities, API routes/DTOs, websocket events, dependencies, tests, behaviour rules).
- Keep the matching `todos/todo-<feature>.md` (open work) consistent with it.
- Backend work for any feature is also listed, by service, in `todos/todo-backend.md`; update it when a backend contract
  item is added, changed or done.
- A new feature gets a new `knowledge-base/frontend/feature-<name>.md` following the same structure.

## How-to-run docs (keep them current)

`how-to-run/*.md` are the tester guides for checking the app against the fake server (setup, one guide per feature area, reference).
**Whenever app behaviour changes, a feature is added or updated, or the fake server changes** (a route, DTO, websocket event, seed
data, simulation rule, limit, setting or dev route), update the affected guide(s) in the same change: steps, expected results,
verification checklists, negative cases, and the cheat sheets in `how-to-run/11-reference-and-troubleshooting.md`. Add a new numbered
guide (and a row in `how-to-run/README.md`) for a new feature area. Keep them consistent with `knowledge-base/fake-server.md` and the
feature's knowledge-base file.

## UI previews

- Every previewable composable gets private `@Preview`s (`androidx.compose.ui.tooling.preview.*`) in the **same file**, one previewable component per file
  (split files that hold more). Use a private `PreviewParameterProvider` to cover each unique state of a component; wrap content in `AppPreview` (`core/core-presentation`).
- Shared sample data lives in a `preview/` package of the feature's presentation module (`ChatPreview`, `StatusPreview`).
- Make screens previewable by separating a stateless `...Content` composable from the ViewModel-bound one (see `StatusItemContent`).
- When you add or change a component, add/update its preview states in the same change.
- **Screen-level previews** (the exception to "same file"): every screen has one in the presentation module's `screenpreviews/`
  package, `XxxScreenPreview.kt`, drawing the screen's stateless `XxxScreenContent` (whole screen incl. scaffold/bars; parts that
  own ViewModels or platform wrappers come in as slots, e.g. `ConversationScreenContent`, `StatusCreatorScreenContent`). List
  **every state the screen can be in** in an `internal class XxxScreenStates : ScreenPreviewParameterProvider<T>()`
  (`core/core-presentation/preview`) as `"Readable name" shows state`; it generates a light and a dark preview per state and names
  each through `getDisplayName` ("Loading", "Loading · Dark"). Draw with `ScreenPreview(case)` (phone-sized, no padding) in an
  `internal fun XxxScreenPreviewBody(case)` called by the private `@Preview`; `screenpreviews/ScreenPreviewsRenderTest` renders
  every case on JVM (in inspection mode), so add each new screen there. When a screen gains a state, add a case.


## Kotlin style

- No `_name` backing properties. Expose mutable state through an **explicit backing field** (stable in Kotlin 2.4, no flag):
  ```kotlin
  val state: StateFlow<UiState>
      field = MutableStateFlow(UiState())
  ```
  Inside the class `state` is the `MutableStateFlow` (`state.value = …`, `state.update { … }`, `events.tryEmit(…)`); outside it is
  the declared read-only type. Works for `override val` too. Watch for locals/lambda parameters with the same name, which now
  hide the property.
- Where the field type is not a subtype of the exposed type (a `Channel` exposed as `receiveAsFlow()`), keep a separate private
  property with a descriptive name (`eventsChannel`), never `_events`. Lazily built values use `by lazy` (e.g. the icons).

## Text fields

- Always use the `TextFieldState` overloads (`BasicTextField(state = …)`, `TextField(state = …)`); never `value` / `onValueChange`.
- The `TextFieldState` is owned by the component's own ViewModel and saved in its `SavedStateHandle`
  (`savedStateHandle.saveable(key = …, saver = TextFieldState.Saver) { TextFieldState() }`, `@OptIn(SavedStateHandleSaveableApi::class)`),
  so it survives configuration changes and process death. The stateless composable takes it as a `TextFieldState` parameter;
  the ViewModel reads `state.text` and derives UI flags with `snapshotFlow`. `rememberTextFieldState` only in previews/tests.
  Example: `ChatInputViewModel.draft` → `ChatInputBar(draft = …)`.
- A ViewModel in a `ViewModelStoreProvider` child scope only gets its `SavedStateHandle` saved, and kept apart from other
  scopes, if that scope has its own `LocalSavedStateRegistryOwner`: the provider's owners otherwise share the screen's
  registry, where handles are filed by ViewModel key only (they are then lost on process death, or restored into another
  scope). Wrap each scoped component in `rememberSaveableStateHolder().SaveableStateProvider(key)` — in chats use
  `ConversationComponentScope(key)`; lazy list items already get one per item key.

## Presentation module layout

In `*-presentation-impl`, group by screen/area (one package = one folder, tests mirror it), not by file type: e.g. `conversation.input`,
`conversationlist.components`, `entrylist`, `viewer.item`. A screen's wiring, ViewModel, mappers and UI models sit in its area package;
stateless composables go in the area's `components`/`item` package. Shared pieces go in `common`/`model`. Keep the package table in the
feature's knowledge-base file up to date when adding an area.

One concern per file: a ViewModel-bound composable (`ConversationInputBar`) and its stateless counterpart (`ChatInputBar`) live in
separate files; a ViewModel file holds only the ViewModel (its `remember…`/composition-local glue goes beside it, e.g.
`RememberMediaDownload.kt`); a helper used by more than one area moves to `common` instead of staying in the file that first needed it.

Message items (chats): whole-message gestures are `MessageEvent`s sent to `LocalMessageEvents` (handled by
`MessageInteractionsViewModel`), never new `MessagesList` parameters; a message type gets its own `XxxMessageViewModel`
(`MessageItemViewModel`, bound by `XxxMessageItem`) only when it has behaviour. See `feature-conversation.md` "Message events".
