# 08 – Status view count (viewers)

Rules (fake server = real contract):

* A view is recorded **once per viewer** – the first one. Viewing again changes nothing and sends no event.
* The **owner's own** views never count.
* Only **mutual contacts** can view (anyone else → 403 "You can't see this status").
* On the first view the owner's sockets get `{"type":"status.viewed","statusId":…,"viewerId":…,"viewedAt":…}`.
* Only the **owner** can read the viewer list (anyone else → 403).

Prerequisites: [01](01-setup-and-tools.md), app as **Alex**, `POST /dev/reset`. Seeded counts for Alex's own statuses: image "Weekend vibes"
**3** viewers (Maya, Liam, Noah), video **1** (Emma), audio **0**.

## 8.1 Seeded view counts (read-only check)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Status tab → My status → open "Weekend vibes" → viewers / eye count | **3 views**; list shows Maya, Liam, Noah with their view times |
| 2 | REST | Viewers as Alex (below) | `viewers` has those three with `viewedAt` |
| 3 | App | Same for the video / the audio | 1 / 0 |

```http
POST {{host}}/api/v1/status/viewers
Authorization: Bearer {{alex}}
Content-Type: application/json

{ "statusId": "<statusId>" }
```

Answer: `{ "statusId": "…", "viewers": [ { "userId": "u-maya", "viewedAt": 1796… }, … ] }`. Get `<statusId>` from Alex's feed
([07 § 7.1](07-status-creation.md)) – the ones with `userId: "u-alex"`.

## 8.2 Manual viewers (full control)

Best with `FAKE_SERVER_SIMULATE_PEERS=false`, or with Maya and Liam connected over WS (then the others – Sofia, Noah, Emma – would still watch
by themselves; ignore or count them).

**Setup:** post a fresh text status in the app: `Count my views`. Find its `statusId` in the feed.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Open *My status → Count my views* | **0 views** |
| 2 | REST (Maya) | `POST {{host}}/api/v1/status/views` `{ "statusId":"<id>","ownerId":"u-alex","viewedAt":<nowMillis> }` | 200 |
| 3 | App WS | – | *(The app's own socket receives `status.viewed` with `viewerId: u-maya`; you cannot see it from the outside.)* The app's counter becomes **1 view** without reopening |
| 4 | REST (Liam) | Same request as Liam | App: **2 views**, list Liam above/below Maya by time |
| 5 | REST (Maya) | **Repeat** step 2 | 200, **no** event, count stays **2** |
| 6 | REST (Alex) | `viewers` | Two entries, Maya's `viewedAt` is still the **first** time |
| 7 | REST (Omar) | View as Omar | **403** – and the count is unchanged |
| 8 | REST (Alex) | View his own status as himself | 200, no effect (count unchanged) |
| 9 | REST (Maya) | `viewers` on Alex's status | **403** "Only the owner sees who viewed a status" |
| 10 | REST (Maya) | View with a wrong `ownerId` | **400** "does not belong to" |
| 11 | REST (Maya) | View an unknown `statusId` | **404** |

`viewedAt` is epoch milliseconds (e.g. `date +%s%3N`).

- [ ] Count in the app equals `viewers.size` at every step
- [ ] The count updates live (no reopen) thanks to `status.viewed`
- [ ] Duplicates and own views are ignored
- [ ] Non-contacts cannot view

## 8.3 Viewers by simulation (automatic)

Default settings, nobody connected as Sofia/Noah/Emma/Maya/Liam:

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Post a status | – |
| 2 | Server | ~1.5 s, 3 s, 4.5 s … (one per audience member) | `status.viewed` events; the view count climbs **1 → 5** within about 8 s (Maya, Liam, Sofia, Noah, Emma; order may vary) |
| 3 | WS (as Maya, opened *before* posting) | – | Maya does **not** view (her simulation is off); the count stops at 4 until you view as Maya |
| 4 | REST (Maya) | View as Maya | Count → 5 |

- [ ] Each viewer appears once with the right name/avatar and a time

## 8.4 App views other users' statuses (outgoing views)

**Goal:** when Alex watches someone's status, the *owner* gets `status.viewed`.

Setup: WS connected as **Maya** (and nobody else).

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Open Maya's status "Packing day! 🎒" and let it play | App sends `POST /api/v1/status/views` (server log) |
| 2 | WS (Maya) | – | `{"type":"status.viewed","statusId":"…","viewerId":"u-alex","viewedAt":…}` |
| 3 | REST (Maya) | Viewers of that status | Contains `u-alex` once |
| 4 | App | Watch it again | No second event; list unchanged |
| 5 | App | Watch one of **Liam's** statuses | Liam has no socket, so check with REST as Liam: `POST /api/v1/status/viewers` with `Authorization: Bearer dev-u-liam` → contains `u-alex` |
| 6 | App | Statuses of Omar | Not visible at all (see 07) |

- [ ] Viewed items are marked seen in the app (ring turns grey) and stay seen after restart
- [ ] Multi-item stories: each item counts separately

## 8.5 Count after expiry or deletion

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | REST (Alex) | `DELETE {{host}}/api/v1/status/<id>` | 204; the status leaves everyone's feed and My status (`status.sync_trigger`) |
| 2 | REST (Maya) | View it after deletion | **404** |

## Verification checklist

- [ ] First view counts, repeats and self-views don't
- [ ] The count/list matches `viewers` exactly and updates live
- [ ] Only mutual contacts can view; only the owner can list viewers
- [ ] The owner receives `status.viewed` for views made from the app
