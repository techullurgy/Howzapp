# 01 – Setup and tools

## 1. Start the server

From the repository root (needs JDK 25 in `JAVA_HOME`, see `CLAUDE.md`):

```bash
./gradlew :howzapp-fake-server:run
```

If you keep a `settings.local.properties` / `settings.local.yaml` to load only part of the build, `howzapp-fake-server` must be
in it: it belongs to the frontend group (`backend=false` keeps it, `frontend=false` drops it), or list it under `modules`.
See [`knowledge-base/build.md`](../knowledge-base/build.md).

Expected console output ends with `Responding at http://0.0.0.0:8080`. Quick check:

```bash
curl localhost:8080/dev
```

It answers with the users, conversations, connected users, sample media and every dev route.

| Setting (env var) | Default | Use in tests |
|---|---|---|
| `FAKE_SERVER_PORT` | `8080` | change if the port is taken |
| `FAKE_SERVER_SIMULATE_PEERS` | `true` | set `false` when **you** want to be the only one reacting for a seeded user (see §4) |
| `FAKE_SERVER_PEER_DELAY_MILLIS` | `1500` | pace of simulated delivered/read/replies |
| `FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS` | `3600` | set to `30` to test token refresh ([10](10-offline-sync-and-reconnect.md)) |
| `FAKE_SERVER_SIGN_IN_CODE` | `123456` | the OTP the sign-in accepts |

The app already has the server address configured (`ip:port`). The emulator reaches your machine as `10.0.2.2`,
a phone reaches it by LAN IP. Media URLs in responses use whatever host the request came in on.

## 2. Who is who

| Person | Phone | userId | Dev token | Notes |
|---|---|---|---|---|
| **Alex Morgan** (the app user) | `+15550000000` | `u-alex` | `dev-u-alex` | demo account, signs in with code `123456` |
| **Maya Patel** | `+15550000001` | `u-maya` | `dev-u-maya` | always online, the default "second user" |
| Liam Carter | `+15550000002` | `u-liam` | `dev-u-liam` | offline, last seen 12 min ago |
| Sofia Rossi | `+15550000003` | `u-sofia` | `dev-u-sofia` | hides presence (`UNKNOWN`) |
| Noah Kim | `+15550000004` | `u-noah` | `dev-u-noah` | about visible to contacts only |
| Emma Johnson | `+15550000005` | `u-emma` | `dev-u-emma` | hides profile photo |
| Omar Haddad | `+15550000006` | `u-omar` | `dev-u-omar` | **not** Alex's contact; in the Weekend Trip group |

Seeded chats: `c-alex-maya`, `c-alex-liam`, `c-alex-sofia`, `c-alex-noah`, `c-alex-emma` (direct) and
`g-weekend-trip` (Alex, Maya, Liam, Omar, Noah; admins Alex + Maya), `g-family` (Emma, Alex, Sofia; admin Emma).

**Second and third user:** use Maya as the second user and Liam (or Noah) as the third. In the REST client each
user is just a different `Authorization` header. A new person who is not seeded: sign in with any other E.164
number (e.g. `+15551230001`) and code `123456`; that account gets all seeded users as contacts, a welcome chat from
Maya and a seat in *Weekend Trip*.

To sign in as a seeded user without the code: `GET /dev/token/{userId}` returns an `AuthResponse`.

## 3. REST client setup

Any client works (Postman, Insomnia, IntelliJ/VS Code `.http`, curl). Define these variables once:

```
@host   = http://localhost:8080          # use the same host:port the app uses
@alex   = dev-u-alex
@maya   = dev-u-maya
@liam   = dev-u-liam
```

Every request below is written for the VS Code / IntelliJ `.http` format. Headers for authenticated calls:

```http
POST {{host}}/api/v1/conversations/messages
Authorization: Bearer {{maya}}
Content-Type: application/json
```

curl equivalent:

```bash
curl -X POST localhost:8080/api/v1/conversations/messages \
  -H 'Authorization: Bearer dev-u-maya' -H 'Content-Type: application/json' \
  -d '{"conversationId":"c-alex-maya","localBatchId":"t-001","messageContent":{"type":"com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto","text":"Hi from REST"}}'
```

### Request bodies need a `type` field for content

Message and status contents are polymorphic. The discriminator is `"type"` and its value is the **full class name**:

| Content | `type` value |
|---|---|
| Text message | `com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto` |
| Poll | `com.techullurgy.howzapp.common.dto.MessageContentDto.PollMessageDto` |
| Image / Video / Voice / Document | `…MessageContentDto.ImageMessageDto` / `VideoMessageDto` / `VoiceMessageDto` / `DocumentMessageDto` |
| Text status | `com.techullurgy.howzapp.common.dto.StatusContentDto.TextStatusDto` |
| Image / Video / Audio status | `…StatusContentDto.ImageStatusDto` / `VideoStatusDto` / `AudioStatusDto` |

