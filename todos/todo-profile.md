# Profile feature — remaining work

State: **client built** — Settings tab, profile editor, privacy settings, new-user profile setup; modules registered,
`profileFeatureConfiguration` included from `RootDiModule`, tested on JVM. The server side is missing. Design and details:
`knowledge-base/frontend/feature-profile.md`.

## 1. Backend contract

All backend work across features is collected by service in `todo-backend.md`; keep both in step.

DTOs are in `howzapp-common`; backend is `howzapp-backend/user-service`.

- [ ] `PATCH /me/profile` `UpdateProfileRequest(displayName?, about?, avatarUrl?, removeAvatar)` → `UserDto`; push
      `user.updated` to contacts.
- [ ] `GET /me/privacy` → `PrivacySettingsDto(lastSeen, profilePhoto, about)`.
- [ ] `PUT /me/privacy` `UpdatePrivacyRequest(settings)` → `PrivacySettingsDto`. The backend route
      (`UserPrivacySettingsController`) covers last seen only with `ALL`/`FRIENDS`/`NOBODY`; extend it to the
      `EVERYONE`/`CONTACTS`/`NOBODY` audiences for all three parts.
- [ ] Avatar upload: `/signing-url` + `/commit` accept profile photos.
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
