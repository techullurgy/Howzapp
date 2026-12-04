# Build Setup: Kotlin + Spring Boot (Gradle / Maven / Amper, JVM toolchain)

Detect the build tool first (`build.gradle(.kts)` = Gradle, `pom.xml` = Maven, `module.yaml` + `./amper` = Amper) and edit the build files **in that tool's own format**. Never introduce a second build system or migrate between tools unless asked. Use the versions the project already pins. Never downgrade. Let the Spring Boot BOM manage Boot-managed versions; keep **all** Kotlin artifacts on one Kotlin version.

## Contents
1. Gradle (Kotlin DSL)
2. Maven
3. Amper (`module.yaml`)
4. Required dependencies
5. Lint / format
6. Multi-module layout
7. Notes

## 1. Gradle (Kotlin DSL)

```kotlin
plugins {
    kotlin("jvm")                       // version from project/version catalog
    kotlin("plugin.spring")             // opens @Component/@Transactional/@Configuration classes
    kotlin("plugin.jpa")                // no-arg constructors for @Entity (only if JPA is used)
    kotlin("plugin.serialization")      // kotlinx.serialization compiler plugin (JSON; replaces Jackson)
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

kotlin {
    jvmToolchain(21)                    // Kotlin toolchain; also drives Java compile/test
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")   // null-safety for Spring annotations
        // Kotlin 2.2+: consider "-Xannotation-default-target=param-property" for validation annotations
        allWarningsAsErrors.set(providers.gradleProperty("warningsAsErrors").map(String::toBoolean).orElse(false))
    }
}

// Only for JPA: lazy-loading proxies need open classes (plugin.jpa does not open them)
allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.withType<Test> { useJUnitPlatform() }
```

Use `gradle/libs.versions.toml` (version catalog) if the project has one. Commit the Gradle wrapper and use `./gradlew` everywhere.

## 2. Maven

```xml
<properties>
    <java.version>21</java.version>
    <kotlin.version><!-- project's Kotlin version --></kotlin.version>
</properties>

<build>
    <sourceDirectory>${project.basedir}/src/main/kotlin</sourceDirectory>
    <testSourceDirectory>${project.basedir}/src/test/kotlin</testSourceDirectory>
    <plugins>
        <plugin>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-maven-plugin</artifactId>
            <configuration>
                <args><arg>-Xjsr305=strict</arg></args>
                <compilerPlugins>
                    <plugin>spring</plugin>
                    <plugin>jpa</plugin>        <!-- only with JPA -->
                    <plugin>kotlinx-serialization</plugin>
                </compilerPlugins>
                <jvmTarget>${java.version}</jvmTarget>
            </configuration>
            <dependencies>
                <dependency>
                    <groupId>org.jetbrains.kotlin</groupId>
                    <artifactId>kotlin-maven-allopen</artifactId>
                    <version>${kotlin.version}</version>
                </dependency>
                <dependency>
                    <groupId>org.jetbrains.kotlin</groupId>
                    <artifactId>kotlin-maven-noarg</artifactId>   <!-- only with JPA -->
                    <version>${kotlin.version}</version>
                </dependency>
                <dependency>
                    <groupId>org.jetbrains.kotlin</groupId>
                    <artifactId>kotlin-maven-serialization</artifactId>
                    <version>${kotlin.version}</version>
                </dependency>
            </dependencies>
        </plugin>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
    </plugins>
</build>
```

Maven has no `jvmToolchain`; to pin the JDK use `maven-toolchains-plugin` (plus `<jvmTarget>` above) and keep the required JDK documented in the README/CI. Commit and use `./mvnw`.

## 3. Amper (JetBrains, `module.yaml`)

Confidence note: the Spring Boot support described here was checked against Amper docs and release notes up to 0.10 (`springBoot: enabled` arrived in 0.7). This project may use a newer release (e.g. 0.14.1), so confirm rarely used keys (all-open/no-arg presets, version overrides) against the docs for the installed version (`./kotlin --version`, amper.org) before relying on them.

