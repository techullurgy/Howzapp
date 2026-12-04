# Feature: Auth — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-auth.md` (open work) in step with it. Siblings: [feature-users.md](feature-users.md),
> [feature-profile.md](feature-profile.md), [feature-conversation.md](feature-conversation.md), [feature-status.md](feature-status.md).

State: **built (client).** Phone number + one-time code sign-in, the session (stored in `base/base-session`), token
loading and refresh (`KtorAuthConfigurer`), sign-out with a full local wipe, and the app-shell gate (signed out →
sign-in, new user → profile setup, else tabs) are implemented and tested on JVM. The backend auth service and gateway
exist (`howzapp-new-backend`, see `knowledge-base/backend.md`); the client still needs the gateway's base URL.

## 1. Responsibilities

Auth owns **proving who the user is and keeping that proof valid**. Everything about the person themselves belongs to
users/profile.

| Owns | Does not own |
|---|---|
| Sign-in flow (phone number → 6-digit code) and its screen | The user's record, name, avatar → **users** / **profile** |
| The session: user id + access/refresh tokens (`AuthInfo`), stored and observed; the "profile setup pending" flag | Profile setup screen → **profile**, shown by the app shell |
| Attaching tokens to requests, refreshing them, reacting to a dead session | What each feature syncs once signed in |
| Sign-out (user-initiated or forced) and wiping local data | Privacy/account settings → **profile** |
| The `AuthState` the app shell gates on | |
| *(later)* device registration for push, delete account, multi-device | |

Rules:
- **One source of truth for "signed in":** `UserSessionPreferences.observeAuthInfo()` (`core/core-session`). Signed in ⇔ it
  emits non-null. `AuthState` is derived from it (plus the pending-setup flag); nothing keeps another signed-in flag.
- **Features do not depend on auth.** Anything that needs the current user id or the signed-in state reads
  `core/core-session` (as `SyncManagerImpl` and users do). Only the app shell (`shared`) and profile (sign-out, setup done)
  use auth's domain API.
- **Auth does not depend on features.** After sign-in it only writes the session; users, sync and the features react.
- **Tokens never leave the auth-enabled client.** Sign-in calls use the `@PublicNetwork` client (no bearer); media goes
  to S3 through the `@NonLocalNetwork` client, which has no `Auth` plugin.

## 2. Module map

Under `howzapp-frontend/features/auth/`:

| Layer | Module | Role |
|---|---|---|
| Domain API | `auth-domain-api` | `AuthState`, `PhoneNumber`, sign-in results/errors, `AuthRepository`, `SessionEndedObserver`, use case interfaces |
| Domain impl | `auth-domain-impl` | `Default*` use cases, `DefaultSessionEndedObserver`, `AuthDomainModule` |
| Data | `auth-data` | `AuthApi` (on `@PublicNetwork`), `AuthRepositoryImpl`, error mapping, `AuthDataModule` |
| Presentation API | `auth-presentation-api` | `IAuthScreen` (no routes: the app shell shows it outside `Nav3App`) |
| Presentation impl | `auth-presentation-impl` | `signin` area, `AuthPresentationModule` |
| DI | `auth-di` | `authFeatureConfiguration`, included by `RootDiModule` |

No `auth-db`: the session lives in `base/base-session` (DataStore). Outside the feature:

