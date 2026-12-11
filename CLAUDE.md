# Howzapp – notes for development

## Build tool: Gradle

The whole repository is built with **Gradle** (Kotlin DSL, wrapper `./gradlew`, Gradle 9.9.4, JDK 25 in `JAVA_HOME`).
One root build (`settings.gradle.kts`) holds every active module: the frontend (Kotlin Multiplatform + Compose
Multiplatform), `howzapp-common`, `howzapp-fake-server` and the new Spring Boot backend (`howzapp-new-backend`).
The Kotlin Toolchain (Amper) is no longer used: there is no `project.yaml`, no `module.yaml`, no `ktc-templates/` and no `./kotlin`.

- `settings.gradle.kts` (repo root) lists the modules in three maps, name → folder: `commonModules` (`howzapp-common`),
  `frontendModules` (frontend + `howzapp-fake-server`) and `backendModules` (`howzapp-new-backend`). Project name = folder name, so
  `:chats-data` is `howzapp-frontend/features/chats/chats-data`. Commented-out or unregistered folders are not in the maps.
- Partial builds: a gitignored `settings.local.properties` **or** `settings.local.yaml` (not both; see
  `settings.local.properties.example`) narrows what is included. A non-empty `modules` list → only those modules plus their
  dependency closure (found from `project(":…")` and typesafe `projects.…` references in each `build.gradle.kts`); otherwise
  `frontend` / `backend` flags (unset = true, overridable with `-Phowzapp.frontend=…` / `-Phowzapp.backend=…`) → `howzapp-common`
  plus the enabled groups; otherwise everything. A partial build logs `Howzapp settings: … -> N of M modules`. Tasks of modules
  left out don't exist, so `./gradlew build` only covers what is loaded. Full guide: `knowledge-base/build.md` (keep it current
  when the selection logic or the module groups change).
- `libs.versions.toml` (repo root) is the one version catalog (`libs.<alias>`, `libs.versions.<alias>`). Compose
  libraries are `libs.compose.<name>`, Ktor artifacts are `io.ktor:ktor-…:${libs.versions.ktor.get()}`.
- `build-logic/` is an included build with the convention plugins (below). Shared Gradle settings are in `gradle.properties`.
- `howzapp-backend/` (the old backend) has no build any more: its sources are kept for reference only and are not part of the Gradle build.

### Source layout (folders are not moved)

The folder names keep their meaning and are mapped to Gradle source sets by `build-logic`:

| Folder | Gradle source set | Folder | Gradle source set |
|---|---|---|---|
| `src` | `commonMain` | `test` | `commonTest` |
| `src@android` | `androidMain` | `test@android` | `androidHostTest` |
| `src@jvm` | `jvmMain` | `test@jvm` | `jvmTest` |
| `src@ios` | `iosMain` | `test@ios` | `iosTest` |

JVM, Spring and desktop modules use `src` as the main Kotlin folder, `resources` for resources and `test` for tests.
Android apps use `src` (Kotlin), `res`, and `src/AndroidManifest.xml`. The iOS app's `src` is its `iosMain`.

### Module build scripts and convention plugins

Each module has a short, explicit `build.gradle.kts`: the convention plugins it uses, its namespace or main class,
and its dependencies per source set. The shared configuration lives in `build-logic/`:

