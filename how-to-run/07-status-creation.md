# 07 – Status creation

A status is a 24-hour story: text (≤ 700 characters), image (+caption), video (≤ 30 s, +caption) or voice/audio (≤ 30 s).
It is visible to the owner and to **mutual contacts**; it expires 24 h after creation. Prerequisites: [01](01-setup-and-tools.md),
app as **Alex**, `POST /dev/reset`, WS connected as **Maya** and as **Liam** (second terminal) – both are contacts of Alex.

> **Simulation warning:** while seeded users are *not* connected they watch Alex's new statuses on their own (about 1.5 s per user,
> staggered). Connecting Maya and Liam over WS keeps **them** passive; Sofia, Noah and Emma will still watch. For full manual control
> start the server with `FAKE_SERVER_SIMULATE_PEERS=false`. The view-count guide ([08](08-status-view-count.md)) uses both modes.

## 7.1 Look at the seeded feed (what the app shows)

Expected on the Status tab for Alex:

| Owner | Statuses | Notes |
|---|---|---|
| **My status** | image "Weekend vibes" (3 viewers), video (1 viewer), audio (0 viewers) | owner's own, in order of creation |
| Maya | image "Sunrise run 🌅", text "Packing day! 🎒" | |
| Liam | video "Office tour" | the second, expired one **never** appears |
| Sofia | audio, image (no caption) | |
| Noah | video "Almost gone" (expires in ~30 min), text "Who's up for climbing tomorrow? 🧗" | |
| Emma | image "New haircut ✂️", audio | |
| Omar | **nothing** | not a mutual contact |

Check against the server:

```http
POST {{host}}/api/v1/status/feed
Authorization: Bearer {{alex}}
Content-Type: application/json

{ "sinceTimestamp": 0 }
```

- [ ] Same statuses, ascending by `createdAt`; none with `expiresAt` in the past
- [ ] Unviewed vs viewed rings are shown correctly (everything starts unviewed for Alex except what Alex viewed)

## 7.2 Create a text status in the app

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Status tab → New text status → `Hello from Alex`, pick a background colour → Post | It appears under **My status**; time "Just now" |
| 2 | Server | Log | `POST /api/v1/status` → 200 |
| 3 | WS (Maya), WS (Liam) | – | `{"type":"status.sync_trigger"}` on **both** |
| 4 | REST (Maya) | Feed (below, with `sinceTimestamp` = a few minutes ago) | The new `TextStatusDto` with `text`, `backgroundColor` (ARGB), `expiresAt = createdAt + 86 400 000` |
| 5 | REST (Omar) `Bearer dev-u-omar` | Same feed | **Not** contained (not a mutual contact) |
| 6 | REST (Alex) | Feed | Own status is included |

Maya's feed call:

```http
POST {{host}}/api/v1/status/feed
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "sinceTimestamp": 1700000000000 }
```

- [ ] `expiresAt` is exactly 24 h after `createdAt`
- [ ] Retrying the same post does not duplicate it (same `localBatchId` returns the original)

## 7.3 Create image, video and voice statuses in the app

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Image status with caption `Sunset` | Upload flow ([06](06-media-messages.md#upload-flow)) → `POST /api/v1/status` with `ImageStatusDto`; sync triggers to Maya/Liam |
| 2 | App | Video status (≤ 30 s) with caption | `VideoStatusDto`, `durationSeconds` correct |
| 3 | App | Video longer than 30 s | App blocks/trims. If sent anyway: server 400 "Videos are at most 30 seconds" |
| 4 | App | Voice status (hold to record) | `AudioStatusDto`; no caption field |
| 5 | App | Text of 701 characters | App blocks; server would answer 400 "at most 700 characters" |
| 6 | App | Empty text | Post disabled; server 400 |

Create the same by REST (as Alex) to inspect the contract:

```http
POST {{host}}/api/v1/status
Authorization: Bearer {{alex}}
Content-Type: application/json

{
  "localBatchId": "rest-status-1",
  "content": {
    "type": "com.techullurgy.howzapp.common.dto.StatusContentDto.TextStatusDto",
    "text": "Created by REST",
    "backgroundColor": 4283215696
  }
}
```

(`backgroundColor` is an ARGB number: `4283215696` = `0xFF43A047`.)

## 7.4 Other users post statuses (app is the viewer)

Use the dev panel (no long type names):

```http
POST {{host}}/dev/statuses
Content-Type: application/json

{ "userId": "u-maya", "text": "Maya's new status", "backgroundColor": 4280391411 }
```

Other variants: `{ "userId":"u-liam", "sampleImage":"status_image_1", "caption":"Hi" }`, `{ …"sampleVideo":"status_video_1" }`,
`{ …"sampleAudio":"status_audio_1" }`.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Stay on the Status tab | – |
| 2 | REST | Post as Maya via `/dev/statuses` | The app's WS gets `status.sync_trigger`; Maya's ring/row updates to *unviewed* with the new item last |
| 3 | REST | Post as **Omar** | Nothing changes in the app |
| 4 | App | Open the status | Plays/shows; marks viewed (→ [08](08-status-view-count.md)) |
| 5 | REST (Maya) | `POST {{host}}/api/v1/status/feed` as Alex with `sinceTimestamp` = now → verify only newer ones come back | ✔ |

## 7.5 Expiry

| Check | How | Expected |
|---|---|---|
| Seeded expired status | Compare the feed to the seed: Liam's `Expired: never in a feed` | Never returned, never shown |
| About-to-expire | Noah's video "Almost gone" (created 23.5 h ago) | Shown; after ~30 min it disappears at the next feed sync (restart the app or wait for the next `status.sync_trigger`) |
| Own status expiry | – | Own statuses older than 24 h vanish for the owner as well |

## 7.6 Delete a status (fake-server only)

```http
DELETE {{host}}/api/v1/status/<statusId>
Authorization: Bearer {{alex}}
```
→ **204**, everybody gets `status.sync_trigger`, and the status leaves the viewers' feeds. As another user → **403**.
(The app has no delete button yet, so this is a REST-only check.)

## Verification checklist

- [ ] Every status type can be created in the app and arrives at the other users (sync trigger → feed)
- [ ] Only mutual contacts (and the owner) see it; Omar doesn't
- [ ] 24 h expiry and the length limits hold
- [ ] Duplicate post (same `localBatchId`) is idempotent
- [ ] New statuses from others appear live without reopening the tab
