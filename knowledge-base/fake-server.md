# Fake server (`howzapp-fake-server`)

An in-memory Ktor backend that implements the client contract (`howzapp-common` + the client's `*ApiRoutes.kt`) so
the app can run end to end before the real services (`howzapp-backend`, see `todos/todo-backend.md`) are done. How to run it,
sample media and settings: [`howzapp-fake-server/README.md`](../howzapp-fake-server/README.md).

## Module

`product: jvm/app`, base template, Ktor 3.6.2 server (Netty, WebSockets, ContentNegotiation, StatusPages,
PartialContent, AutoHeadResponse, CallLogging), depends only on `../howzapp-common`. Main class
`com.techullurgy.howzapp.fakeserver.MainKt`. Packages (`src/`, one folder each):

| Package | Contents |
|---|---|
| (root) | `Main`, `FakeServerConfig` (env vars), `FakeServer` (object graph, auth + base-url helpers), `Application.fakeServerModule` |
| `core` | `Clock`, `Ids`, `ApiException` → `ErrorResponse`, `MediaUrls` (relative ↔ absolute media urls) |
| `store` | `Records` (users, conversations, messages, statuses, tokens), `FakeStore` (one lock, `tx {}`, `reset()`) |
| `seed` | `SeedData`: the initial world and new-account onboarding |
| `media` | `MediaLibrary` (sample folders, `uploaded/`, generated document), upload + `/media` routes |
| `realtime` | `ConnectionHub` (connections per user, per-connection base url), `/ws` route |
| `auth`, `users`, `chats`, `status` | a service (rules) + routes each; `UserViews`/`MessageViews` hold the privacy and per-viewer rules |
| `simulation` | `PeerSimulator` (seeded users deliver, read, reply, vote, watch statuses) |
| `dev` | `/dev` control routes |

Rules: every change runs in `store.tx {}` and returns the websocket `Delivery`s, which are dispatched after the lock is
released. Media urls are stored relative (`/media/x`) and made absolute per request (or per websocket connection)
from the `Host` header, so `localhost`, `10.0.2.2` and LAN clients all get urls they can reach.

## Routes

Contract routes (same paths and DTOs as the client):

| Route | Notes |
|---|---|
| `POST /auth/code/request`, `/auth/code/verify`, `/auth/refresh`, `/auth/logout` | code `123456`; 400 bad phone, 401 wrong code, 410 (`000000` or > 10 min), 429 (`999999` or 5 wrong tries); refresh tokens rotate; access tokens expire (1 h) |
| `GET /me`, `GET /contacts`, `POST /users/query`, `POST /presence/query` | privacy applied (photo/about/last seen: EVERYONE, CONTACTS = viewer is in the owner's contacts, NOBODY → UNKNOWN presence) |
| `PATCH /me/profile`, `GET`/`PUT /me/privacy` | profile change → `user.updated` to everyone who has the user stored (contacts, people who saved them, chat partners) |
| `POST /contacts` `AddContactRequest(phone? \| userId?)` → `UserDto`, `DELETE /contacts/{userId}` (204) | contract routes (`AddContactRequest` is in `howzapp-common`, also served by the new backend's user service); the owner's devices get `contacts.sync_trigger` |
| `POST /api/v1/sync/handshake` | every conversation of the caller |
| `POST /api/v1/sync/conversation` | `seqNo > lastSeqNo`, ascending; `pendingSyncDto` = incoming messages still missing a delivery/read ack |
| `POST /api/v1/conversations/messages/history` | `seqNo < keySeqNo`, newest first |
| `POST /api/v1/conversations/messages` | de-duplicated per sender on `localBatchId`; `replyTo` must be in the chat; → `chat.sync_trigger` to all participants |
| `POST /api/v1/conversations/messages/acks` | `chat.message_updated` to the sender when the aggregate status changes (DELIVERED/READ once every recipient is) |
| `POST /api/v1/conversations/messages/reactions` | one per user, null removes; `chat.message_updated` to all participants |
| `POST /api/v1/status/feed`, `POST /api/v1/status`, `/views`, `/viewers` | feed = own + mutual contacts' active statuses after `since`; create de-duplicated on `localBatchId`, 24 h expiry, text ≤ 700, video/voice ≤ 30 s, → `status.sync_trigger`; first view → `status.viewed` to the owner; viewers owner-only (403) |
| `GET /signing-url?sizeBytes=` → `PUT /upload/{id}` → `POST /commit` | `SigningUrlResponse` / `CommitUploadRequest` (`howzapp-common`); presigned url is unauthenticated like S3; files land in `uploaded/` and are served at `/media/{id}` |
| `GET /ws` | bearer token on the upgrade (or `?token=`), 401 before the upgrade otherwise; on connect: presence ONLINE to the audience, `chat.sync_trigger`, `status.sync_trigger`, and `chat.delivery_receipt_required` for messages the user fetched but never acked; last connection closed → OFFLINE with `lastSeen` |
| `GET /api/v1/conversations[/{id}]`, `POST /api/v1/conversations/direct`, `/group`, `PATCH /api/v1/conversations/{id}`, participants and admins add/remove, `PATCH /api/v1/conversations/messages` (edit, 15 min), `POST …/messages/delete` (2 days), `…/delete-for-me`, `…/star`, `…/poll-vote`, `…/poll-close`, `PATCH …/messages/poll` (422 when too late or the poll is closed; `hiddenForMe` per viewer) | contract routes (DTOs in `howzapp-common`: `ConversationDto`, `requests/ConversationRequests.kt`; also served by the new backend's conversation service); group changes add the matching system message |

`DELETE /api/v1/status/{id}` (204) matches the status service; the client does not call it yet. Dev routes under `/dev` (no auth) are listed by `GET /dev`.

## Seed

Users Alex (demo, `+15550000000`), Maya (always online), Liam, Sofia (presence hidden), Noah (about for contacts),
Emma (photo hidden), Omar (not Alex's contact; his status is hidden from Alex). Five direct chats and two groups cover
every `MessageContentDto` type, SENT/DELIVERED/READ, unread incoming messages, reactions, replies, forwarded, edited,
deleted and starred messages, polls with votes, live location and every group system event. Statuses cover text,
image, video and audio, one about to expire, one expired (never returned) and Alex's own with viewers. Times are
relative to the server start.

## Tests

`howzapp-fake-server/test` (JVM, `ktor-server-test-host`): auth states and token rotation, new-account onboarding,
privacy in users and presence, `user.updated`/`presence.changed` over the websocket, sync paging and history order,
send de-duplication and the receipt round trip, reconnect receipts, group creation, uploads and range requests,
status feed/visibility/views/viewers, the peer simulator, and the websocket handshake auth on the real Netty engine.
