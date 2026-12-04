---
name: spring-boot-kotlin-clean-architecture
description: Coding standards and Clean Architecture rules for Kotlin Spring Boot services (Gradle, Maven, or JetBrains Amper with a Kotlin toolchain; Spring MVC or WebFlux with coroutines). Enforces the dependency rule (controller -> domain <- data, never controller -> data), port/adapter wiring so persistence (JPA, JDBC, MongoDB, R2DBC) and messaging can be swapped, Spring Cloud Stream for Kafka/RabbitMQ, kotlinx.serialization for all JSON (no Jackson), declarative @HttpExchange clients on RestClient/WebClient for service-to-service HTTP (never RestTemplate), the Kotlin Spring Security DSL (HttpSecurity / ServerHttpSecurity), and suspend/Flow bridges via kotlinx-coroutines-reactor. Use this skill whenever the user writes, generates, refactors, reviews, or debugs Kotlin code in a Spring Boot project; creates controllers, use cases/services, repositories, entities, DTOs, security config, message consumers/producers, or tests; edits a build file (build.gradle.kts, pom.xml, or Amper module.yaml) containing spring-boot and kotlin; or asks about architecture, layering, best practices, or code review for a Spring/Kotlin codebase. Apply it even when the user does not mention standards or architecture.
---

# Spring Boot + Kotlin Clean Architecture Standards

Standards for Kotlin Spring Boot 3.x+ services. **MUST** = non-negotiable. **SHOULD** = follow unless justified in a short comment.
Existing project conventions win for pure style (naming, formatter), but the **dependency rule in section 1 is never relaxed**; flag violations instead of copying them.

## 0. Workflow

1. **Detect before writing.** Read the build file (`build.gradle.kts` / `pom.xml`), `application*.yml`, and 2-3 existing classes. Determine:
   - **build tool: Gradle (`build.gradle.kts`), Maven (`pom.xml`), or Amper (`module.yaml` + `./amper`)**, Kotlin version, JVM toolchain, Spring Boot version
   - **stack: Spring MVC (blocking) or WebFlux (reactive + coroutines)**; never mix in one service
   - persistence in use (JPA / JDBC / Mongo / R2DBC) and messaging in use (Spring Cloud Stream binder)
   - JSON library: the standard here is **kotlinx.serialization**; if Jackson is present, flag it and follow `references/serialization-kotlinx.md` for new code
   - current layer layout (single module with packages, or multi-module)
2. Place every new class in the correct layer (section 1) and keep dependencies pointing inward.
3. Load the reference file(s) that match the task:

| Task | Read |
|---|---|
| New project, build file, toolchain, plugins, lint | `references/build-setup.md` |
| Repository/port adapters, entities, mapping, swapping a datastore | `references/persistence-adapters.md` |
| Kafka/RabbitMQ producers or consumers | `references/messaging-spring-cloud-stream.md` |
| Calling other microservices / external HTTP APIs | `references/http-clients-declarative.md` |
| JSON, DTO serializers, error bodies, removing Jackson | `references/serialization-kotlinx.md` |
| Security config, JWT, filters, method security | `references/security-kotlin-dsl.md` |
| WebFlux, `suspend`, `Flow`, Reactor bridging, blocking interop | `references/webflux-coroutines.md` |
| Writing or reviewing tests | `references/testing.md` |

4. After coding, run the verification in section 10 and report results honestly.
5. Do not add dependencies silently; say what and why. Edit build files in the project's own tool format (never add Gradle/Maven files to an Amper project, or migrate build tools, unless asked).

---

## 1. Architecture and the dependency rule

```
   controller  ───────►  domain  ◄───────  data
 (inbound adapters)    (the core)     (outbound adapters)
 REST, consumers,      models, ports,  JPA/JDBC/Mongo/R2DBC,
 security, DTOs        use cases       Stream publishers, HTTP clients
```

- **controller → domain**: allowed. **data → domain**: allowed.
- **controller → data**: **FORBIDDEN**. **domain → controller / data**: **FORBIDDEN**.
- `controller` and `data` never reference each other; the `app`/`config` layer (composition root) is the only place that sees all three.

