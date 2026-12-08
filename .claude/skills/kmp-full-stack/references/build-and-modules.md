# Build and Modules (Gradle)

One repository, one Gradle build, three parts joined by one contract: the Kotlin Multiplatform client, the
`howzapp-common` contract, the in-memory fake server, and the Spring Boot services. ## Where things are

- `settings.gradle.kts`: the `modules` map (name → folder); project name = folder name (`:chats-data`,
  `:auth-service-data`). Commented-out or unregistered folders are not in the map.
- `libs.versions.toml`: the one version catalog (client and server entries).
- `build-logic/`: convention plugins, applied by id in each module's `build.gradle.kts`.
- `gradle.properties`: shared flags; `howzapp-backend/` is the old backend, its own build, reference only.

## Decision: shared configuration lives in convention plugins

**Decision.** Repeated setup is in `build-logic/`. Client modules apply `howzapp.kmp-library` (+ `compose`, `koin`,
`mokkery`, `kotlin-serialization`, `room`, `compose-uitest`, `android-app`, `jvm-app`, `ios-app` as needed). Server modules
apply `howzapp.spring-library` (every layer) or `howzapp.spring-app` (the service's `app` module). A module declares only
its namespace or main class and its dependencies.

**Decision.** Server dependencies carry no versions: `howzapp.spring-library` adds the Spring Boot 4.2.0 and Spring Cloud
BOMs. Versions change in `libs.versions.toml` (`spring-boot`, `spring-cloud`) and must stay in step.

## Source layout (folders are not moved)

| Folder | Gradle source set | Folder | Gradle source set |
|---|---|---|---|
| `src` | `commonMain` | `test` | `commonTest` |
| `src@android` | `androidMain` | `test@android` | `androidHostTest` |
| `src@jvm` | `jvmMain` | `test@jvm` | `jvmTest` |
| `src@ios` | `iosMain` | `test@ios` | `iosTest` |

Server modules and the fake server use `src` as the Kotlin folder, `resources` for resources and `test` for tests.

## Module layout

- Client: `howzapp-frontend/features/<feature>/<feature>-{data,db,domain-api,domain-impl,presentation-api,presentation-impl,di}`,
  `core/core-<name>`, `base/`, `infra/`, `root/`, `shared`, `app/androidApp`, `app/desktopApp`, `app/iosApp`.
- Contract and dev backend: `howzapp-common`, `howzapp-fake-server`.
- Server: `howzapp-new-backend/platform/platform-<name>` (shared) and per service
  `howzapp-new-backend/<service>/<service>-service-{domain,controller,data,app}`. Kotlin packages
  `com.<org>.<app>.server.<service>.{domain,controller,data,…}`.

Sample build scripts (client layers and server layers) are in `assets/build-scripts/`.

## Commands

```sh
./gradlew build                                                   # everything
./gradlew compileKotlinJvm compileAndroidMain compileKotlin       # every JVM, Android and server target
./gradlew :<module>:jvmTest                                       # one client module, JVM only (the default check)
./gradlew :<service>-service-<layer>:test                         # one server layer
./gradlew :<module>:jvmTest --tests 'com.<org>.<app>.feature.x.*ViewModelTest'
./gradlew :howzapp-fake-server:run                                # local in-memory backend (only when asked)
./gradlew clean
```

Don't run Docker locally: tests that need infrastructure use in-memory fakes or are left for CI. iOS targets are declared
but not compiled on Linux: use explicit tasks for iOS work.

## Adding a module

1. Create the folder (named by the rules above) with `src/`, and `test/` if needed.
2. Add `build.gradle.kts` with the convention plugins it needs, its namespace or main class, and its dependencies.
3. Register it in the `modules` map of `settings.gradle.kts`.
4. Update the module diagrams in the same change.