More in [11 – Reference](11-reference-and-troubleshooting.md). To skip the long type names for rich content use the
**dev panel** (`/dev/messages`, `/dev/statuses`), which takes `text`, `sampleImage`, `sampleVideo`, `sampleVoice`.

### Handy requests (copy once, reuse in every guide)

Find a message id (the newest messages of a chat, as Maya):

```http
POST {{host}}/api/v1/conversations/messages/history
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "conversationId": "c-alex-maya", "keySeqNo": 9223372036854775807, "loadSize": 5 }
```

List the conversations with unread counts:

```http
GET {{host}}/api/v1/conversations
Authorization: Bearer {{maya}}
```

Everything the server knows (users, chats, who is connected):

```http
GET {{host}}/dev
```

## 4. WebSocket client setup

Use `wscat`, `websocat`, Postman (WebSocket request) or the browser console.

```bash
npx wscat -c "ws://localhost:8080/ws?token=dev-u-maya"
```

(or `-H "Authorization: Bearer dev-u-maya"`). Rules:

* Without a valid token the upgrade is refused with **401**.
* The server only **pushes** hints as JSON with a `type`. Client → server frames are ignored (logged). Everything
  you *do* goes over REST.
* Connecting as a user makes them **ONLINE** to everyone who may see them, and immediately pushes
  `chat.sync_trigger`, `status.sync_trigger` (and `chat.delivery_receipt_required` for messages that user fetched
  but never acknowledged). Closing the last connection makes them OFFLINE with `lastSeen`.
* **Important – simulation switch:** seeded users who are *not connected* act on their own (they mark your messages
  delivered/read, reply in direct chats, vote in polls and watch your statuses, about 1.5 s apart). The moment you
  open a WebSocket as Maya (or sign in as her), the simulation for **Maya stops** and you decide when she acks,
  replies and views. Start the server with `FAKE_SERVER_SIMULATE_PEERS=false` to make *all* seeded users passive.

Events you will see (full list in [11](11-reference-and-troubleshooting.md)):

```json
{"type":"chat.sync_trigger"}
{"type":"chat.message_updated","conversationId":"c-alex-maya","messageId":"m-…"}
{"type":"chat.delivery_receipt_required","conversationId":"…","messageId":"…","timestamp":1796466746500}
{"type":"status.sync_trigger"}
{"type":"status.viewed","statusId":"s-…","viewerId":"u-maya","viewedAt":1796466746500}
{"type":"presence.changed","userId":"u-liam","state":"ONLINE"}
{"type":"user.updated","user":{"userId":"u-maya","phone":"+15550000001","displayName":"…"}}
{"type":"contacts.sync_trigger"}
```

## 5. Recommended window layout

1. The app (signed in as Alex).
2. Terminal with the server log – every request and websocket connect/disconnect is logged.
3. REST client tab *as Maya* (and a second tab *as Liam* when a guide needs a third user).
4. WebSocket client connected as Maya. For guides that watch Alex's own events, a second WebSocket as Alex is *not*
   needed – the app is that connection.

## 6. Reset between scenarios

```http
POST {{host}}/dev/reset
```

Restores the seed (messages, statuses, contacts, groups, profile and privacy changes). Sessions of the seeded users
(Alex, Maya, …) survive, and every connected client gets sync triggers so it re-syncs. Accounts created with another
phone number are **deleted** by a reset: if the app is signed in as one of them it gets 401s and must sign in again.
If the app looks stale afterwards, pull-to-refresh or reopen it.

## 7. Smoke test (do this once before testing)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | Server | Start it | Log: `Responding at http://0.0.0.0:8080` |
| 2 | REST | `GET {{host}}/dev` | JSON overview, 7 users, 7 conversations |
| 3 | WS | Connect as Maya | `chat.sync_trigger` and `status.sync_trigger` arrive |
| 3a | App | Cold-start it (Android, iOS or desktop) | A plum (`#3D0B37`) splash with the icon's mark shows first (desktop: a small centred window for ~1.4 s), then the app; no white flash |
| 4 | App | Sign in `+15550000000` / `123456` | Chat list shows 7 chats (5 direct, 2 groups); Maya shows online |
| 5 | REST | Send a text as Maya to `c-alex-maya` | App shows the message within ~1 s; WS shows `chat.sync_trigger` |

If any of these fail, go to [11 – Troubleshooting](11-reference-and-troubleshooting.md#troubleshooting).
