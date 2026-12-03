# Feature: Status (stories) — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todo-status.md` (open work) in step with it. Sibling: [feature-conversation.md](feature-conversation.md).

State: client side implemented and tested on JVM/desktop (domain, data, presentation, DAO tests). There is
**no status-creation UI and no status list screen** by design; the data/domain side of creation exists.
Commit `a014696` on `ktc-compat`. Open work: `todo-status.md`.

## 1. Product rules (single source: `StatusRules`, `status-domain-api`)

- A status lives 24 h (`Lifetime`); it leaves the feed at exactly `createdAt + 24h`.
- Item duration (`StatusContent.displayDuration`): image 10 s; video = its length capped at 30 s;
  text = 2 s + 80 ms per character, clamped to 5–30 s. Max text length 700.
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

All under `howzapp-frontend/feature/status/`.

| Layer | Module | Role |
|---|---|---|
| DB | `status-db` | entities + DAOs (registered in `root-database`, schema v1) |
| Domain API | `domain/status-domain-api` | models, `StatusRepository`, use case/task/observer interfaces, `StatusSyncManager`, `StatusEvent` |
| Domain impl | `domain/status-domain-impl` | `Default*` use cases, tasks, observers, `StatusDomainModule` |
| Data | `status-data` | `RemoteStatusApi`, local repo, `StatusRepositoryImpl`, sync manager, media upload task |
| Presentation API | `presentation/status-presentation-api` | `StatusRoute.StatusViewerRoute(startUserId)`, `IStatusViewerScreen(startUserId, onClose)`, `StatusRoute.StatusEntryListRoute`, `IStatusEntryListScreen(onOpenStatus)` |
| Presentation impl | `presentation/status-presentation-impl` | viewer screen, ViewModels, components |
| DI | `status-di` | `statusFeatureConfiguration`, included by `RootDiModule`; `SyncCoordinator` starts four observers |

Module names are prefixed (`status-data`, …) because folder names must be unique repo-wide.
Also touched outside the feature: `UserDao.findOwner`, `ObtainOwnerUserUseCase` (users), eye icon in
`ChatIcons.kt`, `root-database`, `root-di`, `project.yaml` (7 modules).

## 3. Layers

### 3.1 UI (presentation)

### Package layout of `status-presentation-impl` (`src/`, mirrored in `test/`)

| Package (under `...status.presentation.impl`) | Contents |
|---|---|
| `entrylist` | status list: `StatusEntryListScreenImpl`, `StatusEntryListViewModel`, `StatusEntryListMappers`, `StatusEntryUiModels` |
| `entrylist.components` | `StatusEntryListContent`, `MyStatusRow`, `StatusEntryRow`, `StatusRingAvatar`, `StatusSectionHeader` |
| `viewer` | viewer screen + page ViewModels: `StatusViewerScreenImpl` (ViewModel-bound), stateless `StatusViewerContent` (+ pager), `StatusFeedViewModel`, `UserStatusViewModel`, `StatusViewModelStore`, `StatusUiModels` |
| `viewer.page` | `UserStatusPage`, `UserStatusPageContent` |
| `viewer.item` | one status: `StatusItemScreen`, `StatusItemContent`, `StatusItemViewModel`, gesture layer, header, progress bars, caption |
| `viewer.content` | text / image / video content views |
| `viewer.viewers` | viewers button, sheet and rows |
| `common` | `StatusAvatar`, `StatusTimeFormat` (shared by both screens) |
| `di`, `preview` | Koin modules, preview fixtures (`StatusPreview`) |

- **Status list** (`IStatusEntryListScreen(onOpenStatus)` → `IStatusEntryListScreenImpl`, route `StatusRoute.StatusEntryListRoute`,
  tap → `StatusViewerRoute(userId)`): `StatusEntryListScreen` (wires `StatusEntryListViewModel`) → stateless `StatusEntryListContent`:
  `MyStatusRow` (own ring; "No updates yet" / time of newest / "Posting photo… 40%" / "Couldn't post video" + Retry, Discard),
  "Recent updates" (contacts with an unseen status) and "Viewed updates" (all seen), each a `StatusEntryRow` = `StatusRingAvatar`
  (one arc per status, oldest first, grey when seen) + name + age (`formatElapsed`). `buildStatusEntryList` (`screens/StatusEntryListMappers.kt`)
  builds it from `ObserveStatusFeedUseCase` + `ObservePendingStatusUseCase` + users + owner (the owner is recognised by id or `OWNER` type);
  feed order is kept; own statuses never appear in a section and their ring is always "active". There is **no "add status" action** yet (creation UI is open work).

- **Entry:** `IStatusViewerScreen` → `StatusViewerScreenImpl`: a `HorizontalPager` of `UserStatusPage`s.
  `StatusFeedViewModel` gives the (frozen) user order; a blank `startUserId` means the first user.
  Navigation is bound by `statusNavigationModule` — **not yet added to the app's Nav3 polymorphic installer**.
- **Atomic UI, one ViewModel per component, scoped to its composition** via `StatusViewModelStore`
  (ViewModelStoreProvider per screen, owner per page/item):
  - `UserStatusViewModel` (per user page): items, current index, `onActivated` recomputes the start index,
    events `NextUser`/`PreviousUser`, `restartCurrentItem`.
  - `StatusItemViewModel` (per status item): runs the progress timer, pauses on press / sheet open /
    video buffering, exposes a `finished` flow, marks the status viewed exactly once, and for own statuses
    observes + refreshes the viewers.
