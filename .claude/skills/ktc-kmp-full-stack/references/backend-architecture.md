# Backend Architecture (Spring Boot WebFlux + coroutines microservices)

Decision records `D-BE-nn`. Detailed Spring code rules (persistence adapters, `@HttpExchange` clients, security DSL,
messaging code, serialization, testing) are in `spring/` (the bundled `spring-boot-kotlin-clean-architecture` rules); the
decisions here take precedence on layering and naming.

## D-BE-01: Stack

Spring Boot 4.2 **WebFlux + Kotlin coroutines** (suspend controllers, `Flow`), Spring Cloud 2026.0 (Gateway, Stream),
Kafka through Spring Cloud Stream, R2DBC + Postgres, Flyway, Redis (gateway rate limits, realtime registry), S3 (media),
kotlinx.serialization only (no Jackson), JWT RS256 with JWKS. Built with the Kotlin Toolchain, same repo as the client.

## D-BE-02: Services own their data

| Service | Owns | Storage |
|---|---|---|
| gateway | one public host, JWT check, rate limits, routing, `/ws` pass-through | Redis |
| auth | sign-in codes, rotating refresh tokens, JWKS | Postgres |
| user | profiles, contacts, privacy, presence | Postgres |
| conversation (incl. sync) | conversations, messages, acks, reactions, stars, polls, catch-up sync | Postgres |
| status | statuses, views, 24 h expiry, its own contact projection | Postgres |
| media | presigned uploads, commit, clean-up | S3 + Postgres |
| realtime | websocket connections, delivery of server events, online/offline | Redis |

A service never reads another's tables. If a service needs another's data on a hot path, it keeps a **projection**
updated by events (status keeps the contact graph from `user.events`) instead of a synchronous call.

## D-BE-03: Four modules per service, shared platform modules

```
<backend>/platform/   platform-domain  platform-web  platform-security  platform-messaging  platform-r2dbc  platform-testing
<backend>/<service>/  <service>-service-domain  -controller  -data  -app
<backend>/gateway/    gateway-service-app
```

Module names carry `-service` (module names are global; `auth-data` is a client module). Packages
`com.<org>.<app>.server.<service>.{domain,controller,data}` and the app at `…server.<service>`.

## D-BE-04: The dependency rule (enforced by modules and ArchUnit)

`controller → domain ← data`; only `app` sees all three.

| Layer | Contains | Must not use |
|---|---|---|
| domain | models, value objects, errors (`XxxErrors.kt`), ports (`port/Ports.kt`), use cases (`usecase/`) as `@Service` with `suspend` functions | web, persistence, messaging, security, Reactor, JSON libraries (only `@Service`, `@Transactional`, SLF4J) |
| controller | `rest/` controllers + `XxxMappers.kt` (contract DTO ↔ domain, request validation), `messaging/` consumers, `scheduling/` lifecycles | data |
| data | `r2dbc/` repositories, stored JSON types, `messaging/` notifiers/publishers, outbound HTTP clients | controller |
| app | `@SpringBootApplication`, `config/XxxConfiguration` wiring, `application.yaml`, Flyway migrations, Kafka bindings | business logic |

Each layer applies its template: `base` + `base-server` on every backend module, then `server-domain`,
`server-controller`, `server-data` or `server-app`; apps using Kafka add `server-kafka`.

## D-BE-05: Ports and use cases

- Ports are interfaces in the domain, named by capability (`StatusRepository`, `ViewRepository`, `ContactGraph`,
  `StatusNotifier`, `AccessTokenIssuer`, `SignInCodeSender`), all `suspend`/`Flow`.
- Use cases are `@Service` classes grouping one aggregate's operations (`StatusService.feed/create/view/viewers/delete`),
  taking the caller as `actor: Actor` and `Clock`/`IdGenerator` ports from `platform-domain`.
- Transactions on the use case (`@Transactional`); `noRollbackFor = [DomainException::class]` when a failure must still
  persist (counting a wrong sign-in code).
- Swapping a datastore/broker = a new adapter in `data` + wiring in `app` (the conversation store is Postgres behind
  `MessageRepository`, replaceable by Cassandra without touching domain or controller).

## D-BE-06: Errors are domain kinds mapped once

`platform-domain.DomainException` has fixed kinds (`NotFound`, `Conflict`, `Forbidden`, `RuleViolation`, `InvalidInput`,
`Unauthenticated`, `Expired`, `RateLimited`); services subclass a kind with a stable dotted `code`
(`status.not_found`, `chat.edit_window_passed`). `platform-web.ApiExceptionHandler` maps kinds to 404/409/403/422/400/
401/410/429 as RFC 9457 `ApiProblem` (`application/problem+json`); validation → 400 `request.invalid` with field errors;
unreadable body → 400 `request.malformed`; anything else → 500 `internal`, logged once, no internals. The client maps
codes to typed errors.

