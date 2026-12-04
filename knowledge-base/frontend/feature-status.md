# Feature: Status (stories) — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-status.md` (open work) in step with it. Siblings: [feature-conversation.md](feature-conversation.md), [feature-users.md](feature-users.md), [feature-auth.md](feature-auth.md).

State: client side implemented and tested on JVM/desktop (domain, data, presentation, DAO tests), including the
status list and the **status creator** (camera photo/video, gallery photo/video with trimming, text on a colour, voice).
Commit `a014696` on `ktc-compat`. Open work: `todos/todo-status.md`.

## 1. Product rules (single source: `StatusRules`, `status-domain-api`)

- A status lives 24 h (`Lifetime`); it leaves the feed at exactly `createdAt + 24h`.
- Item duration (`StatusContent.displayDuration`): image 10 s; video = its length capped at 30 s; audio (voice) = its
  length capped at 30 s; text = 2 s + 80 ms per character, clamped to 5–30 s. Max text length 700.
- Creation limits (`StatusRules`): video ≤ `MaxVideoDuration` (30 s), voice ≤ `MaxAudioDuration` (30 s); the camera stops a
  recording at 30 s, the recorder has a 30 s timeout, and a longer gallery video must be trimmed to ≤ 30 s before posting.
- Viewer starts at the user's first unseen status, else the first (`UserStatuses.startIndex`, recomputed each
  time a user page becomes current). Own statuses are stored as seen, never reported.
- Users sorted by their newest status (own user included); order is frozen when the viewer opens.
- Own status shows an eye icon with the viewer count; tapping opens a bottom sheet listing viewers with
  elapsed time (`formatElapsed`).
- Gestures: tap right/left 30 % → next/previous item, past the end → next/previous user (past the last user the
  viewer closes; "previous" before the first item replays it). Holding a finger pauses. Swipe = `HorizontalPager`
  drag between users.
- One creation at a time: `CreateStatusUseCase` returns `AlreadyInProgress` while an outbox entry exists.

## 2. Module map

All under `howzapp-frontend/features/status/`.

| Layer | Module | Role |
|---|---|---|
| DB | `status-db` | entities + DAOs (registered in `root-database`, schema v1) |
| Domain API | `status-domain-api` | models, `StatusRepository`, use case/task/observer interfaces, `StatusSyncManager`, `StatusEvent` |
| Domain impl | `status-domain-impl` | `Default*` use cases, tasks, observers, `StatusDomainModule` |
| Data | `status-data` | `RemoteStatusApi`, local repo, `StatusRepositoryImpl`, sync manager, media upload task |
| Presentation API | `status-presentation-api` | `StatusRoute.StatusViewerRoute(startUserId)`, `IStatusViewerScreen(startUserId, onClose)`, `StatusRoute.StatusEntryListRoute`, `IStatusEntryListScreen(onOpenStatus, onCreateStatus)`, `StatusRoute.StatusCreatorRoute(start: StatusCreatorStart = CAMERA)`, `IStatusCreatorScreen(start, onClose)` |
| Presentation impl | `status-presentation-impl` | viewer screen, ViewModels, components |
| DI | `status-di` | `statusFeatureConfiguration`, included by `RootDiModule`; `SyncCoordinator` starts four observers |

Module names are prefixed (`status-data`, …) because folder names must be unique repo-wide.
Also touched outside the feature: `UserDao.findOwner`, `ObtainOwnerUserUseCase` (users), eye icon in
`ChatIcons.kt`, `root-database`, `root-di`, `project.yaml` (7 modules).

## 3. Layers

### 3.1 UI (presentation)

### Package layout of `status-presentation-impl` (`src/`, mirrored in `test/`)

