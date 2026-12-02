# Feature: Conversation (chats) — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todo-conversation.md` (open work) in step with it. Sibling: [feature-status.md](feature-status.md).

State: client side implemented and tested (JVM; common tests of data/domain/users/presentation also ran
on the iOS simulator). Backend, app shell wiring and known gaps: see `todo-conversation.md` at the repo root.

## 1. Module map

All under `howzapp-frontend/feature/chats/` (module folder names must be unique across the repo).

| Layer | Module (path in `project.yaml`) | Role |
|---|---|---|
| DB | `chats-db` | Room3 entities, DAOs, relations, type converters |
| Domain API | `domain/chats-domain-api` | models, `ConversationRepository`, use case / task / observer interfaces, `ChatSyncManager` |
| Domain impl | `domain/chats-domain-impl` | `Default*` use cases, tasks, observers (`@Factory` / `@Singleton`) |
| Data | `data` | `RemoteConversationApi`, repositories, mappers, paging mediator, sync manager, upload task |
| Presentation API | `presentation/chats-presentation-api` | `ChatRoute`, `IConversationScreen` |
| Presentation impl | `presentation/chats-presentation-impl` | screen, ViewModels, components, UI models |
| DI | `chats-di` | `chatFeatureConfiguration` (Koin) |

Dependency direction: presentation-impl → domain-api ← domain-impl; data → domain-api + db; `chats-di`
includes all of them plus the **users** feature (senders, presence). Registered in `root-database`
(`HowzappRoomDatabase`, schema still v1, no migrations) and started from `root-di` (`SyncCoordinator`).

## 2. Layers

### 2.1 UI (presentation)

- **Entry:** `IConversationScreen(conversationId)` (impl `IConversationScreenImpl`, `@Factory`). Navigation:
  `ChatRoute.ConversationRoute(conversationId)` is bound in `chatNavigationModule` (Nav3 `navigation<>`).
  `ChatRoute.ConversationListRoute` exists but has no screen.
- **Screen scoping** (`ConversationScreenImpl.kt`): one `ViewModelStoreProvider` per conversation
  (`rememberViewModelStoreProvider(key = conversationId)`); every component takes its own
  `ViewModelStoreOwner` from it (`rememberConversationViewModelStoreOwner(key)`), so the screen never
  knows which ViewModels exist. A Koin `ConversationScope` is held by `ConversationScopeHolder` (a
  ViewModel in the same provider) so it survives configuration changes and closes only when the screen
  leaves. Scaffold = `ConversationTopBar` + `ConversationMessages` + `ConversationInputBar`.
- **Atomic UI:** each part has its own ViewModel (`@KoinViewModel`, `@Scope(ConversationScope::class)`,
  `@InjectedParam conversationId`):
  - `ChatContentViewModel` — paged messages + date/unread separators (`insertSeparators`), pending
    (outbox) messages, retry/delete of failed ones, marks messages read, scroll-to-first-unread /
    to-message offsets.
  - `ChatInputViewModel` — draft text, reply target, sends text / images / document / voice via
    `SendMessageUseCase`; clears draft only after the enqueue succeeded.
  - `ChatTopBarViewModel` — conversation header (direct peer with live presence, or group), selection
    mode, reply-to-selection.
  - `VoiceNoteMessageViewModel` — one per voice note item; observes the shared audio coordinator.
- **`ConversationMediator`** (`@Scoped` in `ConversationScope`): the only channel between the
  component ViewModels — reply target, selected messages, scroll-to-message events.
- **`ConversationAudioCoordinator`**: owns the conversation's single `MediaPlayerWrapper` (created on
  demand, released on stop/end and when the scope closes via `conversationScopeModule`'s `onClose`).
- **Components** (`components/`): `MessagesList` (reverse layout, paging), `PersonMessageItem`,
  `TextMessageUiItem`, `ImageMessageUiItem`, `VoiceMessageUiItem`, `MessageContainer`, `MessagePreview`
  (reply quote), `SwipeToReply`, `ChatInputBar` (text, image/document pickers, voice recorder),
  `ChatTopAppBar`, separators (`DateSeparatorItem`, `UnreadMessagesSeparatorItem`, `CombinedSeparatorItem`),
  system banners/messages, `ProfileMarkerItem`.