| Plugin id | Applies to | What it sets up |
|---|---|---|
| `howzapp.kmp-library` | Kotlin Multiplatform libraries | JVM, Android library, iOS targets, the source-set mapping above, default test libraries |
| `howzapp.compose` | Compose modules | Compose compiler and Compose Multiplatform resources (`com.techullurgy.whatsapp.resources`) |
| `howzapp.koin` | Koin modules | Koin compiler plugin |
| `howzapp.mokkery` | Modules with mocks | Mokkery compiler plugin |
| `howzapp.kotlin-serialization` | Modules that use `kotlinx.serialization` | serialization compiler plugin |
| `howzapp.room` | Room 3 modules | KSP + Room 3 (schema folder `schemas`) |
| `howzapp.compose-uitest` | Compose UI tests | desktop runtime for `jvmTest`, JVM `--add-opens` for test tasks |
| `howzapp.android-app` | Android application | application config, SDK levels, manifest and `res` folders |
| `howzapp.ios-app` | iOS application | Kotlin/Native framework `KotlinModules` (imported by `iosApp.swift`), embedded by the Xcode project |
| `howzapp.jvm-app` | Plain JVM application | Kotlin JVM + `application` (main class from `extra["howzapp.mainClass"]`) |
| `howzapp.jvm-desktop-app` | Compose desktop application | Kotlin JVM without `application` (Compose Gradle plugin provides `run` and installers) |
| `howzapp.spring-library` | Spring Boot libraries | Kotlin JVM, Spring all-open, serialization, `-parameters`, JUnit 5, Spring Boot 4.2.0 + Spring Cloud BOMs |
| `howzapp.spring-app` | Spring Boot applications | `spring-library` + the Spring Boot plugin |

Per-module settings are extra properties in the module script, set after the plugin block:
`extra["howzapp.namespace"] = "…"`, `extra["howzapp.applicationId"] = "…"`, `extra["howzapp.mainClass"] = "…"`.

Dependencies: libraries expose their dependencies with `api` (as before, so a dependency's transitive types stay visible
to consumers); apps and tests use `implementation` / `testImplementation`. Server modules use version-less
catalog aliases (e.g. `libs.spring.boot.starter.webflux`), never string coordinates; the versions come from the Spring Boot,
Spring Cloud and AWS SDK BOMs (the first two are added by `howzapp.spring-library`).

### Commands

```sh
./gradlew build                                              # everything in the root build
./gradlew compileKotlinJvm compileAndroidMain compileKotlin  # compile every JVM, Android and server target
./gradlew :chats-presentation-impl:jvmTest                   # one module's JVM tests
./gradlew :chats-presentation-impl:jvmTest --tests 'com.techullurgy.howzapp.feature.chats.*ViewModelTest'
./gradlew :chats-presentation-impl:jvmTest --tests 'com.example.MyTest.myMethod'   # one test method
./gradlew :howzapp-fake-server:run                           # local in-memory backend (http://0.0.0.0:8080)
./gradlew :androidApp:assembleDebug                          # Android app
./gradlew clean
```

iOS targets are declared but Kotlin/Native iOS is not compiled on Linux (`kotlin.native.ignoreDisabledTargets=true`):
use explicit tasks, not `build` / `check`, when working on iOS code. The iOS app is built by its Xcode project, whose
"Build Kotlin (Gradle)" phase runs `./gradlew :iosApp:embedAndSignAppleFrameworkForXcode`.

Verify changes with builds and JVM tests (`jvmTest`, `compileKotlinJvm`); don't launch the app on any platform unless asked.
Gradle with the configuration cache is on (`gradle.properties`); if a task reports a configuration-cache problem, run it once with `--no-configuration-cache`.

### CI (GitHub Actions)
`.github/workflows/draft-release.yml` runs on every push to a branch other than `main` (one run per branch, a newer push
cancels the older one) and keeps **exactly one draft release per branch**, `howzapp-<branch>` (a legacy `howzapp-android-<branch>`
draft is removed too), with every deliverable: `howzapp-debug.apk` and `Howzapp-previews.zip` (job `android`: Java 25, Gradle, Android
SDK via the Android CLI, `:androidApp:assembleDebug`, every `@Preview` rendered with `android preview list --all :androidApp` +
`android preview render`; `LC_ALL=C.UTF-8` is required: preview file names contain `·`), `howzapp-fake-server.jar`
(`:howzapp-fake-server:shadowJar`, runnable fat jar) and `Howzapp-desktop-linux.deb` (job `server-and-linux-desktop`),
`Howzapp-desktop-windows.msi` (`:desktopApp:packageMsi`, windows runner), `Howzapp-desktop-macos.dmg` (`:desktopApp:packageDmg`) and
`Howzapp-ios-simulator-debug.zip` (xcodebuild of `iosApp/module.xcodeproj`, scheme `iosApp`, iphonesimulator, unsigned; macOS runner).
Jobs upload workflow artifacts; the last job `draft-release` recreates the draft with whatever was built and then fails the run if a
build job failed. **When an app or deliverable is added or removed, update the workflow and this list.** The desktop installers are
configured in `desktopApp/build.gradle.kts` (`compose.desktop.application.nativeDistributions`, plugin `howzapp.jvm-desktop-app`, which
leaves out the `application` plugin because Compose brings its own `run`). `android-compile-sdk` in `libs.versions.toml` may be `"37.1"`
(API level + minor level); the workflow installs the matching `platforms/android-<value>` package.

