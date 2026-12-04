# JSON: kotlinx.serialization (no Jackson)

**Policy:** all application JSON (HTTP bodies, outbound clients, message payloads, error bodies) uses **kotlinx.serialization**. Do not add Jackson annotations, `ObjectMapper`/`JsonMapper`, `jackson-module-kotlin`, or `@JsonProperty` to project code.

Spring Boot 4 ships a first-class starter, `spring-boot-starter-kotlinx-serialization-json` (and a `-test` starter). It auto-configures a `kotlinx.serialization.json.Json` bean and the MVC/WebFlux message converters.

## Contents
1. Dependencies and compiler plugin
2. Configuration
3. Keeping Jackson off the classpath
4. DTO rules and custom serializers
5. Validation and deserialization errors
6. Error body (RFC 9457 shape)
7. Polymorphism
8. Outbound HTTP clients
9. Messaging payloads
10. Known limits
11. Testing
12. Rules

## 1. Dependencies and compiler plugin

| Build tool | Compiler plugin | Library |
|---|---|---|
| Gradle | `kotlin("plugin.serialization")` | Boot 4: `spring-boot-starter-kotlinx-serialization-json`; test: `spring-boot-starter-kotlinx-serialization-json-test` |
| Maven | in `kotlin-maven-plugin` add `<plugin>kotlinx-serialization</plugin>` under `compilerPlugins` **and** `org.jetbrains.kotlin:kotlin-maven-serialization` under the plugin's `dependencies` | same starters |
| Amper | `settings: kotlin: serialization: json` (confirm the key for your Amper version) | same starters as `dependencies:` / `test-dependencies:` |

Spring Boot 3.x has no such starter: add `org.jetbrains.kotlinx:kotlinx-serialization-json` and the compiler plugin; Spring Framework's Kotlin serialization converters activate when it is on the classpath. Use the version the project already has; keep the plugin on the same version as Kotlin.

## 2. Configuration

Boot 4 binds the `Json` bean from properties:

```yaml
spring:
  kotlinx:
    serialization:
      json:
        encode-defaults: true        # REQUIRED if DTOs rely on default values being emitted (e.g. ApiProblem.type)
        explicit-nulls: false        # omit null fields
        ignore-unknown-keys: false   # strict for HTTP requests; see section 9 for messages
        naming-strategy: snake_case  # OR use @SerialName per property, not both
        pretty-print: false
```

For anything the properties cannot express, define a `KotlinxSerializationJsonBuilderCustomizer` bean (customizes the `JsonBuilder` that creates the `Json` bean). Pick **one** naming approach per project (global `naming-strategy` or explicit `@SerialName`).

## 3. Keeping Jackson off the classpath

- Boot 4 modular starters import a JSON library's auto-configuration only when its starter is present. Make sure `spring-boot-starter-webmvc` / `-webflux` does not bring in the Jackson starter for you: **inspect the dependency tree** (`./gradlew dependencies`, `./mvnw dependency:tree`, or Amper's dependency report) and exclude `spring-boot-starter-jackson` (Boot 3.x: `spring-boot-starter-json`) from the web starter if it appears.
- If both libraries end up on the classpath, Boot prefers Jackson by default; resolve by removing Jackson, not by sprinkling `preferred-json-mapper` properties (check the Boot JSON docs for the accepted values if you must).
- Some infrastructure (Actuator endpoints, springdoc, parts of Spring Security/Cloud) may still pull Jackson transitively. That is acceptable for framework internals; **application code and DTOs must not depend on it**. If an infrastructure feature breaks without Jackson, keep it only for that feature and document why.
- Gradle exclusion example: `implementation("org.springframework.boot:spring-boot-starter-webmvc") { exclude(group = "org.springframework.boot", module = "spring-boot-starter-jackson") }`. Amper and Maven have equivalent exclusion syntax; check the tool docs.

## 4. DTO rules and custom serializers

