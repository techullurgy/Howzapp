# Dependency Decisions

Decision records `D-DEP-nn`: which libraries, why, and how they are isolated. Versions are those of the reference
project in late 2026; check the catalog before assuming them.

## D-DEP-01: Library choices

| Concern | Choice | Why / rejected alternative |
|---|---|---|
| Build | Kotlin Toolchain (YAML) | declarative modules, templates; not Gradle |
| Language | Kotlin 2.4.x | explicit backing fields, `kotlin.time`, `kotlin.uuid` |
| UI | Compose Multiplatform + Material 3 (under a custom design system) | one UI for Android, iOS, desktop |
| DI | Koin 4.2 annotations + Koin compiler plugin | compile-time-checked graph without KSP; multiplatform (Hilt is Android-only) |
| Navigation | Navigation 3 (JetBrains `navigation3-ui`, AndroidX `navigation3-runtime`) + `koin-compose-navigation3` | app-owned back stacks, scenes for adaptive layouts, serializable keys |
| Lifecycle / ViewModel / SavedState | JetBrains `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose`, `savedstate-compose`, `lifecycle-viewmodel-navigation3` | multiplatform ViewModel, `SavedStateHandle`, `collectAsStateWithLifecycle` |
| Async | kotlinx.coroutines (+ `-swing` on desktop, `-test`) | Flow everywhere; no Rx |
| Serialization | kotlinx.serialization JSON only | multiplatform, shared with the server; no Gson/Moshi/Jackson |
| Time | `kotlin.time` (`Clock`, `Instant`, `Duration`), kotlinx-datetime for calendar formatting | |
| IO | kotlinx-io | multiplatform `IOException`, buffers |
| HTTP / websocket | Ktor client (CIO engine, Auth, ContentNegotiation, WebSockets; `ktor-client-mock` in tests) | multiplatform; wrapped in `base-network` |
| Database | Room 3 (`room3-runtime`, `room3-compiler` via KSP, `room3-paging`) + `sqlite-bundled` | multiplatform Room; bundled SQLite = same engine everywhere |
| Paging | Paging 3 (`paging-common`, `paging-compose`) | |
| Key-value | DataStore Preferences core | session tokens, flags |
| Images | Coil 3 (`coil-compose`) | multiplatform, preview handler |
| Video/audio (Android) | Media3 ExoPlayer (+ HLS, `media3-ui-compose`, transformer/effect for editing) | wrapped in `core-ui-media` / `core-ui-videoeditor` |
| Video/audio (iOS) | AVPlayer / AVFoundation via Kotlin/Native interop | same contract |
| Camera (Android) | CameraX (`camera-core`, `camera2`, `lifecycle`, `video`, `camera-compose`) | wrapped in `core-ui-camera` |
| Wrapper state | `androidx.appstate` StateStore/transform | reducer-style state for platform wrappers |
| Android init | `androidx.startup` initializers | platform context for files/media without passing `Context` around |
| Tests | `kotlin.test`, coroutines-test, Turbine, AssertK, Mokkery, Compose UI test, Robolectric (Android), JUnit 4 (Android runner) | |

## D-DEP-02: Every library has one owning module

| Library | Owning module(s) | Everyone else sees |
|---|---|---|
| Ktor | `base-network` | `core-network-http`, `core-network-websockets`, `core-network-fileupload`, `core-network-system` interfaces |
| Room | `<f>-db`, `root-database` | DAOs inside `data`; `core-database.Database` |
| DataStore | `base-session` | `core-session.UserSessionPreferences` |
| Media3 / AVPlayer | `core-ui-media` | `MediaPlayerWrapper`, `PlayerCommand`, `PlaybackState`, `VideoSurface` |
| CameraX / AVCapture | `core-ui-camera` | `CameraContract`, `DefaultCameraWrapper`, `CameraPreview` |
| Recorder | `core-ui-voicerecorder` | `VoiceRecorderContract` |
| Video editing | `core-ui-videoeditor` | its contract |
| File system / pickers | `core-files`, `core-ui-filepicker` | `PlatformFile`, `PlatformFileFactory` |
| Permissions | `core-ui-permissions` | `AppPermission`, `PermissionStatus`, `rememberPermissionRequest` |
| Coil | `core-presentation` | `AppAsyncImage` |
| Koin | `koin` template; annotations only in domain-impl/data | — |

**Rule.** If you can't point to the owning module of an import, it's a leak. No library type in a public signature of a
module below presentation (the exception: kotlinx coroutines/serialization/datetime/io are language-level).

## D-DEP-03: Wrap at the edge

1. Define a port in `core-*` in your own vocabulary (`NetworkClient.execute<T>(params)`, `Database.withWriteTransaction {}`).
2. Implement it in the one module that imports the library (`base-*` or the `core-ui-*` platform folder).
3. Bind it in Koin; consumers depend on the port.
4. Convert library errors at that boundary (`IOException`/`HttpException` → `Result.failure` + retry policy).

## D-DEP-04: Two-step core/base split for infrastructure

`core-network-http` (pure interfaces + retry policy, depends on coroutines and kotlinx-io only) vs `base-network`
(Ktor implementation + Koin providers). Features depend on `core-*` only; only `root-di` depends on `base-*`.
The same split exists for sessions (`core-session` / `base-session`) and sync (`infra-sync-api` / `infra-sync-impl`).

## D-DEP-05: Platform capability pattern (contract → wrapper → engine)

```
src/XxxContract.kt           // commands, state, errors, config, the XxxWrapper interface (common)
src/DefaultXxxWrapper.kt     // common logic: generation ids, state reduction, tickers; takes an engine
src/NativeXxxEngine.kt       // engine interface + `expect fun provideNativeXxxEngine(context, config)`
src/XxxPlatformContext.kt    // `expect class XxxPlatformContext` (+ a factory for use outside composition)
src@android/…                // ExoPlayer/CameraX engine, androidx.startup initializer for Context
src@ios/…                    // AVFoundation engine
src@jvm/…                    // Unsupported/limited engine so desktop degrades instead of crashing
```

Tests drive `DefaultXxxWrapper` with a `FakeXxxEngine`; no platform engine runs in unit tests.

## D-DEP-06: Versions and coupled upgrades

- All versions in `libs.versions.toml`; aliases referenced as `$libs.<alias>`.
- Bump together and note the coupling in the catalog: Koin + Koin compiler plugin; Kotlin + Compose compiler (through the
  toolchain); Room + sqlite; (full-stack) Spring Boot + Spring Cloud.
- Pre-release versions (alpha/RC) are allowed only when the stable line lacks a needed API; leave a catalog comment.

## D-DEP-07: Adding a dependency

1. Check an existing wrapper covers it.
2. Add it to the catalog.
3. Add it to the **one** module that wraps it (or a template, if it is a compiler plugin/test stack).
4. Expose a port; write the adapter; bind in Koin.
5. Note it under "External dependencies" in the feature's knowledge-base file, with why.
