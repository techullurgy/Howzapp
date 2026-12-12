# 04 – Group chat

Prerequisites: [01 – Setup](01-setup-and-tools.md), app signed in as **Alex**, `POST /dev/reset`. Second user = **Maya**,
third = **Liam**. Seeded groups: `g-weekend-trip` ("Weekend Trip ⛰️": Alex, Maya, Liam, Omar, Noah; admins Alex + Maya) and
`g-family` ("Family": Emma, Alex, Sofia; admin Emma).

Group tick rule: a message is **DELIVERED** once *every* other member delivered it and **READ** once *every* other member
read it. The sender hears about each change of that aggregate as `chat.message_updated`.

## 4.1 Create a group in the app

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | WS | Connect as Maya | – |
| 2 | App | New group → select **Maya** and **Liam**, title `QA Group` | Group opens, Alex is admin; system lines "Alex joined / Maya joined / Liam joined" |
| 3 | WS (Maya) | – | `chat.sync_trigger` (she was added) |
| 4 | REST (Maya) | `GET {{host}}/api/v1/conversations` | The new group is listed with `participants: [u-alex,u-maya,u-liam]`, `admins: [u-alex]` |
| 5 | REST (Liam) | same | Group visible for Liam too |

Do the same group by REST (as Alex) to see the contract:

```http
POST {{host}}/api/v1/conversations/group
Authorization: Bearer {{alex}}
Content-Type: application/json

{ "title": "QA Group", "participantIds": ["u-maya", "u-liam"] }
```

Answer: **201** `ConversationDto` with `conversationId` starting with `g-`.

Negative: empty/blank `title` → 400 "A group needs a title"; unknown userId in `participantIds` → 404.

- [ ] Group shows in everyone's list after one sync
- [ ] The creator is the only admin

## 4.2 Messages in a group (ticks across several members)

Use `g-weekend-trip`, WS connected as **Maya** (so she is passive). Liam and Noah and Omar are simulated.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Send `Who is driving?` | SENT |
| 2 | WS (Maya) | – | `chat.sync_trigger` |
| 3 | Server | ~1 s | Simulated members (Liam, Omar, Noah) mark DELIVERED. **Ticks stay SENT** – Maya has not delivered |
| 4 | REST (Maya) | Ack **DELIVERED** for the message | Ticks → **DELIVERED** (now every member delivered) |
| 5 | Server | ~2–3 s | Simulated members READ. Ticks stay DELIVERED – Maya has not read |
| 6 | REST (Maya) | Ack **READ** | Ticks → **READ** |
| 7 | App | Long-press the message → *Message info* (if the app has it) | Per-member delivered/read lists |

(Groups: simulated members only ack — they do not reply, except for **polls**, see [05](05-message-actions.md#56-polls).)

Maya posts into the group:

```http
POST {{host}}/api/v1/conversations/messages
Authorization: Bearer {{maya}}
Content-Type: application/json

{
  "conversationId": "g-weekend-trip",
  "localBatchId": "maya-g-001",
  "messageContent": {
    "type": "com.techullurgy.howzapp.common.dto.MessageContentDto.TextMessageDto",
    "text": "I can drive!"
  }
}
```

- [ ] The message shows Maya's name/avatar as the sender in the group
- [ ] Unread badge of the group increases while closed and clears on open
- [ ] Seeded message `I'll bring snacks 🍫` shows **DELIVERED** (delivered to all, read by Maya and Liam only)

## 4.3 Members and admins (app is admin)

You are admin of `g-weekend-trip`. Use the group info screen in the app and check the wire from Maya's side.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Add **Sofia** to the group | System message "Sofia joined" for everyone |
| 2 | REST | Equivalent: `POST {{host}}/api/v1/conversations/g-weekend-trip/participants` `{ "userId":"u-sofia" }` (as Alex) | 200 |
| 3 | WS (Maya) | – | `chat.sync_trigger` |
| 4 | App | Promote **Liam** to admin | System message "Liam is now an admin" |
| 5 | REST | `POST {{host}}/api/v1/conversations/g-weekend-trip/admins/u-liam` | same effect |
| 6 | App | Remove admin from Liam | "Liam is no longer an admin" (`DELETE …/admins/u-liam`) |
| 7 | App | Remove **Omar** from the group | "Omar left" system message (removal and leaving use the same event); Omar's chat disappears for him |
| 8 | REST (Maya, also admin) | `DELETE {{host}}/api/v1/conversations/g-weekend-trip/participants/u-noah` | App shows Noah removed |

Negative as a **non-admin** (Liam is only a member):

| Request (as Liam) | Expected |
|---|---|
| `POST …/g-weekend-trip/participants` `{ "userId":"u-emma" }` | **403** "Only admins can do that" |
| `DELETE …/participants/u-noah` | **403** "Only admins can remove members" |
| `PATCH …/g-weekend-trip` `{ "title": "x" }` | **403** |
| `DELETE …/participants/u-liam` (leave himself) | allowed → 200 |

- [ ] Each membership change creates exactly one system message in everyone's chat
- [ ] A removed member can no longer fetch the group (403)
- [ ] The app hides add/remove controls when Alex is not admin (test by making Liam the only admin... or open `g-family`, where Emma is admin)

## 4.4 Rename and change the icon

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Rename the group to `Alps 2026` | System message "Weekend Trip ⛰️ → Alps 2026" in all clients; list title changes |
| 2 | REST (Maya) | `PATCH {{host}}/api/v1/conversations/g-weekend-trip` body `{ "title": "Alps Final" }` | 200 `ConversationDto` with the new title; the app updates the title and shows the system line |
| 3 | App | Change the icon (upload, see [06](06-media-messages.md#upload-flow)) | System message "group icon changed"; avatar updates for all |

## 4.5 Leave a group

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | In `Family` → *Exit group* | System message "Alex left" for Emma and Sofia; chat removed/closed for Alex |
| 2 | REST (Alex) | `GET {{host}}/api/v1/conversations/g-family` | **403** |

If the leaver was the **last admin**, the server promotes the first remaining member automatically (an "… is now an admin" system message follows). Try it: remove Alex *and* Maya from `g-weekend-trip` one after the other.

(Reset to get Family back.)

## 4.6 Isolation and failure modes

- [ ] Omar (a member of Weekend Trip, **not** a contact of Alex) can write in the group; Alex sees his name but no about/presence (privacy)
- [ ] Reading a group you're not in → 403
- [ ] `replyTo` of a message that is not in the chat → 400 "replyTo … is not in this conversation"

## Verification checklist (whole guide)

- [ ] Create / rename / icon / add / remove / promote / demote / leave all show system messages
- [ ] Group ticks go DELIVERED only after *all* members, READ only after *all*
- [ ] Admin-only actions are refused (403) for members and hidden in the app
- [ ] Group events reach all members' sockets
