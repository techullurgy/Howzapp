# Messaging with Spring Cloud Stream (Kafka / RabbitMQ)

**Rule:** whenever Kafka or RabbitMQ is needed, use **Spring Cloud Stream** (functional bindings). Do **not** use `KafkaTemplate`, `@KafkaListener`, `RabbitTemplate`, `@RabbitListener`, or `spring-kafka`/`spring-amqp` APIs directly. Business code stays broker-agnostic; the binder dependency decides the broker, so Kafka ↔ RabbitMQ is a dependency + config change.

## Contents
1. Dependencies
2. Architecture placement
3. Outbound: port + StreamBridge adapter
4. Inbound: consumers (blocking stack)
5. Inbound: consumers (coroutine / WebFlux stack)
6. Configuration (bindings, groups, DLQ, retries)
7. Reliability rules
8. Message contracts
9. Testing

## 1. Dependencies

- `org.springframework.cloud:spring-cloud-stream` plus exactly one binder: `spring-cloud-stream-binder-kafka` **or** `spring-cloud-stream-binder-rabbit`.
- Import the `spring-cloud-dependencies` BOM matching the Boot version.
- Test: Spring Cloud Stream test binder (`TestChannelBinderConfiguration`).

## 2. Placement (Clean Architecture)

| Piece | Layer |
|---|---|
| Event/command **domain types** (`OrderPlaced`) | `domain` |
| Outbound **port** (`OrderEventPublisher`) | `domain` |
| Outbound adapter using `StreamBridge` + outbound message DTO + mapper | `data/messaging` |
| Inbound consumer beans (`Consumer`/`Function`) + inbound message DTO + mapper | `controller/messaging` |
| Binding YAML | `config` (application.yml) |

`domain` never imports `org.springframework.cloud.stream.*`, `org.springframework.messaging.*`, or broker classes. Consumers are thin: map message → command → call a use case.

## 3. Outbound: port + adapter

```kotlin
// domain
interface OrderEventPublisher {
    fun publish(event: OrderPlaced)
}

// data/messaging  (payloads are kotlinx.serialization DTOs; see serialization-kotlinx.md)
@file:UseSerializers(UuidSerializer::class, InstantSerializer::class)

@Serializable
data class OrderPlacedMessage(val eventId: UUID, val orderId: UUID, val customerId: UUID, val occurredAt: Instant, val schemaVersion: Int = 1)

@Component
internal class StreamOrderEventPublisher(private val streamBridge: StreamBridge, json: Json) : OrderEventPublisher {

    private val codec = Json(json) { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun publish(event: OrderPlaced) {
        // Spring Cloud Stream's built-in JSON conversion is Jackson/Gson based, so send pre-encoded bytes.
        val payload = codec.encodeToString(event.toMessage()).toByteArray()
        val message = MessageBuilder.withPayload(payload)
            .setHeader(MessageHeaders.CONTENT_TYPE, MimeTypeUtils.APPLICATION_JSON_VALUE)
            .setHeader("partitionKey", event.orderId.value.toString())
            .build()
        check(streamBridge.send(BINDING, message)) { "Failed to send OrderPlaced for ${event.orderId}" }
    }

    private companion object { const val BINDING = "orderPlaced-out-0" }
}
```

- Use `Supplier<Flux<...>>`/`Sinks` only for continuously produced streams; for event-driven publishing from use cases, `StreamBridge` in an adapter is the standard path.
- In coroutine/WebFlux services, `StreamBridge.send` can block on broker I/O: call it with `withContext(Dispatchers.IO) { ... }` inside the adapter's `suspend` method (the port is `suspend fun publish(...)`).
- Pre-declare output bindings in config (`spring.cloud.stream.output-bindings`, formerly `spring.cloud.stream.source`; check your version) so they exist at startup and are visible to ops.
- DB write + event publish must be atomic from the business point of view: use the **transactional outbox** (persist an outbox row in the same transaction, relay it via an adapter) or publish **after commit** (`@TransactionalEventListener(phase = AFTER_COMMIT)` in the data layer). Never publish mid-transaction and hope.

## 4. Inbound: consumers (blocking / MVC stack)

```kotlin
// controller/messaging
@file:UseSerializers(UuidSerializer::class, InstantSerializer::class)

@Serializable
data class PaymentCompletedMessage(val eventId: UUID, val orderId: UUID, val paidAt: Instant)

@Configuration
class PaymentEventsConsumers(private val confirmOrder: ConfirmOrderUseCase, json: Json) {

    private val codec = Json(json) { ignoreUnknownKeys = true }   // tolerate new producer fields

    @Bean
    fun paymentCompleted(): Consumer<Message<ByteArray>> = Consumer { raw ->
        val message = codec.decodeFromString<PaymentCompletedMessage>(raw.payload.decodeToString())
        log.info("Received PaymentCompleted eventId={} orderId={}", message.eventId, message.orderId)
        confirmOrder.confirm(message.toCommand())
    }
}
```

