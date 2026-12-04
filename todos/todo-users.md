# Users feature — remaining work

State: **client built.** The users table is filled by `UsersSyncObserver` (owner + contacts on every connect while
signed in), on-demand lookup (`ResolveUsersUseCase`) and pushed `user.updated`; reads are `Flow`s; presence is built;
`usersFeatureConfiguration` is included once from `RootDiModule`. All tested on JVM. Server side: done in the new
backend's user service (`howzapp-new-backend/user`, phase 2).
Design and details: `knowledge-base/frontend/feature-users.md`.

## 1. Backend contract

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common`; backend is `howzapp-new-backend/user` (`knowledge-base/backend.md` "User service").

- [x] `GET /me` → `UserDto(userId, phone, displayName?, avatarUrl?, about?)` (client: `RemoteUsersApi.getMe`).
- [x] `GET /contacts` → `ContactsResponse(contacts)`; `POST /contacts` `AddContactRequest`, `DELETE /contacts/{userId}`.
- [x] `POST /users/query` `UserQueryRequest(userIds)` → `UserQueryResponse(users)`.
- [x] **Presence** — `POST /presence/query` (`PresenceQueryRequest` → `PresenceQueryResponse(PresenceDto)`), routed by
      the gateway; pushed `presence.changed` with `ONLINE`/`OFFLINE`/`UNKNOWN` and `lastSeen` in epoch ms.
- [x] Server events `user.updated(user: UserDto)` and `contacts.sync_trigger` (handed to realtime on `realtime.outbound`).
- [x] Delivery over the websocket: the realtime service (backend phase 4).
- [ ] Phone-book contact matching (only add by phone / id exists).

## 2. Client

- [x] `UsersApi` + `UsersRepository` (owner, contacts, lookup, updates) in `users-data`.
- [x] `UsersSyncObserver`: owner then contacts on every `Connected` while signed in; events.
- [x] `ResolveUsersUseCase`, `Observe*` use cases, `ObserveContactsUseCase(query)`, `UpdateOwnerUserUseCase`.
- [x] Own DI module `users-di`; chats-di and status-di no longer include the users modules.
- [ ] Refresh stale stored `OTHER` users (e.g. lookup of users not updated for a while) — today only owner and contacts
      are refreshed on connect; others change only through `user.updated`.
- [x] Chats and status look unknown users up where they first arrive (`ResolveUsersUseCase`: synced conversations and
      messages, history pages, status owners and viewers) and their screens observe users (`ObserveUsersUseCase` etc.).
- [ ] Users named only in a message the device already has (e.g. a reply quote's sender) are never looked up; a
      screen falls back to the id until something else stores them.
- [ ] *(optional)* `users-presentation-api/-impl`: contact picker (new chat / forward), user info screen. (Groups have
      their own picker in chats, `common.memberpicker`; move it here if a second feature needs one.)
- [ ] Presence: one `POST /presence/query` per observed user; batch the ids for lists.
- [ ] Room schema is still version 1 with no migrations (`UserEntity.about` was added in place — existing dev installs
      need their app data cleared).

## 3. Tests still missing

- [ ] Presence: reconnect while several users are observed; persistence of last seen into a real DB.
- [ ] DAO tests for `UserDao` queries (ordering, demotion) on a real Room DB in `root-database`.
