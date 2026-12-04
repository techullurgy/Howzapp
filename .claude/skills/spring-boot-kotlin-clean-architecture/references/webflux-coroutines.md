# WebFlux + Kotlin Coroutines (suspend bridges)

**Rule:** in a Spring WebFlux service, write application code with **`suspend` functions and `Flow`**, and use `kotlinx-coroutines-reactor` to bridge to Reactor at the edges. Reactor types (`Mono`, `Flux`) should be rare and confined to framework seams.

Requires `kotlinx-coroutines-core` and `kotlinx-coroutines-reactor` (see `build-setup.md`). Do not mix blocking MVC and WebFlux in one service.

## Contents
1. Layer rules
2. Controllers
3. Bridge cheat sheet
4. Ports and adapters
5. Outbound HTTP (declarative clients on WebClient)
6. Transactions
7. Blocking interop
8. Structured concurrency and cancellation
9. Context propagation (MDC, security, tracing)
10. Testing
11. Rules

## 1. Layer rules

| Layer | Async types allowed |
|---|---|
| `domain` | `suspend fun`, `kotlinx.coroutines.flow.Flow` (kotlinx-coroutines-core only). **No Reactor types.** |
| `controller` | `suspend` handlers, `Flow<T>` for streaming; `Mono`/`Flux` only where a framework API demands it |
| `data` | Bridges between reactive drivers and coroutines (`awaitSingle`, `asFlow`, `CoroutineCrudRepository`) |

Ports and use cases are `suspend`/`Flow` end to end:

```kotlin
// domain
interface OrderRepository {
    suspend fun findById(id: OrderId): Order?
    fun findByCustomer(customerId: CustomerId): Flow<Order>
    suspend fun save(order: Order): Order
}

@Service
class OrderService(private val orders: OrderRepository, private val events: OrderEventPublisher) {
    @Transactional
    suspend fun place(command: PlaceOrderCommand): Order { /* ... */ }
    suspend fun get(id: OrderId): Order = orders.findById(id) ?: throw OrderNotFound(id)
}
```

## 2. Controllers

```kotlin
@RestController
@RequestMapping("/api/v1/orders")
@Validated
class OrderController(private val orders: OrderService) {

    @GetMapping("/{id}")
    suspend fun get(@PathVariable id: UUID): OrderResponse = orders.get(OrderId(id)).toResponse()

    @PostMapping
    suspend fun create(@Valid @RequestBody request: CreateOrderRequest): ResponseEntity<OrderResponse> {
        val created = orders.place(request.toCommand()).toResponse()
        return ResponseEntity.created(URI.create("/api/v1/orders/${created.id}")).body(created)
    }

    @GetMapping(produces = [MediaType.APPLICATION_NDJSON_VALUE])
    fun stream(@RequestParam customerId: UUID): Flow<OrderResponse> =
        orders.listByCustomer(CustomerId(customerId)).map { it.toResponse() }    // non-suspend, returns Flow
}
```

- Return `Flow<T>` (not `List<T>`) for large/streaming results; for bounded pages return a `PageResult` DTO from a `suspend` function.
- Validation works on `suspend` handlers (`@Valid`, `@Validated`). Exceptions thrown inside are mapped by the same `@RestControllerAdvice`.
- Functional routers (`coRouter { }`) are acceptable if the project already uses them; do not mix both styles within one feature.

## 3. Bridge cheat sheet (`kotlinx-coroutines-reactor`)

| From | To | Use |
|---|---|---|
| `Mono<T>` | `T` | `awaitSingle()` |
| `Mono<T>` | `T?` | `awaitSingleOrNull()` |
| `Mono<Void>` / `Mono<Unit>` | completion | `awaitSingleOrNull()` |
| `Flux<T>` | `T?` (first) | `awaitFirstOrNull()` |
| `Flux<T>` / `Publisher<T>` | `Flow<T>` | `asFlow()` |
| `Flow<T>` | `Flux<T>` | `asFlux()` |
| `suspend` block | `Mono<T>` | `mono { ... }` |
| `Flow`/producer block | `Flux<T>` | `flux { send(...) }` / `flow.asFlux()` |
| `Flow<T>` | `List<T>` | `toList()` |

