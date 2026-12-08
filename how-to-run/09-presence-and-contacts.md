# 09 – Presence and contacts

Prerequisites: [01](01-setup-and-tools.md), app as **Alex**, reset. Presence is `ONLINE`, `OFFLINE` (with `lastSeen`) or `UNKNOWN` (hidden by the
target's privacy). A user is ONLINE while they have a websocket open (or the dev panel forces it); closing the last socket → OFFLINE, `lastSeen = now`.

Seeded: Maya always online · Liam offline (12 min ago) · Sofia presence hidden · Noah offline (3 h ago) · Emma offline (yesterday) · Omar (not a contact, shares
last seen only with contacts → UNKNOWN for Alex).

## 9.1 Online / offline transitions

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Open `Liam Carter` | Header: "last seen 12 minutes ago" (OFFLINE) |
| 2 | WS | Connect as **Liam** | App header becomes **online** within ~1 s; the app's socket got `presence.changed` ONLINE |
| 3 | WS | Close Liam's socket | Header → "last seen just now" |
| 4 | REST | Dev override: `POST {{host}}/dev/users/u-noah/presence` `{ "online": true }` | Noah online in the app (no websocket needed) |
| 5 | REST | `{ "online": false }` | Noah offline again, `lastSeen` = now |

Ask the server directly:

```http
POST {{host}}/presence/query
Authorization: Bearer {{alex}}
Content-Type: application/json

{ "targetUserIds": ["u-maya", "u-liam", "u-sofia", "u-omar"] }
```

Expected states: Maya `ONLINE`; Liam `OFFLINE` + `lastSeen`; Sofia `UNKNOWN`; Omar `UNKNOWN`.

- [ ] Header/list presence matches `presence/query` at every step
- [ ] Two sockets for one user: closing one keeps them ONLINE; closing both makes them OFFLINE

## 9.2 Alex's own presence as seen by others

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | WS | Connect as Maya | – |
| 2 | App | Sign in / open the app (websocket up) | WS (Maya) gets `{"type":"presence.changed","userId":"u-alex","state":"ONLINE"}` |
| 3 | App | Kill/close the app (socket closes) | `presence.changed` `OFFLINE` with `lastSeen` |
| 4 | App | Privacy → Last seen = **Nobody**; reopen | Maya gets one `presence.changed` with state `UNKNOWN` for Alex, `presence/query` for Alex answers `UNKNOWN`, and later online/offline changes are no longer pushed to her |
| 5 | App | Last seen = **Contacts**; query as Omar | Omar (not a contact) → `UNKNOWN`; Maya → real state |

## 9.3 Contacts

The app's contact list is `GET /contacts`; changes arrive as `contacts.sync_trigger`.

| # | Who | Action | Expected |
|---|---|---|---|
| 1 | App | Contacts → shows Maya, Liam, Sofia, Noah, Emma | **Not** Omar |
| 2 | App | Add contact by phone `+15550000006` (Omar) | Omar appears (`POST /contacts` `{ "phone": "+15550000006" }`) with his name |
| 3 | REST (Alex) | Equivalent by id: `POST {{host}}/contacts` `{ "userId": "u-omar" }` | `UserDto` returned; the app's WS got `contacts.sync_trigger` |
| 4 | App | Remove Omar | `DELETE /contacts/u-omar` → 204; removed from the list |
| 5 | REST | Add a phone that has no account (`+19999999999`) | **404** "No Howzapp user with that phone/id" – app shows "not on Howzapp" |
| 6 | REST | Add yourself | **400** |
| 7 | REST (Alex) | Remove a non-contact | 204 (no error) |

Contacts are **one-directional**: adding Omar puts him in *Alex's* contacts only. Omar's privacy says "contacts only", and the rule is *the viewer must be in
the owner's contacts* – so Omar's about and last seen stay hidden from Alex **until Omar has Alex too**. Add Alex to Omar's contacts:

```http
POST {{host}}/contacts
Authorization: Bearer dev-u-omar
Content-Type: application/json

{ "userId": "u-alex" }
```

Refresh the app: Omar's about and presence now show.

- [ ] After both directions exist: Omar's presence and about show; his statuses appear in Alex's feed ([07](07-status-creation.md): status audience = mutual contacts)
- [ ] After removing, they disappear again at the next sync

## 9.4 Profile data hidden by privacy

| Seeded user | Hidden | App shows |
|---|---|---|
| Sofia | presence (NOBODY) | no online/last seen text |
| Emma | profile photo (NOBODY) | initials avatar |
| Noah | about only for contacts | about visible to Alex |
| Omar | last seen + about for contacts only | nothing (Alex is not in Omar's contacts) |

Change them live as that user: `PUT {{host}}/me/privacy` as `Bearer dev-u-sofia` with
`{ "settings": { "lastSeen": "EVERYONE", "profilePhoto": "EVERYONE", "about": "EVERYONE" } }` → the app receives `user.updated` and
`presence.changed` and now shows Sofia's presence.

## Verification checklist

- [ ] ONLINE/OFFLINE/last seen follow sockets and the dev override
- [ ] UNKNOWN is shown whenever the target's privacy hides it
- [ ] Add/remove contact updates the list live (`contacts.sync_trigger`) and handles 404/400
- [ ] Privacy changes by others reach the app without restart