- **Components:** `StatusProgressBar(s)` (one bar per item), `StatusAvatar`, `StatusUserHeader`,
  `StatusContentView` (dispatcher) with `StatusTextContent`/`StatusImageContent`/`StatusVideoContent`/`StatusCaption`, `StatusViewersButton` + `StatusViewersSheet`(`Content`) + `StatusViewerRow`, `StatusProgressBar(s)`, `StatusItemContent` (stateless screen),
  `StatusGestureLayer` (30 % tap zones, long-press pause), `StatusItemScreen`, `UserStatusPage`.
- **Video:** the `MediaPlayerWrapper` is created inside the video's composition and released when it leaves,
  obtained through `LocalStatusPlayerFactory` (swappable in tests). Desktop has no native player
  (`NativePlayerEngine` is `TODO()` on JVM): the UI shows "Video playback is not supported here".

### 3.2 Domain

Models: `StatusItem`, `StatusContent` (Text / Image / Video), `UserStatuses`, `StatusViewer`,
`StatusViewReceipt`, `StatusDraft`, `CreateStatusResult`, `StatusOutboxEntry`, `StatusRules`.

**Use cases (user-initiated):** `ObserveStatusFeedUseCase` (re-emits at the next expiry so expired items drop out),
`ObserveUserStatusesUseCase`, `ObserveStatusViewersUseCase`, `RefreshStatusViewersUseCase`,
`MarkStatusAsViewedUseCase` (stores a receipt via `insertIfAbsent`), `CreateStatusUseCase`,
`ObservePendingStatusUseCase`, `RetryFailedStatusUseCase`, `DiscardFailedStatusUseCase`.

**Tasks (system-initiated):** `StatusFeedSyncTask` (fetch `createdAt > newest stored`),
`ExpiredStatusCleanupTask`, `StatusViewedEventHandlerTask` (owner's viewers updated from `status.viewed`),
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
**The backend `status-service` still has different shapes and is not in `project.yaml`; none of these exist server-side yet.**

| Route | Request → Response | Notes |
|---|---|---|
| `POST /api/v1/status/feed` | `StatusFeedRequest(sinceTimestamp)` → `StatusFeedResponse` | active statuses of contacts **and own**, `createdAt > since` |
| `POST /api/v1/status` | `NewStatusRequest(localBatchId, content: StatusContentDto)` → `NewStatusResponse` | de-duplicate on `localBatchId`; `expiresAt = createdAt + 24h` |
| `POST /api/v1/status/views` | `StatusViewRequest(statusId, ownerId, viewedAt)` | idempotent |
| `POST /api/v1/status/viewers` | `StatusViewersRequest(statusId)` → `StatusViewersResponse` | owner only |
| `GET /signing-url?sizeBytes=`, `POST /commit` | as in chat | media upload |

`StatusContentDto` = Text / Image / Video; `StatusDto`, `StatusViewerDto` carry ids, timestamps (epoch ms) and content.
WebSocket (discriminator `type`): `status.sync_trigger` (a contact posted), `status.viewed(statusId, viewerId, viewedAt)`
(pushed to the owner). Limits (30 s video, 700 chars) and privacy (who sees whose status) are server concerns;
the client only enforces limits locally and shows whatever the feed returns.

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
| Media3 1.11.1 behind `core/ui/media` (`MediaPlayerWrapper`) | Android/iOS video; not available on desktop |
| `core/network/fileupload` + `core/network/http` (Ktor) | media upload and API calls |
| `infra/sync/sync-api` | websocket events |
| Users feature (`UserDao`, `ObtainOwnerUserUseCase`, user names/avatars) | owner identification and headers; needs the `OWNER` row populated |
| Test: coroutines-test (`VirtualClock` over `TestCoroutineScheduler`), Mokkery, compose-uitest | tests (isolated `koinApplication` + `KoinIsolatedContext` in UI tests) |

## 6. Tests

Common `test` source sets, run on **JVM/desktop only**: `status-domain-impl` (use cases, tasks, observers with fakes
in `StatusTestSupport.kt`), `status-data` (API, repository, sync manager, upload task), `status-presentation-impl`
(`StatusEntryListMappersTest`, `StatusEntryListViewModelTest`, `StatusEntryListUiTest`, `StatusItemViewModelTest`, `UserStatusViewModelTest`, `StatusTimeFormatTest`, `StatusComponentsUiTest`,
`StatusViewerFeatureUiTest`), DAO tests in `root-database/test/test/status/StatusDaoTest.kt`.
UI-test tips: use `useUnmergedTree = true`, distinct text per item, `runCurrent()` for async assertions.

## 7. Known gaps

See `todo-status.md`: Nav3 installer wiring, status list/creation UI, backend implementation, users table/`OWNER`
population, no pause when backgrounded, feed fetch misses late-arriving older statuses, no desktop video, no
reply/reactions/delete, schema v1 without migrations.

## 8. Previews

Same convention as the conversation feature (see its §6): private `@Preview`s with `PreviewParameterProvider`s in the file of each
component, shared sample data in `preview/StatusPreviewFixtures.kt` (`StatusPreview`), frame from `AppPreview` (`core/presentation`).
- Whole-screen preview: `StatusItemContent` is the **stateless** drawing of one status (content, progress bars, header, own-status
  viewers button and sheet); `StatusItemScreen` only wires `StatusItemViewModel` to it. Previews show text/image/video, captions,
  other users vs own status, viewer sheet open.
- Video states use a player factory that fails, so previews show the "playback not supported" state of `StatusVideoContent`.
- Not previewed: `StatusGestureLayer` (no visuals), `StatusItemScreen` / `UserStatusPage` / `UserStatusPageContent` (ViewModel-bound).