Resources the caller may not see answer **404, not 403**, so ids can't be probed (not a member of the conversation,
not a mutual contact of the status owner).

## D-BE-07: Security

- Auth service issues RS256 access tokens (`iss`, `sub`, `iat`, `exp`, `jti`, `kid`, extra claims like `phone_number`)
  and rotating refresh tokens grouped in a family; reusing a refresh token revokes the whole session. Codes and refresh
  tokens are stored only as SHA-256, compared in constant time.
- `platform-security`: default-deny resource server (bearer JWT from `jwk-set-uri`), stateless; handlers take
  `actor: Actor` (the JWT subject) through an argument resolver and `@TokenClaim("name")` for claims. Public paths via
  `<app>.security.public-paths`.
- The gateway validates tokens and rate-limits sign-in on Redis; services validate the forwarded token again.

## D-BE-08: Messaging

- Events go over Kafka via Spring Cloud Stream, each in an `EventEnvelope(id, type, key, occurredAt, payload)` keyed by
  the user it concerns (header `eventKey` for partitioning).
- Topics, event types and payloads are declared once in `platform-messaging` (`Topics`, `EventTypes`, payload classes).
- Publishers implement a domain port over `StreamBridge`; consumers are `envelopeConsumer { envelope -> … }` beans that
  run the suspending handler; failures retry then dead-letter; consumer groups per service.
- **Consumers skip unknown types**, so producers can add types. Handlers are idempotent (replays change nothing).
- Push to clients: any service publishes `realtime.delivery` on `realtime.outbound` carrying a contract `ServerToClient`
  event encoded with the contract's `WebSocketJson`.
- Toolchain workaround: `server-kafka` excludes `lz4-java` (unresolvable metadata), so never use `compression.type=lz4`.

## D-BE-09: Persistence

- R2DBC through `DatabaseClient` with plain SQL that runs on both Postgres and H2 (PostgreSQL mode): `ON CONFLICT DO
  NOTHING` without a target, conditional `UPDATE … WHERE` for one-time use and "newer wins", `UPDATE … +1` then `SELECT`
  for sequence allocation inside the transaction. Helpers in `platform-r2dbc` (`Instant.toDb()`, typed row readers,
  `bindNullable`).
- Flyway migrations `db/migration/V<n>__<service>_<what>.sql` in the service; idempotency through unique constraints
  (owner + batch id, direct-chat key).
- Variable-shape content is stored as the data layer's own JSON type (`StoredStatusContent`), not the API DTO.
- Postgres was chosen over Cassandra for messages because adapters can be tested on H2 without Docker; the port keeps
  the option open.

## D-BE-10: Realtime scales by instance channels

Realtime keeps `user → instance` in Redis and listens on **one channel per instance** (not per user). Deliveries for a
user are relayed to the instances holding their connections; first/last connection across devices and instances emits
online/offline events; slow clients are closed (bounded queue); dead instances are swept.

## D-BE-11: Configuration

Each app reads env vars with local defaults: `<SERVICE>_DB_R2DBC_URL`, `_JDBC_URL` (Flyway), `_USER`, `_PASSWORD`,
`KAFKA_BROKERS`, `AUTH_JWKS_URI`, `AUTH_JWT_ISSUER`, `PORT` (one fixed port per service). Shared defaults come from a
platform YAML every app imports (`<app>-platform.yaml`: JSON ignores unknown keys, graceful shutdown, health probes,
actuator health/info/prometheus).

## D-BE-12: Testing per service

| Module | Tests |
|---|---|
| domain | use cases with in-memory fakes in `test/fakes` and a fixed `Clock` |
| controller | `WebTestClient` bound to the controller + `ApiExceptionHandler`, contract DTO JSON, error codes; consumer tests (unknown types skipped) |
| data | H2 in PostgreSQL mode with the **real** Flyway migration (`TestDatabase.create("db/migration/V1__….sql")`); messaging adapters decode with the client's own `WebSocketJson` |
| app | the whole service: H2 + Flyway + Spring Cloud Stream test binder (+ stand-ins for S3/other services), tokens from a test key |
| every service | one ArchUnit test: `ArchitectureRules.check("com.<org>.<app>.server.<service>")` (layering, no Jackson, no `RestTemplate`, no `runBlocking`, no field injection) |

Docker is not run locally. Infrastructure-specific tests (real Redis, Postgres, Kafka via Testcontainers) run only when
an env var is set, i.e. in CI. Run one service's tests with `./kotlin test -m <service>-service-domain` etc.

## D-BE-13: Phased delivery

Build platform modules first, then auth + gateway, then one service per phase; record each phase's status, routes,
layers and tests in `knowledge-base/backend.md` and open items in `todos/todo-backend.md` (grouped by service).
