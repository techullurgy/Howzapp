# Conversation feature — remaining work

State as of commit `41b18da` on `ktc-compat`. The client side of the conversation feature is
implemented and tested (170 JVM tests; the common tests of data, domain, users and presentation
also pass on the iOS simulator). What is left needs the backend, the app shell, or is a known gap.

## 1. Backend contract (client already uses these)

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

The conversation service of the new backend (`howzapp-new-backend/conversation`, `knowledge-base/backend.md`) implements
the chat contract; the conversation DTOs (`ConversationDto`, group/edit/delete/star/poll-vote requests) are in
`howzapp-common`.

- [x] **Chat HTTP routes** — history, send (`localBatchId` de-dup, `replyTo`), acks, reactions, sync handshake and
      sync conversation (paths in `features/chats/chats-data/src/remote/ConversationApiRoutes.kt` match).
- [x] **Chat WebSocket events** produced: `chat.sync_trigger`, `chat.message_updated`,
      `chat.delivery_receipt_required` (over `realtime.outbound`, delivered by the realtime service).
      `chat.read_receipt_required` is not sent.
- [x] **Conversation details** — `GET /api/v1/conversations[/{id}]` → `ConversationDto`. `ConversationsSyncWithServerTask`
      fetches `/{id}` for conversations this device doesn't know and after group events (members stored first).
- [ ] The DTO has no per-member join time: every member gets the group's `createdAt` as `joinedAt`.
- [ ] `SyncConversationResponse.pendingSyncDto` = incoming messages fetched but not acked; the client should send the
      missing DELIVERED/READ acks for them (it ignores the field today).
- [x] Groups: create (members, name, photo), group info (rename, photo, members, make / dismiss admin, remove,
      leave) and add members are built on the group routes (`feature-conversation.md` §2.1c).
- [x] Edit (your text messages), delete for everyone, star (with a starred messages screen), poll voting with
      "View votes", and creating polls are built (`feature-conversation.md` §2.1d).
- [x] Starred messages jump to the message in the chat; delete for me (server route, queued); an edit survives
      process death; stars, votes and delete-for-me are queued and retried; edit within 15 minutes and delete for
      everyone within 2 days (server and client); polls can be closed and edited by their sender (§2.1d).
- [ ] Changing sent messages, still open: edit and close / edit poll are online only (no retry when offline — they
      fail with "No connection"); the selection bar's time limits use the device clock (a wrong clock shows actions
      the server then refuses); a message hidden for you before this device stored it still costs a sync round trip;
      the unread count of a chat on the server still counts messages you deleted for yourself; never tried on a device.
- [ ] Groups, still open: system back on the new group's name step closes the screen (no back handler in the
      project yet); after leaving, the chat input still shows (sending fails on the server); no "exit and delete" of a left group; members' join times
      are all the group's creation time (the DTO has none); never tried on a device.
- [x] Realtime service (`/ws`, phase 4): delivers the events; sends `chat.sync_trigger` on connect.
- [ ] **Presence** — client calls `POST /presence/query` (`PresenceQueryRequest` → `PresenceQueryResponse`,
      route in `features/users/users-data/src/remote/PresenceApi.kt`); the user service and gateway serve it.
- [x] **Media upload** — `GET /signing-url?sizeBytes=` → `SigningUrlResponse`, S3 `PUT`, `POST /commit`
      `CommitUploadRequest` (media service, phase 5; DTOs in `howzapp-common`). The backend doesn't yet check that media
      urls in messages are committed uploads of the sender (`todo-backend.md` §7).

## 2. App shell / wiring (deliberately not done yet)