| Module | Contents |
|---|---|
| `core/core-session` | `AuthInfo(id, accessToken, refreshToken)`, `UserSessionPreferences` (`observeAuthInfo`, `setAuthInfo`, `observeProfileSetupPending`, `setProfileSetupPending`) |
| `base/base-session` | `DataStoreUserSessionPreferences` (Preferences DataStore; signed in only while all three token keys are stored; `profile_setup_pending` key; `setAuthInfo(null)` removes all of them) |
| `base/base-network` | `AuthEnabledHttpClient` (Ktor `Auth` with `KtorAuthConfigurer`, §3.3), `LocalHttpClient`, `NonLocalHttpClient`; `SafeNetworkRequest` default = auth-enabled, `@PublicNetwork` = no auth, `@NonLocalNetwork` = S3 |
| `core/core-database` | `Database.clearAll()` (Room `clearAllTables()` in `root-database`), used by the wipe |
| `infra/infra-sync-impl` | websocket only while `observeAuthInfo() != null` and the network is up |
| `root-di` `SyncCoordinator` | starts `SessionEndedObserver` first, then the other observers |
| `shared/App.kt` | the gate (§4) |

## 3. Layers

### 3.1 UI (presentation)

`auth-presentation-impl`, package by area:

| Package | Contents |
|---|---|
| `signin` | `SignInViewModel`, `SignInUiState`/`SignInStep` (`SignInUiModels.kt`), `SignInError.toMessage()`, `SignInScreen` (ViewModel-bound), `IAuthScreenImpl`, stateless `SignInScreenContent` |
| `signin.components` | `PhoneStep` (country code + number, "Next"), `CodeStep` (6-digit code, "Verify", resend countdown, "Wrong number?"), `SignInTestTags` |
| `screenpreviews` | `SignInScreenPreview` (`SignInScreenStates`: phone empty/ready/sending/invalid/no connection, code waiting/ready/verifying/wrong/expired/too many attempts) |

`SignInViewModel`:
- `countryCode`, `number`, `code` are `TextFieldState`s saved in the `SavedStateHandle`; the current step is saved too,
  so a configuration change or process death keeps the user on the code step with what they typed.
- "Next" is enabled only when `PhoneNumber.parse(countryCode, number)` succeeds; an invalid number is reported locally.
- Code sent → code step, code cleared, resend countdown (`resendAfterSeconds`, 1 s ticks). Resend only at 0.
- Verify needs 6 digits. Success: nothing to do — the session is stored and the app shell replaces the screen.
  Failure: the error message; an expired code is also cleared. "Wrong number?" / back → phone step.
- Uses the shared `AppTopBar`, `AppTextField`, `AppButton` (`core/core-presentation`).

### 3.2 Domain

- `AuthState`: `SignedOut`, `SignedIn(userId, profileSetupPending)`.
- `PhoneNumber` (value class, `e164`): `parse(countryCode, number)` ignores spaces/dashes/brackets/dots, drops a trunk `0`,
  rejects letters, needs a 1–3 digit country code not starting with 0 and 8–15 digits in all.
- `SignInError` (`InvalidPhoneNumber`, `WrongCode`, `CodeExpired`, `TooManyAttempts`, `NoConnection`, `Unknown`),
  `RequestCodeResult` (`CodeSent(resendAfterSeconds)` / `Failed`), `VerifyCodeResult` (`SignedIn(isNewUser)` / `Failed`).

