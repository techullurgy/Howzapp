# Backend — remaining work (all features)

The client side of conversation, status, auth, users and profile is built and follows the DTOs in `howzapp-common`.
This file collects **everything the backend still has to do** for it, grouped by service. The feature files hold the
client view of the same items: `todo-auth.md`, `todo-users.md`, `todo-profile.md`, `todo-conversation.md`,
`todo-status.md` (§1 "Backend contract" in each). When an item here is done or changes, update the feature file too.

## Current state

- **Services** (`howzapp-backend/`, Spring Boot WebFlux + Kotlin): `common`, `conversation-service`, `media-service`,
  `status-service`, `sync-service`, `user-service`, `websocket-service`. Storage/messaging per `build.gradle.kts`: Cassandra
  (reactive), R2DBC/H2, Redis (reactive), Kafka (Spring Cloud Stream).
- **Build:** each service has a `module.yaml` (`product: jvm/app`, base template, `../common`) but **no library
  dependencies yet**; they still build with Gradle. All are commented out in `project.yaml`.
- **No auth service** and no JWT validation; controllers already read `Principal.name` as the user id.
- **Routes that exist today:**

| Service | Route | Client expects |
|---|---|---|
| media-service | `POST /api/v1/media/upload-url`, `/confirm`, `/validate` | `GET /signing-url`, `POST /commit` |
| status-service | `POST /api/v1/status`, `GET /api/v1/status/user/{userId}`, internal `GET /internal/v1/status/feed` | feed / create / views / viewers (§5) |
| sync-service | `POST /api/v1/sync/push-local`, `/handshake`, `/chunk`, `/status` | `/handshake`, `/conversation` (§4) |
| user-service | `POST /presence/query`, `PUT /me/privacy` (last seen only) | §3 |
| conversation-service | none (use cases only: new message, acks, reactions, delete, queries) | §4 |
| websocket-service | `/ws` handler; `processIncomingFrame` empty | events in §6 |

A fake backend that already implements this whole contract in memory, for running the app end to end today, is
`howzapp-fake-server` (`knowledge-base/fake-server.md`). Its fake-only routes (conversation details, group CRUD, edit /
delete / star / poll vote) are a starting point for the open items in §4.

## 1. Platform

- [ ] **Kotlin Toolchain migration:** move each service's Gradle dependencies (Spring Boot, WebFlux, Cassandra, R2DBC,
      Redis, Kafka, serialization, test/Testcontainers) into its `module.yaml` (a shared `spring` template in
      `ktc-templates/` if useful), enable the services in `project.yaml`, update both module diagrams.
- [ ] **One contract:** depend on `howzapp-common` for request/response/websocket DTOs instead of each service's own
      shapes (and `howzapp-backend/common/src/dto`); JSON via kotlinx.serialization, timestamps as epoch ms, websocket
      discriminator `type`.
