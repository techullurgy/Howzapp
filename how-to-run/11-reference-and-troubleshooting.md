# 11 – Reference and troubleshooting

## Routes cheat sheet (fake server)

All paths relative to `http://<host>:8080`; `Authorization: Bearer <token>` on everything except `/auth/*`, `/dev/*`, `PUT /upload/*`, `GET /media/*`.

| Area | Route |
|---|---|
| Auth | `POST /auth/code/request` · `POST /auth/code/verify` · `POST /auth/refresh` · `POST /auth/logout` |
| Me / contacts | `GET /me` · `PATCH /me/profile` · `GET\|PUT /me/privacy` · `GET /contacts` · `POST /contacts` · `DELETE /contacts/{userId}` · `POST /users/query` · `POST /presence/query` |
| Sync | `POST /api/v1/sync/handshake` · `POST /api/v1/sync/conversation` · `POST /api/v1/conversations/messages/history` |
| Messages | `POST /api/v1/conversations/messages` · `…/messages/acks` · `…/messages/reactions` · `PATCH …/messages` (edit) · `…/messages/delete` · `…/messages/delete-for-me` · `…/messages/star` · `…/messages/poll-vote` · `…/messages/poll-close` · `PATCH …/messages/poll` |
| Conversations | `GET /api/v1/conversations` · `GET /api/v1/conversations/{id}` · `POST …/direct` · `POST …/group` · `PATCH …/{id}` · `POST …/{id}/participants` · `DELETE …/{id}/participants/{userId}` · `POST\|DELETE …/{id}/admins/{userId}` |
| Status | `POST /api/v1/status/feed` · `POST /api/v1/status` · `POST …/views` · `POST …/viewers` · `DELETE /api/v1/status/{id}` |
| Media | `GET /signing-url?sizeBytes=` · `PUT /upload/{id}` · `POST /commit` · `GET /media/{name}` |
| Realtime | `GET /ws` (WebSocket, `Authorization` header or `?token=`) |
| Dev panel | `GET /dev` · `POST /dev/reset` · `GET /dev/token/{userId}` · `POST /dev/users/{id}/presence` · `PATCH /dev/users/{id}/profile` · `POST /dev/messages` · `POST /dev/acks` · `POST /dev/statuses` · `POST /dev/events/{userId}` |

Conversation routes are all under the prefix `/api/v1/conversations`.

## Websocket events (server → client)

| `type` | Payload | Sent when |
|---|---|---|
| `chat.sync_trigger` | – | a message/group change; on connect |
| `chat.message_updated` | `conversationId`, `messageId` | edit, delete, reaction, poll vote/close, star (own devices), delete-for-me (own devices), delivery/read status change (to the sender) |
| `chat.delivery_receipt_required` | `conversationId`, `messageId`, `timestamp` | on connect, for messages fetched but never acked |
| `chat.read_receipt_required` | same | only via `/dev/events` |
| `status.sync_trigger` | – | a status was created/deleted; on connect |
| `status.viewed` | `statusId`, `viewerId`, `viewedAt` | first view of the owner's status |
| `presence.changed` | `userId`, `state`, `lastSeen?` | online/offline changes, privacy changes |
| `user.updated` | `user` (what *that receiver* may see) | profile/privacy change |
| `contacts.sync_trigger` | – | contacts changed; reset |

## Message and status JSON

