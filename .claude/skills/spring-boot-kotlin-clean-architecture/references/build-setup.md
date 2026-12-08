# Build Setup: Kotlin + Spring Boot (Gradle / Maven, JVM toolchain)

Detect the build tool first (`build.gradle(.kts)` = Gradle, `pom.xml` = Maven) and edit the build files **in that tool's own format**. Never introduce a second build system or migrate between tools unless asked. Use the versions the project already pins. Never downgrade. Let the Spring Boot BOM manage Boot-managed versions; keep **all** Kotlin artifacts on one Kotlin version.

## Contents
1. Gradle (Kotlin DSL)
2. Maven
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


## 4. Required dependencies

Always:
- `org.jetbrains.kotlin:kotlin-reflect`
- `org.jetbrains.kotlin:kotlin-stdlib` (implicit with the Kotlin plugin)
- **JSON: kotlinx.serialization, not Jackson.** Boot 4: `spring-boot-starter-kotlinx-serialization-json`; Boot 3.x: `org.jetbrains.kotlinx:kotlinx-serialization-json`; plus the compiler plugin (section above). Ensure the web starter does not drag Jackson in (see `serialization-kotlinx.md` §3).
- `spring-boot-starter-validation`, `spring-boot-starter-actuator`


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

Swapping persistence = replace `:data-jpa` with `:data-mongo` in `app` The `domain` module must not have Spring Web/Data/Cloud on its classpath, which makes violations compile errors.

## 7. Notes

- Apply `kotlin-spring` only to code that needs proxying; do not rely on it for entities (use `allOpen` above).
- Keep `src/main/kotlin` and `src/test/kotlin` (Gradle/Maven layout); mixed Java/Kotlin is allowed but new code is Kotlin.
- `@ConfigurationProperties` data classes bind through the constructor automatically; add `@ConfigurationPropertiesScan` on the application class.
- Containers: layered jars or `bootBuildImage`/`spring-boot:build-image`, non-root user, `-XX:MaxRAMPercentage` instead of fixed `-Xmx`.