| Package (under `...status.presentation.impl`) | Contents |
|---|---|
| `entrylist` | status list: `StatusEntryListScreenImpl`, stateless `StatusEntryListScreenContent` (scaffold + create buttons + list), `StatusEntryListViewModel`, `StatusEntryListMappers`, `StatusEntryUiModels` |
| `entrylist.components` | `StatusEntryListContent`, `MyStatusRow`, `StatusEntryRow`, `StatusRingAvatar`, `StatusSectionHeader` |
| `viewer` | viewer screen + page ViewModels: `StatusViewerScreenImpl` (ViewModel-bound), stateless `StatusViewerContent` (+ pager), `StatusFeedViewModel`, `UserStatusViewModel`, `StatusViewModelStore`, `StatusUiModels` |
| `viewer.page` | `UserStatusPage`, `UserStatusPageContent` |
| `viewer.item` | one status: `StatusItemScreen`, `StatusItemContent`, `StatusItemViewModel`, gesture layer, header, progress bars, caption |
| `viewer.content` | text / image / video content views |
| `viewer.viewers` | viewers button, sheet and rows |
| `creator` | status creator: `IStatusCreatorScreenImpl` + `StatusCreatorScreen` (ViewModel + platform slots), stateless `StatusCreatorScreenContent` (step switch), `StatusCreatorViewModel`, `StatusCreatorUiModels` (`CaptureMode`, `CreatorStep`, `StatusTextBackgrounds`) |
| `creator.camera` | `StatusCameraCapture` (owns the camera + gallery pickers + permissions), stateless `StatusCameraControls`, `StatusShutterButton`, `StatusCameraUnavailable` |
| `creator.text` | `StatusTextComposer` |
| `creator.audio` | `StatusAudioCapture` (owns the recorder, 30 s timeout), stateless `StatusAudioRecorderContent` (+ `VoiceStatusBackground`) |
| `creator.review` | `StatusImageReview`, `StatusVideoReview` (owns frame extractor + trimmer) / stateless `StatusVideoReviewContent`, `StatusVideoPreview` (owns the preview player), `StatusAudioReview` (owns its player) / stateless `StatusAudioReviewContent` |
| `creator.components` | `CreatorModeTabs`, `CaptionBar`, `CreatorIconButton`, `CreatorMessage` |
| `common` | `StatusAvatar`, `StatusTimeFormat`, `ClockFormat` (`formatClock`) (shared by the screens) |
| `di`, `preview` | Koin modules, preview fixtures (`StatusPreview`, `CreatorPreview`) |
| `screenpreviews` | screen-level previews: `StatusEntryListScreenPreview`, `StatusViewerScreenPreview`, `StatusCreatorScreenPreview` (see §8) |

