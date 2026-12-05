# How to run & test Howzapp against the fake server

Guides for a **tester** who checks the Howzapp app against the in-memory fake server (`howzapp-fake-server`).
The tester drives the **app** as one user and plays the **other users** by hand with a REST client and a WebSocket
client, so every feature can be checked from both sides of the wire.

| # | Guide | What you verify |
|---|---|---|
| 01 | [Setup and tools](01-setup-and-tools.md) | Start the server, set up the REST/WebSocket clients, who is who, how to reset |
| 02 | [Sign-in and profile](02-sign-in-and-profile.md) | OTP sign-in, new account, profile and privacy changes (`user.updated`) |
| 03 | [Direct chat (one to one)](03-direct-chat.md) | Send/receive, ticks (sent → delivered → read), unread count, typing-free replies, history |
| 04 | [Group chat](04-group-chat.md) | Create group, members, admins, rename, leave/remove, group ticks |
| 05 | [Message actions](05-message-actions.md) | Reply, reaction, edit, delete (for me / everyone), star, polls |
| 06 | [Media messages](06-media-messages.md) | Image, video, voice, document messages in both directions, upload flow |
| 07 | [Status creation](07-status-creation.md) | Create text/image/video/voice status, who sees it, expiry, limits |
| 08 | [Status view count](08-status-view-count.md) | Viewer list and count, first-view-only rule, `status.viewed` |
| 09 | [Presence and contacts](09-presence-and-contacts.md) | Online/offline/last seen, privacy → UNKNOWN, add/remove contact |
| 10 | [Offline, reconnect and sync](10-offline-sync-and-reconnect.md) | Messages while offline, receipts on reconnect, token refresh |
| 11 | [Reference and troubleshooting](11-reference-and-troubleshooting.md) | Wire format cheat sheet, limits, error codes, common problems |

## How every guide is built

Each scenario has the same parts, so a test run can be ticked off top to bottom:

1. **Goal / Preconditions** – what the scenario proves and the state it starts from (always: *reset the server first*).
2. **Steps table** – `#`, **Who** (`App` = the app under test, `REST` = tester's REST client, `WS` = tester's WebSocket
   client, `Server` = dev panel), the action and the **Expected** result in the app and on the wire.
3. **Verification checklist** – `[ ]` boxes that decide pass/fail.
4. **Negative / edge cases** – wrong input, limits, permissions.

## The two minutes version

```bash
./kotlin run -m howzapp-fake-server          # server on http://0.0.0.0:8080
```

* App signs in as **Alex Morgan** – phone `+15550000000`, code `123456`.
* Tester plays **Maya** with the header `Authorization: Bearer dev-u-maya` (any seeded user: `dev-u-<name>`).
* Tester opens one WebSocket as Maya: `ws://<host>:8080/ws?token=dev-u-maya`.
* `POST http://<host>:8080/dev/reset` puts everything back to the seed.

Start with [01 – Setup and tools](01-setup-and-tools.md).

> These guides describe the **fake server**. Its rules mirror the real services (see `knowledge-base/fake-server.md`),
> but the seed data, the code `123456`, the `dev-` tokens and the `/dev` routes exist only here.
