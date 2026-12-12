# Backend — remaining work (all features)

The client side of conversation, status, auth, users and profile is built and follows the DTOs in `howzapp-common`.
This file collects **everything the backend still has to do** for it, grouped by service. The feature files hold the
client view of the same items: `todo-auth.md`, `todo-users.md`, `todo-profile.md`, `todo-conversation.md`,
`todo-status.md` (§1 "Backend contract" in each). When an item here is done or changes, update the feature file too.

## Current state

- **New backend:** `howzapp-new-backend/` (Spring Boot 4.2 WebFlux + coroutines, Spring Cloud 2026.0.0, Kotlin
  on Gradle) replaces `howzapp-backend/`. Services: gateway, auth, user, conversation (incl. sync), status, media,
  realtime — see `knowledge-base/backend.md`. Done: phase 0 (templates + `platform-*` modules), phase 1 (auth, gateway),
  phase 2 (user), phase 3 (conversation incl. sync), phase 4 (realtime), phase 5 (media), phase 6 (status) — every
  planned service is built.
- **Old services** (`howzapp-backend/`, disabled, reference only): `common`, `conversation-service`, `media-service`,
  `status-service`, `sync-service`, `user-service`, `websocket-service`. The table below lists what they had.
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
`howzapp-fake-server` (`knowledge-base/fake-server.md`). The conversation routes it served first (details, group CRUD, edit /
delete / star / poll vote) are now contract routes, implemented by the conversation service.

## 1. Platform

- [x] **Gradle setup:** `howzapp.spring-library` / `howzapp.spring-app` convention plugins in `build-logic/`, Spring Boot 4.2.0 / Spring Cloud
      2026.0.0, shared `platform-*` modules (domain errors, RFC 9457 errors, JWT resource server + `Actor`, Kafka event
      envelope/publisher, ArchUnit rules), registered in `settings.gradle.kts` and both module diagrams.
- [x] Phase 1: auth service + gateway (§2).
- [x] Phase 2: user service (§3).
- [x] Phase 3: conversation service incl. sync (§4).
- [x] Phase 4: realtime service (§6).
- [x] Phase 5: media service (§7).
- [x] Phase 6: status service (§5).
- [ ] **One contract:** depend on `howzapp-common` for request/response/websocket DTOs instead of each service's own
      shapes (and `howzapp-backend/common/src/dto`); JSON via kotlinx.serialization, timestamps as epoch ms, websocket
      discriminator `type`.