Use `mono { }`/`flux { }` only where a Reactor API demands a publisher (Spring Cloud Function, filters, third-party reactive operators).

## 4. Ports and adapters

```kotlin
// data/r2dbc: Spring Data coroutine repository wrapped by the port adapter
internal interface SpringDataOrderRepository : CoroutineCrudRepository<OrderRow, UUID> {
    fun findByCustomerId(customerId: UUID): Flow<OrderRow>
}

@Repository
internal class R2dbcOrderRepository(private val repo: SpringDataOrderRepository) : OrderRepository {
    override suspend fun findById(id: OrderId) = repo.findById(id.value)?.toDomain()
    override fun findByCustomer(customerId: CustomerId) = repo.findByCustomerId(customerId.value).map { it.toDomain() }
    override suspend fun save(order: Order) = repo.save(order.toRow()).toDomain()
}

// ReactiveMongoRepository / ReactiveCrudRepository variant
override suspend fun findById(id: OrderId) = mongo.findById(id.value).awaitSingleOrNull()?.toDomain()
override fun findByCustomer(c: CustomerId) = mongo.findByCustomerId(c.value).asFlow().map { it.toDomain() }
```

Prefer R2DBC / reactive Mongo for new WebFlux services. See `persistence-adapters.md` for the full pattern.

## 5. Outbound HTTP (declarative clients on WebClient)

Service-to-service and external calls use **declarative `@HttpExchange` interfaces backed by WebClient**, never `RestTemplate` and not hand-written `webClient.get()...` chains. Full pattern (registration, config, auth, errors, tests): `http-clients-declarative.md`.

```kotlin
// data/http/payments/PaymentApi.kt
@HttpExchange("/api/v1/charges")
internal interface PaymentApi {
    @PostExchange suspend fun charge(@RequestBody body: ChargeRequestBody): ChargeResponseBody
    @GetExchange("/{id}") suspend fun find(@PathVariable id: String): ChargeResponseBody
    @GetExchange("/stream") fun statements(): Flow<StatementBody>
}

// Boot 4 registration: WebClient-backed group
@Configuration
@ImportHttpServices(group = "payments", types = [PaymentApi::class], clientType = HttpServiceGroup.ClientType.WEB_CLIENT)
class HttpClientsConfig

// adapter implements the domain port; the interface is never injected elsewhere
@Component
internal class PaymentGatewayClient(private val api: PaymentApi) : PaymentGateway {
    override suspend fun charge(request: ChargeRequest): ChargeResult =
        try { api.charge(request.toBody()).toDomain() }
        catch (e: WebClientResponseException.UnprocessableEntity) { throw PaymentRejected(request.id, e) }
        catch (e: WebClientRequestException) { throw PaymentUnavailable(e) }
}
```

- `suspend` and `Flow` interface methods require the **WebClient** group (a RestClient group is blocking).
- Group base URL and timeouts come from `spring.http.serviceclient.<group>.*` / `spring.http.clients.*` (Boot 4); on Boot 3.x build the proxy from the injected `WebClient.Builder` with `WebClientAdapter`.
- Body types are `@Serializable` (kotlinx codecs); keep them in `data/http`.
- **Always** set timeouts and/or `withTimeout(...)`. Retry only idempotent calls with backoff. Always rethrow `CancellationException`.

## 6. Transactions

- `@Transactional` works on `suspend` functions with reactive transaction managers (R2DBC, reactive Mongo with replica set).
- Programmatic: `transactionalOperator.executeAndAwait { ... }`.
- Keep transactions short; no remote HTTP calls inside; publish events after commit/outbox.

## 7. Blocking interop (avoid, but isolate when forced)

