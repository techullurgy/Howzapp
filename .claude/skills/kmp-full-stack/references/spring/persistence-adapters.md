# Persistence Adapters (JPA / JDBC / MongoDB / R2DBC)

Principle: the **domain owns the port**; `data` owns everything infrastructural. Use cases never see Spring Data, entities, or documents. Swapping a datastore = new adapter + wiring change.

## Contents
1. Port, adapter, mapper pattern
2. JPA adapter (blocking)
3. MongoDB adapter
4. JDBC adapter
5. R2DBC / reactive adapters (WebFlux)
6. Kotlin entity rules
7. Performance rules
8. Swapping and wiring adapters
9. Pagination mapping and error translation

## 1. Pattern

```
domain:  interface OrderRepository            (port, domain types only)
data:    internal interface SpringDataOrderRepository : JpaRepository<OrderEntity, UUID>
data:    class JpaOrderRepository(private val jpa: SpringDataOrderRepository) : OrderRepository
data:    OrderEntity  <->  Order  mapping (extension functions in OrderEntityMapper.kt)
```

- Spring Data interfaces are `internal` (or package-private via a Java-style package) and never referenced outside the adapter.
- The adapter class is the only `@Repository`/`@Component` the rest of the app can inject.
- Mapping lives in `data`; the domain model has no knowledge of columns or collections.

## 2. JPA adapter

```kotlin
// data/jpa/order/OrderEntity.kt
@Entity
@Table(name = "orders")
class OrderEntity(
    @Id @Column(nullable = false, updatable = false) var id: UUID,
    @Column(name = "customer_id", nullable = false) var customerId: UUID,
    @Enumerated(EnumType.STRING) @Column(nullable = false) var status: OrderStatusEntity,
    @Column(nullable = false, precision = 19, scale = 4) var total: BigDecimal,
    @Column(nullable = false) var createdAt: Instant,
    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true)
    var lines: MutableList<OrderLineEntity> = mutableListOf(),
    @Version var version: Long? = null,
) {
    override fun equals(other: Any?) = this === other || (other is OrderEntity && id == other.id)
    override fun hashCode() = javaClass.hashCode()
}

// data/jpa/order/SpringDataOrderRepository.kt
internal interface SpringDataOrderRepository : JpaRepository<OrderEntity, UUID> {
    @EntityGraph(attributePaths = ["lines"])
    fun findWithLinesById(id: UUID): OrderEntity?

    fun findByCustomerId(customerId: UUID, pageable: Pageable): Page<OrderEntity>
}

// data/jpa/order/JpaOrderRepository.kt
@Repository
internal class JpaOrderRepository(private val jpa: SpringDataOrderRepository) : OrderRepository {

    override fun findById(id: OrderId): Order? = jpa.findWithLinesById(id.value)?.toDomain()

    override fun findByCustomer(customerId: CustomerId, query: PageQuery): PageResult<Order> =
        jpa.findByCustomerId(customerId.value, query.toPageable()).toPageResult { it.toDomain() }

    override fun save(order: Order): Order =
        try {
            jpa.save(order.toEntity()).toDomain()
        } catch (e: OptimisticLockingFailureException) {
            throw OrderConflict(order.id, e)
        }
}
```

(`internal` classes are still discoverable by component scanning; the `app` layer wires them by type.)

## 3. MongoDB adapter

```kotlin
// data/mongo/order/OrderDocument.kt
@Document("orders")
data class OrderDocument(
    @Id val id: UUID,
    val customerId: UUID,
    val status: String,
    val total: BigDecimal,
    val lines: List<OrderLineDocument>,
    val createdAt: Instant,
    @Version val version: Long? = null,
)

internal interface SpringDataOrderMongoRepository : MongoRepository<OrderDocument, UUID> {
    fun findByCustomerId(customerId: UUID, pageable: Pageable): Page<OrderDocument>
}

@Repository
internal class MongoOrderRepository(private val mongo: SpringDataOrderMongoRepository) : OrderRepository {
    override fun findById(id: OrderId): Order? = mongo.findById(id.value).orElse(null)?.toDomain()
    override fun findByCustomer(customerId: CustomerId, query: PageQuery) =
        mongo.findByCustomerId(customerId.value, query.toPageable()).toPageResult { it.toDomain() }
    override fun save(order: Order): Order = mongo.save(order.toDocument()).toDomain()
}
```

Mongo documents may be `data class`es (no lazy proxies). Create indexes via `@Indexed`/`@CompoundIndex` or migrations (Mongock/mongock or scripts), not by accident at runtime in prod. Mongo multi-document transactions require a replica set; do not assume them in use cases that must run on both stores.

## 4. JDBC adapter

Prefer `JdbcClient` (Boot 3.2+) or `NamedParameterJdbcTemplate`. Always bind parameters.

