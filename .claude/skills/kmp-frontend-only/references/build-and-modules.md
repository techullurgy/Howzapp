# Build and Modules (Gradle)

The project builds with **Gradle** (Kotlin DSL, wrapper `./gradlew`, JDK 25 in `JAVA_HOME`). One root build (`settings.gradle.kts`) holds all modules. ## Where things are

- `settings.gradle.kts`: the `modules` map (name → folder). Project name = folder name (`:chats-data`).
- `libs.versions.toml`: the one version catalog (`libs.<alias>`, `libs.versions.<alias>`).
- `build-logic/`: convention plugins, applied by id in each module's `build.gradle.kts` (table below).
- `gradle.properties`: shared Gradle/Kotlin/Android flags.

## Decision: shared configuration lives in convention plugins

**Decision.** Repeated setup (targets, source-set mapping, compiler plugins, Compose resources, test libraries) is in
`build-logic/` convention plugins. A module applies the ones it needs by id and declares only its own namespace and
dependencies. Nothing is generated from YAML.

| Plugin id | Use |
|---|---|
| `howzapp.kmp-library` | every Kotlin Multiplatform library (JVM, Android library, iOS targets, source-set mapping, default test libs) |
| `howzapp.compose` | Compose Multiplatform compiler and resources |
| `howzapp.koin` / `howzapp.mokkery` | Koin and Mokkery compiler plugins |
| `howzapp.kotlin-serialization` | kotlinx.serialization compiler plugin |
| `howzapp.room` | Room 3 + KSP (schema in `schemas/`) |
| `howzapp.compose-uitest` | desktop runtime and JVM add-opens for Compose UI tests |
| `howzapp.android-app` / `howzapp.ios-app` / `howzapp.jvm-app` | applications |

Per-module settings are extra properties set after the plugin block: `extra["howzapp.namespace"] = "…"`,
`extra["howzapp.applicationId"] = "…"`, `extra["howzapp.mainClass"] = "…"`.

## Source layout (folders are not moved)

| Folder | Gradle source set |
|---|---|
| `src` | `commonMain` |
| `src@android` | `androidMain` |
| `src@jvm` | `jvmMain` |
| `src@ios` | `iosMain` |
| `test` | `commonTest` |
| `test@android` | `androidHostTest` |
| `test@jvm` | `jvmTest` |
| `test@ios` | `iosTest` |

## A module's build script

```kotlin
plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.<org>.<app>.feature.chats.presentation.impl"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":chats-domain-api"))     // libraries expose their dependencies with `api`
            api(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
```

Libraries use `api` (their dependencies stay visible to consumers, as before); apps and tests use `implementation`.
Sample build scripts, one per layer, are in `assets/build-scripts/`.

## Commands

```sh
./gradlew build                                             # everything
./gradlew compileKotlinJvm compileAndroidMain               # compile the JVM and Android targets
./gradlew :<module>:jvmTest                                 # one module, JVM only (fastest; the default check)
./gradlew :<module>:jvmTest --tests 'com.<org>.<app>.feature.x.*ViewModelTest'
./gradlew :<module>:jvmTest --tests 'com.<org>.<app>.FooTest.someMethod'
./gradlew :<app-module>:run                                 # only when the user asks to run something
./gradlew clean
```

iOS targets are declared but Kotlin/Native iOS is not compiled on Linux (`kotlin.native.ignoreDisabledTargets=true`):
use explicit tasks, never `build`/`check`, for iOS work.

## Adding a module

1. Create the folder with `src/` (and `test/` if needed); Kotlin sources go directly in `src`.
2. Add a `build.gradle.kts` with the convention plugins it needs, its namespace and its dependencies.
3. Register it in the `modules` map of `settings.gradle.kts`.
4. Update the module diagrams (`diagrams/`) in the same change.
