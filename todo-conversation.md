# Conversation feature — remaining work

State as of commit `41b18da` on `ktc-compat`. The client side of the conversation feature is
implemented and tested (170 JVM tests; the common tests of data, domain, users and presentation
also pass on the iOS simulator). What is left needs the backend, the app shell, or is a known gap.

## 1. Backend contract (client already uses these)

The client follows the `howzapp-common` DTOs; the backend still has its own shapes.

- [ ] **Chat HTTP routes** — paths are placeholders in
      `feature/chats/data/src/remote/ConversationApiRoutes.kt`:
  - [ ] `POST /api/v1/conversations/messages/history` — `MessageHistoryRequest` (paged by `keySeqNo`, `Long.MAX_VALUE` = newest page) → `MessageHistoryResponse`
  - [ ] `POST /api/v1/conversations/messages` — `NewMessageRequest` (incl. `localBatchId` for de-duplication, `replyTo`) → `NewMessageResponse`
  - [ ] `POST /api/v1/conversations/messages/acks` — `MessageAckRequest` (`DELIVERED` / `READ`)
  - [ ] `POST /api/v1/sync/handshake` → `SyncHandshakeResponse` (backend sync-service currently uses `HandshakeRequest` with per-conversation last seqNo)
  - [ ] `POST /api/v1/sync/conversation` — `SyncConversationRequest` → `SyncConversationResponse` (client pages until a short page; backend has `/chunk` with `hasMore`)
- [ ] **Chat WebSocket events** — defined in `howzapp-common/src/websocket/Chat.kt` (`ChatServerEvents`),
      discriminator `type`: `chat.sync_trigger`, `chat.message_updated`,
      `chat.delivery_receipt_required`, `chat.read_receipt_required` (timestamps in epoch ms).
      The backend's `processIncomingFrame` is still empty.
- [ ] **Presence** — client calls `POST /presence/query` (`PresenceQueryRequest` → `PresenceQueryResponse`,
      route in `feature/users/users-data/src/remote/PresenceApi.kt`).
  - [ ] Gateway must route `/presence/query` to user-service (no service prefix in the path).
  - [ ] Pushed `UserPresenceEvent` needs `"type": "presence.changed"`, `state` as `ONLINE`/`OFFLINE`/`UNKNOWN`,
        and `lastSeen` as epoch ms (backend sends an `Instant`, no type).
- [ ] **Media upload** — client (`KtorFileUploadClient`) does `GET /signing-url?sizeBytes=` →
      `{presignedUrl, publicUrl}`, S3 `PUT`, then `POST /commit {"publicUrl"}`. media-service has
      `POST /api/v1/media/upload-url` and `/confirm` with `uploadToken` — one side must change.
- [ ] **Conversation details for sync** — sync skips conversations the device doesn't know
      (`ConversationsSyncWithServerTask`). Needs an endpoint/DTO for conversation info (direct peer
      or group title/participants), or the handshake should carry it.
- [ ] `SyncConversationResponse.pendingSyncDto` is ignored; decide what the client should do with it.

## 2. App shell / wiring (deliberately not done yet)

