# Service-to-Service HTTP: Declarative Clients (`@HttpExchange`)

**Rule:** every call to another microservice or external HTTP API is made through a **declarative HTTP interface** (`@HttpExchange` / `@GetExchange` / `@PostExchange` ...) backed by **`RestClient`** (Spring MVC, blocking) or **`WebClient`** (WebFlux, coroutines). **Never use `RestTemplate`** (including `RestTemplateBuilder`, `@LoadBalanced RestTemplate`, `TestRestTemplate`).

## Contents
1. Placement in Clean Architecture
2. Choosing RestClient vs WebClient
3. Defining the interface
4. Registration: Spring Boot 4 (`@ImportHttpServices`)
5. Registration: Spring Boot 3.x (manual proxy factory)
6. Configuration: URLs, timeouts, headers
7. Wrapping with a port adapter (errors, resilience)
8. Authentication and header propagation
9. Testing
10. Rules and forbidden patterns

## 1. Placement

```
domain:  interface PaymentGateway                     (port, domain types)
data:    internal interface PaymentApi                (@HttpExchange, wire DTOs)   <- declarative client
data:    internal class PaymentGatewayClient(api: PaymentApi) : PaymentGateway     <- adapter
config / data: registration of the HTTP service group
```

- The `@HttpExchange` interface and its `@Serializable` wire DTOs live in `data/http/<service>/`. They are **never** injected into use cases or controllers; the **adapter** implements the domain port, maps wire DTOs to domain types, and translates errors.
- One interface per remote service (or per cohesive remote capability). Method names mirror the remote API; no business logic in the interface.
- Wire DTOs are separate from controller DTOs and domain models (kotlinx.serialization, see `serialization-kotlinx.md`).

## 2. RestClient vs WebClient

| Stack | Client under the interface | Interface return types |
|---|---|---|
| Spring MVC (blocking, optionally virtual threads) | **`RestClient`** (default) | plain `T`, `List<T>`, `ResponseEntity<T>`, `Unit` |
| Spring WebFlux + coroutines | **`WebClient`** | `suspend fun ...: T`, `Flow<T>`, `Mono`/`Flux` only if unavoidable |

- `suspend` and `Flow` methods in an `@HttpExchange` interface require the **WebClient** adapter. A `RestClient`-backed interface is blocking.
- Do not mix: an MVC service uses RestClient groups, a WebFlux service uses WebClient groups.

## 3. Defining the interface

```kotlin
// data/http/payments/PaymentApi.kt
@HttpExchange(url = "/api/v1/charges", accept = ["application/json"])
internal interface PaymentApi {

    @PostExchange
    fun charge(
        @RequestBody body: ChargeRequestBody,
        @RequestHeader("Idempotency-Key") idempotencyKey: String,
    ): ChargeResponseBody

    @GetExchange("/{id}")
    fun find(@PathVariable id: String): ChargeResponseBody

    @GetExchange
    fun list(
        @RequestParam customerId: String,
        @RequestParam page: Int,
        @RequestParam size: Int,
    ): PagedBody<ChargeResponseBody>

    @DeleteExchange("/{id}")
    fun cancel(@PathVariable id: String)
}
```

WebFlux/coroutines variant (WebClient group):

```kotlin
@HttpExchange("/api/v1/charges")
internal interface PaymentApi {
    @PostExchange suspend fun charge(@RequestBody body: ChargeRequestBody): ChargeResponseBody
    @GetExchange("/{id}") suspend fun find(@PathVariable id: String): ChargeResponseBody
    @GetExchange("/stream") fun stream(): Flow<ChargeResponseBody>
}
```

- Imports: `org.springframework.web.service.annotation.*` for the exchange annotations; `@PathVariable`, `@RequestParam`, `@RequestBody`, `@RequestHeader` from `org.springframework.web.bind.annotation`.
- A method can take a `URI` first argument or `HttpHeaders` for dynamic cases; return `ResponseEntity<T>` when you need status/headers.
- The base URL is **not** hard-coded in the annotation; it comes from configuration (section 6). Keep the version in the path (`/api/v1/...`).
- No `@Component`, no implementation class: Spring generates the proxy.

## 4. Registration: Spring Boot 4 (`@ImportHttpServices`)

