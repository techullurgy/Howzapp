# Profile feature — remaining work

State: **client built** — Settings tab, profile editor, privacy settings, new-user profile setup; modules registered,
`profileFeatureConfiguration` included from `RootDiModule`, tested on JVM. Server side: the new backend's user service
(phase 2), except avatar upload (media, phase 5). Design and details:
`knowledge-base/frontend/feature-profile.md`.

## 1. Backend contract

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common`; backend is `howzapp-new-backend/user` (`knowledge-base/backend.md` "User service").

- [x] `PATCH /me/profile` `UpdateProfileRequest(displayName?, about?, avatarUrl?, removeAvatar)` → `UserDto`; pushes
      `user.updated` to the user's audience (name 1..25, about ≤ 139, avatar an http(s) url).
- [x] `GET /me/privacy` → `PrivacySettingsDto(lastSeen, profilePhoto, about)`.
- [x] `PUT /me/privacy` `UpdatePrivacyRequest(settings)` → `PrivacySettingsDto`, `EVERYONE`/`CONTACTS`/`NOBODY` for all
      three parts, applied to every response and push.
- [x] Avatar upload: `/signing-url` + `/commit` accept profile photos (media service, phase 5); the user service
      doesn't yet check that the avatar url is a committed upload of the user (`todo-backend.md` §7).
- [ ] *(later)* Blocked users: `POST /me/blocked`, `DELETE /me/blocked/{id}`, `GET /me/blocked`.

## 2. Client

- [x] Modules, DI, routes (Settings is the 4th bottom tab), diagrams.
- [x] Settings storage: Room (`profile-db`, single row), wiped with the database on sign-out.
- [x] Edits are server-confirmed (no optimistic updates), then stored through users' `UpdateOwnerUserUseCase`.
- [x] Screens with component and screen previews; `ScreenPreviewsRenderTest`.
- [ ] Crop/compress the picked photo before uploading it; take a photo with the camera (`core/core-ui-camera`).
- [ ] Warn before signing out when the chat or status outbox has unsent items.
- [ ] Refresh privacy settings on connect as well (today only when the privacy screen opens).
- [ ] *(later)* Blocked users list; notification and read-receipt settings; delete account (→ auth).

## 3. Tests still missing

- [ ] UI tests for the editor, privacy picker and setup screen (beyond the screen-preview render test).
- [ ] `PrivacySettingsDao` on a real Room DB.
