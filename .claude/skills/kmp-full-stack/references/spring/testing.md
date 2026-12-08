# Testing (Kotlin + Spring Boot + Clean Architecture)

Clean Architecture makes the **domain testable without Spring, a database, or a broker**. Keep most tests there, then test each adapter and the wiring in narrower slices.

## Contents
1. Test pyramid by layer
2. Tooling
3. Domain tests (fakes, no Spring)
4. Port contract tests (run against every adapter)
5. Controller slice tests
6. Data slice / integration tests
7. Messaging tests
8. Architecture tests
9. Rules

## 1. Pyramid by layer

| Layer | Test type | Tools | Spring context? |
|---|---|---|---|
| `domain` | unit | JUnit 5, MockK or hand-written fakes, AssertJ/Kotest assertions | No |
| `controller` (REST) | web slice | `@WebMvcTest` + MockMvc, or `@WebFluxTest` + `WebTestClient`, `@MockkBean` | Slice |
| `controller` (messaging) | function unit + binder test | plain call of the function bean, `TestChannelBinderConfiguration` | Minimal |
| `data` | contract + data slice | `@DataJpaTest` / `@DataMongoTest` / `@DataR2dbcTest` + Testcontainers | Slice |
| whole app | integration | `@SpringBootTest` + Testcontainers, few and critical | Full |
| architecture | rules | ArchUnit / Konsist | No |

Naming: unit `FooTest`, integration `FooIT`. Test names are behavior sentences in backticks: ``fun `place order fails when stock is missing`()``.

## 2. Tooling

- JUnit 5, **MockK** (`io.mockk:mockk`) and **springmockk** (`@MockkBean`, `@SpykBean`) instead of Mockito in Kotlin; AssertJ or Kotest assertions (one style per project).
- `kotlinx-coroutines-test` (`runTest`) for suspend code; `coEvery`/`coVerify` for suspend mocks.
- Testcontainers with `@ServiceConnection` (Boot 3.1+); Awaitility instead of `Thread.sleep`.
- Kotlin classes are final: ensure the `kotlin-spring` plugin is on so `@SpringBootTest`/`@Configuration` classes are open; MockK can mock final classes.

## 3. Domain tests (no Spring)

Prefer **in-memory fakes** of ports over mocks for repositories: they test behavior, survive refactors, and double as the reference implementation of the contract.

```kotlin
class InMemoryOrderRepository : OrderRepository {
    private val store = ConcurrentHashMap<OrderId, Order>()
    override fun findById(id: OrderId) = store[id]
    override fun save(order: Order) = order.also { store[it.id] = it }
    override fun findByCustomer(customerId: CustomerId, query: PageQuery): PageResult<Order> {
        val all = store.values.filter { it.customerId == customerId }.sortedBy { it.createdAt }
        return PageResult(all.drop(query.page * query.size).take(query.size), query.page, query.size, all.size.toLong())
    }
}

class RecordingOrderEventPublisher : OrderEventPublisher {
    val published = mutableListOf<OrderPlaced>()
    override fun publish(event: OrderPlaced) { published += event }
}

class OrderServiceTest {
    private val orders = InMemoryOrderRepository()
    private val events = RecordingOrderEventPublisher()
    private val clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)
    private val service = OrderService(orders, events, clock)

    @Test
    fun `place stores the order and publishes OrderPlaced`() {
        val order = service.place(aPlaceOrderCommand())

        assertThat(orders.findById(order.id)).isEqualTo(order)
        assertThat(events.published).singleElement().satisfies({ assertThat(it.orderId).isEqualTo(order.id) })
    }

    @Test
    fun `get throws OrderNotFound for unknown id`() {
        assertThrows<OrderNotFound> { service.get(OrderId(UUID.randomUUID())) }
    }
}
```

Suspend/WebFlux variant: `= runTest { ... }`, with `suspend` fakes.

Cover: happy path, each business-rule violation, not-found, conflict, authorization (owner vs admin vs other), edge values of value objects (`init { require }`), idempotency.
Use test data builders (`aPlaceOrderCommand()`, `anOrder(status = PAID)`), not copy-pasted constructors. Inject `Clock`; never call `Instant.now()` in logic under test.

## 4. Port contract tests (run against every adapter)

One abstract suite defines what an `OrderRepository` must do; each adapter subclasses it. Replacing JPA by Mongo is safe when the same suite passes.

