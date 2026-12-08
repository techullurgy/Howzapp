# Security: Kotlin DSL (SecurityFilterChain / SecurityWebFilterChain)

**Rule:** configure Spring Security with the **Kotlin DSL** (`http { ... }`), not Java-style chained builders or the removed `WebSecurityConfigurerAdapter`. Security config lives in the `controller` layer (or `config`/`app`), never in `domain` or `data`.

## Contents
1. Servlet (Spring MVC)
2. Reactive (WebFlux)
3. Custom filters
4. Method security and ownership checks
5. Passing the user into the domain
6. CORS, CSRF, headers
7. Rules

## 1. Servlet (Spring MVC): `HttpSecurity` DSL

```kotlin
import org.springframework.security.config.annotation.web.invoke   // REQUIRED for http { }

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity, jwtConverter: JwtAuthenticationConverter): SecurityFilterChain =
        http {
            csrf { disable() }                                   // stateless token API only
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
            cors { }                                             // uses CorsConfigurationSource bean
            authorizeHttpRequests {
                authorize("/actuator/health/**", permitAll)
                authorize("/v3/api-docs/**", hasAuthority("SCOPE_docs"))
                authorize(HttpMethod.GET, "/api/v1/public/**", permitAll)
                authorize("/api/v1/admin/**", hasRole("ADMIN"))
                authorize(anyRequest, authenticated)             // default-deny
            }
            oauth2ResourceServer { jwt { jwtAuthenticationConverter = jwtConverter } }
            exceptionHandling {
                authenticationEntryPoint = problemDetailEntryPoint
                accessDeniedHandler = problemDetailAccessDenied
            }
        }
}
```

- `http { }` returns the `SecurityFilterChain`; the lambda body is the configuration. No `.and()` chains.
- Order `authorize` rules from most specific to least; end with `anyRequest, authenticated`.
- Multiple chains: add `@Order` and `securityMatcher("/api/**")` inside `http { }`.

## 2. Reactive (WebFlux): `ServerHttpSecurity` DSL

```kotlin
import org.springframework.security.config.web.server.invoke       // REQUIRED for http { }

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
class SecurityConfig {

    @Bean
    fun springSecurityFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain =
        http {
            csrf { disable() }
            authorizeExchange {
                authorize("/actuator/health/**", permitAll)
                authorize("/api/v1/admin/**", hasRole("ADMIN"))
                authorize(anyExchange, authenticated)            // default-deny
            }
            oauth2ResourceServer { jwt { } }
            cors { }
        }
}
```

Use `@EnableReactiveMethodSecurity` (not `@EnableMethodSecurity`) with WebFlux. `@PreAuthorize` works on `suspend` functions in this setup.

## 3. Custom filters

Servlet (`OncePerRequestFilter`), registered through the DSL with the reified helpers:

```kotlin
http {
    addFilterBefore<UsernamePasswordAuthenticationFilter>(TenantFilter())
    addFilterAfter<BearerTokenAuthenticationFilter>(AuditFilter())
}
```

WebFlux: prefer the coroutine-friendly base class:

```kotlin
@Component
class CorrelationIdFilter : CoWebFilter() {
    override suspend fun filter(exchange: ServerWebExchange, chain: CoWebFilterChain) {
        val id = exchange.request.headers.getFirst("X-Correlation-Id") ?: UUID.randomUUID().toString()
        exchange.response.headers.set("X-Correlation-Id", id)
        withContext(MDCContext(mapOf("correlationId" to id))) { chain.filter(exchange) }
    }
}
```

(`MDCContext` is from `kotlinx-coroutines-slf4j`.) Filters do cross-cutting HTTP concerns only; no business logic.

## 4. Method security and ownership checks

- Coarse authorization (role/scope) at the edge: `@PreAuthorize("hasRole('ADMIN')")` on controller methods or via the DSL.
- **Resource ownership is a business rule** and belongs in the use case using the domain `Actor`:

```kotlin
fun cancel(id: OrderId, actor: Actor) {
    val order = orders.findById(id) ?: throw OrderNotFound(id)
    if (order.customerId != actor.customerId && !actor.hasRole("ADMIN")) throw Forbidden("order")
    // ...
}
```
- Verify ownership on **every** read/write by id (prevents IDOR). Never trust client-supplied user ids, roles, or prices.

## 5. Passing the user into the domain

`domain` must not import Spring Security. Define `Actor` in the domain, build it in the controller layer.

```kotlin
// domain
data class Actor(val id: UserId, val roles: Set<String>) { fun hasRole(r: String) = r in roles }

// controller/security  (servlet)
class ActorArgumentResolver : HandlerMethodArgumentResolver {
    override fun supportsParameter(p: MethodParameter) = p.parameterType == Actor::class.java
    override fun resolveArgument(p: MethodParameter, mav: ModelAndViewContainer?, req: NativeWebRequest, f: WebDataBinderFactory?): Any {
        val auth = SecurityContextHolder.getContext().authentication as JwtAuthenticationToken
        return Actor(UserId(UUID.fromString(auth.token.subject)), auth.authorities.map { it.authority.removePrefix("ROLE_") }.toSet())
    }
}
```

WebFlux: implement `HandlerMethodArgumentResolver` from `org.springframework.web.reactive.result.method` and read `ReactiveSecurityContextHolder.getContext().awaitSingle()` (via `kotlinx-coroutines-reactor`), or accept `@AuthenticationPrincipal jwt: Jwt` in the controller and map with `jwt.toActor()`.

## 6. CORS, CSRF, headers

- **CORS**: explicit origin allow-list from properties (`CorsConfigurationSource` bean). Never `*` with credentials.
- **CSRF**: disable **only** for stateless token APIs. Cookie/session browser apps keep CSRF enabled.
- Keep Spring Security's default security headers; customize via `headers { }` in the DSL, don't disable wholesale.
- Passwords: `PasswordEncoder` bean (`PasswordEncoderFactories.createDelegatingPasswordEncoder()` or Argon2/BCrypt). Never store or log plaintext.

## 7. Rules

- **MUST** default-deny and permit explicitly.
- **MUST** use the Kotlin DSL; **MUST NOT** use `WebSecurityConfigurerAdapter` or deprecated `antMatchers`/`.and()`.
- **MUST** import the DSL `invoke` extension (otherwise `http { }` fails to compile or resolves incorrectly).
- **MUST NOT** put secrets, signing keys, or issuer URIs in code; externalize via properties/env (`spring.security.oauth2.resourceserver.jwt.issuer-uri`).
- **MUST NOT** log tokens, passwords, or full auth headers; mask PII.
- Expose only required Actuator endpoints and secure the rest (or use a separate management port).
- Return the project's RFC 9457-shaped `ApiProblem` (kotlinx `@Serializable`, `application/problem+json`) for 401/403 from the entry point and access-denied handler, encoded with the injected `Json`, so errors match the rest of the API (see `serialization-kotlinx.md` §6).
- Service-to-service calls use client-credentials service identity attached to the declarative HTTP client group; never forward the inbound user token to untrusted destinations (see `http-clients-declarative.md` §8).
- Test security: `@WebMvcTest`/`@WebFluxTest` with `spring-security-test` (`@WithMockUser`, `jwt()` request post-processor / `mockJwt()`), covering 401, 403, and the happy path for each protected route.
