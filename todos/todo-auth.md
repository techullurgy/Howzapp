# Auth feature — remaining work

State: **client built** — sign-in (phone + code), session and token refresh, sign-out with a database wipe
(`SignOutUseCase`, and `SessionEndedObserver` for forced sign-outs), and the app-shell gate in `shared/App.kt`. Tested on
JVM. The backend auth service and gateway exist (`howzapp-new-backend/auth`, `gateway`). Design: `knowledge-base/frontend/feature-auth.md`.

## 1. Backend contract

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common` (`requests/AuthRequests.kt`, `responses/AuthResponses.kt`).

- [x] Auth service (`howzapp-new-backend/auth`): `POST /auth/code/request`, `POST /auth/code/verify` → `AuthResponse(userId,
      accessToken, refreshToken, isNewUser)`, `POST /auth/refresh` (rotating; a rejected token is 401), `POST /auth/logout`.
      Status codes match `toSignInError()`: 400 invalid phone, 401 wrong code, 410 expired, 429 too many attempts /
      resend too soon.
- [x] Code expiry (10 min), resend delay (30 s), attempt limit (5), per-IP rate limit in the gateway.
- [ ] Sending the code by SMS (only a log sender exists; the code appears in the auth service's log).
- [x] JWT validation in the gateway and in every service (RS256, JWKS from the auth service).
- [x] Websocket handshake: the gateway and the realtime service check the bearer on `/ws`; an expired token closes the
      connection with code 4001 (the client should refresh before reconnecting).
- [ ] Creating the user record on first verify (user service, from `auth.account-created`), so `GET /me` works right
      after sign-in (backend phase 2).
- [ ] Client config: the HTTP base URL must point at the gateway (none set in `base/base-network` yet).
- [ ] *(later)* `session.revoked` websocket event; `POST /me/devices` push token registration; account deletion.

## 2. Token plumbing (client, existing modules)

- [x] `KtorAuthConfigurer.loadTokens`: read `AuthInfo` from `UserSessionPreferences` (`cacheTokens = false`, so no
      cache to clear on a session change — `AuthCacheClearer` is not needed).
- [x] `KtorAuthConfigurer.refreshTokens`: `POST /auth/refresh` with `markAsRefreshTokenRequest()`, store the new pair;
      401/403 → `setAuthInfo(null)`; other failures keep the session.
- [x] A rejected refresh clears the session; `SessionEndedObserver` then wipes the database.
- [ ] Show a "you were signed out" message after a forced sign-out.
- [ ] Remove `AuthCacheClearer` (unused, no effect with `cacheTokens = false`) or keep it for a future cached setup.
- [ ] Websocket: after a refresh, make sure the next (re)connect uses the new token.
- [ ] Encrypted token storage (Android Keystore / iOS Keychain / desktop), instead of plain Preferences DataStore.

## 3. Auth feature modules

- [x] `auth-domain-api`, `auth-domain-impl`, `auth-data`, `auth-presentation-api`, `auth-presentation-impl`, `auth-di`;
      registered, included from `RootDiModule`, diagrams updated.
- [x] Use cases: `ObserveAuthState`, `RequestSignInCode`, `VerifySignInCode` (wipes, then stores the session),
      `SignOut`, `CompleteProfileSetup`.
- [x] Sign-in screen (phone step, code step with resend countdown and errors), previews + screen previews.
- [ ] System back on the code step should return to the phone step (only the top-bar arrow does; the project has no
      back-handler dependency yet).
- [ ] Country picker instead of typing the country code.

## 4. Connections to other features

- [x] **App shell** (`shared/App.kt`): signed out → `IAuthScreen`; new user → `IProfileSetupScreen`; otherwise the tabs,
      keyed by the user id (fresh back stack per user).
- [x] **Sign-out wipe:** logout (best-effort) → `setAuthInfo(null)` → `Database.clearAll()` (`clearAllTables`).
- [ ] Also delete downloaded/recorded files (`core/core-download`, `core/core-files`) and any other per-user storage on sign-out.
- [x] **Users:** reads the signed-in id from `core/core-session` and syncs the `OWNER` row; auth does not call users.
- [x] **Profile:** Settings "Sign out" → `SignOutUseCase` (with confirmation); setup "Next" → `CompleteProfileSetupUseCase`.
- [ ] Room schema stays version 1 without migrations; existing dev installs need their app data cleared after this
      change (new `PrivacySettingsEntity`, `UserEntity.about`).
- [ ] **Chats / Status:** nothing to change beyond the wipe; verify their syncs restart cleanly after signing in as a
      different user.

## 5. Tests

- [x] `KtorAuthConfigurerTest` with a Ktor `MockEngine`: token sent, none when signed out, session change, 401 → refresh →
      retry, refresh rejected → signed out, 5xx/offline → kept, signed out during refresh → not stored.
- [x] Use cases and repository: verify order, sign-out order, session-ended wipe, error mapping.
- [x] `SignInViewModelTest`, `SignInUiTest`, `ScreenPreviewsRenderTest`.
- [ ] App-shell gate test (`shared`). (The Koin graph is checked at compile time on native: `kotlin build -m root-di -p iosSimulatorArm64`.)
