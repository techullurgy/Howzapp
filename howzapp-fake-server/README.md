# howzapp-fake-server

A fake Howzapp backend for local development: a **Ktor** server that speaks the same contract as the real services
(the DTOs and websocket events in `howzapp-common`, the routes in the client's `*ApiRoutes.kt`), keeps **everything in
memory**, starts with a seeded fake world, and stores uploaded files on disk instead of S3.

From the repository root:

```bash
./gradlew :howzapp-fake-server:run
```

The server listens on `http://0.0.0.0:8080` (websocket at `/ws`). Restarting it, or `POST /dev/reset`, brings the seed
back. More details in [`knowledge-base/fake-server.md`](../knowledge-base/fake-server.md).

## Sample media

Drop your files into these folders (any extension; files are matched by name without extension):

| Folder | Names used by the seed |
|---|---|
| `test-images/` | `message_pic_1..5`, `status_image_1..5`, `profile_pic_1..5` |
| `test-videos/` | `message_video_1..5`, `status_video_1..3` |
| `test-audios/` | `message_audio_1..5`, `status_audio_1..3` |

Every folder is searched for every name, so an audio file in `test-videos/` works too. A missing file is logged once at
startup and its url answers 404; everything else keeps working. Document messages use a generated text file
(`/media/sample_document_1`). All of it is served at `/media/<name>` with range support (video seeking).

Files uploaded by clients go to `uploaded/` (git-ignored) and are served at `/media/<uploadId>`.

## Signing in

- Demo user **Alex Morgan**: phone `+15550000000`, code `123456`.
- Any other E.164 number creates a new account (`isNewUser = true`) that gets the seeded users as contacts, a welcome
  chat and a seat in the "Weekend Trip" group.
- Codes `000000` → 410 (expired) and `999999` → 429 (too many attempts); any other wrong code → 401.
- For curl: `Authorization: Bearer dev-<userId>` works on every route (e.g. `dev-u-alex`, `dev-u-maya`).

Seeded users: `u-alex` (+15550000000), `u-maya` …01 (always online), `u-liam` …02, `u-sofia` …03 (hides presence),
`u-noah` …04 (about for contacts only), `u-emma` …05 (hides photo), `u-omar` …06 (not Alex's contact).

## Peers that act on their own

While nobody is connected as them, seeded users deliver and read your messages (you get `chat.message_updated`), reply
in direct chats (they come online, answer and go offline again), vote in polls and watch your new statuses
(`status.viewed`). Turn it off with `FAKE_SERVER_SIMULATE_PEERS=false`.

## Pointing the app at it

The client has no base URL yet (`todos/todo-backend.md` §1). Use `http://10.0.2.2:8080` from the Android emulator and
`http://localhost:8080` from desktop or the iOS simulator; the websocket URL is `ws://<same host>:8080/ws` (today a
`"ws://...."` placeholder in `infra/infra-sync-impl/src/SyncManagerImpl.kt`). Media urls in responses use the host the
request came in on, so they work from each of those.

## Settings (environment variables)

| Variable | Default | |
|---|---|---|
| `FAKE_SERVER_PORT` / `FAKE_SERVER_HOST` | `8080` / `0.0.0.0` | |
| `FAKE_SERVER_HOME` | `howzapp-fake-server/` (or the working directory) | holds the `test-*` and `uploaded` folders |
| `FAKE_SERVER_PUBLIC_URL` | from each request's `Host` | fixed base for media/upload urls |
| `FAKE_SERVER_SIGN_IN_CODE` | `123456` | |
| `FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS` | `3600` | lower it to exercise the refresh flow |
| `FAKE_SERVER_DEV_TOKENS` | `true` | accept `Bearer dev-<userId>` |
| `FAKE_SERVER_SIMULATE_PEERS` | `true` | |
| `FAKE_SERVER_PEER_DELAY_MILLIS` | `1500` | pace of simulated deliveries, reads and replies |

## Dev panel (no auth)

```bash
curl localhost:8080/dev
```

```bash
curl -X POST localhost:8080/dev/messages -H 'Content-Type: application/json' -d '{"conversationId":"c-alex-maya","senderId":"u-maya","text":"Ping from the dev panel"}'
```

```bash
curl -X POST localhost:8080/dev/users/u-liam/presence -H 'Content-Type: application/json' -d '{"online":true}'
```

`GET /dev` lists users, conversations, connected users, found sample files and every dev route (reset, tokens,
presence, profile changes, messages, acks, statuses, raw websocket events).