| Layer | Contains | May import | MUST NOT import |
|---|---|---|---|
| `domain` | models, value objects, domain errors, **ports** (interfaces), use-case services | Kotlin stdlib, `kotlinx-coroutines-core`, SLF4J, optionally `@Service`/`@Transactional` | `jakarta.persistence`, `org.springframework.web`, `org.springframework.data`, `org.springframework.cloud.stream`, `org.springframework.security`, Jackson, Reactor types, anything from `controller`/`data` |
| `controller` | REST controllers, message consumers, request/response DTOs, mappers to/from domain, exception handler, security config | `domain` + web/messaging/security frameworks | `data` and anything inside it (entities, Spring Data repos, adapters) |
| `data` | port implementations, JPA entities / Mongo documents / rows, Spring Data interfaces, Stream publishers, outbound HTTP clients, mappers to/from domain | `domain` + persistence/messaging frameworks | `controller` |
| `app` / `config` | `@SpringBootApplication`, `@Configuration`, bean wiring, properties | everything | business logic |

**Ports:** a port is an interface **owned by the domain**, in domain language, e.g. `OrderRepository`, `OrderEventPublisher`, `PaymentGateway`, `Clock`.
Use cases depend on ports only, never on `JpaRepository`, `MongoRepository`, `JdbcTemplate`, `StreamBridge`, `RestClient`, etc.
Replacing JPA with Mongo (or Kafka with RabbitMQ) must mean writing a new adapter in `data` and changing wiring, **with zero changes in `domain` or `controller`**.

**Enforce it:** include the ArchUnit test in section 9 in every project. Prefer multi-module (`domain`, `controller`, `data`, `app`) for strict compile-time enforcement when the project can afford it.

## 2. Layout

Single module (default):

```
com.acme.orders
├── OrdersApplication.kt                 # app
├── config/                              # wiring, properties
├── domain/
│   ├── order/
│   │   ├── Order.kt, OrderId.kt, OrderStatus.kt      # model
│   │   ├── OrderRepository.kt                         # port (out)
│   │   ├── OrderEventPublisher.kt                     # port (out)
│   │   ├── PlaceOrderUseCase.kt                       # use case interface (in), optional
│   │   ├── OrderService.kt                            # use case implementation
│   │   └── OrderErrors.kt                             # sealed DomainException subtypes
│   └── common/                                        # PageQuery, PageResult, Actor, DomainException
├── controller/
│   ├── rest/order/  OrderController.kt, OrderRequests.kt, OrderResponses.kt, OrderMapper.kt
│   ├── messaging/   PaymentEventsConsumers.kt, messages/
│   ├── security/    SecurityConfig.kt
│   └── error/       GlobalExceptionHandler.kt
└── data/
    ├── jpa/order/   OrderEntity.kt, SpringDataOrderRepository.kt, JpaOrderRepository.kt, OrderEntityMapper.kt
    ├── messaging/   StreamOrderEventPublisher.kt
    └── http/        payments/ PaymentApi.kt (@HttpExchange, internal), PaymentGatewayClient.kt (port adapter), HttpClientsConfig.kt
```

Multi-module (Gradle, Maven, or Amper modules): `domain` (no Spring Web/Data deps), `controller`, `data-jpa` (or `data-mongo`), `app`. `controller` and `data-*` depend only on `domain`; `app` depends on all.

## 3. Domain layer

