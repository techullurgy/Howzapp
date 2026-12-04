# Build and Modules (Kotlin Toolchain, formerly Amper)

Decision records for how the project is built and split into modules. IDs (`D-BUILD-nn`) are referenced from
`DECISIONS.md`. "Ref:" points at the reference project (Howzapp) where the decision is implemented.

## D-BUILD-01: The YAML build is the source of truth

**Decision.** Build with the JetBrains Kotlin Toolchain (`project.yaml` + one `module.yaml` per module), driven by the
checked-in wrapper `./kotlin`, not Gradle. Leftover Gradle files are never used as the reference for module setup.

**Why.** Declarative module files are short, reviewable, and make dependencies obvious. A per-module file means the
dependency graph can be read (and diagrammed) mechanically.

**How.**
- `project.yaml` lists every active module path. Disable a module by commenting its line.
- `./kotlin` pins the toolchain version and checksum. Do not install a global CLI for the project.
- Commands:
  ```sh
  ./kotlin build                                  # everything; -m <module> for one
  ./kotlin test -m <module> -p jvm                # one module, JVM only (fastest; the default check)
  ./kotlin test -m <module> --include-classes='com.<org>.<app>.feature.x.*ViewModelTest'
  ./kotlin test -m <module> --include-test=com.<org>.<app>.FooTest.someMethod   # nested: Outer/Inner.method
  ./kotlin run -m <app-module>                     # only when the user asks to run something
  ./kotlin show modules | dependencies -m <m> | settings
  ./kotlin clean
  ```

## D-BUILD-02: Shared configuration lives in templates

**Decision.** Repeated settings go into `ktc-templates/<name>.module-template.yaml` files applied with
`apply: - //ktc-templates/<name>.module-template.yaml`. A module never repeats a compiler plugin, Compose setup or test
stack by hand.

| Template | Holds | Applied to |
|---|---|---|
| `base` | Kotlin version, JDK selection (`javaHome`) | **every** module, first |
| `common` | placeholder for shared KMP lib settings | every KMP library |
| `cmp` | Compose enabled, Compose resources (package, `exposedAccessors: true`), runtime/foundation/ui/preview, hot-reload API, lifecycle-viewmodel-compose, lifecycle-runtime-compose; `uiTooling` on Android | modules that contain composables |
| `koin` | Koin compiler plugin + `koin-core` + `koin-annotations` | every module that declares Koin definitions |
| `mokkery` | Mokkery compiler plugin + runtime | modules whose tests mock interfaces |
| `compose-uitest` | `compose.uiTest`; desktop `currentOs` on JVM; Robolectric + `activity-compose` + `androidx.test.core` on Android, JUnit 4 and the `--add-opens` JVM flags Robolectric needs | presentation modules with UI tests |

Copies of these templates are in `assets/ktc-templates/`. A helper script (`ktc-templates/add-base-template.sh
[folder] [template]`, uses `yq`) adds a template to every `module.yaml` under a folder.

## D-BUILD-03: One version catalog

**Decision.** Every library version lives in the root `libs.versions.toml` and is referenced as `$libs.<alias>`
(Compose artifacts as `$compose.<name>`, Ktor as `$ktor.<name>`, `$kotlin.serialization.json`). Never write a version
in a `module.yaml`, except for a compiler plugin pinned inside its template (Mokkery).

**Why.** One edit upgrades a library everywhere; coupled versions (Koin + Koin compiler plugin, Spring Boot + Spring
Cloud) sit next to each other with a comment saying they move together.

## D-BUILD-04: Module names are folder names, globally unique, prefixed by group

**Decision.** The folder name *is* the module name (used by `-m`, in `project.yaml` and in diagrams). Every module sits
directly under its group folder and carries the group or feature as a prefix. No deeper nesting.

```
<frontend>/features/<feature>/<feature>-{db,domain-api,domain-impl,data,presentation-api,presentation-impl,di}
<frontend>/core/core-<name>            # sub-areas joined with '-': core-ui-media, core-network-http
<frontend>/base/base-<name>            # base-network, base-session
<frontend>/infra/infra-<name>          # infra-sync-api, infra-sync-impl
<frontend>/root/root-<name>            # root-di, root-database, root-navigation
<frontend>/shared                      # the app's shared entry (App composable, initKoin wrapper)
<frontend>/app/{androidApp,desktopApp,iosApp}
```

Kotlin packages are independent of folder names (`com.<org>.<app>.feature.<feature>.data`, `….core.network.http`).

**Why.** Module names are global in the build. Prefixes prevent clashes (`auth-data` vs a server `auth-service-data`)
and make `-m` arguments and diagrams unambiguous.

## D-BUILD-05: Kotlin Toolchain source layout

**Decision.** `src/`, `test/`, platform folders `src@android`, `src@ios`, `src@jvm` (and `src@web`, `src@wasmJs`, `src@js`
when web is targeted), `test@android`, `resources/`. Never `src/commonMain/kotlin`.

## D-BUILD-06: Target platforms and switching them

**Decision.** KMP libraries are `product: { type: kmp/lib, platforms: [android, iosArm64, iosSimulatorArm64, jvm] }`.
Apps are `android/app`, `jvm/app` (desktop) and an iOS app module. Android libraries set
`settings.android.namespace` to the module's package.