- The **bean name** is the function name; bindings are `<name>-in-0` / `<name>-out-0`.
- Throw to trigger binder retry/DLQ. Do not catch-and-ignore. A `SerializationException` (poison message) can never succeed on retry: mark it non-retryable via `consumer.retryable-exceptions` so it goes straight to the DLQ.
- Make handlers **idempotent** (dedupe by `eventId` / natural key); brokers deliver at-least-once.

## 5. Inbound: consumers (coroutine / WebFlux stack)

Reactive functions run per stream, so **a thrown error terminates the stream, and binder-level retry/DLQ do not apply**. Handle errors per message inside the pipeline. Bridge to use cases with `mono { }`:

```kotlin
@Bean
fun paymentCompleted(): Function<Flux<Message<ByteArray>>, Mono<Void>> = Function { flux ->
    flux.concatMap { raw ->
        mono {
            val message = codec.decodeFromString<PaymentCompletedMessage>(raw.payload.decodeToString())
            confirmOrder.confirm(message.toCommand())                // suspend use case
        }
            .doOnError { log.error("PaymentCompleted failed headers={}", raw.headers.id, it) }
            .onErrorResume { Mono.empty() }                        // or route to a DLQ publisher
    }.then()
}
```

- A reactive consumer is expressed as `Function<Flux<T>, Mono<Void>>` (not `Consumer<Flux<T>>`).
- Use `concatMap` for ordered processing, `flatMap(…, concurrency)` only when order does not matter.
- Newer Spring Cloud Function versions may support Kotlin `suspend`/`Flow` function types directly; check the project's version docs before using them, otherwise use the bridge above.
- If you need broker-managed retry/DLQ, prefer the imperative `Consumer<T>` model on a blocking worker, or implement an explicit dead-letter publish in `onErrorResume`.

## 6. Configuration

```yaml
spring:
  cloud:
    function:
      definition: paymentCompleted            # ';'-separated list of active functions
    stream:
      default-binder: kafka                    # when more than one binder is on the classpath
      bindings:
        paymentCompleted-in-0:
          destination: payments.completed
          group: orders-service                # REQUIRED for load-balanced consumption and durable subscriptions
          content-type: application/json
          consumer:
            max-attempts: 3
            back-off-initial-interval: 500
            back-off-multiplier: 2.0
        orderPlaced-out-0:
          destination: orders.placed
          content-type: application/json
          producer:
            partition-key-expression: headers['partitionKey']
            partition-count: 6
      kafka:
        bindings:
          paymentCompleted-in-0:
            consumer:
              enable-dlq: true
              dlq-name: payments.completed.dlq
      # RabbitMQ equivalent (binder-specific section):
      # rabbit:
      #   bindings:
      #     paymentCompleted-in-0:
      #       consumer:
      #         auto-bind-dlq: true
      #         republish-to-dlq: true
```

- Always set a **consumer `group`**. Name destinations by domain event (`orders.placed`), not by service.
- Binder-specific properties live under `spring.cloud.stream.kafka.*` / `spring.cloud.stream.rabbit.*`; keep that block small so switching binders is a config edit.
- Externalize broker addresses/credentials (`spring.kafka.*` / `spring.rabbitmq.*` through env vars). No secrets in git.

## 7. Reliability rules

- Delivery is at-least-once: **consumers MUST be idempotent**. Store processed `eventId`s or use natural idempotency (upserts).
- Configure retry with backoff and a **DLQ** for every consumer; monitor DLQ depth and consumer lag.
- Do not do long blocking work inside a consumer; keep handlers short and delegate to use cases.
- Preserve ordering only where needed (partition key = aggregate id).
- Propagate trace ids via message headers (Micrometer Tracing/observation support) and log `eventId` + business key on every message.
- Poison messages must never block the partition forever: bounded retries, then DLQ.

## 8. Message contracts

- Message DTOs are **separate** from domain events and entities, versioned (`schemaVersion`) and evolved compatibly (add optional fields; never rename/remove without a new version).
- JSON via **kotlinx.serialization**, never Jackson. Spring Cloud Stream's built-in conversion is Jackson/Gson based, so payloads are `ByteArray` (`Message<ByteArray>` in, bytes out) encoded/decoded with the injected `Json` (derived with `ignoreUnknownKeys = true`). Use `Instant`/ISO-8601, UUID strings, `BigDecimal` as string. Serializers and rules: `serialization-kotlinx.md`.
- Use Avro/Protobuf + schema registry only if the organization already does; keep the format in `data`/`controller` layers.

## 9. Testing

```kotlin
@SpringBootTest
@Import(TestChannelBinderConfiguration::class)
class PaymentCompletedConsumerIT(
    @Autowired private val input: InputDestination,
    @Autowired private val output: OutputDestination,
) {
    @Test
    fun `payment completed confirms order and emits event`() {
        input.send(MessageBuilder.withPayload(json.toByteArray()).build(), "payments.completed")
        val result = output.receive(1_000, "orders.confirmed")
        assertThat(result).isNotNull()
    }
}
```

- Unit-test use cases with a fake `OrderEventPublisher` (no Spring, no broker).
- Test the mapper/consumer function directly as a plain function call where possible.
- Add a Testcontainers-based test (Kafka/RabbitMQ) for critical flows, DLQ behavior, and serialization compatibility.
