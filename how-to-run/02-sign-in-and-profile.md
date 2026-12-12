# 02 – Sign-in and profile

Prerequisite: [01 – Setup](01-setup-and-tools.md). Reset the server first (`POST /dev/reset`).

## 2.1 Sign in as the demo user

**Goal:** OTP sign-in works and lands on the seeded world.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Enter phone `+15550000000`, request the code | Code screen; a resend countdown (server answers `resendAfterSeconds: 30`) |
| 2 | App | Enter `123456` | Signed in; chat list shows `Maya Patel`, `Liam Carter`, `Sofia Rossi`, `Noah Kim`, `Emma Johnson`, `Weekend Trip ⛰️`, `Family` |
| 3 | Server | Log | `POST /auth/code/request` and `/auth/code/verify` → 200, then `GET /me`, `/contacts`, sync calls |
| 4 | REST | `GET {{host}}/dev` | `connectedUsers` contains `u-alex` once the app's websocket is up |

- [ ] Profile shows **Alex Morgan** / "Building Howzapp 🚀"
- [ ] Contacts list has Maya, Liam, Sofia, Noah, Emma (not Omar)
- [ ] The chat list is ordered newest first, unread badges match [03 § Unread](03-direct-chat.md)

### Negative cases

| Input | Expected in the app |
|---|---|
| Phone that is not E.164 (e.g. `12345`) | validation error (server: 400) |
| Wrong code (e.g. `111111`) | "wrong code" (401); stays on the code screen |
| Code `000000` | "code expired" (410) |
| Code `999999` | "too many attempts" (429) |
| 5 wrong codes in a row | 429 as well |

Drive the same cases without the app to see the raw answers:

```http
POST {{host}}/auth/code/request
Content-Type: application/json

{ "phone": "+15550000000" }
```

```http
POST {{host}}/auth/code/verify
Content-Type: application/json

{ "phone": "+15550000000", "code": "000000" }
```

## 2.2 New account (first sign-in)

**Goal:** a number the server has never seen creates an account and is onboarded.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Sign out, sign in with `+15551230001`, code `123456` | `isNewUser = true` → the app runs its onboarding (name / photo) |
| 2 | App | Finish onboarding with a name | Home shows a **welcome chat from Maya** ("Welcome to Howzapp! 👋 …" and a photo) |
| 3 | App | Open Contacts | Maya, Liam, Sofia, Noah, Emma, Alex… (the seeded users) |
| 4 | App | Open *Weekend Trip* | A new "<name> joined" system message |
| 5 | REST | `GET {{host}}/dev` | New user listed; contacts are mutual (the seeded users now also list the new user) |

- [ ] Signing in again with the same number is **not** a new user
- [ ] After `POST /dev/reset` this account is gone (see [01 § 6](01-setup-and-tools.md))

## 2.3 Token refresh and sign-out

Restart the server with `FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS=30` (see [10](10-offline-sync-and-reconnect.md#103-token-refresh)). Sign out in the app:

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Sign out | `POST /auth/logout` in the server log; the app returns to the sign-in screen |
| 2 | REST | `POST /auth/refresh` with the refresh token of that session | 401 (token revoked) |

## 2.4 Edit profile (app → others)

**Goal:** a profile change in the app reaches the other users as `user.updated`.

Setup: WS connected as **Maya**.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Change name to `Alex M.` and about to `Testing` | Saved without error |
| 2 | WS | – | `{"type":"user.updated","user":{"userId":"u-alex","displayName":"Alex M.","about":"Testing",…}}` |
| 3 | REST | `GET {{host}}/me` as Alex | Shows the new name/about |
| 4 | App | Set a profile photo | Upload flow ([06 § Upload](06-media-messages.md)) then `PATCH /me/profile` with `avatarUrl`; WS gets another `user.updated` |
| 5 | App | Remove the photo | `user.updated` with no `avatarUrl` |

Limits: name 1–25 characters, about ≤ 139 (server answers 400; the app should block it earlier).

- [ ] `user.updated` also reaches **Liam** (everyone who has Alex stored: contacts, chat partners, people who saved him)

## 2.5 Other user changes profile (others → app)

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | REST | `PATCH {{host}}/dev/users/u-maya/profile` body `{ "displayName": "Maya P.", "about": "Packed!" }` | 200 with Maya's `UserDto` |
| 2 | App | Look at chat list / chat header / contacts | Name changes to **Maya P.** everywhere without restart; about updates in her profile |
| 3 | REST | Same as Maya herself: `PATCH {{host}}/me/profile` with `Authorization: Bearer {{maya}}` | Same result |
| 4 | REST | `PATCH {{host}}/dev/users/u-maya/profile` body `{ "removeAvatar": true }` | Avatar falls back to initials in the app |

- [ ] Group chats where Maya is a member show the new name on her messages too

## 2.6 Privacy settings

Privacy fields: `lastSeen`, `profilePhoto`, `about` – each `EVERYONE`, `CONTACTS` or `NOBODY`.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Privacy screen: set *Last seen* to **Nobody** | `PUT /me/privacy` in the log |
| 2 | REST | `POST {{host}}/presence/query` as Maya `{ "targetUserIds": ["u-alex"] }` | `state: "UNKNOWN"`, no `lastSeen` |
| 3 | App | Set *Profile photo* to **Nobody** | – |
| 4 | REST | `POST {{host}}/users/query` as Maya `{ "userIds": ["u-alex"] }` | `UserDto` **without** `avatarUrl` |
| 5 | App | Set values back to **Everyone** | Maya's queries show data again |

Seeded privacy examples to check in the app *as Alex*: **Sofia** → presence UNKNOWN; **Emma** → no photo; **Noah** → about visible
(Alex is his contact); **Omar** (not a contact, in Weekend Trip) → no about, presence UNKNOWN.

Read the current values as Alex:

```http
GET {{host}}/me/privacy
Authorization: Bearer {{alex}}
```