- [x] **Gateway / routing** (`gateway/gateway-service-app`; JWT check, `/auth/code/**` rate limit on Redis): a single host for the app with routes to each service (`/auth/*`, `/me/*`, `/contacts`,
      `/users/*`, `/presence/*` → user-service; `/api/v1/conversations/*` → conversation-service; `/api/v1/sync/*` →
      sync-service; `/api/v1/status/*` → status-service; `/signing-url`, `/commit` → media-service; `/ws` →
      websocket-service). Settle path prefixes on both sides (client routes in each feature's `*ApiRoutes.kt`).
- [ ] **Client config that depends on it:** HTTP base URL (none set in `base/base-network`) and the websocket URL
      (`"ws://...."` placeholder in `infra/infra-sync-impl/src/SyncManagerImpl.kt`).
- [ ] **Running the stack:** Docker is not run locally; decide where the stores (Postgres, Cassandra, Redis, Kafka, S3)
      run for integration tests (CI with Testcontainers) and for running the app (the fake server meanwhile).

## 2. Auth (`howzapp-new-backend/auth`) — `todo-auth.md` §1

- [x] `POST /auth/code/request` (phone, E.164) → `SignInCodeResponse(resendAfterSeconds)`; 429 when asked again before
      the resend delay; per-IP rate limit in the gateway.
- [x] `POST /auth/code/verify` → `AuthResponse(userId, accessToken, refreshToken, isNewUser)`; creates the account on the
      first verify and publishes `auth.account-created`; 401 wrong code, 410 expired/no code, 429 after 5 wrong codes.
- [x] `POST /auth/refresh` with rotating refresh tokens; a reused token revokes the whole session (401).
- [x] `POST /auth/logout` (revokes the session; unknown tokens are ignored, 204).
- [x] RS256 access tokens (`sub` = user id, `iss` checked), JWKS at `/.well-known/jwks.json`; checked by the gateway and
      by every service (platform-security).
- [ ] **SMS provider**: only the `log` sender exists (the code is written to the log); add a real provider adapter.
- [x] **`GET /me` right after sign-in**: the user service creates the user from `auth.account-created` or on the first
      `/me` from the token's `phone_number` claim (§3).
- [x] Websocket handshake: the gateway and the realtime service both check `Authorization: Bearer …` on `/ws` (phase 4).
- [ ] Clean-up job for expired sign-in challenges and refresh tokens (rows are only ignored once expired).
- [ ] Publish events through a transactional outbox (today `auth.account-created` is sent inside the sign-in
      transaction; a Kafka failure fails the sign-in, a rollback after sending would announce an account that isn't there).
- [ ] *(later)* `session.revoked` websocket event, `POST /me/devices` (push token), account deletion.

## 3. User (`howzapp-new-backend/user`) — users, presence, profile, privacy

Done in phase 2 (routes and rules in `knowledge-base/backend.md` "User service"):
- [x] `GET /me` → `UserDto`; the user is created from `auth.account-created`, or by the first `/me` from the token's
      `phone_number` claim when the event is late (no sign-in → `/me` race).
- [x] `GET /contacts` → `ContactsResponse`; `POST /contacts` `AddContactRequest(phone? | userId?)` → `UserDto`,
      `DELETE /contacts/{userId}` (204); both publish `user.contact-added` / `user.contact-removed` (`user.events`) and
      send `contacts.sync_trigger` to the owner.
- [x] `POST /users/query` `UserQueryRequest` → `UserQueryResponse` (≤ 500 ids, unknown ids left out).
- [x] `POST /presence/query` → `PresenceQueryResponse(PresenceDto)`; presence from `realtime.user-connection` events
      (late/repeated ones ignored); `presence.changed` (`ONLINE`/`OFFLINE`/`UNKNOWN`, `lastSeen` epoch ms) pushed to
      the user's audience, each as they may see it.
- [x] `PATCH /me/profile` → `UserDto` and `user.updated` to the audience; `GET` / `PUT /me/privacy` with
      `EVERYONE`/`CONTACTS`/`NOBODY` for last seen, photo and about, applied to every response and push.

Open:
- [ ] **How contacts get there:** only explicit add by phone or id exists; phone-book upload / matching is open.
- [ ] **Audience beyond contacts:** `user.updated` / `presence.changed` go to the user's contacts and to everyone who
      has them as a contact; chat partners who saved neither (the fake server includes them) need conversation
      membership from phase 3.
- [ ] Publish events and pushes through a transactional outbox (as for auth: they are sent inline after the write).
- [ ] Presence in Redis with a TTL if the Postgres `presence` table becomes hot (one write per connect/disconnect);
      (a realtime instance that dies is swept by the others, which publish "offline" for its users — phase 4).
- [ ] *(later)* Blocked users: `POST /me/blocked`, `DELETE /me/blocked/{id}`, `GET /me/blocked`.

## 4. conversation service (sync merged in) — chats (`todo-conversation.md` §1)

Built in phase 3 (`howzapp-new-backend/conversation`, see `knowledge-base/backend.md` "Conversation service").

- [x] HTTP routes: messages (send with `localBatchId` de-dup and `replyTo`, history, acks, reactions).
- [x] Sync: `POST /api/v1/sync/handshake` (every conversation of the caller) and `POST /api/v1/sync/conversation`
      (pages by `lastSeqNo`).
- [x] Conversation details: `GET /api/v1/conversations[/{id}]` → `ConversationDto` (type, peer, title, avatar,
      participants, admins, `lastSeqNo`, `unreadCount`); DTOs now in `howzapp-common`.
- [x] `pendingSyncDto` = incoming messages the caller fetched but hasn't acked; the client should send the missing
      DELIVERED/READ acks for them (it still ignores the field — `todo-conversation.md` §1).
- [x] Creating and managing conversations: direct (idempotent), groups, rename/icon, participants, admins (with system
      messages); edit (15 min) / delete-for-everyone (2 days) / delete-for-me / star / poll vote, close and edit.
- [x] On connect (`realtime.connections`): `chat.delivery_receipt_required` for fetched-but-unacked messages.
- [ ] `chat.read_receipt_required` is never sent (the client handles it); decide whether it is needed.
- [x] `chat.sync_trigger` on connect: sent by the realtime service (§6).
- [ ] Unread counts and pending acks scan the conversation's messages per user; add a per-participant read/delivered
      watermark (last acked seqNo) before conversations get long.
- [ ] Events are published after the transaction without an outbox: a crash between commit and publish loses a
      `chat.*` hint (the client recovers on the next sync). Add a transactional outbox.
- [ ] Two acks for the same message at the same moment can each see the old aggregate status, so the sender may get
      the `chat.message_updated` twice or (rarely) not at all; lock the message row in `ack` or compare-and-set.
- [ ] Message store is Postgres; move it (behind `MessageRepository` / `ReceiptRepository`) to Cassandra or a
      partitioned table when volume needs it. Run the data tests on real Postgres (Testcontainers) in CI.
- [ ] The user service's audience (who gets `user.updated` / `presence.changed`) doesn't include chat partners yet;
      the conversation service could publish membership events for it.

## 5. status-service (`todo-status.md` §1, §3)

Built in phase 6 (`howzapp-new-backend/status`, see `knowledge-base/backend.md` "Status service").

- [x] `POST /api/v1/status/feed`, `POST /api/v1/status` (de-duplicated on `localBatchId`, 24 h), `POST /views`
      (idempotent, `status.viewed` to the owner), `POST /viewers` (owner only), `DELETE /{statusId}` (owner only, 204).
- [x] All `StatusContentDto` kinds incl. `AudioStatusDto`; the client's limits (30 s, 700 chars) enforced.
- [x] Audience: the owner and their mutual contacts, from a contact projection fed by `user.events`;
      `status.sync_trigger` on post, delete and mutual-contact changes. Expired statuses are cleaned up a day later.
- [ ] Contact projection backfill: it only knows contacts whose events it consumed. Starting the service after users
      already have contacts (or after `user.events` retention dropped old events) leaves gaps; needs a snapshot from the
      user service (an internal route or a compacted topic) before going live on existing data.
- [ ] The feed is not paged (at most 2000 statuses); fine for typical contact lists, revisit for very large ones.
- [ ] Feed `since` relies on server timestamps; see `todo-status.md` §2 for the client side of out-of-order posts.
- [ ] Per-status audience (privacy lists) and mute — needs a model shared with the user service's privacy settings.
- [ ] Media urls are not checked against the media service (see §7).

## 6. realtime service (all features)

Built in phase 4 (`howzapp-new-backend/realtime`, see `knowledge-base/backend.md` "Realtime service").

- [x] `/ws` with the bearer token on the upgrade; deliveries from `realtime.outbound` to every connection of the
      recipient, across instances (Redis registry + relay); `chat.sync_trigger` and `status.sync_trigger` on connect.
- [x] `realtime.user-connection` on `realtime.connections` (first connection / last one gone); dead instances are swept
      and their users go offline.
- [x] Closes on token expiry (4001), slow clients (1013) and shutdown (1001); pings every 25 s.
- [ ] Run the Redis registry contract test (`RedisConnectionRegistryTest`, `HOWZAPP_TEST_REDIS_URL`) in CI; it is
      skipped locally (no Docker).
- [ ] Client: handle close code 4001 by refreshing the token before reconnecting (today it just backs off and retries).
- [ ] Deliveries to a user with no open connection are dropped; mobile push notifications (FCM/APNs) for them are
      not built (needs `POST /me/devices`).
- [ ] *(later)* `session.revoked` (close a device's connections when its session is revoked).
- [ ] All registry keys share one Redis Cluster slot (`{rt}`); shard by user if it ever becomes hot.

## 7. media service (chats, status, profile photo)

Built in phase 5 (`howzapp-new-backend/media`, see `knowledge-base/backend.md` "Media service").

- [x] The client's upload flow: `GET /signing-url?sizeBytes=` → `SigningUrlResponse(presignedUrl, publicUrl)`, S3 `PUT`,
      `POST /commit` `CommitUploadRequest(publicUrl)` (DTOs now in `howzapp-common`); size signed into the url; one
      upload per file, any kind (chat media and documents, status media, profile photos).
- [x] Clean-up of uploads that were never committed; unguessable, unique keys (the client's download de-duplication
      can rely on them).
- [ ] Other services don't check media urls yet: conversation (media messages), status and user (avatar) accept any
      http(s) url. They should accept only committed uploads of the sender (an internal check, or a
      `media.upload-committed` event projection), and media should learn which files are in use (for deletion).
- [ ] Files are public to anyone with the url (CDN / bucket url). For private media, serve through short-lived signed
      `GET` urls (the client then needs to refresh urls) or encrypt on the device.
- [ ] Deleting files: nothing removes committed files (message deleted for everyone, status expired, avatar replaced).
- [ ] Thumbnails for images and videos (the client shows placeholders) and real MIME types (the client uploads
      everything as `application/octet-stream`; the file's type is only in the message DTO).
- [ ] Bucket setup: a lifecycle rule as a backstop for objects whose clean-up failed after the row was removed; CORS is
      not needed (no browser client). Run against MinIO/S3 in CI (only a stand-in endpoint is tested locally).

## 8. Later / cross-cutting

- [ ] Push notifications (FCM / APNs) for messages and statuses while the app is in the background.
- [ ] Integration tests per service (Testcontainers) against the `howzapp-common` contract.
- [ ] Rate limits and payload size limits on every public route.