Basics:
- Commit the `./kotlin` wrapper; use it everywhere (`./kotlin build`, `./kotlin test`, `./kotlin run`, `./kotlin package` for the executable jar, `./kotlin update`).
- A multi-module project has a root `project.yaml` listing modules; every module is a directory with a `module.yaml`.
- Amper-native layout is `src/`, `test/`, `resources/`, `testResources/` (not `src/main/kotlin`). Keep whatever layout the project already uses.
- If the project uses Amper through Gradle (`settings.gradle.kts` + `module.yaml`), run it with `./gradlew` and follow Gradle conventions for tasks and plugins.

Application module:

```yaml
product: jvm/app

settings:
  springBoot: enabled            # Spring BOM, version catalog, Spring all-open + no-arg plugins, executable jar via `amper package`
  # jvm:
  #   jdk:
  #     version: 21                # toolchain: Amper provisions a matching JDK
  kotlin:
    freeCompilerArgs:
      - -Xjsr305=strict          # add unless the Spring setting already applies it
    serialization: json          # kotlinx.serialization plugin + json (confirm the key for your Amper version)
    # JPA only: entities need open/no-arg classes. Enable the all-open and no-arg compiler plugins for
    # jakarta.persistence.Entity / MappedSuperclass / Embeddable (the jpa no-arg preset exists; confirm key names for your version).

dependencies:
  - ../domain
  - ../controller
  - ../data-jpa
  - org.springframework.boot:spring-boot-starter-actuator      # versions omitted: managed by the Spring BOM
  - org.jetbrains.kotlin:kotlin-reflect
  - org.springframework.boot:spring-boot-starter-kotlinx-serialization-json   # Boot 4; Boot 3.x: org.jetbrains.kotlinx:kotlinx-serialization-json

test-dependencies:
  - org.springframework.boot:spring-boot-starter-test
  - org.springframework.boot:spring-boot-starter-kotlinx-serialization-json-test
  - io.mockk:mockk:<version>
  - com.tngtech.archunit:archunit-junit5:<version>
```

Library modules (`domain`, `controller`, `data-*`):

```yaml
# domain/module.yaml
product: jvm/lib
settings:
  jvm:
    jdk:
      version: 21
dependencies:
  - org.jetbrains.kotlinx:kotlinx-coroutines-core:<version>
  # add spring-context only if @Service/@Transactional are allowed in domain
```

```yaml
# data-jpa/module.yaml
product: jvm/lib
settings:
  springBoot: enabled
dependencies:
  - ../domain                    # the ONLY project module data may depend on
  - org.springframework.boot:spring-boot-starter-data-jpa
```

```yaml
# project.yaml
modules:
  - ./domain
  - ./controller
  - ./data-jpa
  - ./app
```

Rules for Amper builds:
- Module dependencies are relative paths (`../domain`) and must be listed in `project.yaml`. `controller` and `data-*` depend only on `domain`; `app` depends on all of them. A `controller -> ../data-jpa` entry is an architecture violation.
- Dependencies are not re-exported by default, so each module declares what it uses.
- Dependencies without versions rely on the Spring BOM, which only applies in modules with `springBoot: enabled`. Elsewhere give an explicit version.
- Defaults move with Amper releases (0.10 defaults to Kotlin 2.3.20 and Spring Boot 4.0.5). On Spring Boot 4, check for moved test annotations/packages; pin versions explicitly if the project must stay on Boot 3.x. JSON uses kotlinx.serialization (see `serialization-kotlinx.md`), so no Jackson artifacts are needed.
- No built-in `bootBuildImage` equivalent that I could confirm: build container images with a Dockerfile/buildpacks around `./amper package`.
- Linting: ktlint/detekt are not first-class Amper features. Run the ktlint/detekt CLI in CI, or use Amper's Maven-plugin compatibility (`mavenPlugins` in `module.yaml`) if the project already does.

## 4. Required dependencies