```kotlin
abstract class OrderRepositoryContract {
    abstract fun repository(): OrderRepository

    @Test
    fun `save then findById returns an equal order`() {
        val saved = repository().save(anOrder())
        assertThat(repository().findById(saved.id)).isEqualTo(saved)
    }

    @Test
    fun `findById returns null when absent`() {
        assertThat(repository().findById(OrderId(UUID.randomUUID()))).isNull()
    }

    @Test
    fun `findByCustomer paginates and counts`() { /* ... */ }

    @Test
    fun `saving a stale version fails with OrderConflict`() { /* ... */ }
}

class InMemoryOrderRepositoryContractTest : OrderRepositoryContract() {
    private val repo = InMemoryOrderRepository()
    override fun repository() = repo
}

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaOrderRepository::class)
class JpaOrderRepositoryContractTest(@Autowired private val adapter: JpaOrderRepository) : OrderRepositoryContract() {
    companion object {
        @Container @ServiceConnection @JvmStatic
        val postgres = PostgreSQLContainer("postgres:16-alpine")
    }
    override fun repository() = adapter
}
```

Add one subclass per adapter (`MongoOrderRepositoryContractTest`, ...). Use the real database engine via Testcontainers, never H2 for a Postgres/MySQL app.

## 5. Controller slice tests

MVC:

```kotlin
@WebMvcTest(OrderController::class)
@Import(GlobalExceptionHandler::class, SecurityConfig::class)
class OrderControllerTest(@Autowired private val mvc: MockMvc) {

    @MockkBean lateinit var orders: OrderService

    @Test
    fun `create returns 400 when lines are empty`() {
        mvc.post("/api/v1/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"customerId":"${UUID.randomUUID()}","lines":[]}"""
            with(jwt())
        }.andExpect {
            status { isBadRequest() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON) }
        }
    }

    @Test
    fun `get returns 404 problem detail for unknown order`() {
        every { orders.get(any()) } throws OrderNotFound(OrderId(UUID.randomUUID()))
        mvc.get("/api/v1/orders/${UUID.randomUUID()}") { with(jwt()) }
            .andExpect { status { isNotFound() } }
    }
}
```

(Use the Kotlin MockMvc DSL `mvc.get/post { }`.) WebFlux: `@WebFluxTest` + `WebTestClient` (see `webflux-coroutines.md`).

Always cover: 400 validation and malformed JSON, 401 unauthenticated, 403 forbidden, 404, 409, success status + `Location` header, error body shape (`ApiProblem`, `application/problem+json`), pagination limits. Build request bodies with the injected kotlinx `Json` and add `spring-boot-starter-kotlinx-serialization-json-test` for slice tests (see `serialization-kotlinx.md` §11). Controller tests mock the **use case**, never a repository.

## 6. Data slice and integration tests

- `@DataJpaTest`/`@DataMongoTest`/`@DataR2dbcTest` + Testcontainers + `@ServiceConnection`; Flyway migrations run for real so schema drift is caught.
- Assert **query counts** on hot paths to catch N+1 (Hibernate statistics or datasource-proxy).
- `@SpringBootTest(webEnvironment = RANDOM_PORT)` tests only critical end-to-end flows (create → read; auth; messaging round-trip). Share containers through a singleton/`@TestConfiguration` to keep the suite fast.
- Avoid `@DirtiesContext`; it defeats context caching.
- Outbound HTTP adapters: test the real `@HttpExchange` proxy against a fake server (`MockRestServiceServer`, WireMock, or `MockWebServer`) and assert error translation; see `http-clients-declarative.md` §9.

## 7. Messaging tests

- Unit: call the consumer function bean directly with a message DTO and a fake use case.
- Binder test: `@Import(TestChannelBinderConfiguration::class)` + `InputDestination`/`OutputDestination` to verify bindings, headers, and serialization without a broker (see `messaging-spring-cloud-stream.md`).
- Critical flows: Testcontainers Kafka/RabbitMQ for DLQ, retry, and ordering behavior.
- Test idempotency: deliver the same `eventId` twice, assert one effect.

## 8. Architecture tests

Keep `ArchitectureTest` (see `SKILL.md` §9) in the default test run. It must fail when `controller` imports `data`, or `domain` imports framework packages. Konsist is an acceptable Kotlin-native alternative.

## 9. Rules

- **MUST** test behavior through public APIs; one focus per test (Arrange-Act-Assert).
- **MUST** keep tests deterministic and order-independent: no shared mutable state, inject `Clock`/IDs, no `Thread.sleep` (use Awaitility / `runTest` virtual time).
- **MUST** use real engines (Testcontainers) for persistence and messaging tests that assert engine behavior.
- **MUST NOT** load a Spring context for domain tests.
- **MUST NOT** use `TestRestTemplate`/`RestTemplate` in tests; use `MockMvc`, `WebTestClient`, or `RestTestClient` (Spring Framework 7).
- **MUST NOT** mock types you don't own when a fake of your own port is simpler; mock at port boundaries only.
- **SHOULD** run contract tests for every port adapter and keep the in-memory fake in the contract suite.
- **SHOULD** target high coverage on domain logic (~80%+ lines with meaningful assertions); coverage is a floor, not a goal.
- Test names describe behavior, not methods; no logic (loops/ifs) in tests.