- **Models are immutable** Kotlin `data class`es / `value class`es / `sealed interface`s. Enforce invariants in `init { require(...) }`. Wrap identifiers and money in value types: `@JvmInline value class OrderId(val value: UUID)`.
- **No framework annotations on models** (no `@Entity`, `@Document`, `@JsonProperty`, `@field:NotBlank`). Persistence and web shapes live in other layers.
- **Use cases** are plain classes taking ports in the constructor. Method per intent (`place`, `cancel`), named for business meaning. Services stay under ~300 lines / ~7 dependencies; split otherwise.
- `@Service` and `@Transactional` on use-case classes are the **only** Spring annotations allowed in `domain` (pragmatic exception). If the project prefers purity, register use cases as `@Bean`s in `config/`.
- **Pagination/sorting** use domain types (`PageQuery`, `PageResult<T>`), never Spring Data `Pageable`/`Page`.
- **Absence** is modeled by nullable return (`Order?`) on ports; the use case throws a domain error (`OrderNotFound`). No `Optional`.
- **Errors**: one `sealed class DomainException(message: String) : RuntimeException(message)` with subtypes (`NotFound`, `Conflict`, `Forbidden`, `RuleViolation`). No HTTP concepts in them.
- **Authorization data**: pass a domain `Actor(id, roles)` into use cases that need ownership checks. The controller builds it from the security principal; domain never touches Spring Security.
- **Time and randomness** come through ports (`Clock`, `IdGenerator`) so tests are deterministic.

```kotlin
// domain/order/OrderRepository.kt  (port)
interface OrderRepository {
    fun findById(id: OrderId): Order?
    fun findByCustomer(customerId: CustomerId, query: PageQuery): PageResult<Order>
    fun save(order: Order): Order
}

// domain/order/OrderService.kt  (use case, depends on ports only)
@Service
class OrderService(
    private val orders: OrderRepository,
    private val events: OrderEventPublisher,
    private val clock: Clock,
) : PlaceOrderUseCase {

    @Transactional
    override fun place(command: PlaceOrderCommand): Order {
        val order = Order.place(command.customerId, command.lines, clock.instant())
        return orders.save(order).also { events.publish(OrderPlaced.from(it)) }
    }

    @Transactional(readOnly = true)
    fun get(id: OrderId): Order = orders.findById(id) ?: throw OrderNotFound(id)
}
```

On WebFlux, ports and use cases are `suspend` / return `Flow<T>`. See `references/webflux-coroutines.md`.

## 4. Controller layer (inbound adapters)

- Controllers are thin: validate, map DTO → domain command, call **one** use case, map domain → response DTO. No business rules, no `@Transactional`, no repository or entity access.
- **Own DTOs only**; never expose domain models or entities directly. Request and response are separate types. DTOs are `@Serializable data class`es (**kotlinx.serialization, not Jackson**) with Bean Validation on the property via use-site targets:

```kotlin
@file:UseSerializers(UuidSerializer::class, InstantSerializer::class, BigDecimalSerializer::class)

@Serializable
data class CreateOrderRequest(
    @field:NotNull val customerId: UUID? = null,
    @field:NotEmpty @field:Size(max = 100) val lines: List<@Valid OrderLineRequest>? = null,
    @field:Size(max = 500) val note: String? = null,
)
```
  kotlinx treats properties without defaults as required, so declare required request fields as nullable with `= null` plus `@field:NotNull`: a missing field then yields a clean 400 from validation instead of a decode failure. Map to non-null domain commands after validation. `UUID`, `Instant`, `BigDecimal` need custom serializers; `domain` models are never `@Serializable`. Details: `references/serialization-kotlinx.md`.