Boot 4 / Spring Framework 7 registers clients by **group**; do not create a `HttpServiceProxyFactory` bean per client.

```kotlin
// data/http/HttpClientsConfig.kt  (inside the data module so the interface can stay `internal`)
@Configuration
@ImportHttpServices(group = "payments", types = [PaymentApi::class])
// WebFlux: @ImportHttpServices(group = "payments", types = [PaymentApi::class], clientType = HttpServiceGroup.ClientType.WEB_CLIENT)
class HttpClientsConfig
```

- Scan alternatives: `basePackages` / `basePackageClasses` pick up every `@HttpExchange` interface in a package.
- Default client type is blocking `RestClient`; set `clientType = WEB_CLIENT` for reactive/coroutine interfaces and include the WebClient starter.
- Per-group customization (status handlers, interceptors, filters) via a group configurer bean:

```kotlin
@Bean
fun paymentsRestClientConfigurer(oauth: OAuth2ClientHttpRequestInterceptor) =
    RestClientHttpServiceGroupConfigurer { groups ->
        groups.filterByName("payments").forEachClient { _, builder ->
            builder.requestInterceptor(oauth)
        }
    }
// WebFlux: WebClientHttpServiceGroupConfigurer { groups -> ... builder.filter(...) }
```

Starters (Boot 4 modular): `spring-boot-starter-restclient` for RestClient, `spring-boot-starter-webclient` for WebClient (confirm names for your Boot version).

## 5. Registration: Spring Boot 3.x (manual proxy factory)

`@ImportHttpServices` is not available in Boot 3. Build the proxy from the auto-configured builder, one `@Bean` per interface, in a `@Configuration` inside the data layer:

```kotlin
@Configuration
class PaymentHttpConfig {

    @Bean
    internal fun paymentApi(builder: RestClient.Builder, props: PaymentProperties): PaymentApi {
        val client = builder.baseUrl(props.baseUrl).build()   // timeouts: see section 6
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build().createClient<PaymentApi>()
    }
}
// WebFlux: HttpServiceProxyFactory.builderFor(WebClientAdapter.create(webClientBuilder.baseUrl(...).build()))
```

Always start from the injected `RestClient.Builder`/`WebClient.Builder` (never `RestClient.create()`/`WebClient.create()`) so Boot's message converters/codecs (kotlinx.serialization), observability, and customizers apply.

## 6. Configuration: URLs, timeouts, headers

Boot 4:

```yaml
spring:
  http:
    clients:                       # global transport defaults
      connect-timeout: 2s
      read-timeout: 5s
    serviceclient:
      payments:                    # group name must match @ImportHttpServices(group = ...)
        base-url: ${PAYMENTS_BASE_URL}
        read-timeout: 10s
        default-header:
          Accept: application/json
```

- **Timeouts are mandatory** (connect and read) globally and per group. No infinite defaults.
- Boot 3.x: set base URL from your own `@ConfigurationProperties` and configure timeouts through Boot's HTTP client settings (`spring.http.client.*` on 3.4+) or the `RestClient`/`WebClient` builder; confirm property names for your exact version.
- Base URLs come from configuration/env (Kubernetes service DNS, gateway, or service discovery). **Never** from user input (SSRF). If the project uses Spring Cloud LoadBalancer, use its `@LoadBalanced` `RestClient.Builder`/`WebClient.Builder`, not `RestTemplate`.

## 7. Wrapping with a port adapter

The adapter implements the domain port, maps DTOs, **translates transport errors to domain errors**, and carries resilience.

```kotlin
@Component
internal class PaymentGatewayClient(private val api: PaymentApi) : PaymentGateway {

    @CircuitBreaker(name = "payments")                 // Resilience4j, or Spring Framework 7 core resilience (@Retryable)
    override fun charge(request: ChargeRequest): ChargeResult =
        try {
            api.charge(request.toBody(), idempotencyKey = request.id.toString()).toDomain()
        } catch (e: HttpClientErrorException.UnprocessableEntity) {
            throw PaymentRejected(request.id, e)
        } catch (e: HttpClientErrorException.NotFound) {
            throw PaymentNotFound(request.id, e)
        } catch (e: RestClientException) {             // 5xx, timeouts (ResourceAccessException), I/O
            throw PaymentUnavailable(e)
        }
}
```

