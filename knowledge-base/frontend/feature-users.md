# Feature: Users — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-users.md` (open work) in step with it. Siblings: [feature-auth.md](feature-auth.md), [feature-profile.md](feature-profile.md),
> [feature-conversation.md](feature-conversation.md), [feature-status.md](feature-status.md).

State: **built (client), no UI.** The users table is filled by a sync observer (owner and contacts on every connect),
on-demand lookup and pushed `user.updated` events; reads are reactive (`Flow`s); presence is built. Everything is
tested on JVM. The backend routes and events are built in the new backend's user service (`howzapp-new-backend/user`);
its realtime service delivers the websocket events.
No presentation modules (contact picker for new chats / forwarding, user info: *planned*; groups use the chats feature's own member picker over `ObserveContactsUseCase`).

## 1. Responsibilities

The users feature owns **who people are and how they show up in the app**, for every user including the signed-in one.

| Owns | Does not own |
|---|---|
| The local record of every user the app shows (`UserEntity`): `OWNER`, `CONTACT`, `OTHER` | Sign-in, tokens, session → **auth** ([feature-auth.md](feature-auth.md)); users only *reads* the signed-in id from `core/core-session` |
| The `OWNER` row and "who am I?" reads (`ObtainOwnerUserUseCase`, `ObserveOwnerUserUseCase`) | Editing your own profile, privacy and account settings → **profile** ([feature-profile.md](feature-profile.md)) |
| Contacts: sync from the server, list/search for pickers | Conversations, groups, participants → **chats** (it only resolves the ids they hold) |
| Lookup by id, fetching unknown users on demand (`ResolveUsersUseCase`) | Statuses and who may see them → **status** |
| Presence: online / last seen | Applying privacy rules (server) |
| Users sync on connect and pushed user events (`UsersSyncObserver`) | Media storage (`core/core-network-fileupload`, `core/core-download`) |

Rules:
- **Single writer.** Only the users feature writes `UserEntity`. Other features read through users use cases
  (`users-domain-api`); profile stores a confirmed edit through `UpdateOwnerUserUseCase`, never through `UserDao`.
- **Offline-first.** Screens read the local table; the server fills and refreshes it.
- **No feature dependencies.** Users depends only on core/infra; features depend on `users-domain-api`, never the other
  way round.
- **Boundaries:** users → `core/core-session`: while signed in and connected, fetch `GET /me` and store the `OWNER` row
  (`OWNER.userId == AuthInfo.id`); auth never calls users, and sign-out wipes the whole Room DB, users included
  (feature-auth.md §5); chats/status/profile → users: read use cases, plus `UpdateOwnerUserUseCase` for profile.

## 2. Module map

All under `howzapp-frontend/features/users/`.

| Layer | Module | Role |
|---|---|---|
| DB | `users-db` | `UserEntity`, `UserExistTypeStored`, `UserDao` (registered in `root-database`; `chats-db` references `UserEntity` from `GroupConversationParticipantsCrossRef`) |
| Domain API | `users-domain-api` | models, events, `UsersRepository`, `UserPresenceRepository`, `UsersSyncManager`, `UsersSyncObserver`, use case interfaces; exports `core/core-domain` (exported in turn by `chats-domain-api`, `status-domain-api`, `profile-domain-api`) |
| Domain impl | `users-domain-impl` | `Default*` use cases, `DefaultUsersSyncObserver`, `UsersDomainModule` (depends only on the API) |
| Data | `users-data` | `UsersApi`, `PresenceApi`, `UsersRepositoryImpl`, `DefaultUserPresenceRepository`, `UsersSyncManagerImpl`, mappers, `UsersDataModule` |
| DI | `users-di` | `usersFeatureConfiguration` (`UsersDomainModule` + `UsersDataModule`), included once by `RootDiModule` |
| Presentation | — | none (*planned:* contact picker, user info screen) |

## 3. Layers

### 3.1 UI (presentation)

None. Users appear in other features' UI (chat headers, senders, status rings/headers, Settings) through their own UI
models. *Planned:* `users-presentation-api/-impl` with a contact picker (new chat / new group / forward) and a user info
screen, following the layout rules in CLAUDE.md. The shared `AppAvatar` (`core/core-presentation`) draws a user's photo or
initials.

### 3.2 Domain

Models (`users-domain-api`):
- `UserId` (value class), `UserExistType` (`OWNER`, `CONTACT`, `OTHER`).
- `User(userId, profileUrl, userExistType, contact, name, onlineStatus, about = null)`; `displayName = name ?: contact`.
- `UserOnlineStatus`: `Online`, `LastSeen(lastSeenAt: Instant)`, `None` (unknown or hidden).
- `OwnerProfile(displayName?, about?, avatarUrl?)`: the owner's editable fields as the server confirmed them (null clears).
- `UserEvent.Incoming`: `UserUpdated(user)`, `ContactsSyncTrigger`.

Use cases — interface in api, `Default*` in impl, all on `UsersRepository` / `UserPresenceRepository`:

| Use case | Behaviour |
|---|---|
| `ObtainUserFromUserIdUseCase(userId)` / `ObtainOwnerUserUseCase()` | one-shot reads of the stored user / `OWNER` row (null if not stored) |
| `ObserveUserUseCase(userId)` / `ObserveUsersUseCase(ids)` / `ObserveOwnerUserUseCase()` | `Flow`s, so names/avatars update when data arrives |
| `ObserveContactsUseCase(query = "")` | contacts ordered by name (else number); `query` matches the name or the number's digits (`User.matches`) |
| `ResolveUsersUseCase(ids)` | stored users, fetching unknown ids (`POST /users/query`) and storing them as `OTHER` |
| `UpdateOwnerUserUseCase(profile)` | stores a confirmed owner edit (called by profile) |
| `ObserveUserPresenceUseCase(userId)` | delegates to `UserPresenceRepository.observePresence` |

`UsersSyncObserver` (`DefaultUsersSyncObserver`, started by `SyncCoordinator` in `root-di`): combines the signed-in id with
the connection state; each time it is signed in **and** `Connected` it runs `syncOwner()` then `syncContacts()`. Events:
`ContactsSyncTrigger` → `syncContacts()`, `UserUpdated` → `applyUserUpdate`. Failures are swallowed (retried on the
next connect).

### 3.3 Data

- **`UsersRepositoryImpl`** (`UserDao`, `Database`, `UserSessionPreferences`, `UsersApi`):
  - `syncOwner`: `GET /me` → in one transaction demote other `OWNER` rows, upsert the owner.
  - `syncContacts`: `GET /contacts` → upsert them as `CONTACT`, demote stored contacts no longer listed to `OTHER`.
  - `resolveUsers`: missing ids via `POST /users/query`, stored as `OTHER`.
  - `applyUserUpdate`: only touches users already stored. `updateOwner`: `updateOwnerProfile(...)` on the `OWNER` row.
  - `observeSignedInUserId` from the session.
- **Mappers** (`mappers/UserMappers.kt`): `UserEntity.toUser()`, `UserDto.toUser()`, `User.toDto()`; `toEntity` keeps
  the stored `lastSeenTime`; `mergeType`: an `OWNER` stays `OWNER`, an `OTHER` lookup never downgrades a `CONTACT`.
- **`UsersApi`** (`RemoteUsersApi`, authenticated `SafeNetworkRequest`, reads with `maxRetries = 2`), routes in
  `remote/UsersApiRoutes.kt`.
- **`UsersSyncManagerImpl`**: `SyncManager.connectionStatus` → `AppConnectionState`, websocket events → `UserEvent.Incoming`.
- **Presence** — `DefaultUserPresenceRepository` (singleton):
  - Keeps an in-memory map of the latest `PresenceDto` per user, fed by pushed `PresenceServerEvents.PresenceChanged`.
  - While a user is observed, queries `POST /presence/query` every time the connection becomes `Connected`.
  - While disconnected nobody is shown as online; the last seen time is.
  - Last seen times are written to `UserEntity.lastSeenTime` and read back at the start of each observation.
  - `toOnlineStatus`: `ONLINE` → `Online` if connected else last seen/None; `OFFLINE`/no data → last seen or `None`;
    `UNKNOWN` (hidden by privacy) → `None`.
- **DB (`users-db`):** `UserEntity(userId PK, userExistType, contact, displayName?, avatarUrl?, lastSeenTime?, about?)`;
  `UserDao`: upserts (`upsertUser`, `upsertUsers`), lookups (`findUser`, `findUsers`, `findOwner`), flows (`observeUser`,
  `observeUsers`, `observeOwner`, `observeContacts` ordered by `COALESCE(displayName, contact) COLLATE NOCASE`),
  `demoteContactsNotIn`, `demoteOwnersOtherThan`, `updateOwnerProfile`, `findLastSeen`, `updateLastSeen`.
  Schema version 1, no migrations (shared `HowzappRoomDatabase`).

## 4. API design

DTOs live in `howzapp-common`. The backend is the user service in `howzapp-new-backend/user` (`knowledge-base/backend.md`).

| Route | Request → Response | Status |
|---|---|---|
| `POST /presence/query` | `PresenceQueryRequest(targetUserIds)` → `PresenceQueryResponse(presences)` | done (client + backend) |
| `GET /me` | → `UserDto(userId, phone, displayName?, avatarUrl?, about?)` | done (client + backend) |
| `GET /contacts` | → `ContactsResponse(contacts: List<UserDto>)` | done (client + backend; also `POST /contacts`, `DELETE /contacts/{userId}`) |
| `POST /users/query` | `UserQueryRequest(userIds)` → `UserQueryResponse(users)` | done (client + backend) |

WebSocket (server → client, discriminator `type`, `UserBasedServerToClient`):
- `presence.changed(userId, state, lastSeen?)` — sent only to users allowed to see it.
- `user.updated(user: UserDto)` — `UserServerEvents.UserUpdated`; a stored user changed name/photo/about.
- `contacts.sync_trigger` — `UserServerEvents.ContactsSyncTrigger`; re-fetch the contacts.

## 5. External dependencies overview

| Dependency | Used for |
|---|---|
| Kotlin Toolchain / Kotlin 2.4.21 | build; `kotlin test -m users-data -p jvm` etc. |
| Koin (annotations, `@Provided`) | DI; `UsersDomainModule`, `UsersDataModule`, `usersFeatureConfiguration` |
| Room3 + KSP | `users-db` |
| kotlinx-coroutines (+test), serialization | flows, DTOs |
| `howzapp-common` | `UserDto`, user/presence requests and responses, websocket events |
| `core/core-network-http` (`SafeNetworkRequest`) | `RemoteUsersApi`, `RemotePresenceApi` |
| `core/core-database` (`Database`), `core/core-session` | transactions, signed-in id |
| `infra/infra-sync-api` (`SyncManager`) | pushed events, connection state |

Used by: **chats** (senders, "You" vs others via `OWNER`, presence in the conversation header), **status** (owner
identification, names/avatars in rings and headers), **profile** (owner reads, `UpdateOwnerUserUseCase`).

**Who fills `OTHER` users** — wherever an unknown user id first enters the app, `ResolveUsersUseCase` stores it, so
screens never have to:
- chats: `ConversationsSyncWithServerTask` (a fetched conversation's peer / members — a group is only saved once every
  member is stored, its member table references `UserEntity` — and the users synced messages name), the history
  `ConversationRemoteMediator` (each page's users);
- status: `StatusFeedSyncTask` (status owners), `RefreshStatusViewersUseCase` and `StatusViewedEventHandlerTask`
  (viewers).
Screens then **observe** users (`ObserveUsersUseCase` / `ObserveUserUseCase` / `ObserveOwnerUserUseCase`), so a name
stored after the screen was built shows up at once.

## 6. Tests

Common `test` source sets, run on JVM:
- `users-domain-impl`: `UseCasesTest` (every use case on a `FakeUsersRepository`), `UsersSyncObserverTest` (sync on
  connect only while signed in, events, failures swallowed); fakes in `UsersTestSupport`.
- `users-data`: `UsersRepositoryImplTest` (owner/contacts sync and demotion, lookup, updates, lastSeen kept),
  `UserMappersTest` (type merge rules), `DefaultUserPresenceRepositoryTest`; `FakeUserDao`.
- `root-database` `RoboTest` (Android) inserts users as fixtures.

## 7. Previews

No UI. Sample users for other features' previews live in their own `preview/` packages (`ChatPreview`, `StatusPreview`,
`ProfilePreview`).

## 8. Open work

See `todos/todo-users.md`: phone-book matching, the contact picker and user info UI, refreshing stale users,
schema v1 without migrations.
