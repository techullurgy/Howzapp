# Feature: Conversation (chats) — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-conversation.md` (open work) in step with it. Siblings: [feature-status.md](feature-status.md), [feature-users.md](feature-users.md), [feature-auth.md](feature-auth.md).

State: client side implemented and tested (JVM; common tests of data/domain/users/presentation also ran
on the iOS simulator). Backend, app shell wiring and known gaps: see `todos/todo-conversation.md`.

## 1. Module map

All under `howzapp-frontend/features/chats/` (module folder names must be unique across the repo).

| Layer | Module (path in `project.yaml`) | Role |
|---|---|---|
| DB | `chats-db` | Room3 entities, DAOs, relations, type converters |
| Domain API | `chats-domain-api` | models, `ConversationRepository`, use case / task / observer interfaces, `ChatSyncManager` |
| Domain impl | `chats-domain-impl` | `Default*` use cases, tasks, observers (`@Factory` / `@Singleton`) |
| Data | `chats-data` | `RemoteConversationApi`, repositories, mappers, paging mediator, sync manager, upload task |
| Presentation API | `chats-presentation-api` | `ChatRoute`, `IConversationScreen` |
| Presentation impl | `chats-presentation-impl` | screen, ViewModels, components, UI models |
| DI | `chats-di` | `chatFeatureConfiguration` (Koin); also provides `MediaStorage` and `FileDownloader` |
| Shared | `core/core-download` (`howzapp-frontend/core/core-download`) | platform-abstracted file downloads + private media storage (see 2.4) |

Dependency direction: presentation-impl → domain-api ← domain-impl; data → domain-api + db; `chats-di`
includes all of them plus the **users** feature (senders, presence). Registered in `root-database`
(`HowzappRoomDatabase`, schema still v1, no migrations) and started from `root-di` (`SyncCoordinator`).

## 2. Layers

### 2.1 UI (presentation)

### Package layout of `chats-presentation-impl` (`src/`, mirrored in `test/`)

One folder (= one package) per screen/area; inside it the screen wiring, ViewModels, mappers and UI state sit next to the composables they serve;
`.../components` and `.../item` hold stateless composables with their previews. Nothing is grouped by file type across areas.

| Package (under `...chats.presentation.impl`) | Contents |
|---|---|
| `conversationlist` | `ConversationListScreenImpl`, stateless `ConversationListScreenContent` (scaffold + list), `ConversationListViewModel`, `ConversationListMappers`, `ConversationListItemUi` (UI models) |
| `conversationlist.components` | `ConversationListContent`, `ConversationListItem`, `ConversationAvatar`, `UnreadCountBadge` |
| `conversation` | screen + scope: `ConversationScreenImpl`, stateless `ConversationScreenContent` (scaffold with top bar / messages / composer slots), `ConversationScopeHolder`, `ConversationViewModelStore`, `ConversationMediator`, `ConversationAudioCoordinator` |
| `conversation.messages` | message list: `ConversationMessages` (ViewModel-bound) + stateless `MessagesList`, `MessageGrouping` (bubble anchor, lazy content types), `ChatContentViewModel`, `MessageEvent` + `LocalMessageEvents` + `MessageInteractionsViewModel` (whole-message events), `ConversationUiMappers`, `SelectableMessage`, `SwipeToReply`, pending rows, `ReportSeenIncomingMessages` |
| `conversation.messages.item` | `MessageItemViewModel` contract + `rememberMessageItemViewModel`; the bubble chrome: `MessageContainer`, `PersonMessageItem`, `PersonMessageRow` (side + avatar), `ReplyQuote`, status icon, system banner/message, profile marker |
| `conversation.messages.item.content` | one file per message type (`TextMessageUiItem`, `ImageMessageUiItem`, …) and their parts (`ImageTile`, `WavePattern`); for types with behaviour also `XxxMessageViewModel` + binding `XxxMessageItem` (voice, audio, video; `PlayableAudioItemViewModel` shared by voice/audio) |
| `conversation.messages.separator` | date / unread / combined separators |
| `conversation.input` | `ConversationInputBar` (ViewModel-bound) + stateless `ChatInputBar`, `WaveformDownsample`, `ChatInputViewModel`, `VoiceRecorderRow`, `ReplyPreview`, action buttons |
| `conversation.topbar` | `ConversationTopBar` (ViewModel-bound) + stateless `ChatTopAppBar`, `ChatTopBarViewModel`, `SelectionTopBar`, `HeaderProfilePicture` |
| `conversation.media` | `MediaDownloadViewModel`, `RememberMediaDownload` (`rememberMediaDownload`, `MediaDownloadBinding`, `LocalMediaDownloads`), `MediaDownloadButton`, `MediaDownloadStatusUi` (`needsAction`, `actionIcon`, `progressText`, …), `ProgressRing`, `FormatFileSize` |
| `conversation.videoplayer` | video player: `VideoMessagePlayerScreenImpl`, `VideoMessagePlayerViewModel`, stateless `VideoMessagePlayerContent` (+ `VideoPlayerTopBar`, `VideoPlayerControls`, `VideoSeekBar`), `VideoSource` (`resolveVideoSource`) |
| `conversation.common` | helpers used across areas: `MessagePreviewText` (`previewText`, `senderName`, call/system labels), `OwnerMetadataColors` (`tint`, `muted`), `DurationFormat` (`formatDuration`), `TimeFormat` (`instantFormatToString`, `formatLastSeen`, `toLocalDateTime`) |
| `conversation.model` | UI models: `ConversationUiItem`, `ListItem`, `MessageUiItem`, `OwnerMetadata`, … |
| `di`, `preview` | Koin modules (`@ComponentScan` covers all sub-packages), preview fixtures (`ChatPreview`) |
| `screenpreviews` | screen-level previews: `ConversationListScreenPreview`, `ConversationScreenPreview`, `VideoMessagePlayerScreenPreview` (see §6) |

