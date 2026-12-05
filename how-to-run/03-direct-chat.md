# 03 – Direct chat (one to one)

Prerequisites: [01 – Setup](01-setup-and-tools.md), app signed in as **Alex**, `POST /dev/reset` done. Second user =
**Maya** (`c-alex-maya`). Third user (for isolation checks) = **Liam** (`c-alex-liam`).

Message ticks in the app: **SENT** (one tick) → **DELIVERED** (two ticks) → **READ** (two blue ticks).

## 3.1 App sends, Maya is passive (WebSocket open)

**Setup:** open the WS as Maya. This switches Maya's simulation **off**, so *you* produce delivered/read.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Open `Maya Patel`, send `Hello Maya` | Message appears immediately (pending clock), then **SENT** one tick |
| 2 | WS | – | `{"type":"chat.sync_trigger"}` |
| 3 | REST (Maya) | Sync the chat (below, `lastSeqNo` = a number below the newest) | Response contains the message `"Hello Maya"`, `senderId: "u-alex"`, `status` as seen by Maya |
| 4 | REST (Maya) | Ack **DELIVERED** (below) | App ticks change to **DELIVERED**; the app's WS got `chat.message_updated` |
| 5 | REST (Maya) | Ack **READ** | App ticks turn **READ** (blue) |
| 6 | REST (Maya) | Send `Hi Alex` | Message appears in the app; unread badge +1 if the chat is not open |

Sync as Maya:

```http
POST {{host}}/api/v1/sync/conversation
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "conversationId": "c-alex-maya", "lastSeqNo": 20, "loadSize": 50 }
```

(Use `POST /api/v1/conversations/messages/history` with `keySeqNo: 9223372036854775807` to read the newest page and find the
`messageId` and `seqNo` of the message Alex sent.)

Acks:

```http
POST {{host}}/api/v1/conversations/messages/acks
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "conversationId": "c-alex-maya", "messageId": "<messageId>", "type": "DELIVERED" }
```

Same body with `"type": "READ"`. (`READ` also counts as delivered.) Maya sends:

```http
POST {{host}}/api/v1/conversations/messages
Authorization: Bearer {{maya}}
Content-Type: application/json

{
  "conversationId": "c-alex-maya",
  "localBatchId": "maya-001",
  "messageContent": {
    "type": "com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto",
    "text": "Hi Alex"
  }
}
```

- [ ] Ticks go SENT → DELIVERED → READ, each step only after your ack
- [ ] The message order is stable and times are sensible
- [ ] Sending the same `localBatchId` twice returns the **same** message (no duplicate in the app)

## 3.2 App sends, Maya answers by herself (simulation)

**Setup:** close the WS as Maya (or never open it). Simulation **on** (default).

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Send `Are you coming?` | SENT |
| 2 | Server | after ~0.75 s | DELIVERED ticks |
| 3 | Server | after ~1.5 s | Ticks turn READ (Maya is always online; for **Liam** you additionally see him come online and, a few seconds after his reply, go offline again) |
| 4 | Server | after ~3 s | Reply `Good question 🤔 let me check and get back to you` arrives (text ending in `?`); `hi`/`hello` → `Hey! 👋`; others rotate (`Sounds good! 😊`, `Okay 👍` …) |
| 5 | Server | ~3 s later | Only for non-always-online peers (try Liam in `c-alex-liam`): presence returns to **offline**, "last seen just now" |

- [ ] Reply arrives without opening the chat list again (live update)
- [ ] A reply to an image says `Nice photo! 📸`, to a voice note `Got your voice note 🎧`, a location `On my way 🚗`

## 3.3 Maya sends first (incoming message, unread, notification)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Go to the chat list (leave `Maya Patel` closed) | – |
| 2 | REST | `POST {{host}}/dev/messages` `{ "conversationId":"c-alex-maya","senderId":"u-maya","text":"Ping from the dev panel" }` | App row shows the new text and an **unread badge** that is one higher |
| 3 | App | Open the chat | Message visible; badge disappears; app sends a READ ack |
| 4 | WS (Maya) | – | `chat.message_updated` (the message became DELIVERED/READ for Maya) |
| 5 | REST | `GET {{host}}/api/v1/conversations` as Alex | `unreadCount` for `c-alex-maya` is 0 |

The seeded unread messages (before step 1): Maya has two incoming messages that were never read (`Can't wait!` + a photo), so the
list badge starts at **2**; Sofia has **2**.

- [ ] Badge counts match `unreadCount` from `GET /api/v1/conversations`
- [ ] The photo thumbnail in the list/preview is shown (needs sample images, see README of the fake server)

## 3.4 Start a new direct chat

`c-alex-*` chats are seeded for Maya, Liam, Sofia, Noah and Emma. **Omar** has no direct chat with Alex.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | New chat → pick a contact without a chat (add Omar first, see [09](09-presence-and-contacts.md)) | An empty chat opens |
| 2 | REST | `POST {{host}}/api/v1/conversations/direct` as Alex `{ "userId": "u-omar" }` | `ConversationDto` with `type: "DIRECT"`, `peerId: "u-omar"`; calling again returns the **same** `conversationId` |
| 3 | App | Send `Hi Omar` | SENT; Omar's simulation: DELIVERED → READ → reply |

Negative: `{ "userId": "u-alex" }` as Alex → 400 "can't start a chat with yourself".

## 3.5 Chat isolation (third user)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | REST (Liam) | `POST {{host}}/api/v1/sync/conversation` with `conversationId: "c-alex-maya"` | **403** "You are not in conversation" |
| 2 | REST (Liam) | `GET {{host}}/api/v1/conversations` | Contains `c-alex-liam`, groups he is in – **not** `c-alex-maya` |
| 3 | App | Send a message in `c-alex-maya` | Liam's WS (if open) gets **no** event for it |

## 3.6 History and sync paging

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Open `Maya Patel` – seeded history (22+ messages, every content type) | Loads newest at the bottom |
| 2 | App | Scroll up | Older messages page in (`POST /messages/history`) with no gaps or duplicates |
| 3 | REST | Handshake as Alex: `POST {{host}}/api/v1/sync/handshake` | List of conversation ids |

- [ ] Content types render: text, photos with caption, video, voice, audio track, location, contact card, document, poll, call logs (missed/answered), sticker, GIF, forwarded label, edited label, a deleted ("This message was deleted"), reactions, reply preview, starred

## Verification checklist (whole guide)

- [ ] Ticks SENT/DELIVERED/READ follow server acks
- [ ] Incoming messages arrive live and increase the unread badge until opened
- [ ] Duplicate sends (same `localBatchId`) never show twice
- [ ] A non-participant gets 403 and sees nothing
- [ ] Peer simulation produces delivered → read → reply; manual WS takes over completely
