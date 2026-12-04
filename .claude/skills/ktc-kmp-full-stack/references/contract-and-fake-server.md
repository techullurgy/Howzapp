# The Shared Contract and the Fake Server

Decision records `D-CONTRACT-nn` and `D-FAKE-nn`.

## D-CONTRACT-01: One multiplatform contract module

**Decision.** A KMP library (`<app>-common`, platforms android/iOS/jvm, serialization enabled, depends only on
`kotlinx-serialization-json`) is the **only** definition of what crosses the wire. Client `data` modules, the real
services (controller and data layers) and the fake server all depend on it. Nobody copies a DTO.

| Package | Contents |
|---|---|
| `dto` | wire entities (`UserDto`, `MessageDto`, `MessageContentDto` sealed, `StatusDto`, `ConversationDto`, `PrivacySettingsDto`) and shared limits (`MessageLimits`) |
| `requests` | request bodies, one file per area (`StatusRequests.kt`, `ConversationRequests.kt`) |
| `responses` | response bodies (`StatusResponses.kt`, `AuthResponses.kt`) |
| `websocket` | `WebSocketEvent` → `ServerToClient` / `ClientToServer` sealed interfaces; per area a sealed sub-interface (`StatusBasedServerToClient`) and an `object StatusServerEvents { @Serializable @SerialName("status.sync_trigger") data object SyncTrigger … }` holding its events (`Chat.kt`, `Status.kt`, `User.kt`, `Presence.kt`) |
| `json` | the shared `Json` instances: `HttpJson` (ignores unknown keys) and `WebSocketJson` (polymorphic `WebSocketEvent` with `subclassesOfSealed<ServerToClient>()` / `<ClientToServer>()`) |

**Why.** Both sides decode with the same serializers and the same `Json` configuration, so the `type` discriminator and
defaults can't drift.

## D-CONTRACT-02: Contract types carry no framework annotations

No Bean Validation, no Spring, no Room, no Ktor. The server validates requests in its controller mappers; the client
validates in use cases for feedback. Times are epoch milliseconds (`Long`); ids are `String`.

## D-CONTRACT-03: Routes are agreed constants

- Client: one `internal object XxxApiRoutes` per feature, each constant with a KDoc `METHOD Request → Response`.
- Server: the controller's `@RequestMapping`/`@PostMapping` paths are the same strings, with KDoc pointing to the client
  routes ("The client's `StatusApiRoutes`").
- Fake server: the same paths.
- Public HTTP routes use a version prefix (`/api/v1/...`) except long-established auth/profile routes. A path change is a
  contract change.

## D-CONTRACT-04: Mostly POST with bodies

Queries with structured input (feeds since a time, viewers of a status, users by ids) are `POST` with a request DTO;
simple reads are `GET`; partial updates `PATCH`; deletions `DELETE` (204). Writes carry a client-generated
`localBatchId` so retries are idempotent.

## D-CONTRACT-05: Websocket events are triggers

Server → client events are small (`chat.sync_trigger`, `status.sync_trigger`, `status.viewed`, `user.updated`,
`presence.changed`, `chat.message_updated`, `chat.delivery_receipt_required`, `contacts.sync_trigger`). The client reacts
by pulling over HTTP. Consumers ignore unknown event types, so new types can be added without breaking older clients.

## D-CONTRACT-06: Change order

1. Contract (add optional fields / new types where possible).
2. Server (controller mapping, use case, adapter; realtime delivery if pushed).
3. Fake server (same route and DTO) and `knowledge-base/fake-server.md`.
4. Client (`XxxApiRoutes`, remote API, mappers, tests) and the feature knowledge base.
5. `todos/todo-backend.md` (by service).
6. Verify: build the contract, the touched services' tests, the fake server's tests, the client feature's tests.

## D-CONTRACT-07: Compatibility

Adding an optional field, a route or an event type is safe. Renaming, removing or changing the meaning of a field is
breaking: coordinate, version the route, or keep both for one release.

## D-FAKE-01: An in-memory fake backend for running the app locally

**Decision.** `<app>-fake-server` (`product: jvm/app`, Ktor server: Netty, WebSockets, ContentNegotiation,
StatusPages, PartialContent, AutoHeadResponse, CallLogging) implements the whole contract with seeded data and depends
only on the contract module. Run with `./kotlin run -m <app>-fake-server` (only when asked).

**Why.** The app runs end to end before (and without) the real services, Docker, Kafka or Postgres.

## D-FAKE-02: Structure

| Package | Contents |
|---|---|
| root | `Main`, `FakeServerConfig` (env vars), `FakeServer` (object graph), `Application.fakeServerModule` |
| `core` | `Clock`, `Ids`, `ApiException` → `ErrorResponse`, `MediaUrls` |
| `store` | `Records`, `FakeStore` (one lock, `tx {}`, `reset()`) |
| `seed` | `SeedData`: a world that covers every content type and state; new-account onboarding |
| `media` | sample media library, presigned upload + `/media` routes |
| `realtime` | `ConnectionHub` (connections per user), `/ws` |
| `auth`, `users`, `chats`, `status` | one service (rules) + routes each |
| `simulation` | `PeerSimulator`: seeded users deliver, read, reply, vote, watch statuses |
| `dev` | `/dev` control routes (no auth), listed by `GET /dev` |

## D-FAKE-03: Rules

- Every change runs in `store.tx {}` and returns websocket `Delivery`s, dispatched after the lock is released.
- Media URLs are stored relative and made absolute per request (or per websocket connection) from the `Host` header,
  so `localhost`, `10.0.2.2` (Android emulator) and LAN devices all get reachable URLs.
- Magic inputs exercise error paths (sign-in code `123456` works; `000000` expired; `999999` rate-limited).
- Times in the seed are relative to server start.
- Tests (`ktor-server-test-host`) cover auth states, privacy, sync paging, de-duplication, receipts, uploads with range
  requests, status visibility, the simulator, and the websocket handshake on the real engine.
- When a contract route, DTO or event changes, the fake server and `knowledge-base/fake-server.md` change in the same commit.