Put a new file in the package of the area it belongs to; a new area gets a new package.

- **Entry:** `IConversationScreen(conversationId)` (impl `IConversationScreenImpl`, `@Factory`). Navigation:
  `ChatRoute.ConversationRoute(conversationId)` is bound in `chatNavigationModule` (Nav3 `navigation<>`). Its entries navigate with `LocalAppNavigator.current` (`core-navigation`, provided by `Nav3App`), never `koinInject<Navigator>()`: the navigator exists only at runtime, so Koin's compile-time check (KOIN-D003) would fail.
  `ChatRoute.ConversationListRoute` is bound to the conversations list (below); tapping a row navigates to `ConversationRoute`.
- **Conversations list** (`IConversationListScreen(onOpenConversation)`, impl `IConversationListScreenImpl`):
  `ConversationListScreen` (wires `ConversationListViewModel`) → stateless `ConversationListContent` (loading / empty / `LazyColumn`)
  → `ConversationListItem` = `ConversationAvatar` (picture or first letter) + title + last-message line + time + `UnreadCountBadge` ("99+" above 99).
  `ConversationListViewModel` resolves the signed-in user (`ObtainOwnerUserUseCase`) and the users it needs (`ObtainUserFromUserIdUseCase`),
  then `ConversationSummary.toListItemUi` (`screens/ConversationListMappers.kt`) builds `ConversationListItemUi`:
  title/avatar = peer (direct) or group; preview = `content.previewText()`, prefixed by **"You: "** when I sent it (direct and group),
  by the **sender's name** in a group, nothing for the peer in a direct chat or for system events; deleted → "This message was deleted";
  no message → "No messages yet". Time label = `HH:mm` today, "Yesterday", "3 Dec", "3 Dec 2023" (`formatListTimestamp`).
- **Screen scoping** (`ConversationScreenImpl.kt`): one `ViewModelStoreProvider` per conversation
  (`rememberViewModelStoreProvider(key = conversationId)`); every component takes its own
  `ViewModelStoreOwner` from it inside `ConversationComponentScope(key)` (`"top_bar"`, `"content"`,
  `"interactions"`, `"input"`), so the screen never knows which ViewModels exist. The scope also wraps the
  component in `SaveableStateProvider(key)` of the screen's `rememberSaveableStateHolder()`
  (`LocalConversationSaveableStateHolder`), which gives it its own `LocalSavedStateRegistryOwner`: without it all
  components shared the screen's registry, where `SavedStateHandle`s are filed by ViewModel key only, so the input
  draft was lost on process death (or restored into another component). Covered by `ConversationComponentScopeTest`
  (fails without the wrapper). Message item ViewModels already get a registry per item from `LazyColumn`. A Koin `ConversationScope` is held by `ConversationScopeHolder` (a
  ViewModel in the same provider) so it survives configuration changes and closes only when the screen
  leaves. Scaffold = `ConversationTopBar` + `ConversationMessages` + `ConversationInputBar`.