- DTOs live in the `controller` layer (REST/messaging DTOs) or `data` layer (outbound HTTP/message DTOs). **Domain models are never `@Serializable`.**
- Every DTO is a `@Serializable data class`. Use primitives/strings in DTOs; map to domain value classes in mappers.
- kotlinx has **no built-in serializers for `java.util.UUID`, `java.time.Instant`, `BigDecimal`, `Duration`**. Provide them once per layer and apply file-wide with `@file:UseSerializers`:

```kotlin
// controller/serialization/Serializers.kt
object UuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("java.util.UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): UUID =
        try { UUID.fromString(decoder.decodeString()) } catch (e: IllegalArgumentException) { throw SerializationException(e.message, e) }
}

object InstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("java.time.Instant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): Instant =
        try { Instant.parse(decoder.decodeString()) } catch (e: DateTimeParseException) { throw SerializationException(e.message, e) }
}

object BigDecimalSerializer : KSerializer<BigDecimal> {      // string form avoids precision loss
    override val descriptor = PrimitiveSerialDescriptor("java.math.BigDecimal", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: BigDecimal) = encoder.encodeString(value.toPlainString())
    override fun deserialize(decoder: Decoder): BigDecimal =
        try { BigDecimal(decoder.decodeString()) } catch (e: NumberFormatException) { throw SerializationException(e.message, e) }
}
```

```kotlin
// controller/rest/order/OrderRequests.kt
@file:UseSerializers(UuidSerializer::class, InstantSerializer::class, BigDecimalSerializer::class)

@Serializable
data class CreateOrderRequest(
    @field:NotNull val customerId: UUID? = null,
    @field:NotEmpty @field:Size(max = 100) val lines: List<@Valid OrderLineRequest>? = null,
    @field:Size(max = 500) val note: String? = null,
)

@Serializable
data class OrderResponse(val id: UUID, val status: String, val total: BigDecimal, val createdAt: Instant)
```

- Use `@SerialName` for renamed properties, `@Transient` for non-serialized fields, `@EncodeDefault` for defaults that must always be emitted.
- Enums serialize by name; annotate entries with `@SerialName` if wire names differ from Kotlin names. Prefer `String`-backed wire enums mapped in the mapper so adding a value is not a breaking decode error.
- Time: ISO-8601 UTC strings. Money: `BigDecimal` as string + currency code. Never `Double` for money.

## 5. Validation and deserialization errors

- kotlinx.serialization is **strict about missing fields**: a property without a default is *required*, even if nullable. To get a clean Bean Validation `400` (instead of a decode failure) for required request fields, declare them **nullable with `= null` and `@field:NotNull`**, as above, then map to non-null domain commands after validation.
- Keep `@field:` use-site targets for Bean Validation annotations (`@field:NotBlank`, `@field:Size`, ...). `@Valid` on nested list elements works as before.
- Malformed JSON, missing required fields, wrong types, and bad custom-serializer input surface as `SerializationException` (usually wrapped in `HttpMessageNotReadableException`). The `@RestControllerAdvice` **MUST** map them to `400` with a generic, safe message (do not echo parser internals or class names).
- Coerce/lenient decoding (`coerceInputValues`, `isLenient`, `allowTrailingComma`) is a deliberate API decision; leave it off by default.

## 6. Error body (RFC 9457 shape)

Spring's `ProblemDetail` is a Java class with no kotlinx serializer. With kotlinx as the only JSON library, **do not return `ProblemDetail` unless you have verified your Spring version serializes it**. Instead, own a `@Serializable` type with the RFC 9457 fields and serve it as `application/problem+json`:

```kotlin
@Serializable
data class ApiProblem(
    val type: String = "about:blank",
    val title: String,
    val status: Int,
    val detail: String? = null,
    val instance: String? = null,
    val code: String? = null,          // stable machine-readable code
    val traceId: String? = null,
    val errors: List<FieldProblem> = emptyList(),
)

@Serializable
data class FieldProblem(val field: String, val message: String)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(DomainException.NotFound::class)
    fun notFound(ex: DomainException.NotFound): ResponseEntity<ApiProblem> =
        problem(HttpStatus.NOT_FOUND, "Resource not found", ex.message, code = ex.code)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun unreadable(ex: HttpMessageNotReadableException): ResponseEntity<ApiProblem> =
        problem(HttpStatus.BAD_REQUEST, "Malformed request body", "The request body could not be parsed")

    private fun problem(status: HttpStatus, title: String, detail: String?, code: String? = null) =
        ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(ApiProblem(title = title, status = status.value(), detail = detail, code = code))
}
```