- [ ] HTTP client base URL (relative routes don't resolve today; also affects `/signing-url`).
- [ ] Token loading/refresh in `base/network/src/http/AuthConfigurer.kt` (`TODO()`).
- [ ] A `UserSessionPreferences` implementation (none exists; `SyncManagerImpl` depends on it).
- [ ] WebSocket URL in `infra/sync/sync-impl/src/SyncManagerImpl.kt` (`"ws://...."` placeholder).
- [ ] Make `ChatRoute.ConversationListRoute` reachable (add it to the navigation `PolymorphicModuleInstaller`, e.g. as the start route / a tab); the list screen and its tap → `ConversationRoute` navigation are built. Also navigation into `IConversationScreen` and include `chatFeatureConfiguration` where the app starts Koin
      (it already includes the users domain/data modules).
- [ ] Something must populate conversations and users locally (conversation list / contacts feature),
      including the signed-in user's `OWNER` row — "You" vs others depends on it.
- [ ] Room schema is still version 1 with no migrations; wipe dev databases after the recent schema
      changes, and add migrations before any release.
- [x] Android: `RECORD_AUDIO` in `app/androidApp/src/AndroidManifest.xml`; iOS: `NSMicrophoneUsageDescription` in
      `app/iosApp/src/Info.plist` (no photo-library key needed: the picker uses `PHPickerViewController` / `UIDocumentPickerViewController`).

## 3. Known gaps in the client

- [ ] Conversations list: the "time" label is computed when the list is emitted (it does not roll over at midnight until the next change); no search, pinned/muted/archived, typing indicator or delivery tick in the preview, no swipe actions.

- [ ] Reply quote shows "Reply to a message" — show the original sender and text (look the message up
      by `replyTo`).
- [ ] Picked files get generic MIME types (`image/*`, `application/octet-stream`); the file picker should
      report name, MIME type and image size.
- [ ] Video duration is sent as 0 from the picker (no metadata read).
- [ ] Typing / recording-audio indicators (`OnlineStatus.Typing`, `RecordingAudio`) have no data source.
- [ ] Group top bar shows no subtitle (participants or presence).
- [ ] Voice notes on desktop report "not supported" (`core/ui/voicerecorder/src@jvm`).
- [ ] Cancelling an in-flight upload ends up `FAILED` instead of `CANCELLED` (converter overwrites it), and
      there is no cancel action in the UI yet.
- [ ] Deleting/retrying is limited to FAILED/CANCELLED entries; there is no "delete for me" for pending ones.
- [ ] GIF/image tap does nothing (no viewer); document tap does not open the file. New per-type behaviour (open image viewer,
      vote in a poll, open a location, call back, double-tap to like) follows the message-event pattern in
      `feature-conversation.md` ("Message events"): whole-message gesture → `MessageEvent`; content action → the type's own ViewModel.
- [ ] Image-message pending items show local files; check Coil loads `content://` URIs on each platform.

## 3b. Video message player — minimize / move (Nav3's job)

- [ ] `VideoMessagePlayerScreen` opens full size only. Minimizing it to a small, movable (picture-in-picture style) window is the
      responsibility of Nav3 (a scene/decorator in `root-navigation`), not of the screen. What the screen must keep supporting for that:
      it fills whatever size its container gives it (no full-screen/orientation/system-bar assumptions), it only exposes `onClose`, and the
      player instance is owned by the route's ViewModel (not by `remember`), so changing scene full ↔ mini keeps playing without a restart.

- [ ] Video player: verify on device (stream, play downloaded file, fallback from a broken file, download from the player and from the bubble); desktop has no video playback; no landscape/fullscreen handling, speed or gestures yet.

## 4. Tests still missing

- [ ] Move the DAO tests (`root-database/test@jvm/test/outbox/*`) to the common `test` source set so they
      also run on iOS (needs a Robolectric-backed Android builder, or keep them off Android).
- [ ] Voice recording flow in `ChatInputBar` (start/stop/send, permission denied, recorder error).
- [ ] End-to-end screen test with Koin: compose → pending item → failure → retry → sent.
- [ ] Android unit/instrumented runs (only JVM and the iOS simulator have been run).
- [ ] Presence: reconnect while several users are observed; persistence of last seen into a real DB.

## 5. Media downloads (client built, needs wiring and verification)

State: `core/download` + chats download state/use cases/observer + per-component UI are implemented (see
`knowledge-base/frontend/feature-conversation.md` §2.4). Open:

- [ ] **iOS:** forward `application(_:handleEventsForBackgroundURLSession:completionHandler:)` from the app delegate to
      `BackgroundDownloads.handleEvents(identifier, completion)` (export `core/download` from the `shared` framework).
- [ ] **Manual verification on devices** (only compiled so far): Android `DownloadManager` and iOS background `URLSession` —
      download, cancel, kill the app mid-download and relaunch (reconcile), 404/expired URL, airplane mode, low storage.
- [ ] Settings screen for `MediaDownloadMode` (AUTOMATIC/MANUAL; use cases exist), optional Wi-Fi-only (`DownloadRequest.wifiOnly`
      exists, nothing sets it) and per-type rules.
- [ ] Media of messages sent from this device: show as downloadable like received ones; copy the sent file into `MediaStorage`
      and mark it DOWNLOADED so own voice notes/images play locally at once.
- [ ] Open a downloaded document (needs a platform file opener). (The video player is built, see 3b.)
- [ ] Thumbnails are never generated, so not-yet-downloaded images/videos show a grey placeholder.
- [ ] Delete downloaded files when a message/conversation is deleted (rows cascade, files do not).
- [ ] Download dedupe by media id assumes server media ids are unique across conversations.