- **UI models:** `ListItem` (message or separator), `MessageUiItem`, `PendingMessageUiItem`,
  `ConversationUiItem` (Direct/Group), `OwnerMetadata` (You vs Other + read status), `OnlineStatus`
  (`Typing` / `RecordingAudio` have no data source yet).
- **Behaviour notes:** list is newest-first with `reverseLayout`; the paging key is `initialOffset`
  (first unread, else newest); unread separator is inserted where unread meets read; pending messages
  render below sent ones; swipe on a message sets the reply target.

### 2.2 Domain

Models (`chats-domain-api/models`): `Conversation` (`Direct(to)` / `Group(title, avatarUrl, participants…)`),
`ConversationMessage` (+ `MessageContent` sealed: Text, Image, Video, Voice, Audio, Document, Gif, Sticker,
Location, Contact, Poll, Call, System), `MessageDraft` (Text/Images/Video/Document/Voice, each with
`replyTo`), `MessageOutboxEntry`, `OutboxMessage`, `MessageUpload(+Status)`, `PendingMessageAcks`,
`MessageAcks` (`DeliveryReceipt`, `ReadReceipt`), `MessageDeliveryStatus` (SENT/DELIVERED/READ).

**Use cases (user-initiated)** — interface in api, `Default*` in impl:

| Use case | Purpose |
|---|---|
| `SendMessageUseCase` | draft → PENDING outbox entry + one upload per attached file (upload id == media id); returns outbox id; throws on empty draft |
| `ObserveForPagedMessagesUseCase` | `Flow<PagingData<ConversationMessage>>` from `initialOffset` |
| `ObserveConversationUseCase`, `ObserveConversationOutboxMessagesUseCase`, `ObserveUnreadMessagesCountUseCase` | reactive reads |
| `GetFirstUnreadOffsetUseCase`, `ResolveMessageOffsetUseCase` | scroll anchors |
| `MarkMessagesAsReadUseCase` | marks incoming messages read up to a seqNo and queues one `ReadReceipt` per newly read message |
| `RetryFailedOutboxMessageUseCase`, `DeleteFailedOutboxMessageUseCase` | only for FAILED/CANCELLED entries; return false otherwise |

**Tasks (system-initiated, plain classes)**: `ConversationsSyncWithServerTask` (handshake → per-conversation
sync from last seqNo, skips conversations unknown locally), `MessageUpdatesHandlerTask` (re-fetch a known message),
`MessageReceiptsRequiredHandlerTask` (decide whether a server "receipt required" becomes a pending ack),
`PendingToReadyOutboxConverterTask` (upload files, swap local file → public url, PENDING → READY, else FAILED),
`NewMessageUpstreamTask` (send + store the server message), plus `SaveMessagesToLocalDatabaseTask` /
`MessageFileUploadTask` (interfaces, implemented in data).

**Observers (started by `SyncCoordinator`)**
- `ConversationSyncTriggerObserver`: consumes `ChatSyncManager.events` (sync trigger, message updated,
  delivery/read receipt required) and runs a full sync on every transition to `Connected`.
- `MessageOutboxUpstreamObserver`: only when connected; per conversation only the oldest unsent entry
  ("head") is processed — a FAILED/CANCELLED head blocks later entries until deleted or retried;
  conversations run in parallel; up to 3 send retries with exponential backoff (1s, 2s…); upload failure marks
  the whole batch FAILED.
- `PendingMessageAcksUpstreamObserver`: sends pending acks (`bufferUniqueSequential` by id) when connected,
  marks done on success.

### 2.3 Data

- **Repository:** `ConversationRepositoryImpl` (implements `ConversationRepository`) over
  `ConversationLocalRepository(Impl)` (Room, `Database.withWriteTransaction`) and `ConversationApi`.
