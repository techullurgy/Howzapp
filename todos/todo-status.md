# Status feature — remaining work

State: the client side of the status feature is implemented and tested on JVM/desktop
(`status-domain-impl`, `status-data`, `status-presentation-impl`, DAO tests in `root-database`).
The status creator (camera photo/video, gallery photo/video with trimming, text, voice) is built (see 3).

## What exists

| Layer | Module | Contents |
|---|---|---|
| DB | `features/status/status-db` | `StatusEntity`, `StatusViewerEntity`, `StatusViewReceiptEntity`, `StatusOutboxEntity` + DAOs; registered in `root-database` (schema still v1) |
| Domain API | `features/status/status-domain-api` | models (`StatusItem`, `StatusContent`, `UserStatuses`, `StatusRules`…), `StatusRepository`, use cases, observer/task/sync interfaces |
| Domain impl | `features/status/status-domain-impl` | user-initiated **use cases**; system-initiated **tasks** and **observers** (below) |
| Data | `features/status/status-data` | `RemoteStatusApi`, `StatusLocalRepositoryImpl`, `StatusRepositoryImpl`, `StatusSyncManagerImpl`, `DefaultStatusMediaUploadTask` |
| Presentation | `features/status/*` | `IStatusViewerScreen`, `StatusRoute.StatusViewerRoute`, viewer screen, one ViewModel per user page and per status item |
| DI | `features/status/status-di` | `statusFeatureConfiguration` (included in `initKoin`), `SyncCoordinator` starts the four status observers |

Use cases (user-initiated): `ObserveStatusFeed`, `ObserveUserStatuses`, `ObserveStatusViewers`,
`RefreshStatusViewers`, `MarkStatusAsViewed`, `CreateStatus`, `ObservePendingStatus`,
`RetryFailedStatus`, `DiscardFailedStatus`.
Tasks / observers (system-initiated): `StatusFeedSyncTask`, `ExpiredStatusCleanupTask`,
`StatusViewedEventHandlerTask`, `StatusOutboxProcessTask`; `StatusSyncTriggerObserver`,
`StatusOutboxUpstreamObserver`, `StatusViewReceiptsUpstreamObserver`, `StatusExpiryObserver`.

Decisions worth knowing:

- **24 h**: a status leaves the feed at exactly `createdAt + 24h` (the feed use case re-emits at the
  next expiry), and the stored row + its viewers are deleted by `StatusExpiryObserver` at the same moment.
- **Item duration** (`StatusContent.displayDuration`): image 10 s; video = its length capped at 30 s;
  text = 2 s + 80 ms per character, within 5–30 s.
- **Start position**: `UserStatuses.startIndex` = first unseen status, else 0; recomputed every time a user page
  becomes the current one. Own statuses are stored as seen, so they start at 0 and are never reported.
- **Order**: users sorted by their newest status (own user included); frozen when the viewer opens so
  pages do not move under the finger.
- **Gestures**: tap in the right/left 30 % → next/previous status, past the end → next/previous user
  (past the last user the viewer closes; "previous" before the very first status replays it). Holding a finger
  pauses. Swiping between users is the `HorizontalPager`'s drag (default snap threshold).
- **One creation at a time**: `CreateStatusUseCase` returns `AlreadyInProgress` while an outbox entry exists
  (posting, or FAILED and not yet retried/discarded).
- Videos: the `MediaPlayerWrapper` is created inside the video's composition and released when it leaves
  (`LocalStatusPlayerFactory`); the progress waits while the video buffers.