`"type"` is the full class name (see [01](01-setup-and-tools.md#request-bodies-need-a-type-field-for-content)).

Text message:

```json
{ "conversationId": "c-alex-maya", "localBatchId": "t-001",
  "messageContent": { "type": "com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto", "text": "Hi" },
  "replyTo": null }
```

Image message (use a sample or an uploaded `publicUrl`; every key of `MediaDto` must be present, nullable ones as `null`):

```json
{ "type": "com.techullurgy.howzapp.common.dto.MessageContentDto.ImageMessageDto",
  "medias": [ { "id": "media-1", "url": "http://localhost:8080/media/message_pic_1", "thumbnailUrl": null,
                "mimeType": "image/jpeg", "sizeBytes": 0, "width": null, "height": null } ],
  "caption": "Nice" }
```

Image status:

```json
{ "localBatchId": "st-1",
  "content": { "type": "com.techullurgy.howzapp.common.dto.StatusContentDto.ImageStatusDto",
               "media": { "id": "media-1", "url": "http://localhost:8080/media/status_image_1", "thumbnailUrl": null,
                          "mimeType": "image/jpeg", "sizeBytes": 0, "width": null, "height": null },
               "caption": null } }
```

## Limits and rules

| Rule | Value |
|---|---|
| Sign-in code | `123456`; `000000` → 410; `999999` or 5 wrong → 429; wrong → 401; bad phone → 400 |
| Access token life | 1 h (`FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS`); refresh tokens rotate |
| Edit text / edit poll | within 15 minutes of sending, sender only |
| Delete for everyone | within 2 days, sender only; delete for me: always |
| Poll | 2–12 options, distinct titles; single-answer polls take one option |
| Profile | name 1–25 chars, about ≤ 139 |
| Status | text ≤ 700 chars; video / voice ≤ 30 s; lives 24 h; visible to the owner and mutual contacts |
| Upload | file ≤ 200 MiB; each upload URL works once |
| Peer simulation | ~1.5 s per step; stops for a seeded user the moment a socket/sign-in exists for them |

## Error format

Errors are JSON `{ "error": "…" }` with the codes: 400 invalid input · 401 missing/expired token · 403 not allowed (not a member, not admin, not
the owner) · 404 unknown id/phone/media · 410 expired code · 413 upload too large · 422 too late / closed poll · 429 too many attempts.

## Troubleshooting

| Symptom | Likely cause / fix |
|---|---|
| `curl localhost:8080/dev` refuses the connection | Server not running or another port (`FAKE_SERVER_PORT`). Start with the command in [01](01-setup-and-tools.md) |
| `./gradlew` fails on the JDK version | `JAVA_HOME` must point to a JDK 25 (see `CLAUDE.md`) |
| `Cannot locate tasks that match ':howzapp-fake-server:run' as project 'howzapp-fake-server' not found` | A `settings.local.properties` / `.yaml` loads only part of the build; add the module, turn the frontend group on, or delete the file ([`knowledge-base/build.md`](../knowledge-base/build.md)) |
| App cannot reach the server | Emulator: use `10.0.2.2`, not `localhost`; phones: LAN IP and the same Wi-Fi; check the firewall for port 8080 |
| App signs in but lists are empty | Server was restarted/reset after sign-in; sign in again or pull to refresh |
| REST call → 401 | Missing `Authorization: Bearer dev-u-<name>` (check `FAKE_SERVER_DEV_TOKENS` is not `false`), or an expired real token |
| REST call → 400 "Unexpected JSON token" / "Serializer for subclass … not found" | `type` discriminator missing or misspelled (full class name!) or a required key missing (e.g. `thumbnailUrl: null` in `MediaDto`) |
| WebSocket upgrade → 401 | No/invalid token; try `?token=dev-u-maya` |
| Maya answers my messages and I wanted to do it by hand | Maya's simulation is on: open a WebSocket as Maya, or start with `FAKE_SERVER_SIMULATE_PEERS=false` |
| Views on my status rise without me doing anything | Sofia/Noah/Emma/Liam/Maya watch automatically; see [08 § 8.3](08-status-view-count.md) |
| Media is a grey box / 404 | Sample file not present in `test-images`/`test-videos`/`test-audios`; check `GET /dev` → `sampleMedia` |
| Images load on the emulator but not on the phone | URLs follow the request's `Host`; set `FAKE_SERVER_PUBLIC_URL=http://<lan-ip>:8080` if the app was configured with a different name |
| Edit/delete returns 422 on seeded messages | They are older than 15 min / 2 days; test with messages you just sent |
| Things look wrong after many tests | `POST /dev/reset` (note: accounts created with other numbers are removed) |

## Bug report template

```
Guide / step:        e.g. 08 § 8.2 step 5
Server state:        fresh reset? simulation on/off? websocket users
Observed (app):      …
Observed (wire):     request/response or ws frame, status code
Expected:            from the guide
Server log excerpt:  …
```