- **Remote:** `ConversationApi` ← `RemoteConversationApi` over the authenticated `SafeNetworkRequest`.
  Reads retry transient failures (IO, 429, 5xx); writes (send message, acks) do **not** retry (callers do,
  and the outbox needs to see the failure). `syncConversationFromServer` pages until a short page.
- **Paging:** `ConversationRemoteMediator` — REFRESH loads the newest page (`keySeqNo = Long.MAX_VALUE`),
  APPEND loads older than the last item's seqNo, PREPEND is a no-op (new messages arrive via websocket/sync).
  End reached when the page is empty or contains `seqNo == 1`. Skips the initial refresh when messages exist.
- **Mappers:** `ConversationMappers`, `MessageMappers` (DTO ↔ domain ↔ entity), `OutboxMappers`,
  `ChatEventMappers` (websocket DTO ↔ `ChatEvent`, epoch ms ↔ `Instant`).
- **Sync:** `ChatSyncManagerImpl` adapts the infra `SyncManager<ServerToClient, ClientToServer>` to
  `ChatSyncManager` (filters `ChatBasedServerToClient`).
- **Uploads:** `DefaultMessageFileUploadTask` builds `UploadFileRequest`s for the batch's not-yet-completed
  uploads and writes each progress/complete/fail/cancel update into `MessageUploadsEntity`; cancellation
  signal = the batch's outbox row turning CANCELLED.
- **DB (`chats-db`):**
  - `ConversationEntity` (+ `DirectConversationEntity`, `GroupConversationEntity`,
    `GroupConversationParticipantsCrossRef` → `UserEntity`), relations `ConversationRelation`/`GroupConversationRelation`.
  - `ConversationMessageEntity` (FK → conversation cascade; unique `(conversation, seqNo)`; JSON-stored content,
    reactions, delivery status).
  - `ConversationMessageOutboxEntity` (unique `batchId`; status PENDING/READY/FAILED/CANCELLED; `replyTo`),
    `MessageUploadsEntity` (FK cascade to outbox by `batchId` and to conversation),
    `PendingMessageAcksEntity` (`isDone`).
  - DAOs: `ConversationDao`, `ConversationMessageDao` (PagingSource), `ConversationMessageOutboxDao`,
    `MessageUploadsDao`, `PendingMessageAcksDao`. Converters: `ConversationColumnTypeConverters`.

## 3. API design

DTOs live in `howzapp-common` (`dto/`, `requests/`, `responses/`, `websocket/`); the client follows them.
Timestamps are epoch milliseconds. Route constants: `feature/chats/data/src/remote/ConversationApiRoutes.kt`
(**paths are placeholders; the backend does not implement them yet**).

### HTTP

| Route | Request → Response | Notes |
|---|---|---|
| `POST /api/v1/conversations/messages/history` | `MessageHistoryRequest(conversationId, keySeqNo, loadSize)` → `MessageHistoryResponse(history)` | older than `keySeqNo`, newest first; `Long.MAX_VALUE` = newest page |
| `POST /api/v1/conversations/messages` | `NewMessageRequest(conversationId, localBatchId, messageContent, replyTo?)` → `NewMessageResponse(originalMessage, localBatchId)` | server must de-duplicate on `localBatchId` |
| `POST /api/v1/conversations/messages/acks` | `MessageAckRequest(conversationId, messageId, type DELIVERED/READ)` → empty | |
| `POST /api/v1/sync/handshake` | none → `SyncHandshakeResponse(conversations)` | ids that have something to sync |
| `POST /api/v1/sync/conversation` | `SyncConversationRequest(conversationId, lastSeqNo, loadSize)` → `SyncConversationResponse(messages, pendingSyncDto)` | client pages until short page; `pendingSyncDto` ignored |
| `GET /signing-url?sizeBytes=` | → `{presignedUrl, publicUrl}` | then S3 `PUT` (via `KtorFileUploadClient`) |
| `POST /commit` | `{"publicUrl"}` | confirms the upload |
| `POST /presence/query` | `PresenceQueryRequest(targetUserIds)` → `PresenceQueryResponse` | users feature, `PresenceApi` |

