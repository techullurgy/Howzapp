# Module dependency trees (Kotlin Toolchain)

One tree per active module of [`project.yaml`](../project.yaml): the module is the root at the top, and below it is
everything it depends on, directly or through other modules (its whole subtree), with every dependency between them.
A module that is reached along several paths is drawn once, with several arrows into it.

- **Colours** are the same as in [`module-graph.md`](module-graph.md): each module has its own colour, and every arrow
  has the colour of the module it points to. The root has a thicker border.
- `A --> B`: A depends on B (a relative-path entry in A's `module.yaml` `dependencies:`); `A ==> B` (thick): with
  `exported`, so B is also visible to everything that depends on A.
- Each node shows the module and its parent folder. Library dependencies and the commented-out `howzapp-backend/*`
  modules are not shown. Update this file when modules or their dependencies change.

## Modules

| Folder | Modules (subtree size) |
|---|---|
| app | [androidApp](#tree-app-androidapp) (60), [desktopApp](#tree-app-desktopapp) (60), [iosApp](#tree-app-iosapp) (60) |
| shared | [shared](#tree-shared) (59) |
| root | [root-database](#tree-root-root-database) (5), [root-di](#tree-root-root-di) (57), [root-navigation](#tree-root-root-navigation) (1) |
| feature/auth | [auth-data](#tree-feature-auth-auth-data) (6), [auth-di](#tree-feature-auth-auth-di) (11), [auth-domain-api](#tree-feature-auth-domain-auth-domain-api) (0), [auth-domain-impl](#tree-feature-auth-domain-auth-domain-impl) (1), [auth-presentation-api](#tree-feature-auth-presentation-auth-presentation-api) (0), [auth-presentation-impl](#tree-feature-auth-presentation-auth-presentation-impl) (3) |
| feature/chats | [chats-db](#tree-feature-chats-chats-db) (1), [chats-di](#tree-feature-chats-chats-di) (23), [data](#tree-feature-chats-data) (11), [chats-domain-api](#tree-feature-chats-domain-chats-domain-api) (2), [chats-domain-impl](#tree-feature-chats-domain-chats-domain-impl) (5), [chats-presentation-api](#tree-feature-chats-presentation-chats-presentation-api) (1), [chats-presentation-impl](#tree-feature-chats-presentation-chats-presentation-impl) (11) |
| feature/profile | [profile-domain-api](#tree-feature-profile-domain-profile-domain-api) (2), [profile-domain-impl](#tree-feature-profile-domain-profile-domain-impl) (3), [profile-presentation-api](#tree-feature-profile-presentation-profile-presentation-api) (1), [profile-presentation-impl](#tree-feature-profile-presentation-profile-presentation-impl) (9), [profile-data](#tree-feature-profile-profile-data) (8), [profile-db](#tree-feature-profile-profile-db) (0), [profile-di](#tree-feature-profile-profile-di) (16) |
| feature/status | [status-domain-api](#tree-feature-status-domain-status-domain-api) (2), [status-domain-impl](#tree-feature-status-domain-status-domain-impl) (4), [status-presentation-api](#tree-feature-status-presentation-status-presentation-api) (1), [status-presentation-impl](#tree-feature-status-presentation-status-presentation-impl) (13), [status-data](#tree-feature-status-status-data) (10), [status-db](#tree-feature-status-status-db) (0), [status-di](#tree-feature-status-status-di) (23) |
| feature/users | [users-domain-api](#tree-feature-users-domain-users-domain-api) (1), [users-domain-impl](#tree-feature-users-domain-users-domain-impl) (2), [users-data](#tree-feature-users-users-data) (8), [users-db](#tree-feature-users-users-db) (0), [users-di](#tree-feature-users-users-di) (10) |
| infra/sync | [sync-api](#tree-infra-sync-sync-api) (1), [sync-impl](#tree-infra-sync-sync-impl) (7) |
| base | [base-session](#tree-base-base-session) (1), [network](#tree-base-network) (8) |
| core | [core-database](#tree-core-core-database) (0), [core-navigation](#tree-core-core-navigation) (0), [domain](#tree-core-domain) (0), [download](#tree-core-download) (0), [files](#tree-core-files) (0), [presentation](#tree-core-presentation) (0), [qualifiers](#tree-core-qualifiers) (0), [session](#tree-core-session) (0), [utils](#tree-core-utils) (0) |
| core/network | [fileupload](#tree-core-network-fileupload) (2), [http](#tree-core-network-http) (0), [system](#tree-core-network-system) (0), [websockets](#tree-core-network-websockets) (1) |
| core/ui | [camera](#tree-core-ui-camera) (0), [filepicker](#tree-core-ui-filepicker) (1), [media](#tree-core-ui-media) (0), [permissions](#tree-core-ui-permissions) (1), [videoeditor](#tree-core-ui-videoeditor) (0), [voicerecorder](#tree-core-ui-voicerecorder) (0) |
| howzapp-common | [howzapp-common](#tree-howzapp-common) (0) |

<a id="tree-app-androidapp"></a>

## app/androidApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_androidApp["androidApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_base_network["network<br/><small>base</small>"]
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_app_androidApp --> M_shared
    M_shared --> M_feature_auth_domain_auth_domain_api
    M_shared --> M_feature_auth_presentation_auth_presentation_api
    M_shared --> M_feature_chats_presentation_chats_presentation_api
    M_shared --> M_feature_profile_presentation_profile_presentation_api
    M_shared --> M_feature_status_presentation_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_base_network
    M_root_root_di --> M_feature_auth_auth_di
    M_root_root_di --> M_feature_auth_domain_auth_domain_api
    M_root_root_di --> M_feature_chats_chats_di
    M_root_root_di --> M_feature_chats_domain_chats_domain_api
    M_root_root_di --> M_feature_profile_profile_di
    M_root_root_di --> M_feature_status_domain_status_domain_api
    M_root_root_di --> M_feature_status_status_di
    M_root_root_di --> M_feature_users_domain_users_domain_api
    M_root_root_di --> M_feature_users_users_di
    M_root_root_di --> M_infra_sync_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_base_base_session ==> M_core_session
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    style M_app_androidApp fill:#fad1d1,stroke:#a11717,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#301cc4,stroke-width:1.5px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#a11667,stroke-width:1.5px
    linkStyle 14 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 15 stroke:#a11745,stroke-width:1.5px
    linkStyle 16 stroke:#95a117,stroke-width:1.5px
    linkStyle 17 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 18 stroke:#1723a1,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#c41c32,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#a15017,stroke-width:1.5px
    linkStyle 23 stroke:#17a18a,stroke-width:1.5px
    linkStyle 24 stroke:#177fa1,stroke-width:1.5px
    linkStyle 25 stroke:#5ca117,stroke-width:3px
    linkStyle 26 stroke:#17a194,stroke-width:1.5px
    linkStyle 27 stroke:#c4841c,stroke-width:1.5px
    linkStyle 28 stroke:#4417a1,stroke-width:1.5px
    linkStyle 29 stroke:#1cc422,stroke-width:1.5px
    linkStyle 30 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 31 stroke:#5ca117,stroke-width:1.5px
    linkStyle 32 stroke:#1718a1,stroke-width:1.5px
    linkStyle 33 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 34 stroke:#a18a16,stroke-width:1.5px
    linkStyle 35 stroke:#16a139,stroke-width:1.5px
    linkStyle 36 stroke:#7217a1,stroke-width:1.5px
    linkStyle 37 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 38 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 39 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 40 stroke:#c4bd1c,stroke-width:3px
    linkStyle 41 stroke:#c41c32,stroke-width:3px
    linkStyle 42 stroke:#1645a1,stroke-width:1.5px
    linkStyle 43 stroke:#a11695,stroke-width:1.5px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#c4bd1c,stroke-width:3px
    linkStyle 46 stroke:#c41c32,stroke-width:3px
    linkStyle 47 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 48 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 49 stroke:#a17e17,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#1751a1,stroke-width:1.5px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#4417a1,stroke-width:1.5px
    linkStyle 54 stroke:#1cc422,stroke-width:1.5px
    linkStyle 55 stroke:#5ca117,stroke-width:1.5px
    linkStyle 56 stroke:#1718a1,stroke-width:1.5px
    linkStyle 57 stroke:#1cc493,stroke-width:3px
    linkStyle 58 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 59 stroke:#23c41c,stroke-width:1.5px
    linkStyle 60 stroke:#a15c16,stroke-width:1.5px
    linkStyle 61 stroke:#691cc4,stroke-width:1.5px
    linkStyle 62 stroke:#a017a1,stroke-width:1.5px
    linkStyle 63 stroke:#1cc45a,stroke-width:3px
    linkStyle 64 stroke:#c4841c,stroke-width:3px
    linkStyle 65 stroke:#c4841c,stroke-width:3px
    linkStyle 66 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 67 stroke:#c4841c,stroke-width:1.5px
    linkStyle 68 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 69 stroke:#5ca117,stroke-width:1.5px
    linkStyle 70 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 71 stroke:#1718a1,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#a12217,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#771bc4,stroke-width:1.5px
    linkStyle 76 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 77 stroke:#17a194,stroke-width:1.5px
    linkStyle 78 stroke:#c4841c,stroke-width:1.5px
    linkStyle 79 stroke:#23c41c,stroke-width:1.5px
    linkStyle 80 stroke:#95a117,stroke-width:3px
    linkStyle 81 stroke:#1718a1,stroke-width:1.5px
    linkStyle 82 stroke:#1cc493,stroke-width:1.5px
    linkStyle 83 stroke:#7217a1,stroke-width:1.5px
    linkStyle 84 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 85 stroke:#95a117,stroke-width:1.5px
    linkStyle 86 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 87 stroke:#a12217,stroke-width:1.5px
    linkStyle 88 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 89 stroke:#8aa117,stroke-width:1.5px
    linkStyle 90 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 91 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 92 stroke:#95a117,stroke-width:1.5px
    linkStyle 93 stroke:#17a15c,stroke-width:1.5px
    linkStyle 94 stroke:#c41b23,stroke-width:1.5px
    linkStyle 95 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 96 stroke:#a12217,stroke-width:1.5px
    linkStyle 97 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 98 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 99 stroke:#c41b23,stroke-width:1.5px
    linkStyle 100 stroke:#85c41b,stroke-width:1.5px
    linkStyle 101 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 102 stroke:#17a194,stroke-width:1.5px
    linkStyle 103 stroke:#c4841c,stroke-width:1.5px
    linkStyle 104 stroke:#c41b23,stroke-width:1.5px
    linkStyle 105 stroke:#a15c16,stroke-width:1.5px
    linkStyle 106 stroke:#1718a1,stroke-width:1.5px
    linkStyle 107 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 108 stroke:#1723a1,stroke-width:1.5px
    linkStyle 109 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 110 stroke:#a12217,stroke-width:1.5px
    linkStyle 111 stroke:#a1173a,stroke-width:1.5px
    linkStyle 112 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 113 stroke:#8aa117,stroke-width:1.5px
    linkStyle 114 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 115 stroke:#17a166,stroke-width:1.5px
    linkStyle 116 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#a11773,stroke-width:1.5px
    linkStyle 119 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 120 stroke:#17a194,stroke-width:1.5px
    linkStyle 121 stroke:#c4841c,stroke-width:1.5px
    linkStyle 122 stroke:#1723a1,stroke-width:3px
    linkStyle 123 stroke:#691cc4,stroke-width:1.5px
    linkStyle 124 stroke:#1718a1,stroke-width:1.5px
    linkStyle 125 stroke:#1cc493,stroke-width:1.5px
    linkStyle 126 stroke:#c41c32,stroke-width:1.5px
    linkStyle 127 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 128 stroke:#c4841c,stroke-width:1.5px
    linkStyle 129 stroke:#5ca117,stroke-width:1.5px
    linkStyle 130 stroke:#c41c32,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#1718a1,stroke-width:1.5px
    linkStyle 133 stroke:#1cc493,stroke-width:1.5px
    linkStyle 134 stroke:#c4bd1c,stroke-width:3px
    linkStyle 135 stroke:#a017a1,stroke-width:1.5px
    linkStyle 136 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 137 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 138 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-app-desktopapp"></a>

## app/desktopApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_desktopApp["desktopApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_base_network["network<br/><small>base</small>"]
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_app_desktopApp --> M_shared
    M_shared --> M_feature_auth_domain_auth_domain_api
    M_shared --> M_feature_auth_presentation_auth_presentation_api
    M_shared --> M_feature_chats_presentation_chats_presentation_api
    M_shared --> M_feature_profile_presentation_profile_presentation_api
    M_shared --> M_feature_status_presentation_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_base_network
    M_root_root_di --> M_feature_auth_auth_di
    M_root_root_di --> M_feature_auth_domain_auth_domain_api
    M_root_root_di --> M_feature_chats_chats_di
    M_root_root_di --> M_feature_chats_domain_chats_domain_api
    M_root_root_di --> M_feature_profile_profile_di
    M_root_root_di --> M_feature_status_domain_status_domain_api
    M_root_root_di --> M_feature_status_status_di
    M_root_root_di --> M_feature_users_domain_users_domain_api
    M_root_root_di --> M_feature_users_users_di
    M_root_root_di --> M_infra_sync_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_base_base_session ==> M_core_session
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    style M_app_desktopApp fill:#d1ddfa,stroke:#1c4dc4,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#301cc4,stroke-width:1.5px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#a11667,stroke-width:1.5px
    linkStyle 14 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 15 stroke:#a11745,stroke-width:1.5px
    linkStyle 16 stroke:#95a117,stroke-width:1.5px
    linkStyle 17 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 18 stroke:#1723a1,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#c41c32,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#a15017,stroke-width:1.5px
    linkStyle 23 stroke:#17a18a,stroke-width:1.5px
    linkStyle 24 stroke:#177fa1,stroke-width:1.5px
    linkStyle 25 stroke:#5ca117,stroke-width:3px
    linkStyle 26 stroke:#17a194,stroke-width:1.5px
    linkStyle 27 stroke:#c4841c,stroke-width:1.5px
    linkStyle 28 stroke:#4417a1,stroke-width:1.5px
    linkStyle 29 stroke:#1cc422,stroke-width:1.5px
    linkStyle 30 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 31 stroke:#5ca117,stroke-width:1.5px
    linkStyle 32 stroke:#1718a1,stroke-width:1.5px
    linkStyle 33 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 34 stroke:#a18a16,stroke-width:1.5px
    linkStyle 35 stroke:#16a139,stroke-width:1.5px
    linkStyle 36 stroke:#7217a1,stroke-width:1.5px
    linkStyle 37 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 38 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 39 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 40 stroke:#c4bd1c,stroke-width:3px
    linkStyle 41 stroke:#c41c32,stroke-width:3px
    linkStyle 42 stroke:#1645a1,stroke-width:1.5px
    linkStyle 43 stroke:#a11695,stroke-width:1.5px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#c4bd1c,stroke-width:3px
    linkStyle 46 stroke:#c41c32,stroke-width:3px
    linkStyle 47 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 48 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 49 stroke:#a17e17,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#1751a1,stroke-width:1.5px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#4417a1,stroke-width:1.5px
    linkStyle 54 stroke:#1cc422,stroke-width:1.5px
    linkStyle 55 stroke:#5ca117,stroke-width:1.5px
    linkStyle 56 stroke:#1718a1,stroke-width:1.5px
    linkStyle 57 stroke:#1cc493,stroke-width:3px
    linkStyle 58 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 59 stroke:#23c41c,stroke-width:1.5px
    linkStyle 60 stroke:#a15c16,stroke-width:1.5px
    linkStyle 61 stroke:#691cc4,stroke-width:1.5px
    linkStyle 62 stroke:#a017a1,stroke-width:1.5px
    linkStyle 63 stroke:#1cc45a,stroke-width:3px
    linkStyle 64 stroke:#c4841c,stroke-width:3px
    linkStyle 65 stroke:#c4841c,stroke-width:3px
    linkStyle 66 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 67 stroke:#c4841c,stroke-width:1.5px
    linkStyle 68 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 69 stroke:#5ca117,stroke-width:1.5px
    linkStyle 70 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 71 stroke:#1718a1,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#a12217,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#771bc4,stroke-width:1.5px
    linkStyle 76 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 77 stroke:#17a194,stroke-width:1.5px
    linkStyle 78 stroke:#c4841c,stroke-width:1.5px
    linkStyle 79 stroke:#23c41c,stroke-width:1.5px
    linkStyle 80 stroke:#95a117,stroke-width:3px
    linkStyle 81 stroke:#1718a1,stroke-width:1.5px
    linkStyle 82 stroke:#1cc493,stroke-width:1.5px
    linkStyle 83 stroke:#7217a1,stroke-width:1.5px
    linkStyle 84 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 85 stroke:#95a117,stroke-width:1.5px
    linkStyle 86 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 87 stroke:#a12217,stroke-width:1.5px
    linkStyle 88 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 89 stroke:#8aa117,stroke-width:1.5px
    linkStyle 90 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 91 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 92 stroke:#95a117,stroke-width:1.5px
    linkStyle 93 stroke:#17a15c,stroke-width:1.5px
    linkStyle 94 stroke:#c41b23,stroke-width:1.5px
    linkStyle 95 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 96 stroke:#a12217,stroke-width:1.5px
    linkStyle 97 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 98 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 99 stroke:#c41b23,stroke-width:1.5px
    linkStyle 100 stroke:#85c41b,stroke-width:1.5px
    linkStyle 101 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 102 stroke:#17a194,stroke-width:1.5px
    linkStyle 103 stroke:#c4841c,stroke-width:1.5px
    linkStyle 104 stroke:#c41b23,stroke-width:1.5px
    linkStyle 105 stroke:#a15c16,stroke-width:1.5px
    linkStyle 106 stroke:#1718a1,stroke-width:1.5px
    linkStyle 107 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 108 stroke:#1723a1,stroke-width:1.5px
    linkStyle 109 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 110 stroke:#a12217,stroke-width:1.5px
    linkStyle 111 stroke:#a1173a,stroke-width:1.5px
    linkStyle 112 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 113 stroke:#8aa117,stroke-width:1.5px
    linkStyle 114 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 115 stroke:#17a166,stroke-width:1.5px
    linkStyle 116 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#a11773,stroke-width:1.5px
    linkStyle 119 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 120 stroke:#17a194,stroke-width:1.5px
    linkStyle 121 stroke:#c4841c,stroke-width:1.5px
    linkStyle 122 stroke:#1723a1,stroke-width:3px
    linkStyle 123 stroke:#691cc4,stroke-width:1.5px
    linkStyle 124 stroke:#1718a1,stroke-width:1.5px
    linkStyle 125 stroke:#1cc493,stroke-width:1.5px
    linkStyle 126 stroke:#c41c32,stroke-width:1.5px
    linkStyle 127 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 128 stroke:#c4841c,stroke-width:1.5px
    linkStyle 129 stroke:#5ca117,stroke-width:1.5px
    linkStyle 130 stroke:#c41c32,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#1718a1,stroke-width:1.5px
    linkStyle 133 stroke:#1cc493,stroke-width:1.5px
    linkStyle 134 stroke:#c4bd1c,stroke-width:3px
    linkStyle 135 stroke:#a017a1,stroke-width:1.5px
    linkStyle 136 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 137 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 138 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-app-iosapp"></a>

## app/iosApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_iosApp["iosApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_base_network["network<br/><small>base</small>"]
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_app_iosApp --> M_shared
    M_shared --> M_feature_auth_domain_auth_domain_api
    M_shared --> M_feature_auth_presentation_auth_presentation_api
    M_shared --> M_feature_chats_presentation_chats_presentation_api
    M_shared --> M_feature_profile_presentation_profile_presentation_api
    M_shared --> M_feature_status_presentation_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_base_network
    M_root_root_di --> M_feature_auth_auth_di
    M_root_root_di --> M_feature_auth_domain_auth_domain_api
    M_root_root_di --> M_feature_chats_chats_di
    M_root_root_di --> M_feature_chats_domain_chats_domain_api
    M_root_root_di --> M_feature_profile_profile_di
    M_root_root_di --> M_feature_status_domain_status_domain_api
    M_root_root_di --> M_feature_status_status_di
    M_root_root_di --> M_feature_users_domain_users_domain_api
    M_root_root_di --> M_feature_users_users_di
    M_root_root_di --> M_infra_sync_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_base_base_session ==> M_core_session
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    style M_app_iosApp fill:#e9fad1,stroke:#67a117,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#301cc4,stroke-width:1.5px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#a11667,stroke-width:1.5px
    linkStyle 14 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 15 stroke:#a11745,stroke-width:1.5px
    linkStyle 16 stroke:#95a117,stroke-width:1.5px
    linkStyle 17 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 18 stroke:#1723a1,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#c41c32,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#a15017,stroke-width:1.5px
    linkStyle 23 stroke:#17a18a,stroke-width:1.5px
    linkStyle 24 stroke:#177fa1,stroke-width:1.5px
    linkStyle 25 stroke:#5ca117,stroke-width:3px
    linkStyle 26 stroke:#17a194,stroke-width:1.5px
    linkStyle 27 stroke:#c4841c,stroke-width:1.5px
    linkStyle 28 stroke:#4417a1,stroke-width:1.5px
    linkStyle 29 stroke:#1cc422,stroke-width:1.5px
    linkStyle 30 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 31 stroke:#5ca117,stroke-width:1.5px
    linkStyle 32 stroke:#1718a1,stroke-width:1.5px
    linkStyle 33 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 34 stroke:#a18a16,stroke-width:1.5px
    linkStyle 35 stroke:#16a139,stroke-width:1.5px
    linkStyle 36 stroke:#7217a1,stroke-width:1.5px
    linkStyle 37 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 38 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 39 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 40 stroke:#c4bd1c,stroke-width:3px
    linkStyle 41 stroke:#c41c32,stroke-width:3px
    linkStyle 42 stroke:#1645a1,stroke-width:1.5px
    linkStyle 43 stroke:#a11695,stroke-width:1.5px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#c4bd1c,stroke-width:3px
    linkStyle 46 stroke:#c41c32,stroke-width:3px
    linkStyle 47 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 48 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 49 stroke:#a17e17,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#1751a1,stroke-width:1.5px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#4417a1,stroke-width:1.5px
    linkStyle 54 stroke:#1cc422,stroke-width:1.5px
    linkStyle 55 stroke:#5ca117,stroke-width:1.5px
    linkStyle 56 stroke:#1718a1,stroke-width:1.5px
    linkStyle 57 stroke:#1cc493,stroke-width:3px
    linkStyle 58 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 59 stroke:#23c41c,stroke-width:1.5px
    linkStyle 60 stroke:#a15c16,stroke-width:1.5px
    linkStyle 61 stroke:#691cc4,stroke-width:1.5px
    linkStyle 62 stroke:#a017a1,stroke-width:1.5px
    linkStyle 63 stroke:#1cc45a,stroke-width:3px
    linkStyle 64 stroke:#c4841c,stroke-width:3px
    linkStyle 65 stroke:#c4841c,stroke-width:3px
    linkStyle 66 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 67 stroke:#c4841c,stroke-width:1.5px
    linkStyle 68 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 69 stroke:#5ca117,stroke-width:1.5px
    linkStyle 70 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 71 stroke:#1718a1,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#a12217,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#771bc4,stroke-width:1.5px
    linkStyle 76 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 77 stroke:#17a194,stroke-width:1.5px
    linkStyle 78 stroke:#c4841c,stroke-width:1.5px
    linkStyle 79 stroke:#23c41c,stroke-width:1.5px
    linkStyle 80 stroke:#95a117,stroke-width:3px
    linkStyle 81 stroke:#1718a1,stroke-width:1.5px
    linkStyle 82 stroke:#1cc493,stroke-width:1.5px
    linkStyle 83 stroke:#7217a1,stroke-width:1.5px
    linkStyle 84 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 85 stroke:#95a117,stroke-width:1.5px
    linkStyle 86 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 87 stroke:#a12217,stroke-width:1.5px
    linkStyle 88 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 89 stroke:#8aa117,stroke-width:1.5px
    linkStyle 90 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 91 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 92 stroke:#95a117,stroke-width:1.5px
    linkStyle 93 stroke:#17a15c,stroke-width:1.5px
    linkStyle 94 stroke:#c41b23,stroke-width:1.5px
    linkStyle 95 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 96 stroke:#a12217,stroke-width:1.5px
    linkStyle 97 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 98 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 99 stroke:#c41b23,stroke-width:1.5px
    linkStyle 100 stroke:#85c41b,stroke-width:1.5px
    linkStyle 101 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 102 stroke:#17a194,stroke-width:1.5px
    linkStyle 103 stroke:#c4841c,stroke-width:1.5px
    linkStyle 104 stroke:#c41b23,stroke-width:1.5px
    linkStyle 105 stroke:#a15c16,stroke-width:1.5px
    linkStyle 106 stroke:#1718a1,stroke-width:1.5px
    linkStyle 107 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 108 stroke:#1723a1,stroke-width:1.5px
    linkStyle 109 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 110 stroke:#a12217,stroke-width:1.5px
    linkStyle 111 stroke:#a1173a,stroke-width:1.5px
    linkStyle 112 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 113 stroke:#8aa117,stroke-width:1.5px
    linkStyle 114 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 115 stroke:#17a166,stroke-width:1.5px
    linkStyle 116 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#a11773,stroke-width:1.5px
    linkStyle 119 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 120 stroke:#17a194,stroke-width:1.5px
    linkStyle 121 stroke:#c4841c,stroke-width:1.5px
    linkStyle 122 stroke:#1723a1,stroke-width:3px
    linkStyle 123 stroke:#691cc4,stroke-width:1.5px
    linkStyle 124 stroke:#1718a1,stroke-width:1.5px
    linkStyle 125 stroke:#1cc493,stroke-width:1.5px
    linkStyle 126 stroke:#c41c32,stroke-width:1.5px
    linkStyle 127 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 128 stroke:#c4841c,stroke-width:1.5px
    linkStyle 129 stroke:#5ca117,stroke-width:1.5px
    linkStyle 130 stroke:#c41c32,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#1718a1,stroke-width:1.5px
    linkStyle 133 stroke:#1cc493,stroke-width:1.5px
    linkStyle 134 stroke:#c4bd1c,stroke-width:3px
    linkStyle 135 stroke:#a017a1,stroke-width:1.5px
    linkStyle 136 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 137 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 138 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-shared"></a>

## shared

Depends directly on 7 and in total on 59 modules.

```mermaid
flowchart TB
    M_shared["shared<br/><small>shared</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_base_network["network<br/><small>base</small>"]
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_shared --> M_feature_auth_domain_auth_domain_api
    M_shared --> M_feature_auth_presentation_auth_presentation_api
    M_shared --> M_feature_chats_presentation_chats_presentation_api
    M_shared --> M_feature_profile_presentation_profile_presentation_api
    M_shared --> M_feature_status_presentation_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_base_network
    M_root_root_di --> M_feature_auth_auth_di
    M_root_root_di --> M_feature_auth_domain_auth_domain_api
    M_root_root_di --> M_feature_chats_chats_di
    M_root_root_di --> M_feature_chats_domain_chats_domain_api
    M_root_root_di --> M_feature_profile_profile_di
    M_root_root_di --> M_feature_status_domain_status_domain_api
    M_root_root_di --> M_feature_status_status_di
    M_root_root_di --> M_feature_users_domain_users_domain_api
    M_root_root_di --> M_feature_users_users_di
    M_root_root_di --> M_infra_sync_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_base_base_session ==> M_core_session
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:4px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 1 stroke:#771bc4,stroke-width:1.5px
    linkStyle 2 stroke:#17a15c,stroke-width:1.5px
    linkStyle 3 stroke:#85c41b,stroke-width:1.5px
    linkStyle 4 stroke:#a11773,stroke-width:1.5px
    linkStyle 5 stroke:#c4771c,stroke-width:1.5px
    linkStyle 6 stroke:#3917a1,stroke-width:1.5px
    linkStyle 7 stroke:#177fa1,stroke-width:3px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#301cc4,stroke-width:1.5px
    linkStyle 11 stroke:#2ea117,stroke-width:1.5px
    linkStyle 12 stroke:#a11667,stroke-width:1.5px
    linkStyle 13 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 14 stroke:#a11745,stroke-width:1.5px
    linkStyle 15 stroke:#95a117,stroke-width:1.5px
    linkStyle 16 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 17 stroke:#1723a1,stroke-width:1.5px
    linkStyle 18 stroke:#17a12e,stroke-width:1.5px
    linkStyle 19 stroke:#c41c32,stroke-width:1.5px
    linkStyle 20 stroke:#22a116,stroke-width:1.5px
    linkStyle 21 stroke:#a15017,stroke-width:1.5px
    linkStyle 22 stroke:#17a18a,stroke-width:1.5px
    linkStyle 23 stroke:#177fa1,stroke-width:1.5px
    linkStyle 24 stroke:#5ca117,stroke-width:3px
    linkStyle 25 stroke:#17a194,stroke-width:1.5px
    linkStyle 26 stroke:#c4841c,stroke-width:1.5px
    linkStyle 27 stroke:#4417a1,stroke-width:1.5px
    linkStyle 28 stroke:#1cc422,stroke-width:1.5px
    linkStyle 29 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 30 stroke:#5ca117,stroke-width:1.5px
    linkStyle 31 stroke:#1718a1,stroke-width:1.5px
    linkStyle 32 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 33 stroke:#a18a16,stroke-width:1.5px
    linkStyle 34 stroke:#16a139,stroke-width:1.5px
    linkStyle 35 stroke:#7217a1,stroke-width:1.5px
    linkStyle 36 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 37 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 38 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 39 stroke:#c4bd1c,stroke-width:3px
    linkStyle 40 stroke:#c41c32,stroke-width:3px
    linkStyle 41 stroke:#1645a1,stroke-width:1.5px
    linkStyle 42 stroke:#a11695,stroke-width:1.5px
    linkStyle 43 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 44 stroke:#c4bd1c,stroke-width:3px
    linkStyle 45 stroke:#c41c32,stroke-width:3px
    linkStyle 46 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 47 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 48 stroke:#a17e17,stroke-width:1.5px
    linkStyle 49 stroke:#c4bd1c,stroke-width:3px
    linkStyle 50 stroke:#1751a1,stroke-width:1.5px
    linkStyle 51 stroke:#94c41c,stroke-width:1.5px
    linkStyle 52 stroke:#4417a1,stroke-width:1.5px
    linkStyle 53 stroke:#1cc422,stroke-width:1.5px
    linkStyle 54 stroke:#5ca117,stroke-width:1.5px
    linkStyle 55 stroke:#1718a1,stroke-width:1.5px
    linkStyle 56 stroke:#1cc493,stroke-width:3px
    linkStyle 57 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 58 stroke:#23c41c,stroke-width:1.5px
    linkStyle 59 stroke:#a15c16,stroke-width:1.5px
    linkStyle 60 stroke:#691cc4,stroke-width:1.5px
    linkStyle 61 stroke:#a017a1,stroke-width:1.5px
    linkStyle 62 stroke:#1cc45a,stroke-width:3px
    linkStyle 63 stroke:#c4841c,stroke-width:3px
    linkStyle 64 stroke:#c4841c,stroke-width:3px
    linkStyle 65 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 66 stroke:#c4841c,stroke-width:1.5px
    linkStyle 67 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 68 stroke:#5ca117,stroke-width:1.5px
    linkStyle 69 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 70 stroke:#1718a1,stroke-width:1.5px
    linkStyle 71 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 72 stroke:#a12217,stroke-width:1.5px
    linkStyle 73 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 74 stroke:#771bc4,stroke-width:1.5px
    linkStyle 75 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 76 stroke:#17a194,stroke-width:1.5px
    linkStyle 77 stroke:#c4841c,stroke-width:1.5px
    linkStyle 78 stroke:#23c41c,stroke-width:1.5px
    linkStyle 79 stroke:#95a117,stroke-width:3px
    linkStyle 80 stroke:#1718a1,stroke-width:1.5px
    linkStyle 81 stroke:#1cc493,stroke-width:1.5px
    linkStyle 82 stroke:#7217a1,stroke-width:1.5px
    linkStyle 83 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 84 stroke:#95a117,stroke-width:1.5px
    linkStyle 85 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 86 stroke:#a12217,stroke-width:1.5px
    linkStyle 87 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 88 stroke:#8aa117,stroke-width:1.5px
    linkStyle 89 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 90 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 91 stroke:#95a117,stroke-width:1.5px
    linkStyle 92 stroke:#17a15c,stroke-width:1.5px
    linkStyle 93 stroke:#c41b23,stroke-width:1.5px
    linkStyle 94 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 95 stroke:#a12217,stroke-width:1.5px
    linkStyle 96 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 97 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 98 stroke:#c41b23,stroke-width:1.5px
    linkStyle 99 stroke:#85c41b,stroke-width:1.5px
    linkStyle 100 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 101 stroke:#17a194,stroke-width:1.5px
    linkStyle 102 stroke:#c4841c,stroke-width:1.5px
    linkStyle 103 stroke:#c41b23,stroke-width:1.5px
    linkStyle 104 stroke:#a15c16,stroke-width:1.5px
    linkStyle 105 stroke:#1718a1,stroke-width:1.5px
    linkStyle 106 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 107 stroke:#1723a1,stroke-width:1.5px
    linkStyle 108 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 109 stroke:#a12217,stroke-width:1.5px
    linkStyle 110 stroke:#a1173a,stroke-width:1.5px
    linkStyle 111 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 112 stroke:#8aa117,stroke-width:1.5px
    linkStyle 113 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 114 stroke:#17a166,stroke-width:1.5px
    linkStyle 115 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 116 stroke:#1723a1,stroke-width:1.5px
    linkStyle 117 stroke:#a11773,stroke-width:1.5px
    linkStyle 118 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 119 stroke:#17a194,stroke-width:1.5px
    linkStyle 120 stroke:#c4841c,stroke-width:1.5px
    linkStyle 121 stroke:#1723a1,stroke-width:3px
    linkStyle 122 stroke:#691cc4,stroke-width:1.5px
    linkStyle 123 stroke:#1718a1,stroke-width:1.5px
    linkStyle 124 stroke:#1cc493,stroke-width:1.5px
    linkStyle 125 stroke:#c41c32,stroke-width:1.5px
    linkStyle 126 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 127 stroke:#c4841c,stroke-width:1.5px
    linkStyle 128 stroke:#5ca117,stroke-width:1.5px
    linkStyle 129 stroke:#c41c32,stroke-width:1.5px
    linkStyle 130 stroke:#a017a1,stroke-width:1.5px
    linkStyle 131 stroke:#1718a1,stroke-width:1.5px
    linkStyle 132 stroke:#1cc493,stroke-width:1.5px
    linkStyle 133 stroke:#c4bd1c,stroke-width:3px
    linkStyle 134 stroke:#a017a1,stroke-width:1.5px
    linkStyle 135 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 136 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 137 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-root-root-database"></a>

## root/root-database

Depends directly on 5 and in total on 5 modules.

```mermaid
flowchart TB
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_feature_chats_chats_db --> M_feature_users_users_db
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#23c41c,stroke-width:1.5px
    linkStyle 2 stroke:#a15c16,stroke-width:1.5px
    linkStyle 3 stroke:#691cc4,stroke-width:1.5px
    linkStyle 4 stroke:#a017a1,stroke-width:1.5px
    linkStyle 5 stroke:#a017a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-root-root-di"></a>

## root/root-di

Depends directly on 13 and in total on 57 modules.

```mermaid
flowchart TB
    M_root_root_di["root-di<br/><small>root</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_base_network["network<br/><small>base</small>"]
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_base_network
    M_root_root_di --> M_feature_auth_auth_di
    M_root_root_di --> M_feature_auth_domain_auth_domain_api
    M_root_root_di --> M_feature_chats_chats_di
    M_root_root_di --> M_feature_chats_domain_chats_domain_api
    M_root_root_di --> M_feature_profile_profile_di
    M_root_root_di --> M_feature_status_domain_status_domain_api
    M_root_root_di --> M_feature_status_status_di
    M_root_root_di --> M_feature_users_domain_users_domain_api
    M_root_root_di --> M_feature_users_users_di
    M_root_root_di --> M_infra_sync_sync_impl
    M_root_root_di --> M_root_root_database
    M_base_base_session ==> M_core_session
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_feature_chats_chats_db
    M_root_root_database --> M_feature_profile_profile_db
    M_root_root_database --> M_feature_status_status_db
    M_root_root_database --> M_feature_users_users_db
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:4px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#301cc4,stroke-width:1.5px
    linkStyle 1 stroke:#2ea117,stroke-width:1.5px
    linkStyle 2 stroke:#a11667,stroke-width:1.5px
    linkStyle 3 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 4 stroke:#a11745,stroke-width:1.5px
    linkStyle 5 stroke:#95a117,stroke-width:1.5px
    linkStyle 6 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 7 stroke:#1723a1,stroke-width:1.5px
    linkStyle 8 stroke:#17a12e,stroke-width:1.5px
    linkStyle 9 stroke:#c41c32,stroke-width:1.5px
    linkStyle 10 stroke:#22a116,stroke-width:1.5px
    linkStyle 11 stroke:#a15017,stroke-width:1.5px
    linkStyle 12 stroke:#17a18a,stroke-width:1.5px
    linkStyle 13 stroke:#5ca117,stroke-width:3px
    linkStyle 14 stroke:#17a194,stroke-width:1.5px
    linkStyle 15 stroke:#c4841c,stroke-width:1.5px
    linkStyle 16 stroke:#4417a1,stroke-width:1.5px
    linkStyle 17 stroke:#1cc422,stroke-width:1.5px
    linkStyle 18 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 19 stroke:#5ca117,stroke-width:1.5px
    linkStyle 20 stroke:#1718a1,stroke-width:1.5px
    linkStyle 21 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 22 stroke:#a18a16,stroke-width:1.5px
    linkStyle 23 stroke:#16a139,stroke-width:1.5px
    linkStyle 24 stroke:#7217a1,stroke-width:1.5px
    linkStyle 25 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 26 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 27 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 28 stroke:#c4bd1c,stroke-width:3px
    linkStyle 29 stroke:#c41c32,stroke-width:3px
    linkStyle 30 stroke:#1645a1,stroke-width:1.5px
    linkStyle 31 stroke:#a11695,stroke-width:1.5px
    linkStyle 32 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 33 stroke:#c4bd1c,stroke-width:3px
    linkStyle 34 stroke:#c41c32,stroke-width:3px
    linkStyle 35 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 36 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 37 stroke:#a17e17,stroke-width:1.5px
    linkStyle 38 stroke:#c4bd1c,stroke-width:3px
    linkStyle 39 stroke:#1751a1,stroke-width:1.5px
    linkStyle 40 stroke:#94c41c,stroke-width:1.5px
    linkStyle 41 stroke:#4417a1,stroke-width:1.5px
    linkStyle 42 stroke:#1cc422,stroke-width:1.5px
    linkStyle 43 stroke:#5ca117,stroke-width:1.5px
    linkStyle 44 stroke:#1718a1,stroke-width:1.5px
    linkStyle 45 stroke:#1cc493,stroke-width:3px
    linkStyle 46 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 47 stroke:#23c41c,stroke-width:1.5px
    linkStyle 48 stroke:#a15c16,stroke-width:1.5px
    linkStyle 49 stroke:#691cc4,stroke-width:1.5px
    linkStyle 50 stroke:#a017a1,stroke-width:1.5px
    linkStyle 51 stroke:#1cc45a,stroke-width:3px
    linkStyle 52 stroke:#c4841c,stroke-width:3px
    linkStyle 53 stroke:#c4841c,stroke-width:3px
    linkStyle 54 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 55 stroke:#c4841c,stroke-width:1.5px
    linkStyle 56 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 57 stroke:#5ca117,stroke-width:1.5px
    linkStyle 58 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 59 stroke:#1718a1,stroke-width:1.5px
    linkStyle 60 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 61 stroke:#a12217,stroke-width:1.5px
    linkStyle 62 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 63 stroke:#771bc4,stroke-width:1.5px
    linkStyle 64 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 65 stroke:#17a194,stroke-width:1.5px
    linkStyle 66 stroke:#c4841c,stroke-width:1.5px
    linkStyle 67 stroke:#23c41c,stroke-width:1.5px
    linkStyle 68 stroke:#95a117,stroke-width:3px
    linkStyle 69 stroke:#1718a1,stroke-width:1.5px
    linkStyle 70 stroke:#1cc493,stroke-width:1.5px
    linkStyle 71 stroke:#7217a1,stroke-width:1.5px
    linkStyle 72 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 73 stroke:#95a117,stroke-width:1.5px
    linkStyle 74 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 75 stroke:#a12217,stroke-width:1.5px
    linkStyle 76 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 77 stroke:#8aa117,stroke-width:1.5px
    linkStyle 78 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 79 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 80 stroke:#95a117,stroke-width:1.5px
    linkStyle 81 stroke:#17a15c,stroke-width:1.5px
    linkStyle 82 stroke:#c41b23,stroke-width:1.5px
    linkStyle 83 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 84 stroke:#a12217,stroke-width:1.5px
    linkStyle 85 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 86 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 87 stroke:#c41b23,stroke-width:1.5px
    linkStyle 88 stroke:#85c41b,stroke-width:1.5px
    linkStyle 89 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 90 stroke:#17a194,stroke-width:1.5px
    linkStyle 91 stroke:#c4841c,stroke-width:1.5px
    linkStyle 92 stroke:#c41b23,stroke-width:1.5px
    linkStyle 93 stroke:#a15c16,stroke-width:1.5px
    linkStyle 94 stroke:#1718a1,stroke-width:1.5px
    linkStyle 95 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 96 stroke:#1723a1,stroke-width:1.5px
    linkStyle 97 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 98 stroke:#a12217,stroke-width:1.5px
    linkStyle 99 stroke:#a1173a,stroke-width:1.5px
    linkStyle 100 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 101 stroke:#8aa117,stroke-width:1.5px
    linkStyle 102 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 103 stroke:#17a166,stroke-width:1.5px
    linkStyle 104 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 105 stroke:#1723a1,stroke-width:1.5px
    linkStyle 106 stroke:#a11773,stroke-width:1.5px
    linkStyle 107 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 108 stroke:#17a194,stroke-width:1.5px
    linkStyle 109 stroke:#c4841c,stroke-width:1.5px
    linkStyle 110 stroke:#1723a1,stroke-width:3px
    linkStyle 111 stroke:#691cc4,stroke-width:1.5px
    linkStyle 112 stroke:#1718a1,stroke-width:1.5px
    linkStyle 113 stroke:#1cc493,stroke-width:1.5px
    linkStyle 114 stroke:#c41c32,stroke-width:1.5px
    linkStyle 115 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 116 stroke:#c4841c,stroke-width:1.5px
    linkStyle 117 stroke:#5ca117,stroke-width:1.5px
    linkStyle 118 stroke:#c41c32,stroke-width:1.5px
    linkStyle 119 stroke:#a017a1,stroke-width:1.5px
    linkStyle 120 stroke:#1718a1,stroke-width:1.5px
    linkStyle 121 stroke:#1cc493,stroke-width:1.5px
    linkStyle 122 stroke:#c4bd1c,stroke-width:3px
    linkStyle 123 stroke:#a017a1,stroke-width:1.5px
    linkStyle 124 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 125 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 126 stroke:#177fa1,stroke-width:3px
    linkStyle 127 stroke:#c41c32,stroke-width:3px
    linkStyle 128 stroke:#177fa1,stroke-width:3px
    linkStyle 129 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-root-root-navigation"></a>

## root/root-navigation

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_root_root_navigation --> M_core_core_navigation
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-auth-auth-data"></a>

## feature/auth/auth-data

Depends directly on 6 and in total on 6 modules.

```mermaid
flowchart TB
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#c4841c,stroke-width:1.5px
    linkStyle 2 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 3 stroke:#5ca117,stroke-width:1.5px
    linkStyle 4 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-auth-auth-di"></a>

## feature/auth/auth-di

Depends directly on 3 and in total on 11 modules.

```mermaid
flowchart TB
    M_feature_auth_auth_di["auth-di<br/><small>feature/auth</small>"]
    M_feature_auth_auth_data["auth-data<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:4px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    linkStyle 0 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 1 stroke:#a18a16,stroke-width:1.5px
    linkStyle 2 stroke:#16a139,stroke-width:1.5px
    linkStyle 3 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 4 stroke:#c4841c,stroke-width:1.5px
    linkStyle 5 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 6 stroke:#5ca117,stroke-width:1.5px
    linkStyle 7 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 10 stroke:#a12217,stroke-width:1.5px
    linkStyle 11 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 12 stroke:#771bc4,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-auth-domain-auth-domain-api"></a>

## feature/auth/domain/auth-domain-api

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-feature-auth-domain-auth-domain-impl"></a>

## feature/auth/domain/auth-domain-impl

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_auth_domain_auth_domain_impl["auth-domain-impl<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:4px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1bafc4,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-auth-presentation-auth-presentation-api"></a>

## feature/auth/presentation/auth-presentation-api

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-feature-auth-presentation-auth-presentation-impl"></a>

## feature/auth/presentation/auth-presentation-impl

Depends directly on 3 and in total on 3 modules.

```mermaid
flowchart TB
    M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl<br/><small>feature/auth</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_api["auth-presentation-api<br/><small>feature/auth</small>"]
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:4px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    linkStyle 0 stroke:#a12217,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-chats-db"></a>

## feature/chats/chats-db

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_feature_chats_chats_db --> M_feature_users_users_db
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:4px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#a017a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-chats-di"></a>

## feature/chats/chats-di

Depends directly on 4 and in total on 23 modules.

```mermaid
flowchart TB
    M_feature_chats_chats_di["chats-di<br/><small>feature/chats</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_chats_chats_di --> M_core_download
    M_feature_chats_chats_di --> M_feature_chats_data
    M_feature_chats_chats_di --> M_feature_chats_domain_chats_domain_impl
    M_feature_chats_chats_di --> M_feature_chats_presentation_chats_presentation_impl
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_infra_sync_sync_api ==> M_core_domain
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:4px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7217a1,stroke-width:1.5px
    linkStyle 1 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 2 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 3 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 4 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 5 stroke:#17a194,stroke-width:1.5px
    linkStyle 6 stroke:#c4841c,stroke-width:1.5px
    linkStyle 7 stroke:#23c41c,stroke-width:1.5px
    linkStyle 8 stroke:#95a117,stroke-width:3px
    linkStyle 9 stroke:#1718a1,stroke-width:1.5px
    linkStyle 10 stroke:#1cc493,stroke-width:1.5px
    linkStyle 11 stroke:#7217a1,stroke-width:1.5px
    linkStyle 12 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 13 stroke:#95a117,stroke-width:1.5px
    linkStyle 14 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 15 stroke:#a12217,stroke-width:1.5px
    linkStyle 16 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 17 stroke:#8aa117,stroke-width:1.5px
    linkStyle 18 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 19 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 20 stroke:#95a117,stroke-width:1.5px
    linkStyle 21 stroke:#17a15c,stroke-width:1.5px
    linkStyle 22 stroke:#1cc45a,stroke-width:3px
    linkStyle 23 stroke:#c4841c,stroke-width:3px
    linkStyle 24 stroke:#a017a1,stroke-width:1.5px
    linkStyle 25 stroke:#c4bd1c,stroke-width:3px
    linkStyle 26 stroke:#c41c32,stroke-width:3px
    linkStyle 27 stroke:#c4bd1c,stroke-width:3px
    linkStyle 28 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 29 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 30 stroke:#177fa1,stroke-width:3px
    linkStyle 31 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-data"></a>

## feature/chats/data

Depends directly on 7 and in total on 11 modules.

```mermaid
flowchart TB
    M_feature_chats_data["data<br/><small>feature/chats</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_chats_chats_db["chats-db<br/><small>feature/chats</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_chats_data --> M_core_core_database
    M_feature_chats_data --> M_core_network_fileupload
    M_feature_chats_data --> M_core_network_http
    M_feature_chats_data --> M_feature_chats_chats_db
    M_feature_chats_data ==> M_feature_chats_domain_chats_domain_api
    M_feature_chats_data --> M_howzapp_common
    M_feature_chats_data --> M_infra_sync_sync_api
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_feature_chats_chats_db --> M_feature_users_users_db
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#17a194,stroke-width:1.5px
    linkStyle 2 stroke:#c4841c,stroke-width:1.5px
    linkStyle 3 stroke:#23c41c,stroke-width:1.5px
    linkStyle 4 stroke:#95a117,stroke-width:3px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc493,stroke-width:1.5px
    linkStyle 7 stroke:#1cc45a,stroke-width:3px
    linkStyle 8 stroke:#c4841c,stroke-width:3px
    linkStyle 9 stroke:#a017a1,stroke-width:1.5px
    linkStyle 10 stroke:#c4bd1c,stroke-width:3px
    linkStyle 11 stroke:#c41c32,stroke-width:3px
    linkStyle 12 stroke:#c4bd1c,stroke-width:3px
    linkStyle 13 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-domain-chats-domain-api"></a>

## feature/chats/domain/chats-domain-api

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:4px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-domain-chats-domain-impl"></a>

## feature/chats/domain/chats-domain-impl

Depends directly on 3 and in total on 5 modules.

```mermaid
flowchart TB
    M_feature_chats_domain_chats_domain_impl["chats-domain-impl<br/><small>feature/chats</small>"]
    M_core_download["download<br/><small>core</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:4px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7217a1,stroke-width:1.5px
    linkStyle 1 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 2 stroke:#95a117,stroke-width:1.5px
    linkStyle 3 stroke:#c4bd1c,stroke-width:3px
    linkStyle 4 stroke:#c41c32,stroke-width:3px
    linkStyle 5 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-presentation-chats-presentation-api"></a>

## feature/chats/presentation/chats-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-chats-presentation-chats-presentation-impl"></a>

## feature/chats/presentation/chats-presentation-impl

Depends directly on 8 and in total on 11 modules.

```mermaid
flowchart TB
    M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl<br/><small>feature/chats</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_chats_domain_chats_domain_api["chats-domain-api<br/><small>feature/chats</small>"]
    M_feature_chats_presentation_chats_presentation_api["chats-presentation-api<br/><small>feature/chats</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 1 stroke:#a12217,stroke-width:1.5px
    linkStyle 2 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 3 stroke:#8aa117,stroke-width:1.5px
    linkStyle 4 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 5 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 6 stroke:#95a117,stroke-width:1.5px
    linkStyle 7 stroke:#17a15c,stroke-width:1.5px
    linkStyle 8 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 9 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 10 stroke:#c4bd1c,stroke-width:3px
    linkStyle 11 stroke:#c41c32,stroke-width:3px
    linkStyle 12 stroke:#177fa1,stroke-width:3px
    linkStyle 13 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-domain-profile-domain-api"></a>

## feature/profile/domain/profile-domain-api

Depends directly on 1 and in total on 2 modules.

```mermaid
flowchart TB
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:4px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c32,stroke-width:3px
    linkStyle 1 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-domain-profile-domain-impl"></a>

## feature/profile/domain/profile-domain-impl

Depends directly on 1 and in total on 3 modules.

```mermaid
flowchart TB
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:4px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41b23,stroke-width:1.5px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-presentation-profile-presentation-api"></a>

## feature/profile/presentation/profile-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-presentation-profile-presentation-impl"></a>

## feature/profile/presentation/profile-presentation-impl

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_core_ui_filepicker --> M_core_files
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 1 stroke:#a12217,stroke-width:1.5px
    linkStyle 2 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 3 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 4 stroke:#c41b23,stroke-width:1.5px
    linkStyle 5 stroke:#85c41b,stroke-width:1.5px
    linkStyle 6 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 7 stroke:#c41c32,stroke-width:3px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-profile-data"></a>

## feature/profile/profile-data

Depends directly on 6 and in total on 8 modules.

```mermaid
flowchart TB
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 1 stroke:#17a194,stroke-width:1.5px
    linkStyle 2 stroke:#c4841c,stroke-width:1.5px
    linkStyle 3 stroke:#c41b23,stroke-width:1.5px
    linkStyle 4 stroke:#a15c16,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc45a,stroke-width:3px
    linkStyle 7 stroke:#c4841c,stroke-width:3px
    linkStyle 8 stroke:#c41c32,stroke-width:3px
    linkStyle 9 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-profile-profile-db"></a>

## feature/profile/profile-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-feature-profile-profile-di"></a>

## feature/profile/profile-di

Depends directly on 3 and in total on 16 modules.

```mermaid
flowchart TB
    M_feature_profile_profile_di["profile-di<br/><small>feature/profile</small>"]
    M_feature_profile_domain_profile_domain_impl["profile-domain-impl<br/><small>feature/profile</small>"]
    M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl<br/><small>feature/profile</small>"]
    M_feature_profile_profile_data["profile-data<br/><small>feature/profile</small>"]
    M_feature_profile_domain_profile_domain_api["profile-domain-api<br/><small>feature/profile</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_feature_auth_domain_auth_domain_api["auth-domain-api<br/><small>feature/auth</small>"]
    M_feature_profile_presentation_profile_presentation_api["profile-presentation-api<br/><small>feature/profile</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_profile_profile_db["profile-db<br/><small>feature/profile</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_core_files
    M_feature_profile_presentation_profile_presentation_impl --> M_core_presentation
    M_feature_profile_presentation_profile_presentation_impl --> M_core_ui_filepicker
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_impl --> M_feature_profile_presentation_profile_presentation_api
    M_feature_profile_profile_data --> M_core_files
    M_feature_profile_profile_data --> M_core_network_fileupload
    M_feature_profile_profile_data --> M_core_network_http
    M_feature_profile_profile_data --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_profile_data --> M_feature_profile_profile_db
    M_feature_profile_profile_data --> M_howzapp_common
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_core_ui_filepicker --> M_core_files
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:4px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1645a1,stroke-width:1.5px
    linkStyle 1 stroke:#a11695,stroke-width:1.5px
    linkStyle 2 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 3 stroke:#c41b23,stroke-width:1.5px
    linkStyle 4 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 5 stroke:#a12217,stroke-width:1.5px
    linkStyle 6 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 7 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 8 stroke:#c41b23,stroke-width:1.5px
    linkStyle 9 stroke:#85c41b,stroke-width:1.5px
    linkStyle 10 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 11 stroke:#17a194,stroke-width:1.5px
    linkStyle 12 stroke:#c4841c,stroke-width:1.5px
    linkStyle 13 stroke:#c41b23,stroke-width:1.5px
    linkStyle 14 stroke:#a15c16,stroke-width:1.5px
    linkStyle 15 stroke:#1718a1,stroke-width:1.5px
    linkStyle 16 stroke:#c41c32,stroke-width:3px
    linkStyle 17 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 18 stroke:#177fa1,stroke-width:3px
    linkStyle 19 stroke:#1cc45a,stroke-width:3px
    linkStyle 20 stroke:#c4841c,stroke-width:3px
    linkStyle 21 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-domain-status-domain-api"></a>

## feature/status/domain/status-domain-api

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:4px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-domain-status-domain-impl"></a>

## feature/status/domain/status-domain-impl

Depends directly on 2 and in total on 4 modules.

```mermaid
flowchart TB
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:4px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 1 stroke:#1723a1,stroke-width:1.5px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
    linkStyle 3 stroke:#c41c32,stroke-width:3px
    linkStyle 4 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-presentation-status-presentation-api"></a>

## feature/status/presentation/status-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-presentation-status-presentation-impl"></a>

## feature/status/presentation/status-presentation-impl

Depends directly on 10 and in total on 13 modules.

```mermaid
flowchart TB
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 1 stroke:#a12217,stroke-width:1.5px
    linkStyle 2 stroke:#a1173a,stroke-width:1.5px
    linkStyle 3 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 4 stroke:#8aa117,stroke-width:1.5px
    linkStyle 5 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 6 stroke:#17a166,stroke-width:1.5px
    linkStyle 7 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 8 stroke:#1723a1,stroke-width:1.5px
    linkStyle 9 stroke:#a11773,stroke-width:1.5px
    linkStyle 10 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 11 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 12 stroke:#c4bd1c,stroke-width:3px
    linkStyle 13 stroke:#c41c32,stroke-width:3px
    linkStyle 14 stroke:#177fa1,stroke-width:3px
    linkStyle 15 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-status-data"></a>

## feature/status/status-data

Depends directly on 7 and in total on 10 modules.

```mermaid
flowchart TB
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#17a194,stroke-width:1.5px
    linkStyle 2 stroke:#c4841c,stroke-width:1.5px
    linkStyle 3 stroke:#1723a1,stroke-width:3px
    linkStyle 4 stroke:#691cc4,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc493,stroke-width:1.5px
    linkStyle 7 stroke:#1cc45a,stroke-width:3px
    linkStyle 8 stroke:#c4841c,stroke-width:3px
    linkStyle 9 stroke:#c4bd1c,stroke-width:3px
    linkStyle 10 stroke:#c41c32,stroke-width:3px
    linkStyle 11 stroke:#c4bd1c,stroke-width:3px
    linkStyle 12 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-status-status-db"></a>

## feature/status/status-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-feature-status-status-di"></a>

## feature/status/status-di

Depends directly on 3 and in total on 23 modules.

```mermaid
flowchart TB
    M_feature_status_status_di["status-di<br/><small>feature/status</small>"]
    M_feature_status_domain_status_domain_impl["status-domain-impl<br/><small>feature/status</small>"]
    M_feature_status_presentation_status_presentation_impl["status-presentation-impl<br/><small>feature/status</small>"]
    M_feature_status_status_data["status-data<br/><small>feature/status</small>"]
    M_core_utils["utils<br/><small>core</small>"]
    M_feature_status_domain_status_domain_api["status-domain-api<br/><small>feature/status</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_presentation["presentation<br/><small>core</small>"]
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_ui_media["media<br/><small>core/ui</small>"]
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    M_feature_status_presentation_status_presentation_api["status-presentation-api<br/><small>feature/status</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_feature_status_status_db["status-db<br/><small>feature/status</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_core_files
    M_feature_status_presentation_status_presentation_impl --> M_core_presentation
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_camera
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_filepicker
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_media
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_permissions
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_videoeditor
    M_feature_status_presentation_status_presentation_impl --> M_core_ui_voicerecorder
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_impl --> M_feature_status_presentation_status_presentation_api
    M_feature_status_status_data --> M_core_core_database
    M_feature_status_status_data --> M_core_network_fileupload
    M_feature_status_status_data --> M_core_network_http
    M_feature_status_status_data ==> M_feature_status_domain_status_domain_api
    M_feature_status_status_data --> M_feature_status_status_db
    M_feature_status_status_data --> M_howzapp_common
    M_feature_status_status_data --> M_infra_sync_sync_api
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_infra_sync_sync_api ==> M_core_domain
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:4px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 1 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 2 stroke:#a17e17,stroke-width:1.5px
    linkStyle 3 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 4 stroke:#1723a1,stroke-width:1.5px
    linkStyle 5 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 6 stroke:#a12217,stroke-width:1.5px
    linkStyle 7 stroke:#a1173a,stroke-width:1.5px
    linkStyle 8 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 9 stroke:#8aa117,stroke-width:1.5px
    linkStyle 10 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 11 stroke:#17a166,stroke-width:1.5px
    linkStyle 12 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 13 stroke:#1723a1,stroke-width:1.5px
    linkStyle 14 stroke:#a11773,stroke-width:1.5px
    linkStyle 15 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 16 stroke:#17a194,stroke-width:1.5px
    linkStyle 17 stroke:#c4841c,stroke-width:1.5px
    linkStyle 18 stroke:#1723a1,stroke-width:3px
    linkStyle 19 stroke:#691cc4,stroke-width:1.5px
    linkStyle 20 stroke:#1718a1,stroke-width:1.5px
    linkStyle 21 stroke:#1cc493,stroke-width:1.5px
    linkStyle 22 stroke:#c4bd1c,stroke-width:3px
    linkStyle 23 stroke:#c41c32,stroke-width:3px
    linkStyle 24 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 25 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 26 stroke:#177fa1,stroke-width:3px
    linkStyle 27 stroke:#1cc45a,stroke-width:3px
    linkStyle 28 stroke:#c4841c,stroke-width:3px
    linkStyle 29 stroke:#c4bd1c,stroke-width:3px
    linkStyle 30 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-users-domain-users-domain-api"></a>

## feature/users/domain/users-domain-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:4px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-users-domain-users-domain-impl"></a>

## feature/users/domain/users-domain-impl

Depends directly on 1 and in total on 2 modules.

```mermaid
flowchart TB
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:4px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c32,stroke-width:1.5px
    linkStyle 1 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-users-users-data"></a>

## feature/users/users-data

Depends directly on 7 and in total on 8 modules.

```mermaid
flowchart TB
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_infra_sync_sync_api ==> M_core_domain
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#c4841c,stroke-width:1.5px
    linkStyle 2 stroke:#5ca117,stroke-width:1.5px
    linkStyle 3 stroke:#c41c32,stroke-width:1.5px
    linkStyle 4 stroke:#a017a1,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc493,stroke-width:1.5px
    linkStyle 7 stroke:#c4bd1c,stroke-width:3px
    linkStyle 8 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-feature-users-users-db"></a>

## feature/users/users-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-feature-users-users-di"></a>

## feature/users/users-di

Depends directly on 2 and in total on 10 modules.

```mermaid
flowchart TB
    M_feature_users_users_di["users-di<br/><small>feature/users</small>"]
    M_feature_users_domain_users_domain_impl["users-domain-impl<br/><small>feature/users</small>"]
    M_feature_users_users_data["users-data<br/><small>feature/users</small>"]
    M_feature_users_domain_users_domain_api["users-domain-api<br/><small>feature/users</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_feature_users_users_db["users-db<br/><small>feature/users</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_infra_sync_sync_api ==> M_core_domain
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:4px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1751a1,stroke-width:1.5px
    linkStyle 1 stroke:#94c41c,stroke-width:1.5px
    linkStyle 2 stroke:#c41c32,stroke-width:1.5px
    linkStyle 3 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 4 stroke:#c4841c,stroke-width:1.5px
    linkStyle 5 stroke:#5ca117,stroke-width:1.5px
    linkStyle 6 stroke:#c41c32,stroke-width:1.5px
    linkStyle 7 stroke:#a017a1,stroke-width:1.5px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#1cc493,stroke-width:1.5px
    linkStyle 10 stroke:#c4bd1c,stroke-width:3px
    linkStyle 11 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-infra-sync-sync-api"></a>

## infra/sync/sync-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_infra_sync_sync_api ==> M_core_domain
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:4px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-infra-sync-sync-impl"></a>

## infra/sync/sync-impl

Depends directly on 5 and in total on 7 modules.

```mermaid
flowchart TB
    M_infra_sync_sync_impl["sync-impl<br/><small>infra/sync</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_sync_sync_api["sync-api<br/><small>infra/sync</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_domain["domain<br/><small>core</small>"]
    M_infra_sync_sync_impl --> M_core_network_system
    M_infra_sync_sync_impl --> M_core_network_websockets
    M_infra_sync_sync_impl --> M_core_session
    M_infra_sync_sync_impl --> M_howzapp_common
    M_infra_sync_sync_impl ==> M_infra_sync_sync_api
    M_core_network_websockets ==> M_core_network_http
    M_infra_sync_sync_api ==> M_core_domain
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:4px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#4417a1,stroke-width:1.5px
    linkStyle 1 stroke:#1cc422,stroke-width:1.5px
    linkStyle 2 stroke:#5ca117,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#1cc493,stroke-width:3px
    linkStyle 5 stroke:#c4841c,stroke-width:3px
    linkStyle 6 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-base-base-session"></a>

## base/base-session

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_base_base_session["base-session<br/><small>base</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_base_base_session ==> M_core_session
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:4px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5ca117,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-base-network"></a>

## base/network

Depends directly on 7 and in total on 8 modules.

```mermaid
flowchart TB
    M_base_network["network<br/><small>base</small>"]
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_system["system<br/><small>core/network</small>"]
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    M_core_session["session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_base_network --> M_core_network_fileupload
    M_base_network --> M_core_network_http
    M_base_network --> M_core_network_system
    M_base_network --> M_core_network_websockets
    M_base_network --> M_core_qualifiers
    M_base_network --> M_core_session
    M_base_network --> M_howzapp_common
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    M_core_network_websockets ==> M_core_network_http
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:4px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#17a194,stroke-width:1.5px
    linkStyle 1 stroke:#c4841c,stroke-width:1.5px
    linkStyle 2 stroke:#4417a1,stroke-width:1.5px
    linkStyle 3 stroke:#1cc422,stroke-width:1.5px
    linkStyle 4 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 5 stroke:#5ca117,stroke-width:1.5px
    linkStyle 6 stroke:#1718a1,stroke-width:1.5px
    linkStyle 7 stroke:#1cc45a,stroke-width:3px
    linkStyle 8 stroke:#c4841c,stroke-width:3px
    linkStyle 9 stroke:#c4841c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-core-core-database"></a>

## core/core-database

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_database["core-database<br/><small>core</small>"]
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-navigation"></a>

## core/core-navigation

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-domain"></a>

## core/domain

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_domain["domain<br/><small>core</small>"]
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-download"></a>

## core/download

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_download["download<br/><small>core</small>"]
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-files"></a>

## core/files

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_files["files<br/><small>core</small>"]
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-presentation"></a>

## core/presentation

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_presentation["presentation<br/><small>core</small>"]
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-qualifiers"></a>

## core/qualifiers

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_qualifiers["qualifiers<br/><small>core</small>"]
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-session"></a>

## core/session

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_session["session<br/><small>core</small>"]
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-utils"></a>

## core/utils

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_utils["utils<br/><small>core</small>"]
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-network-fileupload"></a>

## core/network/fileupload

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_core_network_fileupload["fileupload<br/><small>core/network</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_fileupload ==> M_core_files
    M_core_network_fileupload ==> M_core_network_http
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:3px
    linkStyle 1 stroke:#c4841c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-core-network-http"></a>

## core/network/http

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_network_http["http<br/><small>core/network</small>"]
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-network-system"></a>

## core/network/system

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_network_system["system<br/><small>core/network</small>"]
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-network-websockets"></a>

## core/network/websockets

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_network_websockets["websockets<br/><small>core/network</small>"]
    M_core_network_http["http<br/><small>core/network</small>"]
    M_core_network_websockets ==> M_core_network_http
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:4px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4841c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-core-ui-camera"></a>

## core/ui/camera

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_ui_camera["camera<br/><small>core/ui</small>"]
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-ui-filepicker"></a>

## core/ui/filepicker

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_ui_filepicker["filepicker<br/><small>core/ui</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_ui_filepicker --> M_core_files
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-core-ui-media"></a>

## core/ui/media

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_ui_media["media<br/><small>core/ui</small>"]
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-ui-permissions"></a>

## core/ui/permissions

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_ui_permissions["permissions<br/><small>core/ui</small>"]
    M_core_files["files<br/><small>core</small>"]
    M_core_ui_permissions --> M_core_files
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:4px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-core-ui-videoeditor"></a>

## core/ui/videoeditor

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_ui_videoeditor["videoeditor<br/><small>core/ui</small>"]
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-ui-voicerecorder"></a>

## core/ui/voicerecorder

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_ui_voicerecorder["voicerecorder<br/><small>core/ui</small>"]
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-howzapp-common"></a>

## howzapp-common

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)