- **Status list** (`IStatusEntryListScreen(onOpenStatus)` → `IStatusEntryListScreenImpl`, route `StatusRoute.StatusEntryListRoute`,
  tap → `StatusViewerRoute(userId)`): `StatusEntryListScreen` (wires `StatusEntryListViewModel`) → stateless `StatusEntryListContent`:
  `MyStatusRow` (own ring; "No updates yet" / time of newest / "Posting photo… 40%" / "Couldn't post video" + Retry, Discard),
  "Recent updates" (contacts with an unseen status) and "Viewed updates" (all seen), each a `StatusEntryRow` = `StatusRingAvatar`
  (one arc per status, oldest first, grey when seen) + name + age (`formatElapsed`). `buildStatusEntryList` (`screens/StatusEntryListMappers.kt`)
  builds it from `ObserveStatusFeedUseCase` + `ObservePendingStatusUseCase` + users + owner (the owner is recognised by id or `OWNER` type);
  feed order is kept; own statuses never appear in a section and their ring is always "active". Create buttons (`CreateStatusButtons`,
  the screen's FAB: voice, text, camera) call `onCreateStatus(StatusCreatorStart)`; tapping "My status" without own statuses starts
  the creator on the camera.

- **Status creator** (`IStatusCreatorScreen(start, onClose)` → `StatusCreatorScreen`, route `StatusRoute.StatusCreatorRoute(start)`):
  one ViewModel (`StatusCreatorViewModel`) holds the step, the text/caption `TextFieldState`s (saved in `SavedStateHandle`,
  with the mode and text background), posting and a one-off message. Steps (`CreatorStep`):
  - **Capture** with `CreatorModeTabs` (Text · Camera · Voice) and a close button:
    - *Camera* (`StatusCameraCapture`): asks Camera then RecordAudio permission (video sound only if granted); `CameraPreview` +
      `StatusCameraControls`: tap the shutter for a photo, hold it to record (released → stop; the camera stops at 30 s and keeps
      the clip), flash, lens switch, gallery buttons for a photo (`FilePickerType.Image`) or a video (`FilePickerType.Video`).
      Without a camera (desktop/denied) only the gallery buttons show.
    - *Text* (`StatusTextComposer`): centred white text on `StatusTextBackgrounds[i]` (palette button cycles), font shrinks with
      length, 700 max with a counter near the end, send once not blank.
    - *Voice* (`StatusAudioCapture`): `DefaultVoiceRecorderWrapper` with `RecorderConfig(timeoutMs = 30 s)`; tap to record, ring
      fills to 30 s, stop or cancel; the timeout stops and keeps it.
  - **ReviewImage** (photo + `CaptionBar`), **ReviewVideo** (`StatusVideoReview`: `DefaultVideoFrameExtractor` loads 10 frames
    and the length; `VideoTrimRangeSelector` picks the kept part, at most 30 s, initially the first 30 s; `StatusVideoPreview` plays
    the kept part in a loop (`MediaRequest.Local` via `LocalStatusPlayerFactory`; restarts from the new start 200 ms after the range
    settles; tap to pause; speaker button top-right mutes/unmutes the preview only (`SetMuted`, saved per video); paused while trimming/posting or the screen is stopped; without a player — desktop — the frame at the
    range start shows instead); send posts the original
    when all of it is kept, else `DefaultVideoTrimmer` trims first and the trimmed copy is posted), **ReviewAudio** (`StatusAudioReview`:
    play/pause of the recording via `MediaRequest.Local(path, isAudioOnly = true)` with position "0:04 / 0:18" and a progress bar,
    rewinds after the end, pauses while posting or when the screen stops; no player → length only; "Record again", send). Close/back returns to the capture mode it came from and clears the caption.
  - Posting builds a `StatusDraft` (`LocalStatusMedia` with size from `PlatformFileFactory`, MIME from the extension —
    `mimeTypeOf` — durations rounded to whole seconds within 1..30) and calls `CreateStatusUseCase`: `Queued` closes the creator
    (upload continues; progress in "My status"), `AlreadyInProgress` shows a message and stays open.
  - The camera, recorder, frame extractor and trimmer are created in their step's composition and released when it leaves.

- **Entry:** `IStatusViewerScreen` → `StatusViewerScreenImpl`: a `HorizontalPager` of `UserStatusPage`s.
  `StatusFeedViewModel` gives the (frozen) user order; a blank `startUserId` means the first user.
  Navigation is bound by `statusNavigationModule` (navigates with `LocalAppNavigator.current`, never `koinInject`) — **not yet added to the app's Nav3 polymorphic installer**.
- **Atomic UI, one ViewModel per component, scoped to its composition** via `StatusViewModelStore`
  (ViewModelStoreProvider per screen, owner per page/item):
  - `UserStatusViewModel` (per user page): items, current index, `onActivated` recomputes the start index,
    events `NextUser`/`PreviousUser`, `restartCurrentItem`.
  - `StatusItemViewModel` (per status item): runs the progress timer, pauses on press / sheet open /
    video buffering, exposes a `finished` flow, marks the status viewed exactly once, and for own statuses
    observes + refreshes the viewers; viewer names are observed (`ObserveUsersUseCase`), so a name stored later shows.
  - Names and photos are observed everywhere: `StatusEntryListViewModel` (`ObserveUsersUseCase`,
    `ObserveOwnerUserUseCase`), `UserStatusViewModel` (`ObserveUserUseCase`); helper `common/ObserveUserMap.kt`.
- **Components:** `StatusProgressBar(s)` (one bar per item), `StatusAvatar`, `StatusUserHeader`,
  `StatusContentView` (dispatcher) with `StatusTextContent`/`StatusImageContent`/`StatusVideoContent`/`StatusAudioContent`
  (voice: mic on the voice gradient, played like a video through `LocalStatusPlayerFactory` with `MediaRequest.Audio`)/`StatusCaption`, `StatusViewersButton` + `StatusViewersSheet`(`Content`) + `StatusViewerRow`, `StatusProgressBar(s)`, `StatusItemContent` (stateless screen),
  `StatusGestureLayer` (30 % tap zones, long-press pause), `StatusItemScreen`, `UserStatusPage`.
- **Video:** the `MediaPlayerWrapper` is created inside the video's composition and released when it leaves,
  obtained through `LocalStatusPlayerFactory` (swappable in tests). Desktop has no native player
  (`NativePlayerEngine` is `TODO()` on JVM): the UI shows "Video playback is not supported here".

### 3.2 Domain

Models: `StatusItem`, `StatusContent` (Text / Image / Video / Audio), `UserStatuses`, `StatusViewer`,
`StatusViewReceipt`, `StatusDraft` (Text / Image / Video / Audio), `CreateStatusResult`, `StatusOutboxEntry`, `StatusRules`.
`CreateStatusUseCase` rejects a video or audio outside 1..30 s; audio is uploaded like other media (`withMediaUrl`).

**Use cases (user-initiated):** `ObserveStatusFeedUseCase` (re-emits at the next expiry so expired items drop out),
`ObserveUserStatusesUseCase`, `ObserveStatusViewersUseCase`, `RefreshStatusViewersUseCase` (looks the viewers up
through `ResolveUsersUseCase` before storing them),
`MarkStatusAsViewedUseCase` (stores a receipt via `insertIfAbsent`), `CreateStatusUseCase`,
`ObservePendingStatusUseCase`, `RetryFailedStatusUseCase`, `DiscardFailedStatusUseCase`.

**Tasks (system-initiated):** `StatusFeedSyncTask` (fetch `createdAt > newest stored`; the owners of the new
statuses are looked up through `ResolveUsersUseCase` before they are stored, best effort),
`ExpiredStatusCleanupTask`, `StatusViewedEventHandlerTask` (owner's viewers updated from `status.viewed`; the viewer is
looked up first),
`StatusOutboxProcessTask` (upload media, then create on the server, delete outbox entry when posted),
`StatusMediaUploadTask` (interface, implemented in data).

**Observers (started by `SyncCoordinator`):** `StatusSyncTriggerObserver` (websocket sync trigger + reconnect),
`StatusViewReceiptsUpstreamObserver` (pushes unsent view receipts), `StatusOutboxUpstreamObserver`,
`StatusExpiryObserver` (deletes the stored row + viewers at `createdAt + 24h`).

### 3.3 Data

- `StatusRepositoryImpl` over `StatusLocalRepository(Impl)` (Room) and `StatusApi` (`RemoteStatusApi`,
  authenticated `SafeNetworkRequest`); `StatusMappers` DTO ↔ domain ↔ entity; `StatusSyncManagerImpl` adapts the
  infra `SyncManager` and filters `StatusBasedServerToClient` events.
- `DefaultStatusMediaUploadTask`: uses the shared `FileUploadClient` (`/signing-url` → S3 PUT → `/commit`,
  same as chat); percent (0–100) is converted to a 0–1 fraction.
- **DB (`status-db`):** `StatusEntity`, `StatusViewerEntity` (FK cascade to status), `StatusViewReceiptEntity`
  (pending "I viewed it" upstream), `StatusOutboxEntity` (single entry, deleted once posted); DAOs `StatusDao`,
  `StatusViewerDao`, `StatusViewReceiptDao`, `StatusOutboxDao`; `StatusColumnTypeConverters` (JSON content).

## 4. API design

DTOs in `howzapp-common` (`dto/StatusDto.kt`, `requests/StatusRequests.kt`, `responses/StatusResponses.kt`,
`websocket/Status.kt`). Routes: `status-data/src/remote/StatusApiRoutes.kt`.
Served by the new backend's status service (`howzapp-new-backend/status`, see `knowledge-base/backend.md` "Status service") and by the fake server.

| Route | Request → Response | Notes |
|---|---|---|
| `POST /api/v1/status/feed` | `StatusFeedRequest(sinceTimestamp)` → `StatusFeedResponse` | active statuses of mutual contacts **and own**, `createdAt > since`, oldest first |
| `POST /api/v1/status` | `NewStatusRequest(localBatchId, content: StatusContentDto)` → `NewStatusResponse` | de-duplicated on `localBatchId`; `expiresAt = createdAt + 24h`; bad content → 400 `status.content_invalid` |
| `POST /api/v1/status/views` | `StatusViewRequest(statusId, ownerId, viewedAt)` | idempotent; unknown / not visible → 404 |
| `POST /api/v1/status/viewers` | `StatusViewersRequest(statusId)` → `StatusViewersResponse` | owner only (403) |
| `DELETE /api/v1/status/{statusId}` | 204 | owner only; not called by the client yet |
| `GET /signing-url?sizeBytes=`, `POST /commit` | as in chat | media upload |

`StatusContentDto` = Text / Image / Video / Audio (`AudioStatusDto(media, durationSeconds)`, no caption; stored as `AudioStored`); `StatusDto`, `StatusViewerDto` carry ids, timestamps (epoch ms) and content.
WebSocket (discriminator `type`): `status.sync_trigger` (a mutual contact posted or deleted, mutual contacts changed, or
the device connected), `status.viewed(statusId, viewerId, viewedAt)` (pushed to the owner). The server enforces the
limits (30 s video/voice, 700 chars) and who sees whose status (owner + mutual contacts); the client enforces the
limits locally too and shows whatever the feed returns.

Flows: **view** — item shown → `MarkStatusAsViewed` (local receipt) → upstream observer → `POST views`;
**create** — `CreateStatusUseCase` → single outbox entry → upload media → `POST status` → entry deleted (FAILED stays until
retried/discarded); **receive** — trigger/reconnect → `StatusFeedSyncTask` → store; expiry observer cleans up at +24h.

## 5. External dependencies overview

Versions: `libs.versions.toml`. Same stack as the conversation feature; status-specific notes below.

| Dependency | Used for |
|---|---|
| Kotlin Toolchain / Kotlin 2.4.21 | build; commands `kotlin build -m <module> -p jvm`, `kotlin test -m <module> -p jvm [--include-classes=…]` |
| Compose Multiplatform + Material3 (`$compose.material3`) | viewer UI, `ModalBottomSheet`, `HorizontalPager` |
| Koin 4.2.2 + compiler plugin (annotations; `module<T>()` from `org.koin.plugin.module.dsl`) | DI; `koin-compose`, `-viewmodel`, `-navigation3` |
| Room3 3.0.3 + KSP | `status-db`; tables registered in `HowzappRoomDatabase` |
| Navigation3 | `StatusRoute` (`AppNavKey`) |
| Lifecycle ViewModel | per-component ViewModels via ViewModelStoreProvider |
| kotlinx-coroutines (+test), serialization, datetime | timers (virtual time in tests), JSON, `Instant` |
| Coil 3 (`AppAsyncImage`) | image items (no load callback: the 10 s starts at show time) |
| Media3 1.11.1 behind `core/core-ui-media` (`MediaPlayerWrapper`) | Android/iOS video; not available on desktop |
| `core/core-network-fileupload` + `core/core-network-http` (Ktor) | media upload and API calls |
| `core/core-ui-camera`, `core/core-ui-voicerecorder` (30 s `timeoutMs`), `core/core-ui-videoeditor` (frames, `VideoTrimRangeSelector`, trimmer), `core/core-ui-filepicker`, `core/core-ui-permissions`, `core/core-files` | status creator |
| `infra/infra-sync-api` | websocket events |
| Users feature (`UserDao`, `ObtainOwnerUserUseCase`, user names/avatars) | owner identification and headers; needs the `OWNER` row populated |
| Test: coroutines-test (`VirtualClock` over `TestCoroutineScheduler`), Mokkery, compose-uitest | tests (isolated `koinApplication` + `KoinIsolatedContext` in UI tests) |

## 6. Tests

Common `test` source sets, run on **JVM/desktop only**: `status-domain-impl` (use cases, tasks, observers with fakes
in `StatusTestSupport.kt`), `status-data` (API, repository, sync manager, upload task), `status-presentation-impl`
(`StatusCreatorViewModelTest`, `StatusVideoPreviewUiTest`, `StatusAudioReviewUiTest`, `StatusEntryListMappersTest`, `StatusEntryListViewModelTest`, `StatusEntryListUiTest`, `StatusItemViewModelTest`, `UserStatusViewModelTest`, `StatusTimeFormatTest`, `StatusComponentsUiTest`,
`StatusViewerFeatureUiTest`), DAO tests in `root-database/test/test/status/StatusDaoTest.kt`.
UI-test tips: use `useUnmergedTree = true`, distinct text per item, `runCurrent()` for async assertions.

## 7. Known gaps

See `todos/todo-status.md`: creator not yet tried on a device (no live video/voice preview in review), users table/`OWNER`
population, no pause when backgrounded, feed fetch misses late-arriving older statuses, no desktop video, no
reply/reactions/delete, schema v1 without migrations.

## 8. Previews

Same convention as the conversation feature (see its §6): private `@Preview`s with `PreviewParameterProvider`s in the file of each
component, shared sample data in `preview/StatusPreviewFixtures.kt` (`StatusPreview`), frame from `AppPreview` (`core/core-presentation`).
- Whole-screen preview: `StatusItemContent` is the **stateless** drawing of one status (content, progress bars, header, own-status
  viewers button and sheet); `StatusItemScreen` only wires `StatusItemViewModel` to it. Previews show text/image/video, captions,
  other users vs own status, viewer sheet open.
- Video states use a player factory that fails, so previews show the "playback not supported" state of `StatusVideoContent`.
- Creator: previews for `StatusTextComposer`, `StatusCameraControls`, `StatusShutterButton`, `StatusAudioRecorderContent`,
  `StatusImageReview`, `StatusVideoReviewContent` (frames from `CreatorPreview`), `StatusAudioReviewContent`, `CreatorModeTabs`,
  `CaptionBar`, `CreatorIconButton`, `CreatorMessage`; the list's `CreateStatusButtons`; the viewer's `StatusAudioContent`.
- Not previewed: `StatusGestureLayer` (no visuals), `StatusItemScreen` / `UserStatusPage` / `UserStatusPageContent` (ViewModel-bound).
- **Screen previews** (`screenpreviews/`, convention in `CLAUDE.md`): whole screens in every state, light and dark, named via
  `ScreenPreviewParameterProvider` (`core/core-presentation/preview`):
  - `StatusEntryListScreenPreview` → `StatusEntryListScreenContent`: loading, no updates, recent + viewed, own + contacts, only viewed,
    only own, posting photo / text / voice over own status, video failed.
  - `StatusViewerScreenPreview` → `StatusViewerContent` (loading, empty) and `StatusItemContent` full-screen (text, long text, photo,
    photo with caption, video, video with caption, voice, paused, own with/without viewers, viewers sheet open).
  - `StatusCreatorScreenPreview` → `StatusCreatorScreenContent` with stateless slot contents: camera ready / flash / recording /
    one lens / denied / no camera, text empty / typed / long / posting, voice ready / recording / near limit, photo review
    (+ posting), video review whole / loading / trimming / unreadable, voice review / playing / no player / posting, still-posting message.
  - `test/screenpreviews/ScreenPreviewsRenderTest` renders every case.
  Also not previewed (they own platform wrappers): `StatusCreatorScreen`, `StatusCameraCapture`, `StatusAudioCapture`, `StatusVideoReview`, `StatusVideoPreview`, `StatusAudioReview`.