- WebClient/coroutines: catch `WebClientResponseException.*` (HTTP errors) and `WebClientRequestException` (I/O, timeout); always rethrow `CancellationException`.
- Never let `RestClientException`/`WebClientResponseException` escape the adapter.
- Default status handlers throw on 4xx/5xx. Customize per group with `defaultStatusHandler` in the group configurer only for uniform behavior across the whole interface.
- **Retries only for idempotent calls** (GET/PUT/DELETE, or POST with an `Idempotency-Key`), with backoff + jitter and a bounded budget. A timeout does not prove the server did nothing.
- Add a circuit breaker/bulkhead per downstream (Resilience4j, or the core resilience annotations of Spring Framework 7 if the project uses them; confirm they are enabled). Aspects need open classes: keep the `kotlin-spring` plugin on.
- Treat downstream calls inside a DB transaction as a smell (section 8 of `SKILL.md`).

## 8. Authentication and header propagation

- **Service identity**: use OAuth2 **client credentials** for service-to-service calls (Spring Security's `OAuth2ClientHttpRequestInterceptor` for RestClient; `ServerOAuth2AuthorizedClientExchangeFilterFunction` for WebClient), attached through the group configurer. Confirm class names for your Spring Security version.
- **Never forward the inbound `Authorization` header to an arbitrary or third-party destination.** Token relay is allowed only to explicitly trusted internal services, configured per group.
- Propagate correlation/trace ids via the Boot-provided builders (Micrometer observation adds trace headers automatically). Do not hand-roll header copying unless required.
- Secrets/credentials only from env/secret manager; never in code or git.
- Do not log request/response bodies or auth headers; log method, target service, status, duration.

## 9. Testing

Test the **real proxy** against a fake server; test use cases against a fake of the domain port (no HTTP).

```kotlin
class PaymentGatewayClientTest {
    private val builder = RestClient.builder().baseUrl("http://payments.test")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val api = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
        .build().createClient<PaymentApi>()
    private val gateway = PaymentGatewayClient(api)

    @Test
    fun `maps 422 to PaymentRejected`() {
        server.expect(requestTo("http://payments.test/api/v1/charges"))
            .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY))
        assertThrows<PaymentRejected> { gateway.charge(aChargeRequest()) }
    }
}
```

- WebClient/coroutines: use WireMock or `MockWebServer` and `runTest`.
- Cover: success mapping, 404, 4xx business rejection, 5xx, timeout, malformed body (`SerializationException`), idempotency header present, retry/circuit-breaker behavior.
- Add consumer-driven contract tests (Spring Cloud Contract / Pact) for critical service boundaries.
- Spring-level tests of your own endpoints use `MockMvc`/`WebTestClient` (or `RestTestClient` on Framework 7), **not `TestRestTemplate`**.

## 10. Rules and forbidden patterns

- **MUST** call other services through `@HttpExchange` interfaces over `RestClient` (MVC) or `WebClient` (WebFlux).
- **MUST NOT** use `RestTemplate`, `RestTemplateBuilder`, `TestRestTemplate`, or `@LoadBalanced RestTemplate`; **MUST NOT** use `java.net.http.HttpClient`, `HttpURLConnection`, Apache `HttpClient`, or OkHttp directly for service calls; **MUST NOT** add Feign for new clients.
- **MUST NOT** write imperative `restClient.get().uri(...).retrieve()` / `webClient.post()...` chains in adapters or use cases when an `@HttpExchange` method can express the call. Direct `RestClient`/`WebClient` use is limited to builders/customizers in configuration, or a documented exception (e.g. SSE/streaming protocol not expressible declaratively), with a comment explaining why.
- **MUST** keep the interface and wire DTOs in `data`, wrapped by an adapter that implements a domain port; **MUST NOT** inject an `@HttpExchange` interface into a use case or controller.
- **MUST** build clients from injected builders/group registration; **MUST** set connect and read timeouts; **MUST** translate transport errors to domain errors.
- **MUST** use `@Serializable` DTOs (kotlinx) for request/response bodies.
- **MUST NOT** take base URLs from user input; **MUST NOT** forward end-user tokens to untrusted destinations.
- **SHOULD** use `suspend`/`Flow` interface methods on WebClient groups in coroutine services; **SHOULD NOT** expose `Mono`/`Flux` outside the adapter.