Never block an event-loop thread (Netty). For unavoidable blocking calls (legacy JDBC/JPA, blocking SDKs, `StreamBridge.send`):

```kotlin
override suspend fun findById(id: OrderId): Order? =
    withContext(Dispatchers.IO) { jpa.findWithLinesById(id.value)?.toDomain() }
```

- Do this **inside the adapter** only. The port stays `suspend`, and the domain does not know.
- A bounded dispatcher (`Dispatchers.IO.limitedParallelism(n)`) protects the connection pool.
- **MUST NOT** use `runBlocking`, `Mono.block()`, `Flux.toIterable()`, or `Thread.sleep` in request paths. (`runBlocking` is acceptable only in `main`/tests/startup code that is not on the event loop.)
- If most of the service is blocking, choose Spring MVC (optionally with virtual threads) instead of WebFlux.

## 8. Structured concurrency and cancellation

- Parallel work: `coroutineScope { val a = async { ... }; val b = async { ... }; a.await() to b.await() }`.
- **No `GlobalScope`.** Long-lived background work uses an injected, lifecycle-managed `CoroutineScope` bean (cancelled on shutdown) or a scheduler.
- **Rethrow `CancellationException`.** Never `catch (e: Throwable)`/`Exception` without rethrowing it; prefer `runCatching` only when cancellation is handled.
- Use `withTimeout`/`withTimeoutOrNull` for bounded waits.
- Inject dispatchers (`CoroutineDispatcher` bean/param) so tests can use `StandardTestDispatcher`.
- Don't launch fire-and-forget coroutines from handlers; errors and cancellation get lost.

## 9. Context propagation

- Reactor context ↔ coroutine context is bridged by `kotlinx-coroutines-reactor` (`ReactorContext`); security context and observation propagate through the reactive chain.
- Enable automatic context propagation for Micrometer tracing/MDC: `Hooks.enableAutomaticContextPropagation()` (with `io.micrometer:context-propagation` on the classpath) at startup.
- MDC in coroutines: `withContext(MDCContext())` from `kotlinx-coroutines-slf4j`, typically set in a `CoWebFilter` (see `security-kotlin-dsl.md`).
- Read the current user via `ReactiveSecurityContextHolder.getContext().awaitSingle()`, not `SecurityContextHolder`.

## 10. Testing

```kotlin
@WebFluxTest(OrderController::class)
class OrderControllerTest(@Autowired private val client: WebTestClient) {

    @MockkBean lateinit var orders: OrderService

    @Test
    fun `get returns 404 when order missing`() {
        coEvery { orders.get(any()) } throws OrderNotFound(OrderId(UUID.randomUUID()))
        client.get().uri("/api/v1/orders/{id}", UUID.randomUUID()).exchange().expectStatus().isNotFound
    }
}

@Test
fun `place order saves and publishes`() = runTest {
    coEvery { repo.save(any()) } answers { firstArg() }
    service.place(command)
    coVerify { events.publish(any()) }
}
```

- Use `runTest` (`kotlinx-coroutines-test`) for use-case tests; `coEvery`/`coVerify` for suspend mocks (MockK).
- Use `WebTestClient` for controller tests; `StepVerifier` only for code that exposes raw Reactor types.
- Use Testcontainers for R2DBC/reactive Mongo; avoid in-memory substitutes with different semantics.
- Add a BlockHound test (optional) to detect accidental blocking calls on event-loop threads.

## 11. Rules

- **MUST** keep `domain` free of Reactor types; ports are `suspend`/`Flow`.
- **MUST** prefer `awaitSingle*`/`asFlow`/`mono{}` bridges over manual `subscribe()`/`block()`.
- **MUST NOT** call blocking code on the event loop; isolate it with `withContext(Dispatchers.IO)` in the adapter.
- **MUST NOT** use `GlobalScope`, `runBlocking` in handlers, or swallow `CancellationException`.
- **SHOULD** stream large results as `Flow` instead of buffering lists.
- **SHOULD** set timeouts on every external call and propagate cancellation.
