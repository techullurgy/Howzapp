# Backend (`howzapp-new-backend/`)

The production backend: Spring Boot 4.2 **WebFlux + Kotlin coroutines** microservices, built with Gradle,
speaking the `howzapp-common` contract (the same one the app and `howzapp-fake-server` use). It replaces
`howzapp-backend/` (old, disabled; kept for reference only — its logic may be changed freely).

Coding standard: the `spring-boot-kotlin-clean-architecture` skill (`.claude/skills/`). Open work: `todos/todo-backend.md`.

## Services

| Service | Owns | Storage | Client routes |
|---|---|---|---|
| gateway (Spring Cloud Gateway) | one host, JWT check, rate limits, routing, `/ws` pass-through | Redis (rate limits) | all |
| auth | phone sign-in codes, access/refresh tokens (rotating), JWKS | Postgres (R2DBC) | `/auth/code/request`, `/auth/code/verify`, `/auth/refresh`, `/auth/logout` |
| user | profiles, contacts, privacy, presence | Postgres (R2DBC) | `/me`, `/me/profile`, `/me/privacy`, `/contacts`, `/users/query`, `/presence/query` |
| conversation (incl. sync) | conversations, groups, messages, acks, reactions, stars, polls, catch-up sync | Postgres (R2DBC; see below why not Cassandra) | `/api/v1/conversations*`, `/api/v1/sync/handshake`, `/api/v1/sync/conversation` |
| status | statuses, views, viewers, 24 h expiry | Postgres (R2DBC) | `/api/v1/status*` |
| media | presigned uploads, commit, clean-up of abandoned uploads | S3 or compatible (files), Postgres (R2DBC, uploads) | `/signing-url`, `/commit` |
| realtime | websocket connections, delivery of server events, online/offline events | Redis (connection registry, relay between instances) | `/ws` |

Sync was merged into conversation (both read the same message store). Events between services go over Kafka through
Spring Cloud Stream, each in an `EventEnvelope` keyed by the user it concerns. Topics, types and payloads are declared
once in platform-messaging (`events/IntegrationEvents.kt`: `Topics`, `EventTypes`, payload classes):