- **Atomic UI:** each part has its own ViewModel (`@KoinViewModel`, `@Scope(ConversationScope::class)`,
  `@InjectedParam conversationId`):
  - `ChatContentViewModel` — the list's data only: paged messages + date/unread separators
    (`insertSeparators`), pending (outbox) messages, marks messages read, scroll-to-first-unread /
    to-message offsets (it follows the mediator's scroll requests).
  - `ChatInputViewModel` — draft text, reply target, sends text / images / document / voice via
    `SendMessageUseCase`; clears draft only after the enqueue succeeded. The draft is a `TextFieldState`
    (`draft`) saved in the ViewModel's `SavedStateHandle` (key `draft`, `TextFieldState.Saver`), so it survives
    rotation and process death; `ChatInputBar`'s `BasicTextField(state = draft)` edits it directly and
    `ChatInputUiState.hasDraftText` is derived with `snapshotFlow`.
  - `ChatTopBarViewModel` — conversation header (direct peer with live presence, or group), selection
    mode, reply-to-selection.
  - `MessageInteractionsViewModel` — handles `MessageEvent`s, the gestures/actions every message shares
    (see "Message events" below).
  - Item ViewModels (`VoiceMessageViewModel`, `AudioMessageViewModel`, `VideoMessageViewModel`) — one per
    visible item of that type (see "Message events").
- **`ConversationMediator`** (`@Scoped` in `ConversationScope`): the only channel between the
  component ViewModels — reply target, selected messages, scroll-to-message events, and navigation
  requests (`ConversationNavigationRequest.OpenVideo`) that the screen turns into `onOpenVideo`.
- **Message events (how a message's events reach a ViewModel):**
  - *Whole-message* events — `MessageEvent.Tapped / LongPressed / DoubleTapped / SwipedToReply / ReplyQuoteClicked /
    RetryPendingClicked / DeletePendingClicked` — are sent to `LocalMessageEvents`, provided by
    `ConversationMessages` with `MessageInteractionsViewModel::onEvent`. It decides what they mean (long-press
    selects, a tap toggles selection only while something is selected, double tap toggles the user's ❤️ like —
    or acts as a tap while selecting, and does nothing on unsent (`outbox_…`) or deleted messages — swipe sets the
    reply target, quote asks the list to jump, retry/delete call the outbox use cases), keeping cross-message
    state in the mediator. Because `SelectableMessage` listens for double taps, a single tap on the bubble fires
    only after the double-tap timeout (content taps such as play or open video are unaffected).
  - **Reactions display:** `MessageReactionsBadge` under the bubble (`PersonMessageItem`): reactions grouped by
    emoji (`toReactionCounts`, most used first), up to 3 emojis plus the total when more than one person reacted.
    The like appears at once because the use case writes the message row first (optimistic).
    `MessagesList` therefore takes no event callbacks (only `onIncomingMessagesSeen`, which is list-level).
    A new gesture on every message (e.g. double-tap to like) = one `MessageEvent` case + its handling.
  - *Content* events go to the item's own ViewModel: each type with behaviour has `XxxMessageUiState`,
    sealed `XxxMessageEvent`, `XxxMessageViewModel : MessageItemViewModel<S, E>` (`@Scope(ConversationScope)`,
    `@InjectedParam messageId`), stateless `XxxMessageUiItem` and a binding `XxxMessageItem(message, content)`
    that creates the ViewModel with `rememberMessageItemViewModel(messageId)` (tied to the item's composition;
    null outside a conversation screen, so previews/component tests render from the message alone).
    Voice/audio: `TogglePlayback(localPath) / Play / Pause / SeekTo` through the audio coordinator; video: `Open`
    (refused for unsent `outbox_…` messages) → mediator navigation request.
  - Types without behaviour (text, image, GIF, sticker, document, location, contact, poll, call, system,
    separators) have no ViewModel yet; downloads stay in the per-media `MediaDownloadViewModel` (an image has
    one per photo), and the binding routes the download action there. An item ViewModel is cleared when its
    item scrolls away, so it keeps only state that can be rebuilt (durable state goes in the DB or a
    conversation-scoped holder like the audio coordinator).
- **`ConversationAudioCoordinator`**: owns the conversation's single `MediaPlayerWrapper` (created on
  demand, released on stop/end and when the scope closes via `conversationScopeModule`'s `onClose`).
- **Components** (packages below `conversation.*`): `MessagesList` (reverse layout, paging), `PersonMessageItem`,
  `TextMessageUiItem`, `ImageMessageUiItem`, `VoiceMessageUiItem`, one file per other content type (`Video/Gif/Sticker/Audio/Document/Location/Contact/Poll/CallMessageUiItem`; shared `MessageFileRow`, `MessageCardText`, `FormatFileSize`), `MessageContainer`, `ReplyQuote`, `SwipeToReply`, `ChatInputBar` (text, image/document pickers, voice recorder),
  `ChatTopAppBar`, separators (`DateSeparatorItem`, `UnreadMessagesSeparatorItem`, `CombinedSeparatorItem`),
  system banners/messages, `ProfileMarkerItem`.
- **UI models:** `ListItem` (message or separator), `MessageUiItem`, `PendingMessageUiItem`,
  `ConversationUiItem` (Direct/Group), `OwnerMetadata` (You vs Other + read status), `OnlineStatus`
  (`Typing` / `RecordingAudio` have no data source yet).
- **Behaviour notes:** list is newest-first with `reverseLayout`; the paging key is `initialOffset`
  (first unread, else newest); unread separator is inserted where unread meets read; pending messages
  render below sent ones; swipe on a message sets the reply target.

- **Media components & downloads (one ViewModel per component):** every media-bearing component creates its
  own `MediaDownloadViewModel(conversationId, media)` (`@KoinViewModel`, tied to its composition via
  `rememberViewModelStoreOwner()`; image grid: one per tile via `key(media.id)`). Components obtain it through
  `rememberMediaDownload(conversationId, media)`, which reads `LocalMediaDownloads` (default = Koin ViewModel; tests
  supply a Koin-free version). `MediaDownloadViewModel.status` is a `MediaDownloadStatus`; `onAction()` downloads
  (NotDownloaded/Failed), cancels (Queued/Downloading) or does nothing.
  - `ImageMessageUiItem` (per-tile `ImageTile`): Downloaded → local file (`asFileUrl`); Unsupported (desktop) → remote
    url; otherwise thumbnail or grey placeholder + `MediaDownloadButton` (nothing else is fetched before download).
  - `VideoMessageUiItem`: thumbnail + play icon + duration, **always playable**: tapping calls `onOpen` (→ `VideoMessageViewModel` → mediator navigation request → screen's `onOpenVideo` → `VideoMessagePlayerRoute`); while the video is not on the device a small download chip (corner) only starts/cancels the download and never opens the player. A message still being sent (`outbox_…`) is not clickable.
  - Voice / Audio (`PersonMessageItem`): play button becomes download / progress / retry until the file is on the
    device; once it is, the button sends `TogglePlayback(localPath)` to the item's `VoiceMessageViewModel` /
    `AudioMessageViewModel`; the `ConversationAudioCoordinator` plays `MediaRequest.Local` only.
  - `DocumentMessageUiItem`: file icon becomes the download action, subtitle shows "Downloading n%".
  - `MediaDownloadButton` (round overlay: download + size, progress ring + cancel, retry) is a ViewModel-free composable.
  - Components default `conversationId = null` (previews/tests): no gating, media shown from its url.
  - GIFs and stickers are never downloaded (rendered from their url).

### 2.1b Video message player

- **Route/API:** `ChatRoute.VideoMessagePlayerRoute(conversationId, messageId)` (ids only: serializable, survives process death), `IVideoMessagePlayerScreen(conversationId, messageId, onClose)`;
  `IConversationScreen(conversationId, onOpenVideo)` gets the navigation callback from `chatNavigationModule`; the screen collects the mediator's `navigationRequests` and calls it (items never see navigation).
- **Source:** `ObtainVideoMessageUseCase` loads the video content (null when unknown / deleted / not a video). `resolveVideoSource(media, status)`: `Downloaded` → `MediaRequest.Local(file)`, every other state → `MediaRequest.Video(url)`.
  Chosen **once** when the screen opens; a download finishing or being cancelled while watching never restarts the video. If the downloaded file cannot be played it falls back to the url once.
  Downloading is optional; the player starts playing immediately.
- **Player ownership:** the `MediaPlayerWrapper` is created and released by `VideoMessagePlayerViewModel` (per route entry), not by `remember`, so the screen can change size/host (Nav3 minimize, see `todos/todo-conversation.md` §3b) without restarting.
  `VideoMessagePlayerContent` fills whatever size it gets and takes the video surface as a slot.
- **Download state = single source of truth:** the player's top bar uses `rememberMediaDownload(conversationId, media)` — the same database-backed state (`MediaDownloadEntity`, keyed by media id) the bubble uses. Neither side holds state of its own, so progress ("4%…") shows on both and a download started or cancelled on one side shows on the other
  (cancel deletes the record, state → `NotDownloaded`). Keep it that way: never give the player its own download state.
- **Where playback is missing** (desktop/JVM `NativePlayerEngine` is a `TODO()`): the screen shows "Video playback is not supported here" and keeps the download control.

### 2.2 Domain

Conversations list: `ConversationSummary(conversation, lastMessage?, unreadCount)`, `ObserveConversationSummariesUseCase`
(`DefaultObserveConversationSummariesUseCase`: newest activity first, conversations without messages last, ties by seqNo then id).

Models (`chats-domain-api/models`): `Conversation` (`Direct(to)` / `Group(title, avatarUrl, participants…)`),
`ConversationMessage` (+ `MessageContent` sealed: Text, Image, Video, Voice, Audio, Document, Gif, Sticker,
Location, Contact, Poll, Call, System), `MessageDraft` (Text/Images/Video/Document/Voice, each with
`replyTo`), `MessageOutboxEntry`, `OutboxMessage`, `MessageUpload(+Status)`, `PendingMessageAcks`,
`PendingMessageReaction` (emoji null = removed, `createdAt` orders sending), `MessageReaction` + `MessageReactionEmojis.LIKE` (❤️),
`MessageAcks` (`DeliveryReceipt`, `ReadReceipt`), `MessageDeliveryStatus` (SENT/DELIVERED/READ).

**Use cases (user-initiated)** — interface in api, `Default*` in impl:

| Use case | Purpose |
|---|---|
| `SendMessageUseCase` | draft → PENDING outbox entry + one upload per attached file (upload id == media id); returns outbox id; throws on empty draft |
| `ObserveForPagedMessagesUseCase` | `Flow<PagingData<ConversationMessage>>` from `initialOffset` |
| `ObserveConversationUseCase`, `ObserveConversationOutboxMessagesUseCase`, `ObserveUnreadMessagesCountUseCase` | reactive reads |
| `GetFirstUnreadOffsetUseCase`, `ResolveMessageOffsetUseCase` | scroll anchors |
| `MarkMessagesAsReadUseCase` | marks incoming messages read up to a seqNo and queues one `ReadReceipt` per newly read message |
| `ToggleMessageReactionUseCase(conversationId, messageId, emoji)` | one reaction per user: adds `emoji` (replacing the user's other reaction) or removes it if it is already theirs; writes the message's reactions locally first, then queues a `PendingMessageReaction`; returns the user's reaction afterwards, null when removed or not possible (unknown/deleted message, signed-in user not stored — needs the users `OWNER` row via `ObtainOwnerUserUseCase`) |
| `RetryFailedOutboxMessageUseCase`, `DeleteFailedOutboxMessageUseCase` | only for FAILED/CANCELLED entries; return false otherwise |
| `DownloadMediaUseCase(conversationId, media)` | queues a received media (also the retry); false when the platform cannot download or the url is not http(s); relative path `<conversation>/<mediaId>.<ext>` (`MediaFiles`) |
| `CancelMediaDownloadUseCase`, `ObserveMediaDownloadUseCase` | cancel/forget; `Flow<MediaDownloadStatus>` (NotDownloaded, Unsupported, Queued, Downloading, Downloaded(absolute local path, only while the file exists), Failed) |
| `ObserveMediaDownloadModeUseCase`, `SetMediaDownloadModeUseCase` | `MediaDownloadMode` AUTOMATIC (default) / MANUAL (no UI yet) |

**Tasks (system-initiated, plain classes)**: `ConversationsSyncWithServerTask` (handshake → per-conversation
sync from last seqNo, skips conversations unknown locally), `MessageUpdatesHandlerTask` (re-fetch a known message),
`MessageReceiptsRequiredHandlerTask` (decide whether a server "receipt required" becomes a pending ack),
`PendingToReadyOutboxConverterTask` (upload files, swap local file → public url, PENDING → READY, else FAILED),
`NewMessageUpstreamTask` (send + store the server message), `AutoDownloadIncomingMediaTask` (after synced messages are stored: in AUTOMATIC mode downloads images, video, voice, audio, documents; skipped in MANUAL mode and where downloads are unsupported), `MediaDownloadUpdatesTask` (platform download update → stored state; Cancelled deletes the row), plus `SaveMessagesToLocalDatabaseTask` /
`MessageFileUploadTask` (interfaces, implemented in data).

**Observers (started by `SyncCoordinator`)**
- `ConversationSyncTriggerObserver`: consumes `ChatSyncManager.events` (sync trigger, message updated,
  delivery/read receipt required) and runs a full sync on every transition to `Connected`.
- `MessageOutboxUpstreamObserver`: only when connected; per conversation only the oldest unsent entry
  ("head") is processed — a FAILED/CANCELLED head blocks later entries until deleted or retried;
  conversations run in parallel; up to 3 send retries with exponential backoff (1s, 2s…); upload failure marks
  the whole batch FAILED.
- `MediaDownloadObserver`: subscribes to `FileDownloader.updates` (progress written only per 2 % step), then `reconcile()`s outcomes that happened while the app was not running; active rows the downloader no longer knows become FAILED.
- `PendingMessageAcksUpstreamObserver`: sends pending acks (`bufferUniqueSequential` by id) when connected,
  marks done on success.
- `PendingMessageReactionsUpstreamObserver`: same for reaction changes — oldest first (`createdAt`), one by one,
  marked done on success; every toggle is its own row so the server ends with the latest state.

### 2.3 Data

Conversations list: `ConversationDao.observeConversationSummaries()` returns `ConversationSummaryRelation` rows (conversation id, newest
message id, `COUNT(isRead = 0)` as unread count, `@Relation` to `ConversationRelation` and the last `ConversationMessageEntity`), ordered by newest
message; one Room flow re-emits on any change of conversations/messages. `ConversationRepository.observeConversationSummaries()` maps it with `toConversationSummary()`.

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
- **Media downloads:** `MediaDownloadRepositoryImpl` / `MediaDownloadSettingsRepositoryImpl` over Room (`MediaDownloadDao`,
  `MediaDownloadSettingsDao`); `DefaultSaveMessagesToLocalDatabaseTask` calls `AutoDownloadIncomingMediaTask` after its
  transaction (history paging via the remote mediator does **not** auto-download).
- **DB (`chats-db`):**
  - `ConversationEntity` (+ `DirectConversationEntity`, `GroupConversationEntity`,
    `GroupConversationParticipantsCrossRef` → `UserEntity`), relations `ConversationRelation`/`GroupConversationRelation`.
  - `ConversationMessageEntity` (FK → conversation cascade; unique `(conversation, seqNo)`; JSON-stored content,
    reactions, delivery status).
  - `ConversationMessageOutboxEntity` (unique `batchId`; status PENDING/READY/FAILED/CANCELLED; `replyTo`),
    `MessageUploadsEntity` (FK cascade to outbox by `batchId` and to conversation),
    `MediaDownloadEntity` (mediaId PK, status QUEUED/DOWNLOADING/DOWNLOADED/FAILED, progress, **relative** path; FK cascade to conversation; no row = not downloaded), `MediaDownloadSettingsEntity` (single row, no row = AUTOMATIC),
    `PendingMessageAcksEntity` (`isDone`), `PendingMessageReactionEntity` (id, conversationId, messageId, nullable
    `emoji`, `createdAt` epoch ms, `isDone`; index `(isDone, createdAt)`).
  - DAOs: `ConversationDao`, `ConversationMessageDao` (PagingSource, `updateReactions`), `ConversationMessageOutboxDao`,
    `MessageUploadsDao`, `PendingMessageAcksDao`, `PendingMessageReactionDao`, `MediaDownloadDao`, `MediaDownloadSettingsDao`. Converters: `ConversationColumnTypeConverters`.

### 2.4 Media downloads & `core/core-download`

Received media is downloaded into the app's private storage and **players/viewers use only local files**.

- **`core/core-download` (common API):** `FileDownloader` (`isSupported`, `updates: Flow<DownloadUpdate>` hot/no replay,
  `enqueue(DownloadRequest(id, url, relativePath, headers, wifiOnly))`, `cancel(id)`, `reconcile()`), `DownloadState`
  (Queued, Running(progress?), Completed(relativePath), Failed(reason, message), Cancelled), `MediaStorage`
  (`resolve/exists/delete` on relative paths; `MediaPaths.requireValid` rejects absolute/`..` paths),
  `createMediaStorage()` / `createFileDownloader(storage)` (expect/actual), `UnsupportedFileDownloader`,
  `testing.FakeFileDownloader` (in main sources, used by tests of dependants). Collect `updates` **before** `reconcile()`.
- **Android** (`DownloadManagerFileDownloader`): system `DownloadManager` (survives process death), destination
  `getExternalFilesDir("media")` (fallback `filesDir`; app-private, no permission), no notification
  (`DOWNLOAD_WITHOUT_NOTIFICATION` + `INTERNET` in the module manifest), progress by polling every 500 ms while active +
  `ACTION_DOWNLOAD_COMPLETE` receiver, `DownloadRegistry` (SharedPreferences) maps our id ↔ DownloadManager id for `reconcile()`.
  Context comes from an androidx.startup `DownloadContextInitializer`.
- **iOS** (`UrlSessionFileDownloader`): background `NSURLSession` (id `com.techullurgy.howzapp.downloads`), our id + path in
  `taskDescription`, file moved from the temp location into Application Support/media (excluded from backup); non-2xx
  responses fail as Http; outcomes with no collector are saved in `NSUserDefaults` and returned once by `reconcile()`.
  **The app delegate must forward `handleEventsForBackgroundURLSession` to `BackgroundDownloads.handleEvents(identifier, completion)`** (not wired yet, see todo).
- **JVM:** `UnsupportedFileDownloader`; status `Unsupported`, UI shows remote images and no download option.
- **Storage rule:** only relative paths are persisted (the iOS container path changes between installs/updates); resolve
  with `MediaStorage.resolve` when opening.
- **Not yet covered:** media of messages you sent from this device (they show the download action like received ones),
  settings UI, Wi-Fi-only, thumbnails (never generated), opening documents (see `todos/todo-conversation.md`).

## 3. API design

DTOs live in `howzapp-common` (`dto/`, `requests/`, `responses/`, `websocket/`); the client follows them.
Timestamps are epoch milliseconds. Route constants: `features/chats/chats-data/src/remote/ConversationApiRoutes.kt`
(**paths are placeholders; the backend does not implement them yet**).

### HTTP

| Route | Request → Response | Notes |
|---|---|---|
| `POST /api/v1/conversations/messages/history` | `MessageHistoryRequest(conversationId, keySeqNo, loadSize)` → `MessageHistoryResponse(history)` | older than `keySeqNo`, newest first; `Long.MAX_VALUE` = newest page |
| `POST /api/v1/conversations/messages` | `NewMessageRequest(conversationId, localBatchId, messageContent, replyTo?)` → `NewMessageResponse(originalMessage, localBatchId)` | server must de-duplicate on `localBatchId` |
| `POST /api/v1/conversations/messages/acks` | `MessageAckRequest(conversationId, messageId, type DELIVERED/READ)` → empty | |
| `POST /api/v1/conversations/messages/reactions` | `MessageReactionRequest(conversationId, messageId, emoji?)` → empty | sets the caller's single reaction; `emoji` null removes it. **Not on the backend yet** (it has `AddReactionForMessageUseCase`/`RemoveReactionForMessageUseCase` but no route) |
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
| Ktor (inside `base/base-network`) | HTTP + websocket, via `core/core-network-http`, `core-network-fileupload`, `core-network-websockets` | data (not directly) |
| Coil 3.6.3 | image loading (`AppAsyncImage`) | `core/core-presentation` |
| Media3 1.11.1 | Android audio/video behind `core/core-ui-media` (`MediaPlayerWrapper`) | voice notes |
| Android `DownloadManager`, iOS `NSURLSession` (background), `androidx.startup` + `androidx.core` (ktx) | platform downloads, Android context init, receiver registration | `core/core-download` |
| Internal: `core/core-download` (`FileDownloader`, `MediaStorage`), `core/core-ui-filepicker`, `core/core-ui-voicerecorder`, `core/core-ui-permissions`, `core/core-files` (`PlatformFile`), `core/core-utils` (`bufferUniqueSequential`), `core/core-domain` (`AppConnectionState`), `infra/infra-sync-api` | platform capabilities | presentation / data |
| `core/core-ui-voicerecorder` `RecorderConfig.timeoutMs`: optional limit on recorded time (pauses excluded), enforced by `DefaultVoiceRecorderWrapper`; reaching it stops and keeps the file like `Stop`. Chats sets none, so voice notes run until the user stops them | voice-note length | presentation |
| App permissions: Android `RECORD_AUDIO` (`app/androidApp` manifest), iOS `NSMicrophoneUsageDescription` (`app/iosApp/src/Info.plist`) | voice-note recording (runtime request via `core/core-ui-permissions`) | app modules |
| Other features: **users** (`users-domain-api`; its modules come from `usersFeatureConfiguration`, included by `RootDiModule`) | sender info, owner (`OWNER` row), presence | chats-domain-api (exported) |
| Test: kotlinx-coroutines-test, Mokkery (`mokkery` template), compose-uitest, Robolectric 4.18.1 (DAO tests, JVM only) | tests | `test/` dirs |

## 5. Tests

Common `test` source sets (run on JVM/desktop; some also on iOS simulator): `core/core-download` (paths, fake/unsupported downloader), domain-impl (`DefaultObtainVideoMessageUseCaseTest`, `DefaultObserveConversationSummariesUseCaseTest`; media files, download use cases, observer reconcile/progress, auto download; sync, observers,
ordered outbox send, converter, mark-read, send use case), data (`ConversationSummaryMappersTest`; API, mediator, mappers/local repo, upload task,
sync manager, event mappers), presentation (`VideoMessagePlayerViewModelTest`, `VideoSourceTest`, `VideoDownloadSourceOfTruthTest`, `VideoMessageUiTest`; `ConversationListMappersTest`, `ConversationListViewModelTest`, `ConversationListUiTest`; `MediaDownloadViewModelTest`, `MediaDownloadUiTest` per media component and state, `MessageInteractionsViewModelTest`, `MessageItemViewModelsTest` (video open/outbox, voice+audio sharing the player), `MessageEventsUiTest` (gestures incl. double tap leave the list as events; reaction badge), double-tap handling in `MessageInteractionsViewModelTest`; domain `DefaultToggleMessageReactionUseCaseTest`, `DefaultPendingMessageReactionsUpstreamObserverTest`; data `MessageReactionDataTest`; DAO `MessageReactionsDaoTest`, ViewModels, mediator, scope holder/resolution, UI tests for
messages list, image item, swipe + presence, whole feature). DAO tests: `root-database/test@jvm/test/outbox/*` and `root-database/test/test/media/MediaDownloadDaoTest.kt`. The Android `DownloadManager` and iOS `URLSession` actuals only compile in CI here and need manual verification (download, cancel, kill app mid-download then relaunch, 404, airplane mode).
Koin tip: don't use `KoinIsolatedContext` / `koinApplication` in new presentation tests of this module: the compiler plugin then validates scoped lookups of the existing tests and fails; use `LocalMediaDownloads` (see `MediaDownloadTestSupport.kt`).
Run e.g. `kotlin test -m chats-domain-impl -p jvm`.

## 6. Previews

Every previewable component has private `@Preview`s in **its own file** (one previewable component per file), driven by a
private `PreviewParameterProvider` that lists its unique states (owner You/Other, delivery statuses, download states, pending
send states, selection, light/dark, empty/long content…). Shared pieces:

- `AppPreview(isDarkTheme)` (`core/core-presentation`): theme + background + Coil placeholder for every image (no network in previews).
- `preview/ChatPreviewFixtures.kt`: `ChatPreview` sample users/media/messages, `ChatPreview.downloadStatuses`,
  `WithPreviewMediaDownload(status)` (feeds `LocalMediaDownloads`, no ViewModel/Koin), `PreviewBubble(owner)` (message bubble around a content component).
- Not previewed because they only wire ViewModels: `ConversationInputBar`, `ConversationTopBar`, `ConversationMessages`, `ConversationScreen`;
  `ReportSeenIncomingMessages` has no UI. `VoiceRecorderRow` needs the platform recorder (works on device/emulator previews).
- Convention: when you add or change a component, add/update its preview states in the same file.
- **Screen previews** (`screenpreviews/`, convention in `CLAUDE.md`): whole screens in every state, light and dark, named via
  `ScreenPreviewParameterProvider` (`core/core-presentation/preview`):
  - `ConversationListScreenPreview` → `ConversationListScreenContent`: loading, no conversations, conversations, all read, media/long previews.
  - `ConversationScreenPreview` → `ConversationScreenContent` with `ChatTopAppBar`/`SelectionTopBar`, `MessagesList`, `ChatInputBar`:
    loading, new conversation, chat (online), unread + last seen, group media not downloaded / downloading / downloaded / failed,
    selecting one / several, messages waiting to send (failed, waiting, uploading, sending), typing, replying, sending, could not send.
  - `VideoMessagePlayerScreenPreview` → `VideoMessagePlayerContent`: loading, not found, opening, buffering, streaming, paused, muted,
    streaming while downloading, download failed, playing from device, ended, no caption, network error, not supported.
  - `test/screenpreviews/ScreenPreviewsRenderTest` renders every case (sets `Dispatchers.Main` for `LazyPagingItems`).
