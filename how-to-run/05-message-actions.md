# 05 – Message actions

Reply, reaction, edit, delete (for me / for everyone), star and polls. Prerequisites: [01](01-setup-and-tools.md), app as **Alex**,
`POST /dev/reset`, WS connected as **Maya** (passive). Chat: `c-alex-maya`.

First send a text from the app (`Message A`) and find its id:

```http
POST {{host}}/api/v1/conversations/messages/history
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "conversationId": "c-alex-maya", "keySeqNo": 9223372036854775807, "loadSize": 3 }
```

Copy `messageId` (`m-…`) of the newest message. Below `<id>` is that id.

## 5.1 Reply

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Swipe/long-press `Message A` → Reply → type `Replying` | Quoted preview above the text |
| 2 | WS | – | `chat.sync_trigger` |
| 3 | REST (Maya) | History → the new message has `"replyTo": "<id>"` | ✔ |
| 4 | REST (Maya) | Send a reply to a message of Alex with `"replyTo": "<id>"` (extra field in the body of `POST …/messages`) | App shows the quote with Alex's text |
| 5 | REST (Maya) | `replyTo` with an id from another chat | **400** |

## 5.2 Reactions

One reaction per user per message; a new emoji replaces the old; `null` removes.

```http
POST {{host}}/api/v1/conversations/messages/reactions
Authorization: Bearer {{maya}}
Content-Type: application/json

{ "conversationId": "c-alex-maya", "messageId": "<id>", "emoji": "👍" }
```

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | REST (Maya) | React 👍 | App shows 👍 under the bubble within ~1 s |
| 2 | REST (Maya) | React ❤️ | The 👍 is **replaced** by ❤️ (count stays 1) |
| 3 | App | React 😂 on the same message | Bubble shows ❤️ + 😂 (two users) |
| 4 | REST (Maya) | `"emoji": null` | ❤️ disappears, 😂 stays |
| 5 | App | Remove own reaction | `chat.message_updated` reaches WS |

- [ ] Both sides see the same set; the reaction list has `emoji`, `userId`, `timestamp`
- [ ] A deleted message cannot be reacted to (400)

## 5.3 Edit (text only, 15 minutes)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Edit `Message A` → `Message A (edited)` | Text updated, **edited** label |
| 2 | WS | – | `{"type":"chat.message_updated", "conversationId":"c-alex-maya","messageId":"<id>"}` |
| 3 | REST (Alex) | `PATCH {{host}}/api/v1/conversations/messages` `{ "conversationId":"c-alex-maya","messageId":"<id>","text":"Edited by REST" }` | 200; app updates live |
| 4 | REST (Maya) | Edit **Alex's** message | **403** "Only the sender can edit a message" |
| 5 | REST (Alex) | Edit an image/poll message with text | **400** "Only text messages can be edited" |
| 6 | REST (Alex) | Edit `""` | **400** |
| 7 | REST (Alex) | Edit a **seeded old** message (older than 15 min) | **422** "…only be edited for 15 minutes"; the app must hide *Edit* for old messages |

## 5.4 Delete

| Kind | Rule | Wire |
|---|---|---|
| For everyone | only the **sender**, within **2 days** | `POST …/messages/delete` |
| For me | anyone, any time; others still see the message | `POST …/messages/delete-for-me` |

Body for both: `{ "conversationId":"c-alex-maya", "messageId":"<id>" }`.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Delete `Message A` **for everyone** | App: "This message was deleted"; reactions cleared |
| 2 | WS | – | `chat.message_updated` |
| 3 | REST (Maya) | History | That message has `"deleted": true` and no content text |
| 4 | App | Delete a Maya message **for me** | Disappears in the app only |
| 5 | REST (Maya) | History | The message is **still there** for Maya (`hiddenForMe: false`) |
| 6 | REST (Maya) | Delete **Alex's** message for everyone | **403** |
| 7 | REST (Alex) | Delete-for-everyone a seeded message older than 2 days (the first Maya messages are 3 days old) | **422** "…only be deleted for everyone for 2 days" |

