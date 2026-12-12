# Feature: Profile — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-profile.md` (open work) in step with it. Siblings: [feature-auth.md](feature-auth.md), [feature-users.md](feature-users.md),
> [feature-conversation.md](feature-conversation.md), [feature-status.md](feature-status.md).

State: **built (client).** The Settings tab, the profile editor (name, about, photo), privacy settings and the new
user's profile setup are implemented, previewed and tested on JVM. The backend routes (`PATCH /me/profile`,
`GET /me/privacy`, `PUT /me/privacy` with all three audiences) are built in the new backend's user service. Blocked users and other account
settings are *later*.

## 1. Responsibilities

The profile feature lets the signed-in user **edit their own profile and settings**. It owns the editing, not the
data every other feature reads: the signed-in user's record is the users feature's `OWNER` row.

| Owns | Does not own |
|---|---|
| Editing your own name, photo (upload) and about text, and their screens | The `OWNER` row and "who am I?" reads → **users** ([feature-users.md](feature-users.md)) |
| Privacy settings: last seen, profile photo, about → Everyone / My contacts / Nobody | Applying privacy rules to others (server); presence → **users** |
| The Settings tab (profile summary, privacy, sign out) | Sign-in, session, the sign-out itself → **auth** ([feature-auth.md](feature-auth.md)) |
| The profile-setup screen the app shell shows new users after sign-up | |
| *(later)* blocked users, notifications, read receipts, delete account | Chats, status content |

Rules:
- **Profile never writes `UserEntity`.** It reads the owner through `ObserveOwnerUserUseCase` (users) and, after the
  server accepted an edit, hands the confirmed `OwnerProfile` to users' `UpdateOwnerUserUseCase`.
- **Settings are profile's own data:** privacy settings are a single-row Room table in `profile-db`, wiped with the rest
  of the database on sign-out.
- **Server first for edits** (decided): nothing local changes until the server accepted the change; a failure leaves
  the stored data as it was and shows a message. No optimistic updates.
- Dependencies: profile → `users-domain-api` (exported by `profile-domain-api`), `auth-domain-api` (presentation only:
  `SignOutUseCase`, `CompleteProfileSetupUseCase`), core. Users and auth do not depend on profile; the app shell shows
  the setup screen.

## 2. Module map

Under `howzapp-frontend/features/profile/`.

| Layer | Module | Role |
|---|---|---|
| DB | `profile-db` | `PrivacySettingsEntity` (single row, audiences by name), `PrivacySettingsDao` (registered in `root-database`) |
| Domain API | `profile-domain-api` | `PrivacySettings`/`PrivacyAudience`, `ProfileError`/`ProfileException`/`SaveResult`, `ProfileRepository`, use case interfaces |
| Domain impl | `profile-domain-impl` | `Default*` use cases, `toSaveResult`, `ProfileDomainModule` |
| Data | `profile-data` | `ProfileApi`, `AvatarUploader` (`FileUploadClient`), mappers, `ProfileRepositoryImpl`, `ProfileDataModule` |
| Presentation API | `profile-presentation-api` | `ProfileRoute` (`SettingsRoute`, `EditProfileRoute`, `PrivacyRoute`), `ISettingsScreen`, `IEditProfileScreen`, `IPrivacySettingsScreen`, `IProfileSetupScreen` |
| Presentation impl | `profile-presentation-impl` | screens, ViewModels, components, `profileNavigationModule` |
| DI | `profile-di` | `profileFeatureConfiguration`, included by `RootDiModule` |

## 3. Layers

### 3.1 UI (presentation)

Area packages in `profile-presentation-impl`:

| Package | Contents |
|---|---|
| `settings` | `SettingsViewModel`, `SettingsUiState`, `SettingsScreen`, `ISettingsScreenImpl`, `SettingsScreenContent` |
| `settings.components` | `SettingsProfileHeader` (avatar, name or number, about), `SignOutDialog` |
| `editprofile` | `EditProfileViewModel`, `EditProfileUiState`, `EditProfileScreen` (photo picker), `IEditProfileScreenImpl`, `EditProfileScreenContent` |
| `editprofile.components` | `ProfileFields` (name with "cannot be empty", about; length limits) |
| `privacy` | `PrivacyViewModel`, `PrivacyUiState`/`PrivacyPart`, `PrivacySettingsScreen`, `IPrivacySettingsScreenImpl`, `PrivacySettingsScreenContent` |
| `privacy.components` | `AudiencePickerDialog` (radio list) |
| `setup` | `ProfileSetupViewModel`, `ProfileSetupUiState`, `ProfileSetupScreen` (photo picker), `IProfileSetupScreenImpl`, `ProfileSetupScreenContent` |
| `common` | `AvatarEditor` (photo + camera badge, "Remove photo", upload spinner), `ProfileError.toMessage()`, `PrivacyAudience.label`, `ProfileFieldLimits` (name 25, about 139), `ProfileTestTags` |
| `preview` | `ProfilePreview` sample data |
| `screenpreviews` | `SettingsScreenPreview`, `EditProfileScreenPreview`, `PrivacySettingsScreenPreview`, `ProfileSetupScreenPreview` |
| `di` | `ProfilePresentationModule`, `profileNavigationModule` (navigates with `LocalAppNavigator.current`) |

Behaviour:
- **Settings** (4th bottom tab, `ProfileRoute.SettingsRoute`, top-level destination): header → `EditProfileRoute`,
  "Privacy" → `PrivacyRoute`, "Sign out" → confirmation dialog → `SignOutUseCase` (once; the app shell then shows sign-in).
- **Profile editor:** `name`/`about` are `TextFieldState`s in the `SavedStateHandle`, filled from the stored owner once
  (a `prefilled` flag keeps typed text after process death). "Save" is enabled when something changed and the name is not
  blank; it sends only the changed fields and closes on success (`closeEvents`). A picked photo
  (`rememberFilePickerLauncher(FilePickerType.Image)`) is uploaded and saved at once; "Remove photo" removes it.
- **Privacy:** refreshes from the server on open; tapping a row opens the picker; choosing saves at once (same value →
  nothing sent); a refused change keeps the stored value and shows the error.
- **Setup:** name (`TextFieldState`, saved) required, photo optional; "Next" saves the name, then
  `CompleteProfileSetupUseCase()`; the app shell moves on to the tabs.
- Shared UI from `core/core-presentation`: `AppTopBar`, `AppTextField`, `AppButton`, `AppAvatar`, `AppListRow`.

### 3.2 Domain