(`encode-defaults: true` is required so `type` is emitted.) Use the same `ApiProblem` in Security entry points and access-denied handlers. The converter handles `application/problem+json` as a JSON subtype.

## 7. Polymorphism

- Use `sealed interface`/`sealed class` with `@Serializable` and `@SerialName` on each subtype; configure a discriminator with `@JsonClassDiscriminator` (experimental opt-in) or the default `type` property.
- Avoid open polymorphism and `Any`/`Map<String, Any>` DTOs. For free-form payloads use `JsonObject`/`JsonElement` deliberately and only at the edge.

## 8. Outbound HTTP clients

- Declarative `@HttpExchange` clients (see `http-clients-declarative.md`) on `RestClient`/`WebClient` use the kotlinx converters/codecs when the starter is present; request/response body types **must be `@Serializable`** or decoding fails at runtime. Keep client DTOs in `data/http`, separate from controller DTOs and the domain.
- Third-party APIs: set `ignoreUnknownKeys = true` for them (use a dedicated `Json` instance or per-client customization) so provider additions do not break you.

## 9. Messaging payloads

Spring Cloud Stream's built-in JSON conversion is Jackson/Gson based, so **do not rely on it** for kotlinx. Send and receive `ByteArray` payloads and encode/decode with `Json` inside the adapter/consumer (see `messaging-spring-cloud-stream.md`). For messages, use `ignoreUnknownKeys = true` (forward-compatible consumers) derived from the injected `Json`:

```kotlin
private val codec = Json(json) { ignoreUnknownKeys = true; encodeDefaults = true }
```

## 10. Known limits

- **springdoc/OpenAPI** inspects Jackson annotations; `@SerialName`, `@Transient`, and kotlinx-specific naming strategy may not be reflected. Verify the generated schema or hand-maintain the OpenAPI contract.
- Spring Data (Mongo/JPA/R2DBC) uses its own mapping, not kotlinx; persistence models are not `@Serializable`.
- kotlinx.serialization is compile-time: generic or reflective "serialize anything" code from Jackson-era libraries will not work. Prefer explicit DTOs.
- Actuator and other framework endpoints may retain a Jackson dependency (see section 3).

## 11. Testing

- Add `spring-boot-starter-kotlinx-serialization-json-test` so slice tests (`@WebMvcTest`, `@WebFluxTest`) wire the kotlinx converters.
- Build request bodies from DTOs with the injected `Json`, not by hand-written strings, except in tests that intentionally send malformed or hostile JSON:

```kotlin
@Autowired lateinit var json: Json

mvc.post("/api/v1/orders") {
    contentType = MediaType.APPLICATION_JSON
    content = json.encodeToString(CreateOrderRequest(customerId = id, lines = listOf(line)))
}
```
- Test round-trip for every custom serializer and each DTO with defaults/nullable fields.
- Test the error paths: missing required field, wrong type, invalid UUID/Instant/BigDecimal, unknown key behavior, and that the response is `application/problem+json` with the `ApiProblem` shape.

## 12. Rules

- **MUST** use kotlinx.serialization for all application JSON; **MUST NOT** import `com.fasterxml.jackson.*` or `tools.jackson.*` in project code (enforced by ArchUnit in `SKILL.md` §9).
- **MUST** keep `@Serializable` off domain models; DTOs only in `controller`/`data`.
- **MUST** provide serializers for `UUID`, `Instant`, `BigDecimal`, `Duration` and wrap parse failures in `SerializationException`.
- **MUST** map `SerializationException`/`HttpMessageNotReadableException` to a safe `400`.
- **MUST** set `encode-defaults: true` when DTO defaults must appear on the wire.
- **SHOULD** use one naming strategy (global or `@SerialName`) and keep it consistent across HTTP and messages.
- **SHOULD** keep wire contracts stable: add optional fields with defaults; never rename or remove without a versioned DTO.