- [ ] **Gateway / routing:** a single host for the app with routes to each service (`/auth/*`, `/me/*`, `/contacts`,
      `/users/*`, `/presence/*` → user-service; `/api/v1/conversations/*` → conversation-service; `/api/v1/sync/*` →
      sync-service; `/api/v1/status/*` → status-service; `/signing-url`, `/commit` → media-service; `/ws` →
      websocket-service). Settle path prefixes on both sides (client routes in each feature's `*ApiRoutes.kt`).
- [ ] **Client config that depends on it:** HTTP base URL (none set in `base/base-network`) and the websocket URL
      (`"ws://...."` placeholder in `infra/infra-sync-impl/src/SyncManagerImpl.kt`).
- [ ] **Local dev stack:** a compose file (Cassandra, Redis, Kafka, the services) so the app can run against it.

## 2. Auth (new service, or inside user-service) — `todo-auth.md` §1

- [ ] `POST /auth/code/request` (phone) — send a code by SMS; rate limiting, expiry.
- [ ] `POST /auth/code/verify` → `AuthResponse(userId, accessToken, refreshToken, isNewUser)`; creates the user record
      on first verify so `GET /me` works right after sign-in.
- [ ] `POST /auth/refresh` with **rotating** refresh tokens. 401/403 means "rejected" (the client signs out); anything
      else is treated as temporary.
- [ ] `POST /auth/logout` (revoke the refresh token; the client calls it best-effort).
- [ ] JWT validation in the gateway or every service, so `Principal.name` is the user id.
- [ ] Websocket handshake accepts `Authorization: Bearer …` on the upgrade request.
- [ ] *(later)* `session.revoked` websocket event, `POST /me/devices` (push token), account deletion.

## 3. user-service — users, presence, profile, privacy

Users (`todo-users.md` §1):
- [ ] `GET /me` → `UserDto(userId, phone, displayName?, avatarUrl?, about?)`.
- [ ] `GET /contacts` → `ContactsResponse(contacts)` (only the `user_contacts` table exists); how contacts get there
      (phone-book upload / matching) is still open.
- [ ] `POST /users/query` `UserQueryRequest(userIds)` → `UserQueryResponse(users)`.
- [ ] Push `user.updated(user)` to everyone who has the user stored (contacts, chat partners), and
      `contacts.sync_trigger` when someone's contact list changes.

Presence (`todo-users.md` §1, `todo-conversation.md` §1):
- [ ] `POST /presence/query` must return `PresenceQueryResponse(presences: List<PresenceDto>)` (today
      `UserPresenceEvent`s), reachable through the gateway without a service prefix.
- [ ] Pushed presence: `"type": "presence.changed"`, `state` `ONLINE`/`OFFLINE`/`UNKNOWN`, `lastSeen` in epoch ms
      (today an `Instant` and no type); only to users allowed to see it.

Profile and privacy (`todo-profile.md` §1):
- [ ] `PATCH /me/profile` `UpdateProfileRequest(displayName?, about?, avatarUrl?, removeAvatar)` → `UserDto`; then push
      `user.updated`.
- [ ] `GET /me/privacy` → `PrivacySettingsDto(lastSeen, profilePhoto, about)`.
- [ ] `PUT /me/privacy` `UpdatePrivacyRequest(settings)` → `PrivacySettingsDto`: extend `UserPrivacySettingsController`
      from last seen with `ALL`/`FRIENDS`/`NOBODY` to all three parts with `EVERYONE`/`CONTACTS`/`NOBODY`, and apply
      them to presence, photo and about in every response that carries them.
- [ ] *(later)* Blocked users: `POST /me/blocked`, `DELETE /me/blocked/{id}`, `GET /me/blocked`.

## 4. conversation-service + sync-service — chats (`todo-conversation.md` §1)

- [ ] HTTP controllers for the existing use cases:
  - [ ] `POST /api/v1/conversations/messages/history` `MessageHistoryRequest` (paged by `keySeqNo`,
        `Long.MAX_VALUE` = newest) → `MessageHistoryResponse`.
  - [ ] `POST /api/v1/conversations/messages` `NewMessageRequest` (de-duplicate on `localBatchId`, `replyTo`) →
        `NewMessageResponse`.
  - [ ] `POST /api/v1/conversations/messages/acks` `MessageAckRequest` (`DELIVERED` / `READ`).
  - [ ] `POST /api/v1/conversations/messages/reactions` `MessageReactionRequest(conversationId, messageId, emoji?)`
        (null removes; one per user): map the emoji onto `MessageReactionType` (or store the emoji), push the change.
- [ ] Sync: `POST /api/v1/sync/handshake` → `SyncHandshakeResponse` (today `HandshakeRequest` with per-conversation
      seqNo) and `POST /api/v1/sync/conversation` `SyncConversationRequest` → `SyncConversationResponse` (the client
      pages until a short page; today `/chunk` with `hasMore`).
- [ ] Conversation details for sync: an endpoint or handshake field with the direct peer / group title and
      participants, so the client can store conversations it doesn't know yet.
- [ ] Decide what `SyncConversationResponse.pendingSyncDto` means (the client ignores it).
- [ ] *(later)* Creating conversations and groups (no client UI yet).

## 5. status-service (`todo-status.md` §1, §3)

- [ ] `POST /api/v1/status/feed` `StatusFeedRequest(sinceTimestamp)` → `StatusFeedResponse` (active statuses of the
      caller's contacts **and own**, `createdAt > since`; today `GET /user/{id}` and an internal feed).
- [ ] `POST /api/v1/status` `NewStatusRequest(localBatchId, content)` → `NewStatusResponse`; de-duplicate on
      `localBatchId`; `expiresAt = createdAt + 24h` (today `CreateStatusRequest(mediaUrl, caption)`).
- [ ] Content types from `StatusContentDto`: image, video, text and the new **`AudioStatusDto`** (≤ 30 s).
- [ ] `POST /api/v1/status/views` `StatusViewRequest(statusId, ownerId, viewedAt)`, idempotent; push `status.viewed`
      to the owner.
- [ ] `POST /api/v1/status/viewers` `StatusViewersRequest(statusId)` → `StatusViewersResponse` (owner only).
- [ ] Push `status.sync_trigger` to contacts when someone posts.
- [ ] Enforce the limits the client enforces (video and voice 30 s, text 700 chars) and who may see a status.

## 6. websocket-service (all features)

- [ ] Implement `processIncomingFrame` and the fan-out of server events from Kafka to connected users.
- [ ] Event names and shapes from `howzapp-common/src/websocket/*` (discriminator `type`, epoch ms):
  - Chat: `chat.sync_trigger`, `chat.message_updated`, `chat.delivery_receipt_required`, `chat.read_receipt_required`.
  - Users: `presence.changed`, `user.updated`, `contacts.sync_trigger`.
  - Status: `status.sync_trigger`, `status.viewed`.
  - *(later)* `session.revoked`.
- [ ] Bearer token on the handshake (§2); connected/disconnected events feed presence and `UserConnectedEventObserver`.

## 7. media-service (chats, status, profile photo)

- [ ] Align the upload flow with the client (`KtorFileUploadClient`): `GET /signing-url?sizeBytes=` →
      `{presignedUrl, publicUrl}`, S3 `PUT`, `POST /commit {"publicUrl"}` — or change the client to
      `/api/v1/media/upload-url` + `/confirm` with `uploadToken`. One side must change.
- [ ] Accept every media kind the client uploads: chat images/video/audio/documents, status media, profile photos.
- [ ] Thumbnails for images and videos (the client shows placeholders), and unique media ids across conversations
      (the client's download de-duplication assumes it).

## 8. Later / cross-cutting

- [ ] Push notifications (FCM / APNs) for messages and statuses while the app is in the background.
- [ ] Integration tests per service (Testcontainers) against the `howzapp-common` contract.
- [ ] Rate limits and payload size limits on every public route.