Models: `PrivacySettings(lastSeen, profilePhoto, about: PrivacyAudience)` (`DEFAULT` = everyone), `PrivacyAudience`
(`EVERYONE`, `CONTACTS`, `NOBODY`), `ProfileError` (`NoConnection`, `Rejected`, `UploadFailed`, `Unknown`),
`ProfileException(error)` (the repository's failure type), `SaveResult` (`Saved` / `Failed(error)`).

| Use case | Behaviour |
|---|---|
| `ObserveOwnProfileUseCase` | the owner `User` from users (`ObserveOwnerUserUseCase`) |
| `UpdateProfileUseCase(displayName?, about?)` | null = unchanged; trimmed; blank name → `Rejected` without a call; nothing to change → `Saved`; server, then `UpdateOwnerUserUseCase` |
| `UpdateAvatarUseCase(fileIdentifier)` / `RemoveAvatarUseCase` | upload + server (or remove), then `UpdateOwnerUserUseCase` |
| `ObservePrivacySettingsUseCase` / `RefreshPrivacySettingsUseCase` | stored settings / load from the server (failures ignored) |
| `UpdatePrivacySettingsUseCase(settings)` | server, stored once accepted |

### 3.3 Data

- `ProfileApi` (`RemoteProfileApi`, authenticated `SafeNetworkRequest`, `maxRetries = 2` — PATCH/PUT are idempotent);
  routes in `remote/ProfileApiRoutes.kt`. `NetworkRequestMethod` gained `PATCH` for it.
- `AvatarUploader` (`FileUploadAvatarUploader`): `FileUploadClient` with `/signing-url` (size in the query) → S3 PUT →
  `/commit`, as status media; returns the public url.
- `ProfileRepositoryImpl`: profile edits are one `PATCH /me/profile` returning the confirmed `UserDto` → `OwnerProfile`;
  a failed upload is `UploadFailed` and sends no PATCH; privacy `GET`/`PUT` results are upserted into
  `PrivacySettingsDao`; `observePrivacySettings` maps a missing row to `DEFAULT`.
- `Throwable.toProfileException()`: 4xx → `Rejected`, other HTTP → `Unknown`, `IOException` → `NoConnection`.

## 4. API design

DTOs in `howzapp-common`. Backend: the user service in `howzapp-new-backend/user` (`knowledge-base/backend.md`).

| Route | Request → Response | Status |
|---|---|---|
| `PATCH /me/profile` | `UpdateProfileRequest(displayName?, about?, avatarUrl?, removeAvatar)` → `UserDto` | done (client + backend) |
| `GET /me/privacy` | → `PrivacySettingsDto(lastSeen, profilePhoto, about: PrivacyAudienceDto)` | done (client + backend) |
| `PUT /me/privacy` | `UpdatePrivacyRequest(settings: PrivacySettingsDto)` → `PrivacySettingsDto` | done (client + backend) |
| `GET /signing-url`, `POST /commit` | avatar upload (shared with chat/status media) | media service (`SigningUrlResponse` / `CommitUploadRequest` in `howzapp-common`) |
| *later* `POST /me/blocked`, `DELETE /me/blocked/{id}`, `GET /me/blocked` | | missing |

WebSocket: a profile change reaches others as users' `user.updated`; a privacy change re-sends `user.updated` and
`presence.changed` to the user's audience, each as they may now see it.

## 5. External dependencies overview

| Dependency | Used for |
|---|---|
| Users feature (`users-domain-api`) | owner reads, `UpdateOwnerUserUseCase` |
| Auth feature (`auth-domain-api`) | `SignOutUseCase`, `CompleteProfileSetupUseCase` |
| `core/core-network-http`, `core/core-network-fileupload`, `core/core-files` | API, avatar upload |
| `core/core-ui-filepicker` | picking the photo |
| `core/core-presentation` | shared components, `AppPreview`, `ScreenPreview` |
| Room3 + KSP (`profile-db`) | privacy settings |
| Compose Multiplatform + Material3, Navigation3 (Koin), Lifecycle ViewModel, Koin | as in the other features |
| Mokkery, coroutines-test, compose-uitest | tests |

## 6. Tests

- `profile-domain-impl` `ProfileUseCasesTest`: trim + users update, blank name, nothing to change, failure leaves the
  owner unchanged, unknown errors, avatar changes, privacy save/failure, refresh ignores failures.
- `profile-data` `ProfileRepositoryImplTest`: PATCH bodies, upload then patch, failed upload, error mapping, privacy
  default/refresh, privacy stored only when accepted.
- `profile-presentation-impl`: `SettingsViewModelTest`, `EditProfileViewModelTest` (prefill, only changed fields,
  blank name, failure, photo, process death), `PrivacyViewModelTest`, `ProfileSetupViewModelTest`, `SettingsUiTest`,
  `screenpreviews/ScreenPreviewsRenderTest`; fakes in `ProfilePresentationTestSupport`.

## 7. Previews

Component previews for every component (`AvatarEditor`, `SettingsProfileHeader`, `SignOutDialog`, `ProfileFields`,
`AudiencePickerDialog`, each `...ScreenContent`); screen previews for the four screens (settings 7, editor 9, privacy 5,
setup 6 states, light and dark). Sample data in `preview/ProfilePreview`.

## 8. Open work

See `todos/todo-profile.md`: the backend routes, image cropping/compression before upload, taking a photo with the camera,
blocked users, other account settings, delete account.