```kotlin
@Repository
internal class JdbcOrderRepository(private val jdbc: JdbcClient) : OrderRepository {
    override fun findById(id: OrderId): Order? =
        jdbc.sql("SELECT id, customer_id, status, total, created_at FROM orders WHERE id = :id")
            .param("id", id.value)
            .query { rs, _ -> rs.toOrderRow() }
            .optional().orElse(null)?.toDomain()
    // save(): INSERT ... ON CONFLICT / UPDATE ... WHERE version = :version (check rows affected)
}
```

## 5. R2DBC / reactive adapters (WebFlux)

Ports are `suspend`/`Flow`; adapters bridge with `kotlinx-coroutines-reactor`. Prefer Spring Data's coroutine repositories.

```kotlin
internal interface SpringDataOrderR2dbcRepository : CoroutineCrudRepository<OrderRow, UUID> {
    fun findByCustomerId(customerId: UUID): Flow<OrderRow>
}

@Repository
internal class R2dbcOrderRepository(private val repo: SpringDataOrderR2dbcRepository) : OrderRepository {
    override suspend fun findById(id: OrderId): Order? = repo.findById(id.value)?.toDomain()
    override fun findByCustomer(customerId: CustomerId): Flow<Order> =
        repo.findByCustomerId(customerId.value).map { it.toDomain() }
    override suspend fun save(order: Order): Order = repo.save(order.toRow()).toDomain()
}
```

For `ReactiveCrudRepository`/`ReactiveMongoRepository` use `awaitSingle()`, `awaitSingleOrNull()`, `awaitFirstOrNull()`, `.asFlow()`. Never block on a reactive event-loop thread. Blocking JPA/JDBC inside WebFlux is discouraged; if unavoidable, isolate it in the adapter with `withContext(Dispatchers.IO)`. See `webflux-coroutines.md`.

## 6. Kotlin entity rules (JPA)

- **MUST NOT** use `data class` for entities (generated `equals/hashCode/toString/copy` break proxies and touch lazy associations).
- Plain `class` with `var` properties; kotlin-jpa supplies the no-arg constructor; `allOpen` for `@Entity`, `@MappedSuperclass`, `@Embeddable` so Hibernate can proxy.
- Nullable `id` only for DB-generated ids; with app-generated UUIDs make it non-null.
- `equals` on id (or business key), `hashCode` constant per class; never include collections.
- `@Enumerated(EnumType.STRING)`, never ordinal. `@Version` on aggregates edited concurrently. Explicit `@Table`/`@Column` that match the migration.
- Associations `FetchType.LAZY` (override EAGER defaults on `@ManyToOne`/`@OneToOne`). No `CascadeType.ALL/REMOVE` on `@ManyToMany`.
- `spring.jpa.open-in-view=false`, `ddl-auto=validate|none`, schema through Flyway/Liquibase (never edit an applied migration).

## 7. Performance rules

- Prevent N+1: `@EntityGraph`, `JOIN FETCH`, or projections; assert query counts in an integration test for hot paths.
- Read models: use interface/DTO projections inside `data`, mapped to a domain read model, instead of full entities.
- Never `findAll()` on unbounded data; always paginate. Do not `JOIN FETCH` a collection with pagination.
- Index columns used in hot `WHERE`/`JOIN`/`ORDER BY` through migrations.
- Batch writes: set `hibernate.jdbc.batch_size`, order inserts/updates; for Mongo use bulk operations.

## 8. Swapping and wiring adapters

- One active adapter per port. Select by: module on the classpath (multi-module), Spring profile, or property:

```kotlin
@Configuration
class PersistenceConfig {
    @Bean @ConditionalOnProperty("app.persistence", havingValue = "mongo")
    fun orderRepository(mongo: SpringDataOrderMongoRepository): OrderRepository = MongoOrderRepository(mongo)
}
```
(Annotating the adapter classes themselves with `@ConditionalOnProperty` is equally valid; pick one style per project.)
- The adapter's auto-configuration must not leak: with Mongo selected, JPA starters should not be on the classpath (multi-module) or must be excluded.
- A **contract test** (see `testing.md`) runs the same behavioral suite against each adapter. A new adapter is accepted only when the contract suite passes.

## 9. Pagination mapping and error translation

```kotlin
data class PageQuery(val page: Int, val size: Int, val sort: List<SortOrder> = emptyList()) {
    init { require(page >= 0 && size in 1..100) }
}
data class PageResult<T>(val items: List<T>, val page: Int, val size: Int, val totalItems: Long) {
    fun <R> map(transform: (T) -> R) = PageResult(items.map(transform), page, size, totalItems)
}

internal fun PageQuery.toPageable(): Pageable = PageRequest.of(page, size, sort.toSpringSort())
internal fun <E, D> Page<E>.toPageResult(transform: (E) -> D) =
    PageResult(content.map(transform), number, size, totalElements)
```

- Whitelist sortable fields in the controller/domain; never pass raw client sort strings into queries.
- Translate infrastructure exceptions at the adapter boundary: `DuplicateKeyException`/`DataIntegrityViolationException` → `Conflict`, `OptimisticLockingFailureException` → `Conflict`, empty results → `null`. Never let `org.springframework.dao.*` reach the use cases or the controller advice.