| Use case | Behaviour |
|---|---|
| `ObserveAuthStateUseCase` | `AuthRepository.observeAuthState()` |
| `RequestSignInCodeUseCase(phone)` | sends (or resends) the code |
| `VerifySignInCodeUseCase(phone, code)` | trims; not 6 digits → `WrongCode` without a server call; else verify (stores the session) |
| `SignOutUseCase` | `revokeSession()` (best-effort `POST /auth/logout`) → `clearSession()` → `wipeUserData()` |
| `CompleteProfileSetupUseCase` | `setProfileSetupPending(false)` (called by profile's setup screen) |

`SessionEndedObserver` (`DefaultSessionEndedObserver`): watches signed-in → signed-out transitions (`runningFold`) and wipes
the local data. This covers a **forced** sign-out (refresh token rejected in `KtorAuthConfigurer`) as well as a normal one.

### 3.3 Data

- `AuthApi` (`RemoteAuthApi`) on the `@PublicNetwork` `SafeNetworkRequest`, `maxRetries = 0` (sign-in calls are not
  retried); routes in `remote/AuthApiRoutes.kt`.
- `Throwable.toSignInError()`: 400 → `InvalidPhoneNumber`, 401/403 → `WrongCode`, 410 → `CodeExpired`, 429 →
  `TooManyAttempts`, other HTTP → `Unknown`, `IOException` → `NoConnection`.
- `AuthRepositoryImpl`:
  - `observeAuthState` combines the session with the pending-setup flag.
  - `verifyCode` success: `database.clearAll()` (no data of a previous user survives) → if `isNewUser`
    `setProfileSetupPending(true)` → `setAuthInfo(...)` (that single write starts sync, users, the features).
  - `revokeSession`: logout with the stored refresh token, failures ignored. `clearSession`: `setAuthInfo(null)`.
    `wipeUserData`: `database.clearAll()`.
- `KtorAuthConfigurer` (`base/base-network`):
  - `cacheTokens = false`: every request reads the stored session, so a session change applies to the next request.
  - On a 401 Ktor calls `refreshTokens` once (concurrent 401s share it). If the failed request carried an older token
    than the stored one, the stored pair is returned. Otherwise `POST /auth/refresh` (`markAsRefreshTokenRequest()`)
    and the returned `AuthResponse` is stored; the request is retried.
  - 401/403 from the refresh → `setAuthInfo(null)` (→ `SessionEndedObserver` wipes). Other failures keep the session.
  - If the session changed while the refresh was in flight, the response is ignored.

## 4. Connections to the other features

### 4.1 Overview

```
            app shell (shared/App.kt, root-di)
             │ gate: AuthState → IAuthScreen | IProfileSetupScreen | Nav3App tabs (keyed by user id)
             ▼
 auth ──writes──▶ core/core-session (AuthInfo, setup flag) ◀──reads── infra/sync, users
  │                     │
  │                     └──read by── base/base-network KtorAuthConfigurer (bearer on every feature API + websocket)
  └──wipe (sign-out, SessionEndedObserver, before a new session)──▶ Database.clearAll()
 profile ──calls──▶ SignOutUseCase (Settings "Sign out"), CompleteProfileSetupUseCase (setup "Next")
```

### 4.2 Per feature

| Feature / module | How it connects to auth | Direction |
|---|---|---|
| **App shell** (`shared`, `root-di`) | `App()` collects `ObserveAuthStateUseCase`: no value yet → blank; `SignedOut` → `IAuthScreen`; `SignedIn(profileSetupPending = true)` → profile's `IProfileSetupScreen`; else `Nav3App` keyed by the user id (a new user gets a fresh back stack). `RootDiModule` includes `authFeatureConfiguration`; `SyncCoordinator` starts `SessionEndedObserver` | shell → auth API |
| **Users** ([feature-users.md](feature-users.md)) | reads the signed-in id from `core/core-session`; syncs the `OWNER` row on connect. No call from auth | users → core/core-session |
| **Profile** ([feature-profile.md](feature-profile.md)) | Settings "Sign out" (with confirmation) → `SignOutUseCase`; setup "Next" → `CompleteProfileSetupUseCase` | profile → auth API |
| **Chats** / **Status** | no direct link: authenticated API, sync starts when `SyncManager` connects. Pending outbox entries are lost on sign-out (wipe) | indirect |
| `infra/sync` | websocket only while signed in and online | sync → core/core-session |
| `core/core-network-fileupload` | `/signing-url` and `/commit` authenticated; the S3 `PUT` stays on the non-auth client | indirect |
| `core/core-download`, `core/core-files` | downloaded/recorded media: **not yet deleted** on sign-out (todo) | — |
| `root-database` | one Room DB for all features: `clearAllTables()` wipes every feature's data | auth → cleanup |

### 4.3 Session lifecycle

- **Sign in:** request code → verify → `AuthResponse(userId, accessToken, refreshToken, isNewUser)` → wipe DB → (new
  user: pending setup) → `setAuthInfo(...)`.
- **Requests:** bearer from `loadTokens`; on 401 one refresh; success stores the new pair.
- **Session ends** (Settings sign-out, refresh rejected, *later* `session.revoked`): sign-out = logout best-effort →
  `setAuthInfo(null)` (also clears the setup flag; sync disconnects) → `clearAll()`. A forced end only clears the
  session; `SessionEndedObserver` then wipes. The shell shows the sign-in screen.
- **App start:** stored session → tabs immediately (offline-first); no session → sign-in.

## 5. API design

DTOs in `howzapp-common` (`requests/AuthRequests.kt`, `responses/AuthResponses.kt`). Served by the backend auth service
through the gateway (`knowledge-base/backend.md`); access tokens are RS256 JWTs (`sub` = user id) checked by the gateway and every service.

| Route | Request → Response | Notes |
|---|---|---|
| `POST /auth/code/request` | `SignInCodeRequest(phone)` → `SignInCodeResponse(resendAfterSeconds)` | public; rate limited (429) |
| `POST /auth/code/verify` | `VerifySignInCodeRequest(phone, code)` → `AuthResponse(userId, accessToken, refreshToken, isNewUser)` | public; creates the user on first sign-in; 401/403 wrong code, 410 expired |
| `POST /auth/refresh` | `RefreshTokenRequest(refreshToken)` → `AuthResponse` | public; rotates the refresh token; 401/403 = rejected |
| `POST /auth/logout` | `LogoutRequest(refreshToken)` | revokes the refresh token |
| *later* `POST /me/devices`, WebSocket `session.revoked` | | |

## 6. External dependencies overview

| Dependency | Used for |
|---|---|
| `core/core-session`, `base/base-session` (Preferences DataStore) | session and setup-flag storage |
| Ktor client `Auth` (bearer, `cacheTokens = false`), `base/base-network` | tokens on every authenticated request and the websocket |
| `core/core-network-http` (`SafeNetworkRequest`, `HttpException`), `core/core-qualifiers` (`@PublicNetwork`), kotlinx-io | auth API, errors |
| `core/core-database` (`Database.clearAll`) | the wipe |
| `core/core-presentation` (`AppTopBar`, `AppTextField`, `AppButton`, `ScreenPreview`) | UI |
| Compose Multiplatform + Material3, Lifecycle ViewModel (`SavedStateHandle`), Koin | screens, state, DI |
| Mokkery, coroutines-test, compose-uitest | tests |

## 7. Tests

- `auth-domain-impl` `AuthUseCasesTest`: phone parsing, code length check, sign-out order, setup completion,
  session-ended wipe (once; not on start or a flag change).
- `auth-data` `AuthRepositoryImplTest`: code request and error mapping, verify order (wipe → pending flag → session),
  failed verify stores nothing, best-effort logout, cleared session → signed out.
- `auth-presentation-impl`: `SignInViewModelTest` (valid number gate, local invalid error, code sent → step + countdown,
  failures, 6-digit gate, wrong vs expired code, resend after countdown, change number, process death),
  `SignInUiTest` (buttons and messages per step), `screenpreviews/ScreenPreviewsRenderTest`.
- Outside: `DataStoreUserSessionPreferencesTest`, `SyncManagerImplTest`, `KtorAuthConfigurerTest` (`kotlin test -m base-network -p jvm`).

## 8. Previews

Component previews: `PhoneStep`, `CodeStep`, `SignInScreenContent`; screen preview `SignInScreenPreview` (11 states,
light and dark).

## 9. Open work

See `todos/todo-auth.md`: the SMS provider and the gateway base URL, deleting downloaded/recorded files on sign-out, a
"signed out" message after a forced sign-out, system back on the code step, encrypted token storage, websocket
reconnect after a refresh, device registration and account deletion later.