| Topic | Type → payload | Producer → consumers |
|---|---|---|
| `auth.events` | `auth.account-created` → `AccountCreatedEvent(userId, phone, createdAt)` | auth → user, conversation |
| `user.events` | `user.contact-added` / `user.contact-removed` → `ContactChangedEvent(ownerId, contactId, at)` | user → status |
| `realtime.connections` | `realtime.user-connection` → `UserConnectionEvent(userId, online, at)` | realtime → user, conversation |
| `realtime.outbound` | `realtime.delivery` → `RealtimeDelivery(recipientId, event)`: a `howzapp-common` `ServerToClient` event encoded with `WebSocketJson` (the app's own decoder, so the `type` discriminator matches) | any service → realtime |

Services may add `conversation.*` and `status.*` topics later. Consumers skip types they don't know, so producers can add types.
Realtime keeps `user → instance` in Redis and listens on one channel per instance (not one per user, as the old
backend did), so it scales horizontally (see "Realtime service"). Status keeps its own contact projection from `user.events` instead of
calling user on every feed request.

## Module layout

```
howzapp-new-backend/
  platform/  platform-domain  platform-web  platform-security  platform-messaging  platform-r2dbc  platform-testing
  <service>/ <service>-service-domain  <service>-service-controller  <service>-service-data  <service>-service-app
  gateway/   gateway-service-app
```

Module names are global in the build, so service modules carry `-service` (`auth-service-data`, not `auth-data`,
which is a frontend module).

Dependency rule (enforced by module dependencies and by ArchUnit): `controller → domain`, `data → domain`, only `app`
sees all three; `domain` uses no web/persistence/messaging/security/Reactor/JSON library (only `@Service` /
`@Transactional`). Use cases and ports are `suspend` / `Flow`. JSON is kotlinx.serialization only (no Jackson).
Request/response DTOs come from `howzapp-common`; since that is a multiplatform library they carry no Bean Validation
annotations, so requests are validated in the controller mappers.

Every module applies `base` + `base-server`, then its layer template (`server-domain`, `server-controller`,
`server-data`, `server-app`); apps that use Kafka add the Kafka binder and an exclusion of the optional
`lz4-java` codec (kept from the earlier setup — so never set `compression.type=lz4`). Versions: Spring Boot 4.2.0 (`base-server`), Spring Cloud 2026.0.0, AWS SDK, MockK,
ArchUnit (`libs.versions.toml`). Every library is a catalog alias (`libs.…`); Spring, R2DBC, Postgres, Flyway, H2,
Redis and AWS S3 entries carry no version, which comes from the Spring Boot / Spring Cloud / AWS SDK BOMs.

## Platform modules (phase 0, done)

| Module | Package `com.techullurgy.howzapp.server.platform.` | Contents |
|---|---|---|
| platform-domain | `domain` | `DomainException` (fixed kinds `NotFound`, `Conflict`, `Forbidden`, `RuleViolation`, `InvalidInput`, `Unauthenticated`, `Expired`, `RateLimited`; services extend a kind with a stable `code`), `UserId` (`UserId.parse` for ids from requests/messages: malformed → `InvalidUserId`, 400 `request.user_id_invalid`), `Actor`, `Clock` and `IdGenerator` ports |
| platform-web | `web.error`, `web.config` | `ApiProblem` (RFC 9457 shape, `application/problem+json`), `ApiExceptionHandler` (domain kind → 404/409/403/422/400/401/410/429; validation → 400 `request.invalid` with field errors; unreadable body → 400 `request.malformed`; anything else → 500 `internal`, logged once, no internals), default `Clock`/`IdGenerator` beans, and `howzapp-platform.yaml` (shared app defaults every app imports: kotlinx JSON ignores unknown keys like `HttpJson`, graceful shutdown, health probes, actuator health/info/prometheus). Auto-configured |
| platform-security | `security` | Default-deny resource server (bearer JWT via `spring.security.oauth2.resourceserver.jwt.jwk-set-uri`; open: actuator health/info and `howzapp.security.public-paths`), stateless; `ActorArgumentResolver` so handlers take `actor: Actor` (JWT subject) and `TokenClaimArgumentResolver` for `@TokenClaim("name") value: String?` (a claim of the access token, null when absent). Auto-configured; a service may declare its own `SecurityWebFilterChain`. Services set `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` (auth's JWKS) and `issuer-uri` (`https://auth.howzapp`, only compared) |
| platform-messaging | `messaging` | `EventEnvelope(id, type, key, occurredAt, payload)` as `ByteArray` JSON (`MessagingJson`, tolerant of unknown fields), `EventPublisher` / `StreamEventPublisher` over `StreamBridge` (key in header `eventKey` for partitioning), `envelopeConsumer { envelope -> … }` for consumer beans (decodes, runs the suspending handler on the binder's listener thread; the offset is committed after it returns, a failure retries and then dead-letters), and the shared integration events (above). Auto-configured when Spring Cloud Stream is active; the Kafka binder is added by each app |
| platform-r2dbc | `r2dbc` | Helpers for R2DBC adapters that behave the same on Postgres and H2: `Instant.toDb()` (UTC `OffsetDateTime`), typed row readers (`instant`, `instantOrNull`, `string`, `stringOrNull`, `boolean`, `int`, `long`), `bindNullable`. Exports `spring-r2dbc` and `r2dbc-spi` |
| platform-testing | `testing` | `ArchitectureRules` (layering, no Jackson, no `RestTemplate`, no `runBlocking`, no field injection) over `productionClasses` (skips the toolchain's `…jvmTest/kotlin-output` test classes); a service runs `ArchitectureRules.check("com.techullurgy.howzapp.server.<service>")` in one test. `r2dbc.TestDatabase.create("db/migration/V1__….sql")`: a fresh in-memory H2 (PostgreSQL mode) with a service's real migrations, for data tests. Used only from `test-dependencies:` |

## Auth service (phase 1, done)

Package `com.techullurgy.howzapp.server.auth`. Routes are public (no bearer); errors are `ApiProblem`s with the status
codes the app's `toSignInError()` expects.

| Route | Behaviour |
|---|---|
| `POST /auth/code/request` `SignInCodeRequest(phone)` | E.164 check (400 `auth.phone_invalid`); a new code replaces the old one; 429 `auth.code_resend_too_soon` before `resend-after` (30 s); → `SignInCodeResponse(resendAfterSeconds)` |
| `POST /auth/code/verify` `VerifySignInCodeRequest(phone, code)` | no/expired code (10 min) → 410 `auth.code_expired`; wrong → 401 `auth.code_wrong`; the 5th wrong code drops it → 429 `auth.code_too_many_attempts`; success creates the account on first sign-in (publishes `auth.account-created`) → `AuthResponse(userId, accessToken, refreshToken, isNewUser)` |
| `POST /auth/refresh` `RefreshTokenRequest` | uses up the token and returns the next pair of the same session (family); unknown/expired/revoked → 401 `auth.refresh_invalid`; a token used twice revokes the whole session → 401 |
| `POST /auth/logout` `LogoutRequest` | revokes the session; unknown tokens ignored → 204 |
| `GET /.well-known/jwks.json` | the public RS256 key set |

Layers:
- **domain** (`auth-service-domain`): `PhoneNumber` (E.164, `masked()` for logs), `Account`, `SignInChallenge` (code
  hash, sent/expiry, failed attempts), `RefreshToken` (hash, family, used/revoked), `Session`, `AuthPolicy`; errors in
  `AuthErrors.kt`; ports `AccountRepository`, `SignInChallengeRepository`, `RefreshTokenRepository`, `AccessTokenIssuer`,
  `SignInCodeSender`, `SecretGenerator`, `AuthEventPublisher`; use cases `SignInService` (request/verify),
  `SessionService` (refresh/logout), `SessionIssuer`. Codes and refresh tokens are stored only as SHA-256, compared in
  constant time. `verifyCode` and `refresh` are `@Transactional(noRollbackFor = [DomainException::class])`: counting a
  wrong code and revoking a reused session must persist although the call then fails.
- **data** (`auth-service-data`): R2DBC repositories over `DatabaseClient` (plain SQL that runs on Postgres and on H2 in
  PostgreSQL mode: `ON CONFLICT DO NOTHING` without a target, conditional `UPDATE` for one-time use), Flyway schema
  `db/migration/V1__auth_schema.sql` (`accounts`, `sign_in_challenges`, `refresh_tokens`), `SigningKeys` (RSA from a
  PKCS#8 PEM, or generated for local runs) + `JwtAccessTokenIssuer` (RS256; `iss`, `sub`, `iat`, `exp`, `jti`; `kid`
  header), `SecureSecretGenerator`, `LoggingSignInCodeSender` (dev: logs the code, phone masked),
  `StreamAuthEventPublisher` (`auth.account-created` → binding `authEvents`, topic `auth.events`, payload
  `AccountCreatedEvent(userId, phone, createdAt)`). Access tokens carry the `phone_number` claim (user's `/me` uses
  it when the account event has not arrived yet).
- **controller** (`auth-service-controller`): `AuthController` (`/auth/*`), `Session.toResponse()`.
- **app** (`auth-service-app`): `AuthServiceApplication`, `AuthProperties` (`howzapp.auth.*`: code length/TTL, resend
  delay, attempts, token TTLs (15 min / 60 days), `jwt.issuer|key-id|private-key-pem|allow-generated-key`,
  `sms.provider`), `AuthConfiguration` (wiring; the service checks its own tokens with its own key), `JwksController`.
  Config by env: `AUTH_DB_R2DBC_URL`, `AUTH_DB_JDBC_URL`, `AUTH_DB_USER`, `AUTH_DB_PASSWORD`, `KAFKA_BROKERS`,
  `AUTH_JWT_PRIVATE_KEY` (required unless `AUTH_JWT_ALLOW_GENERATED_KEY=true`), `AUTH_JWT_ISSUER`, `PORT` (8081).

## User service (phase 2, done)

Package `com.techullurgy.howzapp.server.user`. Every route needs a bearer token; the caller is `Actor` (the JWT
subject). Users are created from auth's `auth.account-created` event, or by the first `GET /me` (from the token's
`phone_number` claim) if that event is late; both paths are idempotent.

| Route | Behaviour |
|---|---|
| `GET /me` | the caller's own `UserDto` (everything visible) |
| `PATCH /me/profile` `UpdateProfileRequest` | only non-null fields change; name 1..25, about ≤ 139, avatar an http(s) url ≤ 2048 (400 `user.display_name_invalid` / `user.about_invalid` / `user.avatar_invalid`); `removeAvatar` wins; pushes `user.updated` to the audience → `UserDto` |
| `GET` / `PUT /me/privacy` `UpdatePrivacyRequest` | `PrivacySettingsDto` (last seen, profile photo, about: `EVERYONE` / `CONTACTS` / `NOBODY`; new users `EVERYONE`); a change re-pushes the profile and presence as each viewer may now see them |
| `GET /contacts` | `ContactsResponse`: the whole list, each user as the caller may see them |
| `POST /contacts` `AddContactRequest(phone?, userId?)` | exactly one of the two (400 `user.contact_request_invalid`); unknown → 404 `user.contact_not_found`; self → 422 `user.contact_self`; idempotent → `UserDto`; publishes `user.contact-added`, tells the caller's devices `contacts.sync_trigger` |
| `DELETE /contacts/{userId}` | 204 (also when not a contact); publishes `user.contact-removed` and `contacts.sync_trigger` when it was one |
| `POST /users/query` `UserQueryRequest` | ≤ 500 ids (400 `user.query_too_large`); unknown ids left out → `UserQueryResponse` |
| `POST /presence/query` `PresenceQueryRequest` | ≤ 500 ids → `PresenceQueryResponse`; `UNKNOWN` when the user's last-seen setting hides it from the caller |

Privacy: "contacts" means the people in the **owner's** list. A user's audience (who gets `user.updated` /
`presence.changed` pushed) is their contacts plus everyone who has them as a contact; each recipient gets their own
view.

Layers:
- **domain** (`user-service-domain`): `User` (`viewFor(viewer, viewerIsContact)`, `mayViewPresence`), `UserView`,
  `PrivacySettings` / `Audience`, `Presence` / `PresenceView` / `PresenceState`, `ProfileChanges`, `Notification`
  (`UserUpdated`, `ContactsChanged`, `PresenceChanged`); errors in `UserErrors.kt`; ports `UserRepository`,
  `ContactRepository`, `PresenceRepository`, `UserNotifier`, `UserEventPublisher`; use cases `UserProvisioning`,
  `ProfileService`, `UserDirectory`, `ContactService`, `PresenceService` (`connectionChanged` ignores late/repeated
  events), `AudienceResolver`.
- **data** (`user-service-data`): R2DBC repositories (`users`, `contacts` with a reverse index, `presence` saved only if
  newer: conditional `UPDATE`, then `INSERT … ON CONFLICT DO NOTHING`), schema `db/migration/V1__user_schema.sql`,
  `StreamUserEventPublisher` (binding `userEvents`), `RealtimeUserNotifier` (binding `realtimeOutbound`, one
  `realtime.delivery` per recipient, `Notification` → `UserServerEvents` / `PresenceServerEvents`).
- **controller** (`user-service-controller`): `ProfileController` (`/me…`), `ContactsController`, `LookupController`
  (`/users/query`, `/presence/query`), `UserMappers.kt`; Kafka consumers `UserEventConsumers` (`accountEvents` →
  `UserProvisioning.ensure`, `connectionEvents` → `PresenceService.connectionChanged`).
- **app** (`user-service-app`): `UserServiceApplication`, `UserConfiguration` (publisher/notifier wiring); bindings
  `accountEvents-in-0` (`auth.events`) and `connectionEvents-in-0` (`realtime.connections`), group `user-service`,
  DLQ on; outputs `userEvents` → `user.events`, `realtimeOutbound` → `realtime.outbound`, keyed by `eventKey`.
  Config by env: `USER_DB_R2DBC_URL`, `USER_DB_JDBC_URL`, `USER_DB_USER`, `USER_DB_PASSWORD`, `KAFKA_BROKERS`,
  `AUTH_JWKS_URI`, `AUTH_JWT_ISSUER`, `PORT` (8082).

## Conversation service (phase 3, done)

Package `com.techullurgy.howzapp.server.conversation` (sync merged in). Every route needs a bearer token; the caller is
`Actor`. A conversation that the caller is not a member of answers 404 `chat.conversation_not_found`, the same as a
missing one. Ids from requests are parsed (`ConversationId` / `MessageId`, ≤ 64 chars; malformed → 400 `chat.id_invalid`).
Changes answer 200 without a body unless noted.

| Route | Behaviour |
|---|---|
| `POST /api/v1/sync/handshake` | `SyncHandshakeResponse`: every conversation of the caller (the client syncs each from its own last seqNo) |
| `POST /api/v1/sync/conversation` `SyncConversationRequest` | messages with `seqNo > lastSeqNo`, ascending, page ≤ 200; records them as *fetched* for the caller; `pendingSyncDto` = incoming messages of the conversation the caller has fetched but not yet acked (≤ 500), so the client can send the missing DELIVERED/READ acks |
| `POST /api/v1/conversations/messages` `NewMessageRequest` | text (non-blank, ≤ 65 536), poll (2..12 options, votes stripped), media/location/… kinds (shape-checked); system messages refused (400 `chat.message_invalid`); `replyTo` must be in the same chat (400 `chat.reply_invalid`); de-duplicated per sender on `localBatchId` (a resend returns the stored message); seqNo allocated under the conversation row lock → `NewMessageResponse`; `chat.sync_trigger` to every participant |
| `POST …/messages/history` `MessageHistoryRequest` | `seqNo < keySeqNo`, newest first (`Long.MAX_VALUE` = newest page) |
| `POST …/messages/acks` `MessageAckRequest` | `DELIVERED` / `READ` (READ also marks delivered; first timestamps kept); `chat.message_updated` to the sender only when the aggregate status changes (DELIVERED / READ once every current recipient is) |
| `POST …/messages/reactions` `MessageReactionRequest` | one per user, emoji ≤ 32, `null` removes; `chat.message_updated` to all |
| `PATCH …/messages` `EditMessageRequest` | own text messages only, within 15 minutes of sending (403 `chat.sender_only`, 422 `chat.not_editable` / `chat.message_deleted` / `chat.edit_window_passed`); sets `edited` |
| `POST …/messages/delete` `DeleteMessageRequest` | own messages, for everyone, within 2 days of sending (422 `chat.delete_window_passed`): content cleared (shown as empty text), reactions dropped |
| `POST …/messages/delete-for-me` `DeleteMessageRequest` | any message, any time: hidden from the caller only (`message_hidden`); their views carry `hiddenForMe` with no content or reactions; only the caller's devices are told |
| `POST …/messages/star` `StarMessageRequest` | per user; only the caller's devices are told |
| `POST …/messages/poll-vote` `PollVoteRequest` | replaces the caller's votes (option ids must exist, 400 `chat.poll_vote_invalid`; 422 `chat.not_poll` / `chat.poll_closed`) |
| `POST …/messages/poll-close` `ClosePollRequest` | the poll's sender; votes kept, `PollMessageDto.closed`; closing again changes nothing |
| `PATCH …/messages/poll` `EditPollRequest` | the poll's sender, open poll, within 15 minutes: question and options (ids keep their votes, new ones get the next unused `option_N`, removed ones lose theirs; 400 `chat.poll_invalid`); sets `edited` |
| `GET /api/v1/conversations` / `GET …/{id}` | `ConversationsResponse` / `ConversationDto` (type, direct peer, title, avatar, participants, admins, `lastSeqNo`, `unreadCount`) |
| `POST /api/v1/conversations/direct` `CreateDirectConversationRequest` | idempotent per user pair (unique `direct_key`, race-safe); self → 422 `chat.self`; unknown user → 404 `chat.user_not_found` |
| `POST /api/v1/conversations/group` `CreateGroupRequest` | 201; title 1..100, ≤ 256 members, avatar an http(s) url; creator is admin; "joined" system messages |
| `PATCH /api/v1/conversations/{id}` `UpdateGroupRequest` | admins only (403 `chat.admin_only`); name/icon system messages |
| `POST …/{id}/participants` `AddParticipantRequest`, `DELETE …/{id}/participants/{userId}` | admins add/remove (anyone may remove themself = leave); full → 422 `chat.group_full`; the last admin leaving hands admin to the earliest joiner |
| `POST` / `DELETE …/{id}/admins/{userId}` | admins promote/demote, with a system message |

Every change that others see sends `chat.sync_trigger` (new messages, system messages) or `chat.message_updated`
(edit, delete, reaction, poll vote, ack) to the participants over `realtime.outbound`. When a user connects
(`realtime.connections`, online) the service sends `chat.delivery_receipt_required` for every message the user fetched
but never acked (≤ 500). The realtime service is expected to send `chat.sync_trigger` itself on connect.

Storage is **Postgres (R2DBC)**, not Cassandra as first planned: Docker isn't run locally and an R2DBC adapter can be
tested on H2; the message store sits behind `MessageRepository` / `ReceiptRepository`, so a Cassandra (or partitioned
Postgres) adapter can replace it without touching domain or controller.

Layers:
- **domain** (`conversation-service-domain`): `Conversation` / `Participant` / `ConversationView`, `Message` /
  `MessageContent` (Text, Poll, System, `Other(kind, body)` for media/location/contact kinds, kept as their API JSON),
  `SystemEvent`, `Reaction`, `Receipt`, `MessageView`, `PendingAck`, `SyncPage`, `ChatNotification` / `ChatEvent`;
  errors in `ConversationErrors.kt`; ports `ConversationRepository`, `MessageRepository`, `ReceiptRepository`,
  `KnownUserRepository`, `ChatNotifier`; use cases `ConversationService`, `MessageService`, `SyncService`,
  `ReceiptService`, `UserRegistry`, with `MessageLog` (append with seqNo + batch de-dup) and `MessageViewer`
  (reactions, star, status for the viewer).
- **data** (`conversation-service-data`): schema `db/migration/V1__conversation_schema.sql` (`conversations` with
  `last_seq_no` and unique `direct_key`, `participants`, `messages` unique on (conversation, seqNo) and (conversation,
  sender, batch), `message_reactions`, `message_stars`, `message_receipts`, `known_users`; `V2__message_hidden.sql`:
  `message_hidden` for delete-for-me); R2DBC repositories
  (`nextSeqNo` = `UPDATE … last_seq_no + 1` then `SELECT` inside the use case's transaction); `StoredContent` (the
  data layer's own JSON for message content); `RealtimeChatNotifier` (binding `realtimeOutbound`, `ChatEvent` →
  `ChatServerEvents`).
- **controller** (`conversation-service-controller`): `SyncController`, `MessagesController`,
  `ConversationsController`, `ContentMappers.kt` / `ChatMappers.kt` (DTO ↔ domain); Kafka consumers
  `ConversationEventConsumers` (`accountEvents` → `UserRegistry`, `connectionEvents` online →
  `ReceiptService.requestMissingReceipts`).
- **app** (`conversation-service-app`): `ConversationServiceApplication`, `ConversationConfiguration` (notifier);
  bindings `accountEvents-in-0` (`auth.events`) and `connectionEvents-in-0` (`realtime.connections`), group
  `conversation-service`, DLQ on; output `realtimeOutbound` → `realtime.outbound`, keyed by `eventKey`. Config by env:
  `CONVERSATION_DB_R2DBC_URL`, `CONVERSATION_DB_JDBC_URL`, `CONVERSATION_DB_USER`, `CONVERSATION_DB_PASSWORD`,
  `KAFKA_BROKERS`, `AUTH_JWKS_URI`, `AUTH_JWT_ISSUER`, `PORT` (8083).

## Realtime service (phase 4, done)

Package `com.techullurgy.howzapp.server.realtime`. Holds the devices' websocket connections and delivers every
service's server events to them; tells the other services when a user comes online or goes offline.

**`/ws`** (one connection per device): the upgrade request needs `Authorization: Bearer <access token>` (the security
filter answers 401 before the upgrade otherwise; the gateway checks it too). The token's subject is the user.
- Server events are text frames in the app's websocket format (`WebSocketJson`, `type` discriminator), forwarded
  exactly as the producing service encoded them.
- On connect the device gets `chat.sync_trigger` and `status.sync_trigger` (it may have missed events while away).
- The server pings every 25 s. It closes the connection with **4001** when the access token expires (the client
  reconnects with a fresh token), **1013** when the device can't keep up (more than 256 queued events; it resyncs on
  reconnect) and **1001** when the instance stops (it reconnects to another one).
- The contract has no client → server events; incoming frames are ignored.

**Connection events:** the user's first live connection anywhere publishes `realtime.user-connection` online, the last
one offline (its time is the last seen), on `realtime.connections`, keyed by user. The user service (presence) and the
conversation service (missing delivery receipts) consume them.

**Deliveries:** every service puts `RealtimeDelivery(recipientId, event)` on `realtime.outbound`. All realtime instances
share the consumer group `realtime-service`, so each delivery is consumed once; the consuming instance looks up the
instances the recipient is connected to, delivers to its own connections and relays to the others. A recipient with no
connection gets nothing (events are hints; the client syncs when it connects).

**Several instances (`howzapp.realtime.cluster: redis`, default):** a connection registry and a relay in Redis, all keys
under the hash tag `{rt}` (one slot on a Redis Cluster, so the scripts can touch several keys):
- `{rt}:instances` (instance → alive-until, Redis server time), `{rt}:conn:<userId>` (connection → instance),
  `{rt}:users:<instance>` (users with a connection there); registering, unregistering, the alive check and the clean-up
  are Lua scripts, so two devices connecting at once can't both (or neither) be "first".
- Each instance has a new id per start, sends a heartbeat every 5 s and counts as dead after 20 s without one. Every
  10 s each instance claims dead instances (each is claimed by one), drops their connections and publishes "offline" for
  users left with none. On shutdown an instance closes its connections and leaves the registry itself.
- Relay: Redis pub/sub, one channel per instance (`{rt}:relay:<instance>`), at most once.
- `cluster: single`: one instance with an in-memory registry and no relay (local runs, tests); set
  `management.health.redis.enabled=false` then.

Layers:
- **domain** (`realtime-service-domain`): `InstanceId`, `LocalInstance`, `ConnectionId`, `Delivery`, `CloseReason`,
  `ClientSession` (a device as the domain sees it); ports `ConnectionRegistry`, `InstanceRelay`,
  `ConnectionEventPublisher`; use cases `SessionHub` (this instance's connections), `ConnectionService`
  (connected/disconnected), `DeliveryRouter` (route, relay, deliver locally), `InstanceMaintenance` (heartbeat, sweep,
  shutdown).
- **data** (`realtime-service-data`): `RedisConnectionRegistry` + `RegistryScripts` + `RedisKeys`, `RedisInstanceRelay`,
  `InMemoryConnectionRegistry`, `LocalOnlyRelay`, `StreamConnectionEventPublisher` (binding `realtimeConnections`).
- **controller** (`realtime-service-controller`): `RealtimeWebSocketHandler` (+ `WebSocketClientSession`, a bounded
  queue per connection), `WebSocketRoutes` (`/ws`), `DeliveryConsumers` (`deliveries` ← `realtime.outbound`),
  `InstanceLifecycle` (first heartbeat before startup; heartbeat, sweep and relay loops; shutdown before the web server's
  graceful shutdown), `RealtimeProperties` (`howzapp.realtime.*`: cluster, send-queue-size, ping-interval,
  heartbeat-interval, instance-timeout, sweep-interval).
- **app** (`realtime-service-app`): `RealtimeServiceApplication`, `RealtimeConfiguration` (Redis or in-memory adapters by
  `howzapp.realtime.cluster`); bindings `deliveries-in-0` (`realtime.outbound`, group `realtime-service`, DLQ on) and
  output `realtimeConnections` → `realtime.connections` keyed by `eventKey`. Config by env: `REDIS_URL`,
  `REALTIME_CLUSTER`, `KAFKA_BROKERS`, `AUTH_JWKS_URI`, `AUTH_JWT_ISSUER`, `PORT` (8086).

## Media service (phase 5, done)

Package `com.techullurgy.howzapp.server.media`. Uploads of chat media, status media and profile photos. The bytes never
pass through the service: it hands out presigned S3 urls, the device uploads straight to the bucket, then commits.
Both routes need a bearer token; the caller is `Actor`. The DTOs are in `howzapp-common` (`SigningUrlResponse`,
`CommitUploadRequest`; the client's `KtorFileUploadClient` and the fake server use them).

| Route | Behaviour |
|---|---|
| `GET /signing-url?sizeBytes=` | `SigningUrlResponse(presignedUrl, publicUrl)`: a presigned `PUT` for exactly `sizeBytes` (1..200 MB, else 400 `media.size_invalid`) with `Content-Type: application/octet-stream`, both signed, so S3 refuses anything else; valid 15 min; at most 100 unfinished uploads per user (429 `media.too_many_uploads`) |
| `PUT <presignedUrl>` | to the bucket, no bearer token (`KtorFileUploadClient` uses its non-auth client) |
| `POST /commit` `CommitUploadRequest(publicUrl)` | 200 without a body; idempotent. The caller's own upload only (others and foreign urls → 404 `media.upload_not_found`); not uploaded yet → 409 `media.not_uploaded`; a file of another size is deleted → 422 `media.size_mismatch`. Allowed until the clean-up removes the upload (url expiry + 1 h) |

Files: object key `uploads/<32 hex>` (an unguessable id), public url = `howzapp.media.public-base-url` + key (a CDN in
front of the bucket, or the bucket's url). The bucket must not be listable; anyone with a url can read the file (like
the fake server). Uploads never committed (cancelled or failed on the device) are removed every 5 minutes once their
grace is over — the row first, the object only if that worked, so a commit racing the clean-up keeps its file; every
instance may run it.

Layers:
- **domain** (`media-service-domain`): `UploadId` (`objectKey`, `fromObjectKey`), `Upload`, `UploadTicket`,
  `UploadPolicy` (max size, url validity, commit grace, open uploads per user); errors in `MediaErrors.kt`; ports
  `UploadRepository`, `ObjectStorage`; use cases `UploadService` (`start`, `commit`), `UploadJanitor` (`sweep`).
- **data** (`media-service-data`): `R2dbcUploadRepository` (schema `db/migration/V1__media_schema.sql`, table
  `uploads`; conditional `UPDATE` / `DELETE … WHERE committed_at IS NULL` decide commit vs. clean-up),
  `S3ObjectStorage` (AWS SDK v2: `S3Presigner` for the `PUT`, `S3AsyncClient` `headObject` / `deleteObject`; only plain
  keys under the public base url are accepted back).
- **controller** (`media-service-controller`): `UploadController` (`/signing-url`, `/commit`), `UploadCleanupSchedule`
  (a `SmartLifecycle` loop around `UploadJanitor`).
- **app** (`media-service-app`): `MediaServiceApplication`, `MediaProperties` (`howzapp.media.*`), `MediaConfiguration`
  (policy, credentials — static keys or the AWS default chain —, S3 client and presigner, storage, schedule). Config by
  env: `MEDIA_DB_R2DBC_URL`, `MEDIA_DB_JDBC_URL`, `MEDIA_DB_USER`, `MEDIA_DB_PASSWORD`, `MEDIA_BUCKET`, `MEDIA_REGION`,
  `MEDIA_PUBLIC_BASE_URL`, `MEDIA_S3_ENDPOINT` + `MEDIA_S3_PATH_STYLE` (MinIO; the endpoint is also in the presigned
  urls, so devices must reach it), `MEDIA_S3_ACCESS_KEY_ID` / `MEDIA_S3_SECRET_ACCESS_KEY`, `AUTH_JWKS_URI`,
  `AUTH_JWT_ISSUER`, `PORT` (8085). No Kafka.

## Status service (phase 6, done)

Package `com.techullurgy.howzapp.server.status`. 24-hour statuses (text, image, video, voice), who watched them, and who
may see them. A status is seen by its owner and by the owner's **mutual** contacts (each has the other in their contact
list). The service keeps its own copy of the contact graph, built from `user.events`, so a feed request does not call
the user service. All routes need a bearer token; the caller is `Actor`. DTOs are the `howzapp-common` ones the client
already uses (`StatusFeedRequest`/`Response`, `NewStatusRequest`/`Response`, `StatusViewRequest`,
`StatusViewersRequest`/`Response`).

| Route | Behaviour |
|---|---|
| `POST /api/v1/status/feed` `StatusFeedRequest(sinceTimestamp)` | active statuses of the caller and their mutual contacts created after `sinceTimestamp`, oldest first (not paged; at most 2000) |
| `POST /api/v1/status` `NewStatusRequest(localBatchId, content)` | creates a status that expires 24 h later; a retry with the same `localBatchId` returns the first one and pushes nothing. Limits (400 `status.content_invalid`): text 1..700 characters, captions ≤ 700, video/voice ≤ 30 s, media urls http(s) ≤ 2048. Pushes `status.sync_trigger` to the owner and their mutual contacts |
| `POST /api/v1/status/views` `StatusViewRequest(statusId, ownerId, viewedAt)` | 200 without a body. Records the caller's first view (the time is clamped to the status's lifetime and now) and pushes `status.viewed` to the owner; later views and the owner's own are ignored. Unknown status, wrong owner or not a mutual contact → 404 `status.not_found` (so ids can't be probed). Late views from offline devices count until clean-up |
| `POST /api/v1/status/viewers` `StatusViewersRequest(statusId)` | the owner only (403 `status.owner_only`): viewers, earliest first |
| `DELETE /api/v1/status/{statusId}` | the owner only; 204. Its audience gets `status.sync_trigger` and drops it at the next feed (the client does not call this yet) |

Contact events: `user.contact-added` / `user.contact-removed` update the projection (idempotent, so replays and
redeliveries change nothing); when two users become or stop being mutual contacts both get `status.sync_trigger`. Expired
statuses are kept one more day (for late views) and then removed with their views every 10 minutes, in batches of 500.

Layers:
- **domain** (`status-service-domain`): `Status`, `StatusId`, `StatusContent` (Text/Image/Video/Audio), `Media`,
  `StatusView`, `StatusNotification` / `StatusEvent` (SyncTrigger, Viewed); errors in `StatusErrors.kt`; ports
  `StatusRepository`, `ViewRepository`, `ContactGraph`, `StatusNotifier`; use cases `StatusService` (`feed`, `create`,
  `view`, `viewers`, `delete`), `ContactProjection`, `StatusJanitor` (`sweep`).
- **data** (`status-service-data`): `R2dbcStatusRepository`, `R2dbcViewRepository`, `R2dbcContactGraph` (schema
  `db/migration/V1__status_schema.sql`: `statuses` with unique owner + batch, `status_views` cascading with their
  status, `contacts`; content stored as JSON via `StoredStatusContent`), `RealtimeStatusNotifier` (binding
  `realtimeOutbound`: `status.sync_trigger` / `status.viewed` as `RealtimeDelivery`).
- **controller** (`status-service-controller`): `StatusController`, `StatusMappers.kt`, `StatusEventConsumers`
  (`contactEvents` bean on `user.events`), `StatusCleanupSchedule` (a `SmartLifecycle` loop around `StatusJanitor`).
- **app** (`status-service-app`): `StatusServiceApplication`, `StatusConfiguration` (notifier, clean-up schedule).
  Config by env: `STATUS_DB_R2DBC_URL`, `STATUS_DB_JDBC_URL`, `STATUS_DB_USER`, `STATUS_DB_PASSWORD`, `KAFKA_BROKERS`,
  `AUTH_JWKS_URI`, `AUTH_JWT_ISSUER`, `PORT` (8084). Consumer group `status-service` reads `user.events` from the
  earliest offset, with a DLQ.

## Gateway (phase 1, done)

`gateway/gateway-service-app`, package `com.techullurgy.howzapp.server.gateway`. Spring Cloud Gateway (WebFlux) with
routes in Kotlin (`GatewayRoutes`, matched in order):

| Route id | Paths | Service (env) |
|---|---|---|
| `auth-code` | `/auth/code/**` (rate-limited per client IP on Redis: 1/s, burst 5) | auth (`AUTH_SERVICE_URI`, :8081) |
| `auth` | `/auth/**`, `/.well-known/jwks.json` | auth |
| `user` | `/me`, `/me/**`, `/contacts`, `/contacts/**`, `/users/**`, `/presence/**` | user (`USER_SERVICE_URI`, :8082) |
| `conversation` | `/api/v1/conversations/**`, `/api/v1/sync/**` | conversation (:8083) |
| `status` | `/api/v1/status`, `/api/v1/status/**` | status (:8084) |
| `media` | `/signing-url`, `/commit` | media (:8085) |
| `realtime` | `/ws` | realtime (`ws://`, :8086) |

Everything except the auth routes needs a valid bearer token (platform-security, keys from `AUTH_JWKS_URI`); the token
is forwarded and each service checks it again. Unknown paths are 404. `server.forward-headers-strategy: native` (client
IP from the load balancer). Config: `REDIS_URL`, `SIGN_IN_RATE_LIMIT_ENABLED`, `PORT` (8080).

## Tests

- platform-domain: `UserIdTest`, `DomainExceptionTest`.
- platform-web: `ApiExceptionHandlerTest` (WebTestClient bound to a test controller: 404, 422, validation 400, malformed 400, 500 without internals).
- platform-security: `PlatformSecurityTest` (Spring Boot test with a fake `ReactiveJwtDecoder`: no token / bad token → 401, actor = subject, public paths open).
- platform-messaging: `StreamEventPublisherTest` (envelope encoding, key/type headers, binder refusal, unknown fields), `EnvelopeConsumerTest`.
- platform-testing: `PlatformArchitectureTest` (platform passes; a domain class using an HTTP type is caught).
- auth-service-domain: `PhoneNumberTest`, `SignInServiceTest`, `SessionServiceTest` (in-memory fakes in `test/fakes`:
  resend delay, first/later sign-in, losing the account-creation race, wrong/expired codes, attempt limit, rotation,
  reuse revokes the session, other sessions survive, expiry, logout).
- auth-service-data: `R2dbcRepositoriesTest` (`TestDatabase` + the real migration), `JwtAccessTokenIssuerTest`,
  `SecureSecretGeneratorTest`, `AuthDataArchitectureTest`.
- auth-service-controller: `AuthControllerTest` (routes, status codes, `ApiProblem` codes, missing fields).
- auth-service-app: `AuthServiceApplicationTest` (the whole service: H2 + Flyway, Stream test binder; sign-in →
  event → refresh → reuse → sign-in again → logout; wrong codes counted across requests; JWKS verifies tokens;
  default-deny), `AuthServiceArchitectureTest`.
- user-service-domain: `UserViewTest`, `ProfileServiceTest`, `DirectoryAndContactsTest`, `PresenceServiceTest`,
  `UserProvisioningTest` (in-memory fakes in `test/fakes`).
- user-service-data: `R2dbcRepositoriesTest` (idempotent creation, profile/privacy update, contacts both ways, newest
  presence wins), `MessagingAdaptersTest` (contact events; deliveries decode with the app's own `WebSocketJson`
  decoder), `UserDataArchitectureTest`.
- user-service-controller: `UserControllersTest` (every route through the real `Actor`/`@TokenClaim` resolvers,
  error codes, malformed ids), `UserEventConsumersTest` (account/connection events, unknown types skipped).
- user-service-app: `UserServiceApplicationTest` (the whole service with tokens from a test key: account event →
  `/me` → profile → add contact → `user.events` + `contacts.sync_trigger` → connection event → `presence.changed` to the
  contact and `/presence/query` → rename pushed → remove; `/me` before the account event; default-deny),
  `UserServiceArchitectureTest`.
- conversation-service-domain: `ConversationServiceTest`, `MessageServiceTest`, `SyncAndReceiptsTest` (in-memory fakes
  in `test/fakes`: direct chat idempotency, groups and admin hand-over, send de-dup, replies, polls, edit/delete rules,
  reactions, stars, sync paging and pending acks, aggregate delivery status, missing receipts on connect; edit / delete
  time windows, delete for me, closing and editing polls).
- conversation-service-data: `R2dbcRepositoriesTest` (H2 + the real migration: seqNo allocation, batch de-dup, receipts
  keep first timestamps, unread counts, reactions/stars), `UseCasesOverR2dbcTest` (the use cases over the real
  adapters), `RealtimeChatNotifierTest` (deliveries decode with `WebSocketJson`), `ConversationDataArchitectureTest`.
- conversation-service-controller: `ConversationControllersTest` (routes, status codes, error codes, content mapping),
  `ConversationEventConsumersTest`.
- conversation-service-app: `ConversationServiceApplicationTest` (the whole service: direct chat send + resend,
  handshake, sync with pending acks, connection event → `chat.delivery_receipt_required`, ack → `chat.message_updated`
  to the sender, history shows DELIVERED, outsider 404, 401 without a token; 20 concurrent sends get seqNos 1..20; group
  system messages), `ConversationServiceArchitectureTest`.
- realtime-service-domain: `RealtimeUseCasesTest` (first/last connection across devices and instances, stale entries
  of dead instances ignored, registry failure leaves no half-open session, local delivery + relay, offline users
  dropped, slow client closed, dead-instance sweep, shutdown without duplicate events).
- realtime-service-data: `ConnectionRegistryContract` run by `InMemoryConnectionRegistryTest` and
  `RedisConnectionRegistryTest` (real Redis, only when `HOWZAPP_TEST_REDIS_URL` is set — CI; it flushes that database):
  first/last across instances, 20 concurrent connects elect one first, dead instances stop counting and are claimed once,
  instance removal; `RelayJsonTest`, `StreamConnectionEventPublisherTest`, `RealtimeDataArchitectureTest`.
- realtime-service-controller: `DeliveryConsumersTest`, `WebSocketClientSessionTest` (bounded queue, close codes).
- realtime-service-app: `RealtimeServiceApplicationTest` (real port and websocket client, tokens from a test key: greeting
  events, online once for two devices, a delivery reaches both, others' deliveries don't, offline with the last
  connection; close 4001 when the token expires; 401 without/with a bad token), `RealtimeServiceArchitectureTest`.
- media-service-domain: `UploadServiceTest` (presigned exact-size ticket, size limits, open uploads per user, commit
  needs the file and is idempotent, others' uploads and foreign or crafted urls are 404, wrong size deleted, commit in
  the grace time, clean-up keeps committed files, a commit beating the clean-up keeps its file).
- media-service-data: `R2dbcUploadRepositoryTest` (H2 + the real migration: commit once, open count, clean-up scan and
  conditional delete), `S3ObjectStorageTest` (offline presigning: path, expiry, signed `content-length` /
  `content-type`; public url ↔ key, crafted urls refused; `HEAD` / `DELETE` against a stand-in S3 endpoint),
  `MediaDataArchitectureTest`.
- media-service-controller: `UploadControllerTest` (routes, missing/malformed size, empty commit response, error codes).
- media-service-app: `MediaServiceApplicationTest` (the whole service with H2 and a stand-in S3 endpoint: sign → real
  `PUT` to the presigned url → commit, early commit 409, other user 404, wrong size 422 then removed, size limit, 401
  without a token), `MediaServiceArchitectureTest`.
- status-service-domain: `StatusServiceTest` (owner and mutual contacts only, 24 h; a retried creation returns the
  first status; content limits; first view recorded and pushed; views can't be faked or forced; late views until
  clean-up; delete resyncs the audience; mutual-contact changes resync both sides, replays change nothing).
- status-service-data: `R2dbcRepositoriesTest` (H2 + the real migration: every content kind round-trips, unique
  batches, feed filter and order, views once and cascading, expiry clean-up in batches, mutual contacts need both
  directions), `RealtimeStatusNotifierTest`, `StatusDataArchitectureTest`.
- status-service-controller: `StatusControllerTest` (shared DTOs, views/viewers/delete, error codes),
  `StatusEventConsumersTest`.
- status-service-app: `StatusServiceApplicationTest` (the whole service with H2 and the Stream test binder: contact
  events in, post / retry / feed / view / viewers / delete with the realtime deliveries out; mutual-contact resync,
  limits, 401 without a token), `StatusServiceArchitectureTest`.
- gateway-service-app: `GatewayRoutingTest` (in-process stand-ins per service: public auth routes, 401 without/with a bad
  token, every path to its service with the token forwarded, 404 for unknown paths, `/ws` over `ws://`).

Per service: domain use-case tests with in-memory fakes and a fixed `Clock`; controller tests (WebTestClient bound to the
controller + `ApiExceptionHandler`) against the `howzapp-common` JSON; data tests on H2 in PostgreSQL mode with the real
migrations (Docker is not run locally; the same tests against Postgres/Cassandra/Redis with Testcontainers are for CI);
an app test of the whole service (H2 + Flyway, Stream test binder); one ArchUnit test.

## Phases

0. Templates + platform modules — **done**.
1. auth + gateway — **done**.
2. user — **done**.
3. conversation + sync — **done**.
4. realtime — **done**.
5. media — **done**.
6. status — **done**.
