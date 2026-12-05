# 10 – Offline, reconnect and sync

The websocket only carries *hints*; the data is always fetched over HTTP. These scenarios check that nothing is lost when the app (or the
tester's user) is offline, and that receipts catch up. Prerequisites: [01](01-setup-and-tools.md), app as **Alex**, reset.

## 10.1 Messages sent while the app is offline

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Put the device in airplane mode (or kill the app) | Server log: websocket of `u-alex` disconnected |
| 2 | REST | Send 3 texts + 1 photo from Maya (`/dev/messages`) into `c-alex-maya`, 1 text from Liam into `c-alex-liam` | Server stores them; no push is possible |
| 3 | REST (Alex) | `GET {{host}}/dev` | `connectedUsers` no longer has `u-alex` |
| 4 | App | Back online / reopen | Websocket reconnects; server pushes `chat.sync_trigger` + `status.sync_trigger` |
| 5 | App | – | `POST /api/v1/sync/handshake` → `POST /api/v1/sync/conversation` per chat → all 4 + 1 messages appear in order; unread badges +4 / +1 |
| 6 | App | Open both chats | READ acks are sent; Maya's/Liam's senders (simulated or WS) see the receipt change |

- [ ] No duplicates, no gaps (compare `seqNo`s: continuous)
- [ ] Badges equal `unreadCount` in `GET /api/v1/conversations`

## 10.2 Messages the app wrote while offline

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Offline: send two messages | Pending clock icon, queued |
| 2 | App | Go online | Both are sent **once** each (`localBatchId` dedupe) and tick SENT; order preserved |
| 3 | WS (Maya) | – | `chat.sync_trigger` per message |

## 10.3 Token refresh

Restart the server with a short access token life:

```bash
FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS=30 ./kotlin run -m howzapp-fake-server
```

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Sign in with the code (real login – a `dev-` token never expires) | Works |
| 2 | App | Wait 40 s, then open a chat/refresh | A request answers **401**, the app calls `POST /auth/refresh`, retries, and the screen loads without a visible error |
| 3 | App | Check the websocket | Reconnects with the new token (a fresh `connected` line in the server log) |
| 4 | REST | Re-use the **old** refresh token | **401** – refresh tokens rotate and are single use |

## 10.4 Receipts that were never sent (reconnect receipts)

Case: a user fetched a message but could not tell the server it was delivered.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | REST (Maya) | Sync `c-alex-maya` (fetches Alex's newest message) but **do not ack** | Alex's message stays SENT |
| 2 | WS | Connect as Maya | `{"type":"chat.delivery_receipt_required","conversationId":"c-alex-maya","messageId":"…","timestamp":…}` right after the two sync triggers |
| 3 | REST (Maya) | Ack DELIVERED | Alex's ticks → DELIVERED |

The same works for the app: messages the app fetched but could not ack (killed mid-sync) get `chat.delivery_receipt_required` on reconnect, and the app
must answer with `POST /api/v1/conversations/messages/acks`. Verify in the server log after reconnect that the ack calls follow.

Push your own hint to the app (any server event) to check it reacts:

```http
POST {{host}}/dev/events/u-alex
Content-Type: application/json

{ "type": "chat.read_receipt_required", "conversationId": "c-alex-maya", "messageId": "<id>", "timestamp": 1796466746500 }
```

and `{ "type": "chat.sync_trigger" }` to force a sync. Expected: the app acknowledges/syncs (see the log).

## 10.5 Server restart

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | Server | Stop the fake server | App: websocket drops; sending fails/queues, UI shows offline/connecting |
| 2 | Server | Start it again | The seed is back (**all data is in memory** – messages sent before the restart are gone); the app reconnects. Sessions from before the restart are **invalid** → the app falls back to sign-in or refresh fails (401) |

- [ ] The app handles the reset gracefully (no crash loop); signing in again restores the seeded state

## 10.6 Reset while the app is running

`POST {{host}}/dev/reset` – every connected user gets `chat.sync_trigger`, `status.sync_trigger`, `contacts.sync_trigger`. Expected: the app re-syncs and
shows the seed (messages sent during the test vanish only if the app drops conversations the server no longer has; if stale data remains, note it as a finding).

## Verification checklist

- [ ] Reconnect → sync fetches everything missed, once
- [ ] Offline outgoing messages are delivered once, in order
- [ ] 401 → refresh → retry is invisible to the user; refresh tokens are single use
- [ ] Missing receipts are requested on reconnect and answered