## 1. Backend contract (client already uses these)

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common` (`StatusDto.kt`, `StatusRequests.kt`, `StatusResponses.kt`, `websocket/Status.kt`).
The new backend's status service (phase 6, `howzapp-new-backend/status`, see `knowledge-base/backend.md` "Status
service") serves all of these with the shared DTOs.

- [x] `POST /api/v1/status/feed` — `StatusFeedRequest(sinceTimestamp)` → `StatusFeedResponse` (active statuses of
      the caller's mutual contacts **and the caller's own**, `createdAt > since`, oldest first; at most 2000, not paged)
- [x] `POST /api/v1/status` — `NewStatusRequest(localBatchId, content)` → `NewStatusResponse`; de-duplicated on
      `localBatchId`; `expiresAt = createdAt + 24h`; all four content kinds incl. `AudioStatusDto`
- [x] `POST /api/v1/status/views` — `StatusViewRequest(statusId, ownerId, viewedAt)`; idempotent, 200 without a body
- [x] `POST /api/v1/status/viewers` — `StatusViewersRequest(statusId)` → `StatusViewersResponse` (owner only)
- [x] WebSocket events (discriminator `type`): `status.sync_trigger` (a mutual contact posted or deleted, or became /
      stopped being a mutual contact; also on connect), `status.viewed` (`statusId`, `viewerId`, `viewedAt` — pushed to the owner)
- [x] Media: images/videos use the same `/signing-url` + `/commit` upload as chat (`StatusApiRoutes`); served by the
      media service (phase 5)
- [x] The limits are enforced by the server too (video and voice 30 s, text and captions 700 chars; 400 `status.content_invalid`).
- [x] Privacy: a status is seen by its owner and their **mutual** contacts (both have the other saved). There is no
      per-status audience ("My contacts except…") yet; see §3.
- [ ] `DELETE /api/v1/status/{statusId}` (owner only, 204) exists on the server and the fake server; the client has no
      delete yet (§4).

## 2. App shell / wiring (deliberately not done)

- [ ] Add `StatusRoute.StatusViewerRoute` to the navigation `PolymorphicModuleInstaller` and include
      `statusNavigationModule` (already part of `statusFeatureConfiguration`).
- [ ] The status list screen is built (`StatusRoute.StatusEntryListRoute`, rings, "My status" row with posting/failed state,
      create buttons → `StatusCreatorRoute`); still missing: ticking the age text (it only refreshes when the feed changes).
- [x] The users table is filled by the users feature (owner + contacts on connect); status owners and viewers are
      looked up when they arrive (`StatusFeedSyncTask`, `RefreshStatusViewersUseCase`, `StatusViewedEventHandlerTask`)
      and the screens observe them. Left: if the first feed sync runs before the `OWNER` row is stored, own statuses
      are stored unseen.
- [ ] Room schema is still version 1 with no migrations; wipe dev databases (4 new tables).
- [ ] `StatusFeedSyncTask` fetches `createdAt > newest stored`. The server stamps `createdAt` itself, but two posts
      stored at nearly the same moment can become visible out of order, so one may be missed; also a status of someone
      who just became a mutual contact is older than what is stored. On `status.sync_trigger`, fetch everything active
      (since = 0) or with an overlap.
- [ ] `StatusFeedViewModel`/`StatusViewerScreen` is registered with Koin by annotation; `statusFeatureConfiguration`
      and `chatFeatureConfiguration` both include the users modules (duplicate definitions override each other).

## 3. Status creation UI

Built: `StatusRoute.StatusCreatorRoute(start)` → `IStatusCreatorScreen` (package `creator`, see feature-status.md §3.1).
Posting progress / FAILED → Retry/Discard show in the status list's "My status" row.

- [ ] Not tried on a device yet: camera capture, hold-to-record, gallery pickers, trimming, voice recording.
- [ ] The review step is not kept across process death (the creator reopens on the capture mode; text/caption are kept).
- [ ] Only one status per post (no multi-select from the gallery); no drawing, stickers, filters, crop, text fonts.
- [ ] Audience/privacy chip ("My contacts…") — needs a server-side privacy model first.
- [x] Backend: `StatusContentDto.AudioStatusDto` (voice status, ≤ 30 s, no caption) is accepted and returned (phase 6).
- [ ] iOS file picker: `RememberIosLauncher` collects `loadInPlaceFileRepresentation` URLs asynchronously but reports
      them synchronously, so gallery picks can arrive empty (pre-existing; affects chats too).

- [ ] The file picker has to report mime type, size and, for video, the duration (see todo-conversation.md §3).
- [ ] Thumbnails (`StatusMedia.thumbnailUrl`) are never generated.

## 4. Known gaps in the client

- [ ] The viewer does not pause when the app goes to the background.
- [ ] An image's 10 s starts when it is shown, not when it has loaded (`AppAsyncImage` has no load callback).
- [ ] Video playback on desktop is not available (`NativePlayerEngine` is a `TODO()` on JVM): the viewer shows
      "Video playback is not supported here" and the progress runs on.
- [ ] No reply bar, reactions or mute/delete of a status.
- [ ] Tests run on JVM/desktop only; the common tests are not run on Android or iOS.
