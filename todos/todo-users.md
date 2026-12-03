# Users feature — remaining work

State: **client built.** The users table is filled by `UsersSyncObserver` (owner + contacts on every connect while
signed in), on-demand lookup (`ResolveUsersUseCase`) and pushed `user.updated`; reads are `Flow`s; presence is built;
`usersFeatureConfiguration` is included once from `RootDiModule`. All tested on JVM. The server side is missing.
Design and details: `knowledge-base/frontend/feature-users.md`.

## 1. Backend contract

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common`; backend is `howzapp-backend/user-service` (commented out in `project.yaml`).

- [ ] `GET /me` → `UserDto(userId, phone, displayName?, avatarUrl?, about?)` (client: `RemoteUsersApi.getMe`).
- [ ] `GET /contacts` → `ContactsResponse(contacts)`. Backend has only the `user_contacts` table, no route.
- [ ] `POST /users/query` `UserQueryRequest(userIds)` → `UserQueryResponse(users)`.
- [ ] **Presence** — client calls `POST /presence/query` (`PresenceQueryRequest` → `PresenceQueryResponse`).
  - [ ] Gateway must route `/presence/query` to user-service.
  - [ ] Response must be `PresenceDto`s (backend returns `UserPresenceEvent`s).
  - [ ] Pushed `UserPresenceEvent` needs `"type": "presence.changed"`, `state` as `ONLINE`/`OFFLINE`/`UNKNOWN`,
        and `lastSeen` as epoch ms.
- [ ] WebSocket `user.updated(user: UserDto)` and `contacts.sync_trigger` (client handles both).
- [ ] Enable `user-service` in `project.yaml` (migration from Gradle pending).

## 2. Client

- [x] `UsersApi` + `UsersRepository` (owner, contacts, lookup, updates) in `users-data`.
- [x] `UsersSyncObserver`: owner then contacts on every `Connected` while signed in; events.
- [x] `ResolveUsersUseCase`, `Observe*` use cases, `ObserveContactsUseCase(query)`, `UpdateOwnerUserUseCase`.
- [x] Own DI module `users-di`; chats-di and status-di no longer include the users modules.
- [ ] Refresh stale stored `OTHER` users (e.g. lookup of users not updated for a while) — today only owner and contacts
      are refreshed on connect; others change only through `user.updated`.
- [ ] Use `ObserveUsersUseCase` / `ResolveUsersUseCase` in chats and status (they still read users one-shot with
      `ObtainUserFromUserIdUseCase`, so names fetched later appear only on the next emission of their own flows).
- [ ] *(optional)* `users-presentation-api/-impl`: contact picker (new chat / group / forward), user info screen.
- [ ] Presence: one `POST /presence/query` per observed user; batch the ids for lists.
- [ ] Room schema is still version 1 with no migrations (`UserEntity.about` was added in place — existing dev installs
      need their app data cleared).

## 3. Tests still missing

- [ ] Presence: reconnect while several users are observed; persistence of last seen into a real DB.
- [ ] DAO tests for `UserDao` queries (ordering, demotion) on a real Room DB in `root-database`.