- Map in extension functions or a small mapper in the same package (`fun CreateOrderRequest.toCommand()`, `fun Order.toResponse()`).
- Use `@Validated` on controllers using `@PathVariable`/`@RequestParam` constraints.
- **Resources are plural nouns**, version in path (`/api/v1/orders`). Verbs: GET read, POST create (201 + `Location`), PUT replace, PATCH partial, DELETE (204).
- **Status codes**: 200/201/204; 400 validation; 401; 403; 404; 409 conflict/optimistic lock/duplicate; 422 rule violation; 500 unexpected.
- **Every collection endpoint is paginated** (`page`, `size` capped, `sort` whitelist) and returns a project-owned page DTO, not Spring's `Page`.
- Dates are `Instant`/`OffsetDateTime` in ISO-8601 UTC; money is `BigDecimal` + currency code. Never `Double`, never `java.util.Date`.
- **One `@RestControllerAdvice`** maps `DomainException` subtypes, validation errors, and `SerializationException`/`HttpMessageNotReadableException` to an RFC 9457-shaped error with a stable `code` and trace id. With kotlinx as the only JSON library, return a project-owned `@Serializable ApiProblem` as `application/problem+json` (Spring's Java `ProblemDetail` has no kotlinx serializer; see the serialization reference). Never leak stack traces, SQL, or class names. Log an error once (or rethrow), never both.

```kotlin
@RestController
@RequestMapping("/api/v1/orders")
@Validated
class OrderController(private val orders: OrderService) {

    @PostMapping
    fun create(@Valid @RequestBody request: CreateOrderRequest, actor: Actor): ResponseEntity<OrderResponse> {
        val created = orders.place(request.toCommand(actor)).toResponse()
        val location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(created.id)
        return ResponseEntity.created(location).body(created)
    }

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): OrderResponse = orders.get(OrderId(id)).toResponse()
}
```
(`Actor` is resolved by a `HandlerMethodArgumentResolver` registered in the controller layer.)

**Inbound messaging** consumers are also controller-layer adapters: they map a message DTO to a command and call a use case (see messaging reference).

## 5. Data layer (outbound adapters)

- Every port has an adapter class in `data` implementing the domain interface. Spring Data interfaces are **internal to `data`** (`internal`/package-private) and wrapped by the adapter.
- **Persistence models are separate from domain models**: `OrderEntity` (JPA), `OrderDocument` (Mongo), `OrderRow` (R2DBC/JDBC). Map in both directions inside `data`. No domain annotations leak out, no entity leaks in.
- Adapters translate infrastructure exceptions to domain concepts (e.g. unique violation → `Conflict`, `OptimisticLockingFailureException` → `Conflict`).
- Run one **port contract test** against every adapter so replacements are provably equivalent (see testing reference).
- Details for JPA/JDBC/Mongo/R2DBC, N+1, migrations, Kotlin entity rules: `references/persistence-adapters.md`.

## 6. Kotlin language standards

- Official Kotlin coding conventions; **ktlint** (+ **detekt** where present). Match the project formatter.
- `val` over `var`; immutable collections in signatures (`List`, `Map`); `data class` for value-like types; `sealed` hierarchies + exhaustive `when` (no `else` on sealed types).
- **Null safety**: no `!!` in production code; use `?:`, `requireNotNull`, `checkNotNull`, `?.let`. Compile with `-Xjsr305=strict` so Spring annotations are null-safe.
- Prefer named arguments and default parameters over overload chains and builders. Prefer extension functions for mapping.
- Expression bodies for single-expression functions; keep functions small (~30 lines) with 4 or fewer parameters.
- Don't use `lateinit` outside entities/test fixtures. No platform types leaking from Java APIs; declare nullability explicitly.
- Scope functions sparingly (`let`/`also`/`apply`), never nested more than one level.
- Constants in `companion object`/top-level `const val`; no magic numbers or strings; enums/sealed types over boolean flags.
- Comments explain **why**. No commented-out code, no unused code, no `TODO` without ticket.
- Required Kotlin/Spring plumbing: `kotlin-reflect`, kotlinx.serialization (compiler plugin + `spring-boot-starter-kotlinx-serialization-json` on Boot 4; **no Jackson / `jackson-module-kotlin`**), compiler plugins `spring` (all-open) and `jpa` (no-arg) when JPA is used (in Amper: `settings.springBoot: enabled` plus the all-open/no-arg settings for entities). See build reference.
- Logging via a top-level `private val log = LoggerFactory.getLogger(Foo::class.java)` or `KotlinLogging` if the project uses it. Never `println`.

## 7. Spring configuration and DI

- **Constructor injection only** (primary constructor `private val`). No `@Autowired` fields, no `lateinit` injection, no `getBean()`.
- Group settings in `@ConfigurationProperties` **data classes** with `@Validated`; register with `@ConfigurationPropertiesScan`. No scattered `@Value`.

```kotlin
@ConfigurationProperties(prefix = "payment")
@Validated
data class PaymentProperties(
    @field:NotBlank val baseUrl: String,
    val timeout: Duration = Duration.ofSeconds(3),
    @field:Min(0) @field:Max(5) val maxRetries: Int = 2,
)
```
- Secrets only from environment/secret manager; never in git. Profiles via `application-{profile}.yml`; no profile-name branching in code.
- Adapter selection (e.g. JPA vs Mongo) is done in `config`/by module on the classpath, or via `@ConditionalOnProperty`, never with `if` in business code.
- **Service-to-service and external HTTP calls use declarative `@HttpExchange` interfaces** backed by `RestClient` (MVC) or `WebClient` (WebFlux; `suspend`/`Flow` methods), registered with `@ImportHttpServices` on Boot 4 (manual `HttpServiceProxyFactory` on Boot 3.x). **Never use `RestTemplate`** (or `TestRestTemplate`, `RestTemplateBuilder`), Feign for new code, or imperative `restClient.get().uri(...)` chains. The interface lives in `data`, is wrapped by a port adapter that maps DTOs and translates errors, and **connect/read timeouts are set for every client**. See `references/http-clients-declarative.md`.
- Add resilience (Resilience4j retry/circuit breaker) around remote calls in `data` adapters; retries only for idempotent operations.

## 8. Cross-cutting rules

- **Transactions**: boundaries on use-case methods (default `readOnly = true` for query services). No self-invocation of `@Transactional`/`@Async`/`@Cacheable`. No remote I/O inside a DB transaction where avoidable; publish events after commit or use the transactional outbox.
- **Messaging**: Kafka/RabbitMQ only through **Spring Cloud Stream** (functional bindings). No direct `KafkaTemplate`/`@KafkaListener`/`RabbitTemplate`/`@RabbitListener`.
- **Security**: Kotlin DSL (`http { ... }`) with default-deny; lives outside domain and data.
- **Observability**: Actuator with only needed endpoints, readiness/liveness probes, Micrometer metrics/tracing, structured logs in prod, graceful shutdown. Never log secrets, tokens, or PII.
- **Database**: schema only through Flyway/Liquibase; `spring.jpa.open-in-view=false`; `ddl-auto` is `validate`/`none` outside local dev.
- **Concurrency**: Java 21+ MVC apps may enable virtual threads; coroutine apps follow structured concurrency (no `GlobalScope`, no `runBlocking` in request paths).

## 9. Enforcing the architecture (ArchUnit)

Add to every project (adjust the base package):

```kotlin
@AnalyzeClasses(packages = ["com.acme.orders"], importOptions = [ImportOption.DoNotIncludeTests::class])
class ArchitectureTest {

    @ArchTest @JvmField
    val domainIsIndependent: ArchRule = noClasses().that().resideInAPackage("..domain..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "..controller..", "..data..", "jakarta.persistence..", "org.springframework.web..",
            "org.springframework.data..", "org.springframework.cloud.stream..",
            "org.springframework.security..", "org.springframework.kafka..", "org.springframework.amqp..",
            "reactor..", "com.fasterxml.jackson..", "tools.jackson..",
        )

    @ArchTest @JvmField
    val controllerDoesNotUseData: ArchRule = noClasses().that().resideInAPackage("..controller..")
        .should().dependOnClassesThat().resideInAPackage("..data..")

    @ArchTest @JvmField
    val dataDoesNotUseController: ArchRule = noClasses().that().resideInAPackage("..data..")
        .should().dependOnClassesThat().resideInAPackage("..controller..")

    @ArchTest @JvmField
    val noJackson: ArchRule = noClasses().should()
        .dependOnClassesThat().resideInAnyPackage("com.fasterxml.jackson..", "tools.jackson..")

    @ArchTest @JvmField
    val noRestTemplate: ArchRule = noClasses().should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.web.client.RestTemplate")
        .orShould().dependOnClassesThat().haveFullyQualifiedName("org.springframework.boot.web.client.RestTemplateBuilder")
        .orShould().dependOnClassesThat().haveFullyQualifiedName("org.springframework.boot.test.web.client.TestRestTemplate")

    @ArchTest @JvmField
    val httpClientsStayInData: ArchRule = noClasses().that().resideOutsideOfPackages("..data..", "..config..")
        .should().dependOnClassesThat().areAnnotatedWith(HttpExchange::class.java)

    @ArchTest @JvmField
    val noFieldInjection: ArchRule = noFields().should().beAnnotatedWith(Autowired::class.java)
}
```

## 10. Verification before finishing

Run what the project supports (`./gradlew clean build`, `./mvnw -q clean verify`, or `./amper build` + `./amper test`) and report results truthfully; if you could not run them, say so.

- [ ] Compiles; tests pass; new behavior has tests; ArchUnit/Konsist test passes
- [ ] No `controller → data` or `domain → framework` imports; use cases depend on ports only
- [ ] Entities/documents/DTOs never cross layer boundaries; mappers exist in the right layer
- [ ] Validation on every new request DTO; errors return the project's RFC 9457-shaped `ApiProblem`; malformed JSON maps to 400
- [ ] JSON is kotlinx.serialization only: DTOs `@Serializable`, serializers for `UUID`/`Instant`/`BigDecimal`, no Jackson imports, domain models not `@Serializable`
- [ ] Collections paginated; no N+1; schema change shipped as a new migration
- [ ] Messaging via Spring Cloud Stream; security via Kotlin DSL; WebFlux code is non-blocking
- [ ] Outbound HTTP uses `@HttpExchange` interfaces (RestClient/WebClient) in `data`, wrapped by a port adapter, with timeouts; no `RestTemplate` anywhere
- [ ] No secrets, no PII in logs, no hardcoded config, no `!!`, no `runBlocking` in handlers
- [ ] ktlint/detekt (if configured) passes

## 11. Anti-patterns

| Anti-pattern | Do this instead |
|---|---|
| Controller injects `JpaRepository` or an adapter | Controller calls a use case; use case calls a port |
| Domain class annotated `@Entity`/`@Document` | Separate entity in `data`, map both ways |
| Use case imports `Pageable`, `StreamBridge`, `RestClient` | Domain ports with domain types |
| Returning/accepting entities in the API | Request/response DTOs |
| `@Autowired lateinit var` | Primary-constructor injection |
| `data class` JPA entity with lazy relations | Plain `class` with kotlin-jpa/all-open |
| `!!`, `runBlocking`, `GlobalScope` | Null-safe operators, `suspend`, structured concurrency |
| `KafkaTemplate`/`@KafkaListener` directly | Spring Cloud Stream bindings + domain port |
| Java-style `http.authorizeHttpRequests(...).and()` chains | Kotlin DSL `http { ... }` |
| Blocking JDBC call on a WebFlux event loop | R2DBC/reactive driver, or `withContext(Dispatchers.IO)` at the adapter |
| `ddl-auto=update` in prod | Flyway/Liquibase |
| H2 for tests of a Postgres/Mongo app | Testcontainers |
| Catch-all `catch (e: Exception)` that swallows | Typed domain errors + advice; always rethrow `CancellationException` |
| `RestTemplate` / `TestRestTemplate` / `RestTemplateBuilder` | Declarative `@HttpExchange` interface on `RestClient`/`WebClient` |
| Imperative `restClient.get().uri(...)` chains or Feign in new code | One `@HttpExchange` method per remote operation |
| Injecting an `@HttpExchange` client into a use case or controller | Domain port + adapter in `data` |
| Jackson annotations / `ObjectMapper` / `jackson-module-kotlin` | `@Serializable` DTOs + the auto-configured `Json` bean |
| `@Serializable` on domain models | Serialize DTOs in `controller`/`data`; map to domain |
| Returning Java `ProblemDetail` with kotlinx only | Project-owned `@Serializable ApiProblem` as `application/problem+json` |
| Relying on Spring Cloud Stream's built-in JSON conversion | `ByteArray` payloads encoded/decoded with `Json` in the adapter |

## 12. Code review output format

```
## Summary
<1-3 sentences: overall quality and the biggest architectural risk>

## MUST FIX
- [§1] OrderController.kt:18 imports data.jpa.SpringDataOrderRepository; call OrderService instead.

## SHOULD FIX
- [§6] ...

## NIT
- ...

## Positives
- ...
```
Cite file, line, rule number, and a concrete fix (a small corrected snippet beats a long explanation).
