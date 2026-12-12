# 06 – Media messages (image, video, voice, document) and uploads

Prerequisites: [01](01-setup-and-tools.md), app as **Alex**, reset. For real pictures/videos/audio put files into the fake server's
`test-images/`, `test-videos/`, `test-audios/` folders (names in `howzapp-fake-server/README.md`, e.g. `message_pic_1`). A missing sample
only means that URL answers 404 – the rest works. Check which files were found: `GET {{host}}/dev` → `sampleMedia`.

## 6.1 Incoming media (Maya → app) with the dev panel

The dev panel builds the message with sample files, so no long JSON is needed.

| # | Who | Action | Expected in the app |
|---|---|---|---|
| 1 | REST | `POST {{host}}/dev/messages` `{ "conversationId":"c-alex-maya","senderId":"u-maya","sampleImage":"message_pic_2","caption":"Look at this" }` | Photo bubble with caption "Look at this"; tapping opens the viewer |
| 2 | REST | `{ …,"sampleVideo":"message_video_1","caption":"Clip" }` | Video bubble with duration 0:15, plays, seeks (range requests) |
| 3 | REST | `{ …,"sampleVoice":"message_audio_1" }` | Voice note 0:10 with a waveform; play/pause, progress |
| 4 | REST | `{ …,"content": { "type":"com.techullurgy.howzapp.common.dto.MessageContentDto.LocationMessageDto","latitude":46.0207,"longitude":7.7491,"address":"Zermatt","liveDurationSeconds":null } }` | Location card |
| 5 | REST | contact card: `"content": { "type":"com.techullurgy.howzapp.common.dto.MessageContentDto.ContactMessageDto","contact":{"name":"Liam Carter","phoneNumber":"+15550000002","organization":null} }` | Contact card |

- [ ] Each message arrives live, increases the unread badge, and the chat-list preview shows the right label (📷 Photo / 🎥 Video / 🎤 Voice …)
- [ ] Media loads from `http://<host>:8080/media/<name>` (URL host equals the host the app uses – the server rewrites it per request)
- [ ] Images with several `sampleImage` entries: use `content` with `ImageMessageDto` and several `medias` to test the grid (the seeded
  "Gear check" message in Weekend Trip already has three)

A document message uses the generated file `sample_document_1` (seeded in Maya's chat and in *Family* as `Recipe.txt`): tap it → opens/downloads
`/media/sample_document_1`.

## 6.2 Outgoing media (app → Maya)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Attach a photo from the gallery, add a caption, send | Bubble with progress, then SENT |
| 2 | Server | Log | `GET /signing-url?sizeBytes=…` → `PUT /upload/<id>` → `POST /commit` → `POST /api/v1/conversations/messages` |
| 3 | WS (Maya) | – | `chat.sync_trigger` |
| 4 | REST (Maya) | Sync / history of `c-alex-maya` | Message `ImageMessageDto` whose `medias[0].url` is `http://<host>/media/<uploadId>` |
| 5 | Browser / REST | `GET` that URL | The same bytes the app sent (HTTP 200, supports `Range`) |
| 6 | App | Repeat for video, voice note (hold-to-record), document | Same flow; Maya (simulated) answers `Got your voice note 🎧` etc. |

### Upload flow

Run the upload flow by hand (it is also what the profile photo, group icon and status media use):

```http
GET {{host}}/signing-url?sizeBytes=11
Authorization: Bearer {{alex}}
```
→ `{ "presignedUrl": "http://…/upload/<id>", "publicUrl": "http://…/media/<id>" }`

```http
PUT <presignedUrl>
Content-Type: application/octet-stream

hello world
```
(No `Authorization` header – like an S3 presigned URL.)

```http
POST {{host}}/commit
Authorization: Bearer {{alex}}
Content-Type: application/json

{ "publicUrl": "<publicUrl>" }
```

Then `GET <publicUrl>` returns `hello world`. The file also appears in `howzapp-fake-server/uploaded/`.

Negative cases:

| Case | Expected |
|---|---|
| `sizeBytes` > 200 MiB | **413** at `GET /signing-url`; the app shows "file too large" |
| `PUT` the same upload URL twice | 404 "Unknown or already used upload url" |
| `PUT` more than twice the announced `sizeBytes` | **413** "Upload is larger than announced" (file is deleted) |
| `POST /commit` for a URL that was never uploaded | **404** "Nothing was uploaded for …" |
| `PUT` / `GET /media` for an unknown name | 404 – bubble shows a placeholder, no crash |
| Server stopped during upload | the app shows failed/retry; retry re-uses `localBatchId` (no duplicates) |

## 6.3 Range requests / seeking

```bash
curl -s -o /dev/null -D - -H 'Range: bytes=0-99' localhost:8080/media/message_video_1
```

Expect `206 Partial Content` and `Content-Range`. In the app, scrub a video: it must jump without reloading from zero.

## Verification checklist

- [ ] Every media type sent by Maya renders, plays/opens, and shows the preview text in the list
- [ ] Every media type sent from the app uploads, shows progress, and Maya's `sync` returns a reachable URL
- [ ] Failed upload can be retried without duplicates
- [ ] Missing sample files degrade gracefully