## 5.5 Star

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Star Maya's video message | Star icon; appears in *Starred messages* |
| 2 | REST (Maya) | `GET`/history | Message has `"starred": false` **for Maya** (stars are personal) |
| 3 | REST (Alex) | `POST {{host}}/api/v1/conversations/messages/star` `{ "conversationId":"c-alex-maya","messageId":"<id>","starred":true }` | App list updates; no event reaches Maya's WS |

Seeded: the Maya video "Drone shot from last year" is already starred by Alex.

## 5.6 Polls

Create a poll as **Maya** in the direct chat:

```http
POST {{host}}/api/v1/conversations/messages
Authorization: Bearer {{maya}}
Content-Type: application/json

{
  "conversationId": "c-alex-maya",
  "localBatchId": "maya-poll-1",
  "messageContent": {
    "type": "com.techullurgy.howzapp.common.dto.MessageContentDto.PollMessageDto",
    "question": "Pizza or sushi?",
    "options": [
      { "id": "pizza", "title": "Pizza 🍕", "voters": [] },
      { "id": "sushi", "title": "Sushi 🍣", "voters": [] }
    ],
    "multipleAnswers": false
  }
}
```

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | See the poll in the chat | Two options with 0 votes |
| 2 | App | Vote **Pizza** | Bar shows 1 vote (Alex) |
| 3 | REST (Maya) | `POST {{host}}/api/v1/conversations/messages/poll-vote` `{ "conversationId":"c-alex-maya","messageId":"<pollId>","optionIds":["sushi"] }` | App shows sushi 1 / pizza 1 within ~1 s |
| 4 | REST (Maya) | Vote with **two** options on a single-answer poll | **400** "takes one answer" |
| 5 | REST (Maya) | Vote with an unknown option id | **400** |
| 6 | App | Change the vote to Sushi | Pizza 0, Sushi 2 |
| 7 | App | Remove vote | `optionIds: []` removes it |
| 8 | REST (Maya, the poll's sender) | `POST …/messages/poll-close` `{ "conversationId":"c-alex-maya","messageId":"<pollId>" }` | App shows the poll **closed**, voting disabled |
| 9 | REST (Maya) | Vote after closing | **422** "The poll is closed" |
| 10 | REST (Alex) | Close Maya's poll | **403** "Only the sender can close a poll" |

Edit a poll while open and within 15 minutes (as the sender):

```http
PATCH {{host}}/api/v1/conversations/messages/poll
Authorization: Bearer {{maya}}
Content-Type: application/json

{
  "conversationId": "c-alex-maya",
  "messageId": "<pollId>",
  "question": "Pizza, sushi or tacos?",
  "options": [
    { "id": "pizza", "title": "Pizza 🍕" },
    { "id": "sushi", "title": "Sushi 🍣" },
    { "title": "Tacos 🌮" }
  ]
}
```

Options with an `id` keep their votes, new ones are added, options missing from the list are removed with their votes. Rules: 2–12
options, distinct non-empty titles, a question (400 otherwise), poll not closed (422), within 15 min (422).

**Simulation:** a poll that **Alex sends to a seeded user who is not connected** gets answered automatically by that user (round-robin
option) – a quick way to see votes arrive. In groups every simulated member votes.

- [ ] Multi-answer polls (`multipleAnswers: true`) accept several options
- [ ] The vote counts and "who voted" list are identical in the app and the REST view
- [ ] A closed poll stays closed after restarting the app (sync)

## Verification checklist (whole guide)

- [ ] Every change on one side shows live on the other (`chat.message_updated` + a fetch)
- [ ] Permission rules: only the sender edits/deletes-for-everyone/closes/edits polls
- [ ] Time windows: edit 15 min, delete-for-everyone 2 days (422 outside)
- [ ] Reactions: one per user, replace, remove; stars and delete-for-me are personal