Always:
- `org.jetbrains.kotlin:kotlin-reflect`
- `org.jetbrains.kotlin:kotlin-stdlib` (implicit with the Kotlin plugin)
- **JSON: kotlinx.serialization, not Jackson.** Boot 4: `spring-boot-starter-kotlinx-serialization-json`; Boot 3.x: `org.jetbrains.kotlinx:kotlinx-serialization-json`; plus the compiler plugin (section above). Ensure the web starter does not drag Jackson in (see `serialization-kotlinx.md` §3).
- `spring-boot-starter-validation`, `spring-boot-starter-actuator`

In Amper, use the same Maven coordinates under `dependencies:` / `test-dependencies:`.

Stack-specific:
| Need | Dependency |
|---|---|
| MVC | `spring-boot-starter-web` |
| WebFlux | `spring-boot-starter-webflux` + `org.jetbrains.kotlinx:kotlinx-coroutines-reactor` (+ `kotlinx-coroutines-core`) |
| Security | `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` |
| JPA | `spring-boot-starter-data-jpa` + driver + Flyway |
| Mongo | `spring-boot-starter-data-mongodb` (or `-reactive`) |
| R2DBC | `spring-boot-starter-data-r2dbc` + driver |
| Outbound HTTP (declarative `@HttpExchange`) | MVC: `RestClient` (Boot 4 modular starter `spring-boot-starter-restclient`; included with `spring-boot-starter-web` on Boot 3.x). WebFlux: `WebClient` (`spring-boot-starter-webclient` on Boot 4; included with `-webflux` on Boot 3.x). **No `RestTemplate`.** Confirm starter names for your Boot version. |
| Messaging | `spring-cloud-stream` + **one binder**: `spring-cloud-stream-binder-kafka` (or `-kafka-streams`) / `spring-cloud-stream-binder-rabbit`; import `spring-cloud-dependencies` BOM |
| Logging in coroutines | `kotlinx-coroutines-slf4j` (MDC propagation) |

Test:
- `spring-boot-starter-test` (consider excluding Mockito if the project uses MockK only)
- `spring-boot-starter-kotlinx-serialization-json-test` (Boot 4) so web slice tests wire the kotlinx converters
- `io.mockk:mockk`, `com.ninja-squad:springmockk`
- `org.jetbrains.kotlinx:kotlinx-coroutines-test`
- `org.testcontainers:*`, `spring-boot-testcontainers`
- `com.tngtech.archunit:archunit-junit5` (or Konsist)
- `spring-cloud-stream` test-jar (`TestChannelBinderConfiguration`) when testing bindings

## 5. Lint / format

- **ktlint** (via Spotless or `jlleitschuh/ktlint-gradle`) and **detekt** if the project has them; add `.editorconfig` with `max_line_length = 120`, `indent_size = 4`.
- CI order: format check, compile, unit tests, integration tests (Testcontainers), dependency vulnerability scan.

## 6. Multi-module layout (optional, strongest enforcement)

```
settings.gradle.kts:  include("domain", "controller", "data-jpa", "app")

domain/       kotlin("jvm") only + kotlinx-coroutines-core (+ spring-context only if @Service/@Transactional are allowed)
controller/   implementation(project(":domain")) + web/security/stream
data-jpa/     implementation(project(":domain")) + data-jpa/flyway
app/          implementation(project(":domain"), project(":controller"), project(":data-jpa")); Boot plugin lives here
```

Swapping persistence = replace `:data-jpa` with `:data-mongo` in `app` (in Amper: replace `../data-jpa` with `../data-mongo` in `app/module.yaml` and `project.yaml`). The `domain` module must not have Spring Web/Data/Cloud on its classpath, which makes violations compile errors.

## 7. Notes

- Apply `kotlin-spring` only to code that needs proxying; do not rely on it for entities (use `allOpen` above).
- Keep `src/main/kotlin` and `src/test/kotlin` (Gradle/Maven layout; Amper-native projects use `src/` and `test/`); mixed Java/Kotlin is allowed but new code is Kotlin.
- `@ConfigurationProperties` data classes bind through the constructor automatically; add `@ConfigurationPropertiesScan` on the application class.
- Containers: layered jars or `bootBuildImage`/`spring-boot:build-image`, non-root user, `-XX:MaxRAMPercentage` instead of fixed `-Xmx`.