### Module diagrams (keep them current)
`diagrams/` holds Mermaid drawings of the module structure, built from the `include`d modules in `settings.gradle.kts` and
the `project(":…")` dependencies in each module's `build.gradle.kts`:
- `diagrams/module-graph.md` – all modules top-down in parent-folder boxes, one arrow per module dependency.
- `diagrams/module-dependency-trees.md` – one tree per module (the module as root, its whole dependency subtree below).

**Whenever module dependencies change** – a module is added, removed, renamed, moved or enabled/disabled in
`settings.gradle.kts`, or a `project(":…")` dependency is added/removed/changed in any `build.gradle.kts` (including `api`
vs `implementation`) – update both diagrams in the same change: nodes and arrows (`==>` for `api`-exposed, see the
diagram legend), the per-module colours (each module its own colour, every arrow coloured like the module it points to,
same colours in both files), the `linkStyle` numbers (they count every link in order, invisible `~~~` ones included), the
module/dependency counts in the text, and the contents table of the trees file. Check that the Mermaid still renders.

### Module layout and names
The folder name is the module name (the Gradle project name, used by `:name:task` and in the diagrams), so every module sits directly
under its group folder and carries the group (or feature) as a prefix, with no deeper nesting:
- Features: `howzapp-frontend/features/<feature>/<feature>-{data,db,domain-api,domain-impl,presentation-api,presentation-impl,di}`,
  e.g. `features/chats/chats-domain-api`.
- Core: `howzapp-frontend/core/core-<name>`; sub-areas join with `-`, e.g. `core/core-ui-media`, `core/core-network-http`.
- Base, infra, root: `base/base-<name>`, `infra/infra-<name>` (e.g. `infra-sync-api`), `root/root-<name>`.
- `shared` and `app/*` keep their names. Kotlin packages are independent of this (e.g. `com.techullurgy.howzapp.feature.chats…`).
- Unregistered leftovers (`core/network-old/*`, `robolectric-test-lib`) are not in `settings.gradle.kts` and have no build script.
- New backend: `howzapp-new-backend/platform/platform-<name>` (shared server modules) and, per service,
  `howzapp-new-backend/<service>/<service>-service-{domain,controller,data,app}` (e.g. `auth/auth-service-data`; the
  `-service` keeps names apart from frontend modules such as `auth-data`, since module names are global).
  Kotlin packages `com.techullurgy.howzapp.server.<service>.{domain,controller,data,…}`.

### When adding a new module
1. Create the folder (named as above) with `src/` (and `test/` if needed). Kotlin sources go directly in `src`, not `src/commonMain/kotlin`.
2. Add a `build.gradle.kts` with the convention plugins it needs (table above), its namespace, and its dependencies.
3. Register the module in the matching group map (`frontendModules` / `backendModules`) in `settings.gradle.kts`.
4. Update the module diagrams (see above).

## Knowledge base (keep it current)

Per-feature documentation lives in `knowledge-base/frontend/feature-<name>.md` (layers: ui / domain / data, API design,
external dependencies, tests); the new backend is described in `knowledge-base/backend.md`. Existing: `feature-conversation.md`, `feature-status.md`, `feature-users.md`, `feature-profile.md`, `feature-auth.md`.
The design system (theme presets, mesh, glass, motion helpers, adaptive widths) is in `knowledge-base/frontend/design-system.md`.
Loading only part of the build (`settings.local.properties` / `.yaml`, frontend/backend flags) is in `knowledge-base/build.md`.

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