`MessageDto` = messageId, conversationId, seqNo, senderId, `MessageContentDto` (sealed, one case per content
type), timestamp, reactions, replyTo, forwarded/edited/starred/deleted, status, isRead.

### WebSocket (server → client, discriminator `type`)

`chat.sync_trigger`, `chat.message_updated(conversationId, messageId)`,
`chat.delivery_receipt_required(conversationId, messageId, timestamp)`,
`chat.read_receipt_required(…)`, and `presence.changed(userId, state ONLINE/OFFLINE/UNKNOWN, lastSeen?)`.
Events are hints; data is fetched over HTTP.

### Message send flow (end to end)

`SendMessageUseCase` → outbox row (PENDING) + uploads → `MessageOutboxUpstreamObserver` picks the conversation
head → `PendingToReadyOutboxConverterTask` (upload → public urls → READY) → `NewMessageUpstreamTask`
(`POST messages`, store returned message) → `markOutboxEntryAsComplete`. UI shows PENDING/READY/FAILED
entries as pending messages; failed ones offer retry/delete.

## 4. External dependencies overview

Versions: `libs.versions.toml` (repo root); references `$libs.<alias>`.

| Dependency | Used for | Where |
|---|---|---|
| Kotlin 2.4.21, Kotlin Toolchain (YAML, `kotlin build/test -m <module> -p jvm`) | build | all modules |
| Compose Multiplatform + Material3 | UI | presentation-impl (`cmp` template) |
| Koin 4.2.2 + koin-compiler-plugin 1.2.3 (`@Factory`, `@Singleton`, `@Scoped`, `@KoinViewModel`, `@InjectedParam`, `@Provided`, `@ComponentScan`) | DI; `koin-compose`, `-viewmodel`, `-navigation3` | all layers |
| Room3 3.0.3 + KSP, `room3-paging`, `sqlite-bundled` | local DB, PagingSource | chats-db, root-database |
| AndroidX Paging 3.5.0 (`paging-common`, `paging-compose`) | message paging + RemoteMediator | domain, data, presentation |
| Navigation3 (JetBrains 1.2.0) | routes (`AppNavKey`) | presentation-api/impl |
| Lifecycle ViewModel (2.11.0) | ViewModels, ViewModelStoreProvider | presentation-impl |
| kotlinx-coroutines 1.11.0, kotlinx-serialization 1.12.0-RC, kotlinx-datetime 0.8.0 | async, JSON, time | all |
| Ktor (inside `base/network`) | HTTP + websocket, via `core/network/http`, `fileupload`, `websockets` | data (not directly) |
| Coil 3.6.3 | image loading (`AppAsyncImage`) | `core/presentation` |
| Media3 1.11.1 | Android audio/video behind `core/ui/media` (`MediaPlayerWrapper`) | voice notes |
| Internal: `core/ui/filepicker`, `core/ui/voicerecorder`, `core/ui/permissions`, `core/files` (`PlatformFile`), `core/utils` (`bufferUniqueSequential`), `core/domain` (`AppConnectionState`), `infra/sync/sync-api` | platform capabilities | presentation / data |
| Other features: **users** (`UsersDomainModule`, `UsersDataModule`) | sender info, owner (`OWNER` row), presence | chats-di |
| Test: kotlinx-coroutines-test, Mokkery (`mokkery` template), compose-uitest, Robolectric 4.18.1 (DAO tests, JVM only) | tests | `test/` dirs |

## 5. Tests

Common `test` source sets (run on JVM/desktop; some also on iOS simulator): domain-impl (sync, observers,
ordered outbox send, converter, mark-read, send use case), data (API, mediator, mappers/local repo, upload task,
sync manager, event mappers), presentation (ViewModels, mediator, scope holder/resolution, UI tests for
messages list, image item, swipe + presence, whole feature). DAO tests: `root-database/test@jvm/test/outbox/*`.
Run e.g. `kotlin test -m chats-domain-impl -p jvm`.