- [ ] HTTP client base URL (relative routes don't resolve today; also affects `/signing-url`).
- [ ] Token loading/refresh in `base/base-network/src/http/AuthConfigurer.kt` (`TODO()`).
- [x] `UserSessionPreferences`: `DataStoreUserSessionPreferences` in `base/base-session` (Preferences DataStore 1.3.0;
      Android `files/datastore/`, desktop `~/.howzapp/`, iOS Documents; file `session.preferences_pb`), included in `RootDiModule`.
  - [ ] Nothing writes it yet: the sign-in flow must call `setAuthInfo(...)`, and `AuthConfigurer` should read tokens from it.
  - [ ] Tokens are stored unencrypted; move them to the Android Keystore / iOS Keychain (or encrypt the file) before release.
- [x] `SystemNetworkObserver` (online/offline for sync): `base/base-network` `SystemNetworkModule` — Android `ConnectivityManager`
      default-network callback (internet + validated; `ACCESS_NETWORK_STATE` in the manifest), iOS `NWPathMonitor`, desktop polls
      network interfaces every 5 s (`PollingSystemNetworkObserver`). Android/iOS actuals are compiled only: verify on devices
      (airplane mode, Wi-Fi ↔ mobile, captive portal).
- [ ] WebSocket URL in `infra/infra-sync-impl/src/SyncManagerImpl.kt` (`"ws://...."` placeholder).
- [x] Bottom tabs wired (`shared/App.kt`): Chats → `ChatRoute.ConversationListRoute` (start), Status →
      `StatusRoute.StatusEntryListRoute`, Calls → `CallsRoute` placeholder in `root-navigation`. Tab entries carry
      `TopLevelDestination.applyAsDestination()`; `ChatRoute`/`StatusRoute` are registered for back-stack saving.
      `chatFeatureConfiguration` is already included by `initKoin`.
- [x] Conversations come from the sync (fetched when unknown, refreshed after group events); users from the users
      feature (owner + contacts on connect) and lookups wherever an unknown id arrives (`feature-users.md`).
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
- [ ] Voice notes on desktop report "not supported" (`core/core-ui-voicerecorder/src@jvm`).
- [ ] Cancelling an in-flight upload ends up `FAILED` instead of `CANCELLED` (converter overwrites it), and
      there is no cancel action in the UI yet.
- [ ] Deleting/retrying is limited to FAILED/CANCELLED entries; there is no "delete for me" for pending ones.
- [ ] GIF/image tap does nothing (no viewer); document tap does not open the file. New per-type behaviour (open image viewer,
      vote in a poll, open a location, call back, double-tap to like) follows the message-event pattern in
      `feature-conversation.md` ("Message events"): whole-message gesture → `MessageEvent`; content action → the type's own ViewModel.
- [ ] Image-message pending items show local files; check Coil loads `content://` URIs on each platform.
- [ ] Redesign (design system, `knowledge-base/frontend/design-system.md`) needs a check on devices: the shared-element
      card → chat transition and the predictive-back pop, the mesh's frame cost on low-end phones (fall back to
      `AppMeshStyle(animated = false)` or `AppMotion.Reduced` if it drops frames), and the tab rail / two-column group
      info on tablets and desktop. The Unread filter is not saved across process death.

## 3b. Video message player — minimize / move (Nav3's job)

- [ ] `VideoMessagePlayerScreen` opens full size only. Minimizing it to a small, movable (picture-in-picture style) window is the
      responsibility of Nav3 (a scene/decorator in `root-navigation`), not of the screen. What the screen must keep supporting for that:
      it fills whatever size its container gives it (no full-screen/orientation/system-bar assumptions), it only exposes `onClose`, and the
      player instance is owned by the route's ViewModel (not by `remember`), so changing scene full ↔ mini keeps playing without a restart.

- [ ] Video player: verify on device (stream, play downloaded file, fallback from a broken file, download from the player and from the bubble); desktop has no video playback; no landscape/fullscreen handling, speed or gestures yet.

- [ ] Reactions: a sync that lands before the server confirmed a like overwrites the message row and briefly hides it
      (until the confirmed message arrives); no "who reacted" sheet, no reaction picker (only double-tap ❤️), and the badge
      does not mark the user's own reaction. A failed send is retried only after the next reconnect.

- [ ] Camera in chats: `core/core-ui-camera` is built (`CameraWrapper`, `CameraPreview`; Android CameraX, iOS AVFoundation, desktop
      unsupported) but nothing in the composer opens it yet. Needs a capture screen, runtime permission requests (camera, and
      microphone for video) via `core/core-ui-permissions`, and sending the captured file as an image/video message. Engines are compiled
      only: verify photo, video (limit, audio, cancel), lens switch, flash/torch, pinch zoom and tap-to-focus on devices.

## 4. Tests still missing

- [ ] Move the DAO tests (`root-database/test@jvm/test/outbox/*`) to the common `test` source set so they
      also run on iOS (needs a Robolectric-backed Android builder, or keep them off Android).
- [ ] Voice recording flow in `ChatInputBar` (start/stop/send, permission denied, recorder error).
- [ ] End-to-end screen test with Koin: compose → pending item → failure → retry → sent.
- [ ] Android unit/instrumented runs (only JVM and the iOS simulator have been run).
- [ ] Presence: reconnect while several users are observed; persistence of last seen into a real DB.

## 5. Media downloads (client built, needs wiring and verification)

State: `core/core-download` + chats download state/use cases/observer + per-component UI are implemented (see
`knowledge-base/frontend/feature-conversation.md` §2.4). Open:

- [ ] **iOS:** forward `application(_:handleEventsForBackgroundURLSession:completionHandler:)` from the app delegate to
      `BackgroundDownloads.handleEvents(identifier, completion)` (export `core/core-download` from the `shared` framework).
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