A script (`ktc-mode-switcher.sh 1|2`) flips every `kmp/lib` between "all platforms" and "android + jvm" (and comments out
the iOS app) for faster local builds; it deletes all `build/` folders, so it is run only on request.

## D-BUILD-07: Module dependency syntax

**Decision.** Internal dependencies are relative paths (`- ../status-domain-api`, `- ../../../core/core-database`).
Mark a dependency `: exported` **only** when its types appear in this module's public API (for example `domain-api`
exports `core-domain` and the domain APIs whose models it re-uses; `data` exports its `domain-api`). Test-only libraries go
under `test-dependencies:`; platform-only ones under `dependencies@android:` etc.

## D-BUILD-08: Adding a module (checklist)

1. Create `<group>/<prefix>-<name>/` with `src/` (and `test/`) and a `module.yaml`.
2. `apply:` `base` first, then `common` (KMP lib) and the templates it needs (`cmp`, `koin`, `mokkery`, `compose-uitest`).
3. Set `settings.android.namespace`.
4. Add the path to `project.yaml`.
5. Update both module diagrams (see `docs-and-diagrams.md`).
6. If it is a feature module, add it to the feature's knowledge-base module table.

## D-BUILD-09: Compiler/processor settings per module

- Room: `settings.kotlin.ksp.processors: [$libs.androidx.room3.compiler]`; only the module that declares the
  `@Database` sets `processorOptions: room.schemaLocation: ./schemas`.
- kotlinx.serialization: `settings.kotlin.serialization: enabled` + `$kotlin.serialization.json` in modules that declare
  `@Serializable` types (routes, DB converters, contract DTOs).
- Compose in a non-`cmp` module (rare: a platform wrapper that only needs `compose.runtime`): `settings.compose.enabled: true`.

## D-BUILD-10: Verification scope

**Decision.** Verify with builds and JVM tests (`-p jvm`). Do not launch the app on any platform, emulator or simulator
unless the user asks. Do not start Docker locally; tests that need infrastructure use in-memory fakes or are left for CI.

## Example `module.yaml` per layer

See `assets/module-yaml/` for one file per layer (db, domain-api, domain-impl, data, presentation-api,
presentation-impl, di). The presentation-impl one, for orientation:

```yaml
product:
  type: kmp/lib
  platforms: [android, iosArm64, iosSimulatorArm64, jvm]
apply:
  - //ktc-templates/base.module-template.yaml
  - //ktc-templates/common.module-template.yaml
  - //ktc-templates/cmp.module-template.yaml
  - //ktc-templates/koin.module-template.yaml
  - //ktc-templates/mokkery.module-template.yaml
  - //ktc-templates/compose-uitest.module-template.yaml
settings:
  android:
    namespace: com.<org>.<app>.feature.<feature>.presentation.impl
dependencies:
  - ../../../core/core-presentation
  - ../<feature>-presentation-api
  - ../<feature>-domain-api
  - $compose.material3
  - $libs.kotlinx.coroutines.core
  - $libs.koin.compose
  - $libs.koin.compose.viewmodel
  - $libs.koin.compose.navigation3
test-dependencies:
  - $libs.kotlinx.coroutines.test
```

## D-BUILD-11: Server templates and modules (full stack)

Every backend module applies `base`, then `base-server`, then exactly one layer template:

| Template | Holds |
|---|---|
| `base-server` | `springBoot.enabled` + Boot version (4.2.x), all-open `spring` preset, kotlinx.serialization, `storeParameterNames` (`-parameters`), Spring Cloud BOM, kotlin-reflect, coroutines; tests: boot-starter-test, coroutines-test, MockK |
| `server-domain` | `spring-context`, `spring-tx`, `slf4j-api` only |
| `server-controller` | webflux, validation, kotlinx-serialization-json starter, coroutines-reactor; tests: webflux-test, serialization-json-test |
| `server-data` | `spring-context`, coroutines-reactor, serialization-json, slf4j (each module adds its store starter) |
| `server-app` | webflux, actuator, serialization-json starter, coroutines-reactor |
| `server-kafka` | Spring Cloud Stream Kafka binder + `excludeDependencies: at.yawk.lz4:lz4-java` (toolchain issue KTC-5532; never use `compression.type=lz4`) |

Spring Boot's version is in `base-server`; Spring Cloud's in `libs.versions.toml`. Bump them together (each Cloud release
train names its Boot version). Starters are referenced by coordinates without versions (the Boot BOM manages them).
Products: `jvm/lib` for domain/controller/data, `jvm/app` with `settings.jvm.mainClass` for apps. Examples in
`assets/module-yaml/sample-service-*.module.yaml`.

## D-BUILD-12: Contract and fake server modules (full stack)

- `<app>-common`: `kmp/lib` on all client platforms, `serialization: enabled`, depends only on `$kotlin.serialization.json`.
- `<app>-fake-server`: `jvm/app`, Ktor server artifacts, depends only on `../<app>-common`.
- Both are listed in `project.yaml` and in the module diagrams like any other module.
