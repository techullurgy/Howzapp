# Module dependency trees (Gradle)

One tree per active module of [`settings.gradle.kts`](../settings.gradle.kts): the module is the root at the top, and below it is
everything it depends on, directly or through other modules (its whole subtree), with every dependency between them.
A module that is reached along several paths is drawn once, with several arrows into it.

- **Colours** are the same as in [`module-graph.md`](module-graph.md): each module has its own colour, and every arrow
  has the colour of the module it points to. The root has a thicker border.
- `A --> B`: A depends on B (a `project(":B")` entry in A's `build.gradle.kts`). Libraries expose their dependencies
  with `api`, so B is also visible to everything that depends on A; apps use `implementation`.
- Each node shows the module and its parent folder. Library dependencies, `test-dependencies:` and the commented-out `howzapp-backend/*`
  modules are not shown. Update this file when modules or their dependencies change.

## Modules

| Folder | Modules (subtree size) |
|---|---|
| app | [androidApp](#tree-app-androidapp) (60), [desktopApp](#tree-app-desktopapp) (60), [iosApp](#tree-app-iosapp) (60) |
| shared | [shared](#tree-shared) (59) |
| root | [root-database](#tree-root-root-database) (5), [root-di](#tree-root-root-di) (57), [root-navigation](#tree-root-root-navigation) (2) |
| features/auth | [auth-data](#tree-features-auth-auth-data) (6), [auth-di](#tree-features-auth-auth-di) (11), [auth-domain-api](#tree-features-auth-auth-domain-api) (0), [auth-domain-impl](#tree-features-auth-auth-domain-impl) (1), [auth-presentation-api](#tree-features-auth-auth-presentation-api) (0), [auth-presentation-impl](#tree-features-auth-auth-presentation-impl) (3) |
| features/chats | [chats-data](#tree-features-chats-chats-data) (11), [chats-db](#tree-features-chats-chats-db) (1), [chats-di](#tree-features-chats-chats-di) (23), [chats-domain-api](#tree-features-chats-chats-domain-api) (2), [chats-domain-impl](#tree-features-chats-chats-domain-impl) (5), [chats-presentation-api](#tree-features-chats-chats-presentation-api) (1), [chats-presentation-impl](#tree-features-chats-chats-presentation-impl) (11) |
| features/profile | [profile-data](#tree-features-profile-profile-data) (8), [profile-db](#tree-features-profile-profile-db) (0), [profile-di](#tree-features-profile-profile-di) (16), [profile-domain-api](#tree-features-profile-profile-domain-api) (2), [profile-domain-impl](#tree-features-profile-profile-domain-impl) (3), [profile-presentation-api](#tree-features-profile-profile-presentation-api) (1), [profile-presentation-impl](#tree-features-profile-profile-presentation-impl) (9) |
| features/status | [status-data](#tree-features-status-status-data) (10), [status-db](#tree-features-status-status-db) (0), [status-di](#tree-features-status-status-di) (23), [status-domain-api](#tree-features-status-status-domain-api) (2), [status-domain-impl](#tree-features-status-status-domain-impl) (4), [status-presentation-api](#tree-features-status-status-presentation-api) (1), [status-presentation-impl](#tree-features-status-status-presentation-impl) (13) |
| features/users | [users-data](#tree-features-users-users-data) (8), [users-db](#tree-features-users-users-db) (0), [users-di](#tree-features-users-users-di) (10), [users-domain-api](#tree-features-users-users-domain-api) (1), [users-domain-impl](#tree-features-users-users-domain-impl) (2) |
| infra | [infra-sync-api](#tree-infra-infra-sync-api) (1), [infra-sync-impl](#tree-infra-infra-sync-impl) (7) |
| base | [base-network](#tree-base-base-network) (8), [base-session](#tree-base-base-session) (1) |
| core | [core-database](#tree-core-core-database) (0), [core-domain](#tree-core-core-domain) (0), [core-download](#tree-core-core-download) (0), [core-files](#tree-core-core-files) (0), [core-navigation](#tree-core-core-navigation) (0), [core-network-fileupload](#tree-core-core-network-fileupload) (2), [core-network-http](#tree-core-core-network-http) (0), [core-network-system](#tree-core-core-network-system) (0), [core-network-websockets](#tree-core-core-network-websockets) (1), [core-presentation](#tree-core-core-presentation) (0), [core-qualifiers](#tree-core-core-qualifiers) (0), [core-session](#tree-core-core-session) (0), [core-ui-camera](#tree-core-core-ui-camera) (0), [core-ui-filepicker](#tree-core-core-ui-filepicker) (1), [core-ui-media](#tree-core-core-ui-media) (0), [core-ui-permissions](#tree-core-core-ui-permissions) (1), [core-ui-videoeditor](#tree-core-core-ui-videoeditor) (0), [core-ui-voicerecorder](#tree-core-core-ui-voicerecorder) (0), [core-utils](#tree-core-core-utils) (0) |
| howzapp-common | [howzapp-common](#tree-howzapp-common) (0) |
| howzapp-fake-server | [howzapp-fake-server](#tree-howzapp-fake-server) (1) |
| howzapp-new-backend/platform | [platform-domain](#tree-new-backend-platform-platform-domain) (0), [platform-messaging](#tree-new-backend-platform-platform-messaging) (0), [platform-r2dbc](#tree-new-backend-platform-platform-r2dbc) (0), [platform-security](#tree-new-backend-platform-platform-security) (1), [platform-testing](#tree-new-backend-platform-platform-testing) (0), [platform-web](#tree-new-backend-platform-platform-web) (1) |
| howzapp-new-backend/auth | [auth-service-app](#tree-new-backend-auth-auth-service-app) (9), [auth-service-controller](#tree-new-backend-auth-auth-service-controller) (3), [auth-service-data](#tree-new-backend-auth-auth-service-data) (4), [auth-service-domain](#tree-new-backend-auth-auth-service-domain) (1) |
| howzapp-new-backend/gateway | [gateway-service-app](#tree-new-backend-gateway-gateway-service-app) (3) |
| howzapp-new-backend/user | [user-service-app](#tree-new-backend-user-user-service-app) (9), [user-service-controller](#tree-new-backend-user-user-service-controller) (5), [user-service-data](#tree-new-backend-user-user-service-data) (5), [user-service-domain](#tree-new-backend-user-user-service-domain) (1) |
| howzapp-new-backend/conversation | [conversation-service-app](#tree-new-backend-conversation-conversation-service-app) (9), [conversation-service-controller](#tree-new-backend-conversation-conversation-service-controller) (5), [conversation-service-data](#tree-new-backend-conversation-conversation-service-data) (5), [conversation-service-domain](#tree-new-backend-conversation-conversation-service-domain) (1) |
| howzapp-new-backend/realtime | [realtime-service-app](#tree-new-backend-realtime-realtime-service-app) (8), [realtime-service-controller](#tree-new-backend-realtime-realtime-service-controller) (5), [realtime-service-data](#tree-new-backend-realtime-realtime-service-data) (3), [realtime-service-domain](#tree-new-backend-realtime-realtime-service-domain) (1) |
| howzapp-new-backend/media | [media-service-app](#tree-new-backend-media-media-service-app) (8), [media-service-controller](#tree-new-backend-media-media-service-controller) (4), [media-service-data](#tree-new-backend-media-media-service-data) (3), [media-service-domain](#tree-new-backend-media-media-service-domain) (1) |
| howzapp-new-backend/status | [status-service-app](#tree-new-backend-status-status-service-app) (9), [status-service-controller](#tree-new-backend-status-status-service-controller) (5), [status-service-data](#tree-new-backend-status-status-service-data) (5), [status-service-domain](#tree-new-backend-status-status-service-domain) (1) |

<a id="tree-app-androidapp"></a>

## app/androidApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_androidApp["androidApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_network["base-network<br/><small>base</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_app_androidApp --> M_shared
    M_shared --> M_features_auth_auth_domain_api
    M_shared --> M_features_auth_auth_presentation_api
    M_shared --> M_features_chats_chats_presentation_api
    M_shared --> M_features_profile_profile_presentation_api
    M_shared --> M_features_status_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_shared --> M_core_core_presentation
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_root_root_di --> M_base_base_network
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_features_auth_auth_di
    M_root_root_di --> M_features_auth_auth_domain_api
    M_root_root_di --> M_features_chats_chats_di
    M_root_root_di --> M_features_chats_chats_domain_api
    M_root_root_di --> M_features_profile_profile_di
    M_root_root_di --> M_features_status_status_di
    M_root_root_di --> M_features_status_status_domain_api
    M_root_root_di --> M_features_users_users_di
    M_root_root_di --> M_features_users_users_domain_api
    M_root_root_di --> M_infra_infra_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_root_root_navigation --> M_core_core_presentation
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session --> M_core_core_session
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_chats_chats_db --> M_features_users_users_db
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    style M_app_androidApp fill:#fad1d1,stroke:#a11717,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#a12217,stroke-width:1.5px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#177fa1,stroke-width:3px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#301cc4,stroke-width:1.5px
    linkStyle 14 stroke:#a11667,stroke-width:1.5px
    linkStyle 15 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 16 stroke:#a11745,stroke-width:1.5px
    linkStyle 17 stroke:#95a117,stroke-width:1.5px
    linkStyle 18 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#1723a1,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#c41c32,stroke-width:1.5px
    linkStyle 23 stroke:#a15017,stroke-width:1.5px
    linkStyle 24 stroke:#17a18a,stroke-width:1.5px
    linkStyle 25 stroke:#177fa1,stroke-width:1.5px
    linkStyle 26 stroke:#a12217,stroke-width:1.5px
    linkStyle 27 stroke:#17a194,stroke-width:1.5px
    linkStyle 28 stroke:#c4841c,stroke-width:1.5px
    linkStyle 29 stroke:#4417a1,stroke-width:1.5px
    linkStyle 30 stroke:#1cc422,stroke-width:1.5px
    linkStyle 31 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 32 stroke:#5ca117,stroke-width:1.5px
    linkStyle 33 stroke:#1718a1,stroke-width:1.5px
    linkStyle 34 stroke:#5ca117,stroke-width:3px
    linkStyle 35 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 36 stroke:#a18a16,stroke-width:1.5px
    linkStyle 37 stroke:#16a139,stroke-width:1.5px
    linkStyle 38 stroke:#7217a1,stroke-width:1.5px
    linkStyle 39 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 40 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 41 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 42 stroke:#c4bd1c,stroke-width:3px
    linkStyle 43 stroke:#c41c32,stroke-width:3px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#1645a1,stroke-width:1.5px
    linkStyle 46 stroke:#a11695,stroke-width:1.5px
    linkStyle 47 stroke:#a17e17,stroke-width:1.5px
    linkStyle 48 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 49 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#c41c32,stroke-width:3px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#1751a1,stroke-width:1.5px
    linkStyle 54 stroke:#c4bd1c,stroke-width:3px
    linkStyle 55 stroke:#4417a1,stroke-width:1.5px
    linkStyle 56 stroke:#1cc422,stroke-width:1.5px
    linkStyle 57 stroke:#5ca117,stroke-width:1.5px
    linkStyle 58 stroke:#1718a1,stroke-width:1.5px
    linkStyle 59 stroke:#1cc493,stroke-width:3px
    linkStyle 60 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 61 stroke:#23c41c,stroke-width:1.5px
    linkStyle 62 stroke:#a15c16,stroke-width:1.5px
    linkStyle 63 stroke:#691cc4,stroke-width:1.5px
    linkStyle 64 stroke:#a017a1,stroke-width:1.5px
    linkStyle 65 stroke:#1cc45a,stroke-width:3px
    linkStyle 66 stroke:#c4841c,stroke-width:3px
    linkStyle 67 stroke:#c4841c,stroke-width:3px
    linkStyle 68 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 69 stroke:#c4841c,stroke-width:1.5px
    linkStyle 70 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 71 stroke:#5ca117,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#1718a1,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#a12217,stroke-width:1.5px
    linkStyle 76 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 77 stroke:#771bc4,stroke-width:1.5px
    linkStyle 78 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 79 stroke:#17a194,stroke-width:1.5px
    linkStyle 80 stroke:#c4841c,stroke-width:1.5px
    linkStyle 81 stroke:#23c41c,stroke-width:1.5px
    linkStyle 82 stroke:#95a117,stroke-width:3px
    linkStyle 83 stroke:#1718a1,stroke-width:1.5px
    linkStyle 84 stroke:#1cc493,stroke-width:1.5px
    linkStyle 85 stroke:#7217a1,stroke-width:1.5px
    linkStyle 86 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 87 stroke:#95a117,stroke-width:1.5px
    linkStyle 88 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 89 stroke:#a12217,stroke-width:1.5px
    linkStyle 90 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 91 stroke:#8aa117,stroke-width:1.5px
    linkStyle 92 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 93 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 94 stroke:#95a117,stroke-width:1.5px
    linkStyle 95 stroke:#17a15c,stroke-width:1.5px
    linkStyle 96 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 97 stroke:#17a194,stroke-width:1.5px
    linkStyle 98 stroke:#c4841c,stroke-width:1.5px
    linkStyle 99 stroke:#a15c16,stroke-width:1.5px
    linkStyle 100 stroke:#c41b23,stroke-width:1.5px
    linkStyle 101 stroke:#1718a1,stroke-width:1.5px
    linkStyle 102 stroke:#c41b23,stroke-width:1.5px
    linkStyle 103 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 104 stroke:#a12217,stroke-width:1.5px
    linkStyle 105 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 106 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 107 stroke:#c41b23,stroke-width:1.5px
    linkStyle 108 stroke:#85c41b,stroke-width:1.5px
    linkStyle 109 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 110 stroke:#17a194,stroke-width:1.5px
    linkStyle 111 stroke:#c4841c,stroke-width:1.5px
    linkStyle 112 stroke:#691cc4,stroke-width:1.5px
    linkStyle 113 stroke:#1723a1,stroke-width:3px
    linkStyle 114 stroke:#1718a1,stroke-width:1.5px
    linkStyle 115 stroke:#1cc493,stroke-width:1.5px
    linkStyle 116 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 119 stroke:#a12217,stroke-width:1.5px
    linkStyle 120 stroke:#a1173a,stroke-width:1.5px
    linkStyle 121 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 122 stroke:#8aa117,stroke-width:1.5px
    linkStyle 123 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 124 stroke:#17a166,stroke-width:1.5px
    linkStyle 125 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 126 stroke:#1723a1,stroke-width:1.5px
    linkStyle 127 stroke:#a11773,stroke-width:1.5px
    linkStyle 128 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 129 stroke:#c4841c,stroke-width:1.5px
    linkStyle 130 stroke:#5ca117,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#c41c32,stroke-width:1.5px
    linkStyle 133 stroke:#1718a1,stroke-width:1.5px
    linkStyle 134 stroke:#1cc493,stroke-width:1.5px
    linkStyle 135 stroke:#c41c32,stroke-width:1.5px
    linkStyle 136 stroke:#c4bd1c,stroke-width:3px
    linkStyle 137 stroke:#a017a1,stroke-width:1.5px
    linkStyle 138 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 139 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 140 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-app-desktopapp"></a>

## app/desktopApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_desktopApp["desktopApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_network["base-network<br/><small>base</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_app_desktopApp --> M_shared
    M_shared --> M_features_auth_auth_domain_api
    M_shared --> M_features_auth_auth_presentation_api
    M_shared --> M_features_chats_chats_presentation_api
    M_shared --> M_features_profile_profile_presentation_api
    M_shared --> M_features_status_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_shared --> M_core_core_presentation
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_root_root_di --> M_base_base_network
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_features_auth_auth_di
    M_root_root_di --> M_features_auth_auth_domain_api
    M_root_root_di --> M_features_chats_chats_di
    M_root_root_di --> M_features_chats_chats_domain_api
    M_root_root_di --> M_features_profile_profile_di
    M_root_root_di --> M_features_status_status_di
    M_root_root_di --> M_features_status_status_domain_api
    M_root_root_di --> M_features_users_users_di
    M_root_root_di --> M_features_users_users_domain_api
    M_root_root_di --> M_infra_infra_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_root_root_navigation --> M_core_core_presentation
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session --> M_core_core_session
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_chats_chats_db --> M_features_users_users_db
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    style M_app_desktopApp fill:#d1ddfa,stroke:#1c4dc4,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#a12217,stroke-width:1.5px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#177fa1,stroke-width:3px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#301cc4,stroke-width:1.5px
    linkStyle 14 stroke:#a11667,stroke-width:1.5px
    linkStyle 15 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 16 stroke:#a11745,stroke-width:1.5px
    linkStyle 17 stroke:#95a117,stroke-width:1.5px
    linkStyle 18 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#1723a1,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#c41c32,stroke-width:1.5px
    linkStyle 23 stroke:#a15017,stroke-width:1.5px
    linkStyle 24 stroke:#17a18a,stroke-width:1.5px
    linkStyle 25 stroke:#177fa1,stroke-width:1.5px
    linkStyle 26 stroke:#a12217,stroke-width:1.5px
    linkStyle 27 stroke:#17a194,stroke-width:1.5px
    linkStyle 28 stroke:#c4841c,stroke-width:1.5px
    linkStyle 29 stroke:#4417a1,stroke-width:1.5px
    linkStyle 30 stroke:#1cc422,stroke-width:1.5px
    linkStyle 31 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 32 stroke:#5ca117,stroke-width:1.5px
    linkStyle 33 stroke:#1718a1,stroke-width:1.5px
    linkStyle 34 stroke:#5ca117,stroke-width:3px
    linkStyle 35 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 36 stroke:#a18a16,stroke-width:1.5px
    linkStyle 37 stroke:#16a139,stroke-width:1.5px
    linkStyle 38 stroke:#7217a1,stroke-width:1.5px
    linkStyle 39 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 40 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 41 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 42 stroke:#c4bd1c,stroke-width:3px
    linkStyle 43 stroke:#c41c32,stroke-width:3px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#1645a1,stroke-width:1.5px
    linkStyle 46 stroke:#a11695,stroke-width:1.5px
    linkStyle 47 stroke:#a17e17,stroke-width:1.5px
    linkStyle 48 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 49 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#c41c32,stroke-width:3px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#1751a1,stroke-width:1.5px
    linkStyle 54 stroke:#c4bd1c,stroke-width:3px
    linkStyle 55 stroke:#4417a1,stroke-width:1.5px
    linkStyle 56 stroke:#1cc422,stroke-width:1.5px
    linkStyle 57 stroke:#5ca117,stroke-width:1.5px
    linkStyle 58 stroke:#1718a1,stroke-width:1.5px
    linkStyle 59 stroke:#1cc493,stroke-width:3px
    linkStyle 60 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 61 stroke:#23c41c,stroke-width:1.5px
    linkStyle 62 stroke:#a15c16,stroke-width:1.5px
    linkStyle 63 stroke:#691cc4,stroke-width:1.5px
    linkStyle 64 stroke:#a017a1,stroke-width:1.5px
    linkStyle 65 stroke:#1cc45a,stroke-width:3px
    linkStyle 66 stroke:#c4841c,stroke-width:3px
    linkStyle 67 stroke:#c4841c,stroke-width:3px
    linkStyle 68 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 69 stroke:#c4841c,stroke-width:1.5px
    linkStyle 70 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 71 stroke:#5ca117,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#1718a1,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#a12217,stroke-width:1.5px
    linkStyle 76 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 77 stroke:#771bc4,stroke-width:1.5px
    linkStyle 78 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 79 stroke:#17a194,stroke-width:1.5px
    linkStyle 80 stroke:#c4841c,stroke-width:1.5px
    linkStyle 81 stroke:#23c41c,stroke-width:1.5px
    linkStyle 82 stroke:#95a117,stroke-width:3px
    linkStyle 83 stroke:#1718a1,stroke-width:1.5px
    linkStyle 84 stroke:#1cc493,stroke-width:1.5px
    linkStyle 85 stroke:#7217a1,stroke-width:1.5px
    linkStyle 86 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 87 stroke:#95a117,stroke-width:1.5px
    linkStyle 88 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 89 stroke:#a12217,stroke-width:1.5px
    linkStyle 90 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 91 stroke:#8aa117,stroke-width:1.5px
    linkStyle 92 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 93 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 94 stroke:#95a117,stroke-width:1.5px
    linkStyle 95 stroke:#17a15c,stroke-width:1.5px
    linkStyle 96 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 97 stroke:#17a194,stroke-width:1.5px
    linkStyle 98 stroke:#c4841c,stroke-width:1.5px
    linkStyle 99 stroke:#a15c16,stroke-width:1.5px
    linkStyle 100 stroke:#c41b23,stroke-width:1.5px
    linkStyle 101 stroke:#1718a1,stroke-width:1.5px
    linkStyle 102 stroke:#c41b23,stroke-width:1.5px
    linkStyle 103 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 104 stroke:#a12217,stroke-width:1.5px
    linkStyle 105 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 106 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 107 stroke:#c41b23,stroke-width:1.5px
    linkStyle 108 stroke:#85c41b,stroke-width:1.5px
    linkStyle 109 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 110 stroke:#17a194,stroke-width:1.5px
    linkStyle 111 stroke:#c4841c,stroke-width:1.5px
    linkStyle 112 stroke:#691cc4,stroke-width:1.5px
    linkStyle 113 stroke:#1723a1,stroke-width:3px
    linkStyle 114 stroke:#1718a1,stroke-width:1.5px
    linkStyle 115 stroke:#1cc493,stroke-width:1.5px
    linkStyle 116 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 119 stroke:#a12217,stroke-width:1.5px
    linkStyle 120 stroke:#a1173a,stroke-width:1.5px
    linkStyle 121 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 122 stroke:#8aa117,stroke-width:1.5px
    linkStyle 123 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 124 stroke:#17a166,stroke-width:1.5px
    linkStyle 125 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 126 stroke:#1723a1,stroke-width:1.5px
    linkStyle 127 stroke:#a11773,stroke-width:1.5px
    linkStyle 128 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 129 stroke:#c4841c,stroke-width:1.5px
    linkStyle 130 stroke:#5ca117,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#c41c32,stroke-width:1.5px
    linkStyle 133 stroke:#1718a1,stroke-width:1.5px
    linkStyle 134 stroke:#1cc493,stroke-width:1.5px
    linkStyle 135 stroke:#c41c32,stroke-width:1.5px
    linkStyle 136 stroke:#c4bd1c,stroke-width:3px
    linkStyle 137 stroke:#a017a1,stroke-width:1.5px
    linkStyle 138 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 139 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 140 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-app-iosapp"></a>

## app/iosApp

Depends directly on 1 and in total on 60 modules.

```mermaid
flowchart TB
    M_app_iosApp["iosApp<br/><small>app</small>"]
    M_shared["shared<br/><small>shared</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_network["base-network<br/><small>base</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_app_iosApp --> M_shared
    M_shared --> M_features_auth_auth_domain_api
    M_shared --> M_features_auth_auth_presentation_api
    M_shared --> M_features_chats_chats_presentation_api
    M_shared --> M_features_profile_profile_presentation_api
    M_shared --> M_features_status_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_shared --> M_core_core_presentation
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_root_root_di --> M_base_base_network
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_features_auth_auth_di
    M_root_root_di --> M_features_auth_auth_domain_api
    M_root_root_di --> M_features_chats_chats_di
    M_root_root_di --> M_features_chats_chats_domain_api
    M_root_root_di --> M_features_profile_profile_di
    M_root_root_di --> M_features_status_status_di
    M_root_root_di --> M_features_status_status_domain_api
    M_root_root_di --> M_features_users_users_di
    M_root_root_di --> M_features_users_users_domain_api
    M_root_root_di --> M_infra_infra_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_root_root_navigation --> M_core_core_presentation
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session --> M_core_core_session
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_chats_chats_db --> M_features_users_users_db
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    style M_app_iosApp fill:#e9fad1,stroke:#67a117,stroke-width:4px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41caf,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
    linkStyle 3 stroke:#17a15c,stroke-width:1.5px
    linkStyle 4 stroke:#85c41b,stroke-width:1.5px
    linkStyle 5 stroke:#a11773,stroke-width:1.5px
    linkStyle 6 stroke:#c4771c,stroke-width:1.5px
    linkStyle 7 stroke:#3917a1,stroke-width:1.5px
    linkStyle 8 stroke:#a12217,stroke-width:1.5px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#177fa1,stroke-width:3px
    linkStyle 12 stroke:#2ea117,stroke-width:1.5px
    linkStyle 13 stroke:#301cc4,stroke-width:1.5px
    linkStyle 14 stroke:#a11667,stroke-width:1.5px
    linkStyle 15 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 16 stroke:#a11745,stroke-width:1.5px
    linkStyle 17 stroke:#95a117,stroke-width:1.5px
    linkStyle 18 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 19 stroke:#17a12e,stroke-width:1.5px
    linkStyle 20 stroke:#1723a1,stroke-width:1.5px
    linkStyle 21 stroke:#22a116,stroke-width:1.5px
    linkStyle 22 stroke:#c41c32,stroke-width:1.5px
    linkStyle 23 stroke:#a15017,stroke-width:1.5px
    linkStyle 24 stroke:#17a18a,stroke-width:1.5px
    linkStyle 25 stroke:#177fa1,stroke-width:1.5px
    linkStyle 26 stroke:#a12217,stroke-width:1.5px
    linkStyle 27 stroke:#17a194,stroke-width:1.5px
    linkStyle 28 stroke:#c4841c,stroke-width:1.5px
    linkStyle 29 stroke:#4417a1,stroke-width:1.5px
    linkStyle 30 stroke:#1cc422,stroke-width:1.5px
    linkStyle 31 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 32 stroke:#5ca117,stroke-width:1.5px
    linkStyle 33 stroke:#1718a1,stroke-width:1.5px
    linkStyle 34 stroke:#5ca117,stroke-width:3px
    linkStyle 35 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 36 stroke:#a18a16,stroke-width:1.5px
    linkStyle 37 stroke:#16a139,stroke-width:1.5px
    linkStyle 38 stroke:#7217a1,stroke-width:1.5px
    linkStyle 39 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 40 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 41 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 42 stroke:#c4bd1c,stroke-width:3px
    linkStyle 43 stroke:#c41c32,stroke-width:3px
    linkStyle 44 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 45 stroke:#1645a1,stroke-width:1.5px
    linkStyle 46 stroke:#a11695,stroke-width:1.5px
    linkStyle 47 stroke:#a17e17,stroke-width:1.5px
    linkStyle 48 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 49 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 50 stroke:#c4bd1c,stroke-width:3px
    linkStyle 51 stroke:#c41c32,stroke-width:3px
    linkStyle 52 stroke:#94c41c,stroke-width:1.5px
    linkStyle 53 stroke:#1751a1,stroke-width:1.5px
    linkStyle 54 stroke:#c4bd1c,stroke-width:3px
    linkStyle 55 stroke:#4417a1,stroke-width:1.5px
    linkStyle 56 stroke:#1cc422,stroke-width:1.5px
    linkStyle 57 stroke:#5ca117,stroke-width:1.5px
    linkStyle 58 stroke:#1718a1,stroke-width:1.5px
    linkStyle 59 stroke:#1cc493,stroke-width:3px
    linkStyle 60 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 61 stroke:#23c41c,stroke-width:1.5px
    linkStyle 62 stroke:#a15c16,stroke-width:1.5px
    linkStyle 63 stroke:#691cc4,stroke-width:1.5px
    linkStyle 64 stroke:#a017a1,stroke-width:1.5px
    linkStyle 65 stroke:#1cc45a,stroke-width:3px
    linkStyle 66 stroke:#c4841c,stroke-width:3px
    linkStyle 67 stroke:#c4841c,stroke-width:3px
    linkStyle 68 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 69 stroke:#c4841c,stroke-width:1.5px
    linkStyle 70 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 71 stroke:#5ca117,stroke-width:1.5px
    linkStyle 72 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 73 stroke:#1718a1,stroke-width:1.5px
    linkStyle 74 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 75 stroke:#a12217,stroke-width:1.5px
    linkStyle 76 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 77 stroke:#771bc4,stroke-width:1.5px
    linkStyle 78 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 79 stroke:#17a194,stroke-width:1.5px
    linkStyle 80 stroke:#c4841c,stroke-width:1.5px
    linkStyle 81 stroke:#23c41c,stroke-width:1.5px
    linkStyle 82 stroke:#95a117,stroke-width:3px
    linkStyle 83 stroke:#1718a1,stroke-width:1.5px
    linkStyle 84 stroke:#1cc493,stroke-width:1.5px
    linkStyle 85 stroke:#7217a1,stroke-width:1.5px
    linkStyle 86 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 87 stroke:#95a117,stroke-width:1.5px
    linkStyle 88 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 89 stroke:#a12217,stroke-width:1.5px
    linkStyle 90 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 91 stroke:#8aa117,stroke-width:1.5px
    linkStyle 92 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 93 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 94 stroke:#95a117,stroke-width:1.5px
    linkStyle 95 stroke:#17a15c,stroke-width:1.5px
    linkStyle 96 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 97 stroke:#17a194,stroke-width:1.5px
    linkStyle 98 stroke:#c4841c,stroke-width:1.5px
    linkStyle 99 stroke:#a15c16,stroke-width:1.5px
    linkStyle 100 stroke:#c41b23,stroke-width:1.5px
    linkStyle 101 stroke:#1718a1,stroke-width:1.5px
    linkStyle 102 stroke:#c41b23,stroke-width:1.5px
    linkStyle 103 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 104 stroke:#a12217,stroke-width:1.5px
    linkStyle 105 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 106 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 107 stroke:#c41b23,stroke-width:1.5px
    linkStyle 108 stroke:#85c41b,stroke-width:1.5px
    linkStyle 109 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 110 stroke:#17a194,stroke-width:1.5px
    linkStyle 111 stroke:#c4841c,stroke-width:1.5px
    linkStyle 112 stroke:#691cc4,stroke-width:1.5px
    linkStyle 113 stroke:#1723a1,stroke-width:3px
    linkStyle 114 stroke:#1718a1,stroke-width:1.5px
    linkStyle 115 stroke:#1cc493,stroke-width:1.5px
    linkStyle 116 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 117 stroke:#1723a1,stroke-width:1.5px
    linkStyle 118 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 119 stroke:#a12217,stroke-width:1.5px
    linkStyle 120 stroke:#a1173a,stroke-width:1.5px
    linkStyle 121 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 122 stroke:#8aa117,stroke-width:1.5px
    linkStyle 123 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 124 stroke:#17a166,stroke-width:1.5px
    linkStyle 125 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 126 stroke:#1723a1,stroke-width:1.5px
    linkStyle 127 stroke:#a11773,stroke-width:1.5px
    linkStyle 128 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 129 stroke:#c4841c,stroke-width:1.5px
    linkStyle 130 stroke:#5ca117,stroke-width:1.5px
    linkStyle 131 stroke:#a017a1,stroke-width:1.5px
    linkStyle 132 stroke:#c41c32,stroke-width:1.5px
    linkStyle 133 stroke:#1718a1,stroke-width:1.5px
    linkStyle 134 stroke:#1cc493,stroke-width:1.5px
    linkStyle 135 stroke:#c41c32,stroke-width:1.5px
    linkStyle 136 stroke:#c4bd1c,stroke-width:3px
    linkStyle 137 stroke:#a017a1,stroke-width:1.5px
    linkStyle 138 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 139 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 140 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-shared"></a>

## shared

Depends directly on 8 and in total on 59 modules.

```mermaid
flowchart TB
    M_shared["shared<br/><small>shared</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_root_root_di["root-di<br/><small>root</small>"]
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_base_base_network["base-network<br/><small>base</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_shared --> M_features_auth_auth_domain_api
    M_shared --> M_features_auth_auth_presentation_api
    M_shared --> M_features_chats_chats_presentation_api
    M_shared --> M_features_profile_profile_presentation_api
    M_shared --> M_features_status_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    M_shared --> M_core_core_presentation
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_root_root_di --> M_base_base_network
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_features_auth_auth_di
    M_root_root_di --> M_features_auth_auth_domain_api
    M_root_root_di --> M_features_chats_chats_di
    M_root_root_di --> M_features_chats_chats_domain_api
    M_root_root_di --> M_features_profile_profile_di
    M_root_root_di --> M_features_status_status_di
    M_root_root_di --> M_features_status_status_domain_api
    M_root_root_di --> M_features_users_users_di
    M_root_root_di --> M_features_users_users_domain_api
    M_root_root_di --> M_infra_infra_sync_impl
    M_root_root_di --> M_root_root_database
    M_root_root_navigation --> M_core_core_navigation
    M_root_root_navigation --> M_core_core_presentation
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session --> M_core_core_session
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_chats_chats_db --> M_features_users_users_db
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:4px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 1 stroke:#771bc4,stroke-width:1.5px
    linkStyle 2 stroke:#17a15c,stroke-width:1.5px
    linkStyle 3 stroke:#85c41b,stroke-width:1.5px
    linkStyle 4 stroke:#a11773,stroke-width:1.5px
    linkStyle 5 stroke:#c4771c,stroke-width:1.5px
    linkStyle 6 stroke:#3917a1,stroke-width:1.5px
    linkStyle 7 stroke:#a12217,stroke-width:1.5px
    linkStyle 8 stroke:#177fa1,stroke-width:3px
    linkStyle 9 stroke:#177fa1,stroke-width:3px
    linkStyle 10 stroke:#177fa1,stroke-width:3px
    linkStyle 11 stroke:#2ea117,stroke-width:1.5px
    linkStyle 12 stroke:#301cc4,stroke-width:1.5px
    linkStyle 13 stroke:#a11667,stroke-width:1.5px
    linkStyle 14 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 15 stroke:#a11745,stroke-width:1.5px
    linkStyle 16 stroke:#95a117,stroke-width:1.5px
    linkStyle 17 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 18 stroke:#17a12e,stroke-width:1.5px
    linkStyle 19 stroke:#1723a1,stroke-width:1.5px
    linkStyle 20 stroke:#22a116,stroke-width:1.5px
    linkStyle 21 stroke:#c41c32,stroke-width:1.5px
    linkStyle 22 stroke:#a15017,stroke-width:1.5px
    linkStyle 23 stroke:#17a18a,stroke-width:1.5px
    linkStyle 24 stroke:#177fa1,stroke-width:1.5px
    linkStyle 25 stroke:#a12217,stroke-width:1.5px
    linkStyle 26 stroke:#17a194,stroke-width:1.5px
    linkStyle 27 stroke:#c4841c,stroke-width:1.5px
    linkStyle 28 stroke:#4417a1,stroke-width:1.5px
    linkStyle 29 stroke:#1cc422,stroke-width:1.5px
    linkStyle 30 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 31 stroke:#5ca117,stroke-width:1.5px
    linkStyle 32 stroke:#1718a1,stroke-width:1.5px
    linkStyle 33 stroke:#5ca117,stroke-width:3px
    linkStyle 34 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 35 stroke:#a18a16,stroke-width:1.5px
    linkStyle 36 stroke:#16a139,stroke-width:1.5px
    linkStyle 37 stroke:#7217a1,stroke-width:1.5px
    linkStyle 38 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 39 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 40 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 41 stroke:#c4bd1c,stroke-width:3px
    linkStyle 42 stroke:#c41c32,stroke-width:3px
    linkStyle 43 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 44 stroke:#1645a1,stroke-width:1.5px
    linkStyle 45 stroke:#a11695,stroke-width:1.5px
    linkStyle 46 stroke:#a17e17,stroke-width:1.5px
    linkStyle 47 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 48 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 49 stroke:#c4bd1c,stroke-width:3px
    linkStyle 50 stroke:#c41c32,stroke-width:3px
    linkStyle 51 stroke:#94c41c,stroke-width:1.5px
    linkStyle 52 stroke:#1751a1,stroke-width:1.5px
    linkStyle 53 stroke:#c4bd1c,stroke-width:3px
    linkStyle 54 stroke:#4417a1,stroke-width:1.5px
    linkStyle 55 stroke:#1cc422,stroke-width:1.5px
    linkStyle 56 stroke:#5ca117,stroke-width:1.5px
    linkStyle 57 stroke:#1718a1,stroke-width:1.5px
    linkStyle 58 stroke:#1cc493,stroke-width:3px
    linkStyle 59 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 60 stroke:#23c41c,stroke-width:1.5px
    linkStyle 61 stroke:#a15c16,stroke-width:1.5px
    linkStyle 62 stroke:#691cc4,stroke-width:1.5px
    linkStyle 63 stroke:#a017a1,stroke-width:1.5px
    linkStyle 64 stroke:#1cc45a,stroke-width:3px
    linkStyle 65 stroke:#c4841c,stroke-width:3px
    linkStyle 66 stroke:#c4841c,stroke-width:3px
    linkStyle 67 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 68 stroke:#c4841c,stroke-width:1.5px
    linkStyle 69 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 70 stroke:#5ca117,stroke-width:1.5px
    linkStyle 71 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 72 stroke:#1718a1,stroke-width:1.5px
    linkStyle 73 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 74 stroke:#a12217,stroke-width:1.5px
    linkStyle 75 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 76 stroke:#771bc4,stroke-width:1.5px
    linkStyle 77 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 78 stroke:#17a194,stroke-width:1.5px
    linkStyle 79 stroke:#c4841c,stroke-width:1.5px
    linkStyle 80 stroke:#23c41c,stroke-width:1.5px
    linkStyle 81 stroke:#95a117,stroke-width:3px
    linkStyle 82 stroke:#1718a1,stroke-width:1.5px
    linkStyle 83 stroke:#1cc493,stroke-width:1.5px
    linkStyle 84 stroke:#7217a1,stroke-width:1.5px
    linkStyle 85 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 86 stroke:#95a117,stroke-width:1.5px
    linkStyle 87 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 88 stroke:#a12217,stroke-width:1.5px
    linkStyle 89 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 90 stroke:#8aa117,stroke-width:1.5px
    linkStyle 91 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 92 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 93 stroke:#95a117,stroke-width:1.5px
    linkStyle 94 stroke:#17a15c,stroke-width:1.5px
    linkStyle 95 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 96 stroke:#17a194,stroke-width:1.5px
    linkStyle 97 stroke:#c4841c,stroke-width:1.5px
    linkStyle 98 stroke:#a15c16,stroke-width:1.5px
    linkStyle 99 stroke:#c41b23,stroke-width:1.5px
    linkStyle 100 stroke:#1718a1,stroke-width:1.5px
    linkStyle 101 stroke:#c41b23,stroke-width:1.5px
    linkStyle 102 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 103 stroke:#a12217,stroke-width:1.5px
    linkStyle 104 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 105 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 106 stroke:#c41b23,stroke-width:1.5px
    linkStyle 107 stroke:#85c41b,stroke-width:1.5px
    linkStyle 108 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 109 stroke:#17a194,stroke-width:1.5px
    linkStyle 110 stroke:#c4841c,stroke-width:1.5px
    linkStyle 111 stroke:#691cc4,stroke-width:1.5px
    linkStyle 112 stroke:#1723a1,stroke-width:3px
    linkStyle 113 stroke:#1718a1,stroke-width:1.5px
    linkStyle 114 stroke:#1cc493,stroke-width:1.5px
    linkStyle 115 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 116 stroke:#1723a1,stroke-width:1.5px
    linkStyle 117 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 118 stroke:#a12217,stroke-width:1.5px
    linkStyle 119 stroke:#a1173a,stroke-width:1.5px
    linkStyle 120 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 121 stroke:#8aa117,stroke-width:1.5px
    linkStyle 122 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 123 stroke:#17a166,stroke-width:1.5px
    linkStyle 124 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 125 stroke:#1723a1,stroke-width:1.5px
    linkStyle 126 stroke:#a11773,stroke-width:1.5px
    linkStyle 127 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 128 stroke:#c4841c,stroke-width:1.5px
    linkStyle 129 stroke:#5ca117,stroke-width:1.5px
    linkStyle 130 stroke:#a017a1,stroke-width:1.5px
    linkStyle 131 stroke:#c41c32,stroke-width:1.5px
    linkStyle 132 stroke:#1718a1,stroke-width:1.5px
    linkStyle 133 stroke:#1cc493,stroke-width:1.5px
    linkStyle 134 stroke:#c41c32,stroke-width:1.5px
    linkStyle 135 stroke:#c4bd1c,stroke-width:3px
    linkStyle 136 stroke:#a017a1,stroke-width:1.5px
    linkStyle 137 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 138 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 139 stroke:#c41c32,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-root-root-database"></a>

## root/root-database

Depends directly on 5 and in total on 5 modules.

```mermaid
flowchart TB
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_features_chats_chats_db --> M_features_users_users_db
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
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
    M_base_base_network["base-network<br/><small>base</small>"]
    M_base_base_session["base-session<br/><small>base</small>"]
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_root_root_database["root-database<br/><small>root</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_root_root_di --> M_base_base_network
    M_root_root_di --> M_base_base_session
    M_root_root_di --> M_features_auth_auth_di
    M_root_root_di --> M_features_auth_auth_domain_api
    M_root_root_di --> M_features_chats_chats_di
    M_root_root_di --> M_features_chats_chats_domain_api
    M_root_root_di --> M_features_profile_profile_di
    M_root_root_di --> M_features_status_status_di
    M_root_root_di --> M_features_status_status_domain_api
    M_root_root_di --> M_features_users_users_di
    M_root_root_di --> M_features_users_users_domain_api
    M_root_root_di --> M_infra_infra_sync_impl
    M_root_root_di --> M_root_root_database
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session --> M_core_core_session
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_chats_chats_db --> M_features_users_users_db
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_status_status_presentation_api --> M_core_core_navigation
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:4px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#2ea117,stroke-width:1.5px
    linkStyle 1 stroke:#301cc4,stroke-width:1.5px
    linkStyle 2 stroke:#a11667,stroke-width:1.5px
    linkStyle 3 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 4 stroke:#a11745,stroke-width:1.5px
    linkStyle 5 stroke:#95a117,stroke-width:1.5px
    linkStyle 6 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 7 stroke:#17a12e,stroke-width:1.5px
    linkStyle 8 stroke:#1723a1,stroke-width:1.5px
    linkStyle 9 stroke:#22a116,stroke-width:1.5px
    linkStyle 10 stroke:#c41c32,stroke-width:1.5px
    linkStyle 11 stroke:#a15017,stroke-width:1.5px
    linkStyle 12 stroke:#17a18a,stroke-width:1.5px
    linkStyle 13 stroke:#17a194,stroke-width:1.5px
    linkStyle 14 stroke:#c4841c,stroke-width:1.5px
    linkStyle 15 stroke:#4417a1,stroke-width:1.5px
    linkStyle 16 stroke:#1cc422,stroke-width:1.5px
    linkStyle 17 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 18 stroke:#5ca117,stroke-width:1.5px
    linkStyle 19 stroke:#1718a1,stroke-width:1.5px
    linkStyle 20 stroke:#5ca117,stroke-width:3px
    linkStyle 21 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 22 stroke:#a18a16,stroke-width:1.5px
    linkStyle 23 stroke:#16a139,stroke-width:1.5px
    linkStyle 24 stroke:#7217a1,stroke-width:1.5px
    linkStyle 25 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 26 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 27 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 28 stroke:#c4bd1c,stroke-width:3px
    linkStyle 29 stroke:#c41c32,stroke-width:3px
    linkStyle 30 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 31 stroke:#1645a1,stroke-width:1.5px
    linkStyle 32 stroke:#a11695,stroke-width:1.5px
    linkStyle 33 stroke:#a17e17,stroke-width:1.5px
    linkStyle 34 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 35 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 36 stroke:#c4bd1c,stroke-width:3px
    linkStyle 37 stroke:#c41c32,stroke-width:3px
    linkStyle 38 stroke:#94c41c,stroke-width:1.5px
    linkStyle 39 stroke:#1751a1,stroke-width:1.5px
    linkStyle 40 stroke:#c4bd1c,stroke-width:3px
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
    linkStyle 82 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 83 stroke:#17a194,stroke-width:1.5px
    linkStyle 84 stroke:#c4841c,stroke-width:1.5px
    linkStyle 85 stroke:#a15c16,stroke-width:1.5px
    linkStyle 86 stroke:#c41b23,stroke-width:1.5px
    linkStyle 87 stroke:#1718a1,stroke-width:1.5px
    linkStyle 88 stroke:#c41b23,stroke-width:1.5px
    linkStyle 89 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 90 stroke:#a12217,stroke-width:1.5px
    linkStyle 91 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 92 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 93 stroke:#c41b23,stroke-width:1.5px
    linkStyle 94 stroke:#85c41b,stroke-width:1.5px
    linkStyle 95 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 96 stroke:#17a194,stroke-width:1.5px
    linkStyle 97 stroke:#c4841c,stroke-width:1.5px
    linkStyle 98 stroke:#691cc4,stroke-width:1.5px
    linkStyle 99 stroke:#1723a1,stroke-width:3px
    linkStyle 100 stroke:#1718a1,stroke-width:1.5px
    linkStyle 101 stroke:#1cc493,stroke-width:1.5px
    linkStyle 102 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 103 stroke:#1723a1,stroke-width:1.5px
    linkStyle 104 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 105 stroke:#a12217,stroke-width:1.5px
    linkStyle 106 stroke:#a1173a,stroke-width:1.5px
    linkStyle 107 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 108 stroke:#8aa117,stroke-width:1.5px
    linkStyle 109 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 110 stroke:#17a166,stroke-width:1.5px
    linkStyle 111 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 112 stroke:#1723a1,stroke-width:1.5px
    linkStyle 113 stroke:#a11773,stroke-width:1.5px
    linkStyle 114 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 115 stroke:#c4841c,stroke-width:1.5px
    linkStyle 116 stroke:#5ca117,stroke-width:1.5px
    linkStyle 117 stroke:#a017a1,stroke-width:1.5px
    linkStyle 118 stroke:#c41c32,stroke-width:1.5px
    linkStyle 119 stroke:#1718a1,stroke-width:1.5px
    linkStyle 120 stroke:#1cc493,stroke-width:1.5px
    linkStyle 121 stroke:#c41c32,stroke-width:1.5px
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

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_root_root_navigation["root-navigation<br/><small>root</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_root_root_navigation --> M_core_core_navigation
    M_root_root_navigation --> M_core_core_presentation
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:1.5px
    linkStyle 1 stroke:#a12217,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-features-auth-auth-data"></a>

## features/auth/auth-data

Depends directly on 6 and in total on 6 modules.

```mermaid
flowchart TB
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#c4841c,stroke-width:1.5px
    linkStyle 2 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 3 stroke:#5ca117,stroke-width:1.5px
    linkStyle 4 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-features-auth-auth-di"></a>

## features/auth/auth-di

Depends directly on 3 and in total on 11 modules.

```mermaid
flowchart TB
    M_features_auth_auth_di["auth-di<br/><small>features/auth</small>"]
    M_features_auth_auth_data["auth-data<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:4px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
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

<a id="tree-features-auth-auth-domain-api"></a>

## features/auth/auth-domain-api

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-features-auth-auth-domain-impl"></a>

## features/auth/auth-domain-impl

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_auth_auth_domain_impl["auth-domain-impl<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:4px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1bafc4,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-features-auth-auth-presentation-api"></a>

## features/auth/auth-presentation-api

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-features-auth-auth-presentation-impl"></a>

## features/auth/auth-presentation-impl

Depends directly on 3 and in total on 3 modules.

```mermaid
flowchart TB
    M_features_auth_auth_presentation_impl["auth-presentation-impl<br/><small>features/auth</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_api["auth-presentation-api<br/><small>features/auth</small>"]
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:4px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    linkStyle 0 stroke:#a12217,stroke-width:1.5px
    linkStyle 1 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 2 stroke:#771bc4,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-features-chats-chats-data"></a>

## features/chats/chats-data

Depends directly on 7 and in total on 11 modules.

```mermaid
flowchart TB
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_chats_chats_db --> M_features_users_users_db
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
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

<a id="tree-features-chats-chats-db"></a>

## features/chats/chats-db

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_features_chats_chats_db --> M_features_users_users_db
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:4px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#a017a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-features-chats-chats-di"></a>

## features/chats/chats-di

Depends directly on 4 and in total on 23 modules.

```mermaid
flowchart TB
    M_features_chats_chats_di["chats-di<br/><small>features/chats</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_features_chats_chats_data["chats-data<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_chats_chats_db["chats-db<br/><small>features/chats</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data --> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_chats_chats_db --> M_features_users_users_db
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:4px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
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

<a id="tree-features-chats-chats-domain-api"></a>

## features/chats/chats-domain-api

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:4px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-chats-chats-domain-impl"></a>

## features/chats/chats-domain-impl

Depends directly on 3 and in total on 5 modules.

```mermaid
flowchart TB
    M_features_chats_chats_domain_impl["chats-domain-impl<br/><small>features/chats</small>"]
    M_core_core_download["core-download<br/><small>core</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:4px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7217a1,stroke-width:1.5px
    linkStyle 1 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 2 stroke:#95a117,stroke-width:1.5px
    linkStyle 3 stroke:#c4bd1c,stroke-width:3px
    linkStyle 4 stroke:#c41c32,stroke-width:3px
    linkStyle 5 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-chats-chats-presentation-api"></a>

## features/chats/chats-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-chats-chats-presentation-impl"></a>

## features/chats/chats-presentation-impl

Depends directly on 8 and in total on 11 modules.

```mermaid
flowchart TB
    M_features_chats_chats_presentation_impl["chats-presentation-impl<br/><small>features/chats</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_chats_chats_domain_api["chats-domain-api<br/><small>features/chats</small>"]
    M_features_chats_chats_presentation_api["chats-presentation-api<br/><small>features/chats</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_chats_chats_presentation_impl --> M_core_core_files
    M_features_chats_chats_presentation_impl --> M_core_core_presentation
    M_features_chats_chats_presentation_impl --> M_core_core_ui_filepicker
    M_features_chats_chats_presentation_impl --> M_core_core_ui_media
    M_features_chats_chats_presentation_impl --> M_core_core_ui_permissions
    M_features_chats_chats_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_impl --> M_features_chats_chats_presentation_api
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_chats_chats_domain_api --> M_core_core_domain
    M_features_chats_chats_domain_api --> M_features_users_users_domain_api
    M_features_chats_chats_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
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

<a id="tree-features-profile-profile-data"></a>

## features/profile/profile-data

Depends directly on 6 and in total on 8 modules.

```mermaid
flowchart TB
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 1 stroke:#17a194,stroke-width:1.5px
    linkStyle 2 stroke:#c4841c,stroke-width:1.5px
    linkStyle 3 stroke:#a15c16,stroke-width:1.5px
    linkStyle 4 stroke:#c41b23,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc45a,stroke-width:3px
    linkStyle 7 stroke:#c4841c,stroke-width:3px
    linkStyle 8 stroke:#c41c32,stroke-width:3px
    linkStyle 9 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-db"></a>

## features/profile/profile-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-di"></a>

## features/profile/profile-di

Depends directly on 3 and in total on 16 modules.

```mermaid
flowchart TB
    M_features_profile_profile_di["profile-di<br/><small>features/profile</small>"]
    M_features_profile_profile_data["profile-data<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_profile_profile_db["profile-db<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_profile_profile_data --> M_core_core_files
    M_features_profile_profile_data --> M_core_core_network_fileupload
    M_features_profile_profile_data --> M_core_core_network_http
    M_features_profile_profile_data --> M_features_profile_profile_db
    M_features_profile_profile_data --> M_features_profile_profile_domain_api
    M_features_profile_profile_data --> M_howzapp_common
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_core_core_ui_filepicker --> M_core_core_files
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:4px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 1 stroke:#1645a1,stroke-width:1.5px
    linkStyle 2 stroke:#a11695,stroke-width:1.5px
    linkStyle 3 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 4 stroke:#17a194,stroke-width:1.5px
    linkStyle 5 stroke:#c4841c,stroke-width:1.5px
    linkStyle 6 stroke:#a15c16,stroke-width:1.5px
    linkStyle 7 stroke:#c41b23,stroke-width:1.5px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#c41b23,stroke-width:1.5px
    linkStyle 10 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 11 stroke:#a12217,stroke-width:1.5px
    linkStyle 12 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 13 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 14 stroke:#c41b23,stroke-width:1.5px
    linkStyle 15 stroke:#85c41b,stroke-width:1.5px
    linkStyle 16 stroke:#1cc45a,stroke-width:3px
    linkStyle 17 stroke:#c4841c,stroke-width:3px
    linkStyle 18 stroke:#c41c32,stroke-width:3px
    linkStyle 19 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 20 stroke:#177fa1,stroke-width:3px
    linkStyle 21 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-domain-api"></a>

## features/profile/profile-domain-api

Depends directly on 1 and in total on 2 modules.

```mermaid
flowchart TB
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:4px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c32,stroke-width:3px
    linkStyle 1 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-domain-impl"></a>

## features/profile/profile-domain-impl

Depends directly on 1 and in total on 3 modules.

```mermaid
flowchart TB
    M_features_profile_profile_domain_impl["profile-domain-impl<br/><small>features/profile</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:4px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41b23,stroke-width:1.5px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-presentation-api"></a>

## features/profile/profile-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-profile-profile-presentation-impl"></a>

## features/profile/profile-presentation-impl

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_features_profile_profile_presentation_impl["profile-presentation-impl<br/><small>features/profile</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_features_auth_auth_domain_api["auth-domain-api<br/><small>features/auth</small>"]
    M_features_profile_profile_domain_api["profile-domain-api<br/><small>features/profile</small>"]
    M_features_profile_profile_presentation_api["profile-presentation-api<br/><small>features/profile</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_profile_profile_presentation_impl --> M_core_core_files
    M_features_profile_profile_presentation_impl --> M_core_core_presentation
    M_features_profile_profile_presentation_impl --> M_core_core_ui_filepicker
    M_features_profile_profile_presentation_impl --> M_features_auth_auth_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_impl --> M_features_profile_profile_presentation_api
    M_core_core_ui_filepicker --> M_core_core_files
    M_features_profile_profile_domain_api --> M_features_users_users_domain_api
    M_features_profile_profile_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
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

<a id="tree-features-status-status-data"></a>

## features/status/status-data

Depends directly on 7 and in total on 10 modules.

```mermaid
flowchart TB
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#17a194,stroke-width:1.5px
    linkStyle 2 stroke:#c4841c,stroke-width:1.5px
    linkStyle 3 stroke:#691cc4,stroke-width:1.5px
    linkStyle 4 stroke:#1723a1,stroke-width:3px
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

<a id="tree-features-status-status-db"></a>

## features/status/status-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-features-status-status-di"></a>

## features/status/status-di

Depends directly on 3 and in total on 23 modules.

```mermaid
flowchart TB
    M_features_status_status_di["status-di<br/><small>features/status</small>"]
    M_features_status_status_data["status-data<br/><small>features/status</small>"]
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_features_status_status_db["status-db<br/><small>features/status</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_data --> M_core_core_database
    M_features_status_status_data --> M_core_core_network_fileupload
    M_features_status_status_data --> M_core_core_network_http
    M_features_status_status_data --> M_features_status_status_db
    M_features_status_status_data --> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_infra_infra_sync_api --> M_core_core_domain
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:4px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#a17e17,stroke-width:1.5px
    linkStyle 1 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 2 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 3 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 4 stroke:#17a194,stroke-width:1.5px
    linkStyle 5 stroke:#c4841c,stroke-width:1.5px
    linkStyle 6 stroke:#691cc4,stroke-width:1.5px
    linkStyle 7 stroke:#1723a1,stroke-width:3px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#1cc493,stroke-width:1.5px
    linkStyle 10 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 11 stroke:#1723a1,stroke-width:1.5px
    linkStyle 12 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 13 stroke:#a12217,stroke-width:1.5px
    linkStyle 14 stroke:#a1173a,stroke-width:1.5px
    linkStyle 15 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 16 stroke:#8aa117,stroke-width:1.5px
    linkStyle 17 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 18 stroke:#17a166,stroke-width:1.5px
    linkStyle 19 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 20 stroke:#1723a1,stroke-width:1.5px
    linkStyle 21 stroke:#a11773,stroke-width:1.5px
    linkStyle 22 stroke:#1cc45a,stroke-width:3px
    linkStyle 23 stroke:#c4841c,stroke-width:3px
    linkStyle 24 stroke:#c4bd1c,stroke-width:3px
    linkStyle 25 stroke:#c41c32,stroke-width:3px
    linkStyle 26 stroke:#c4bd1c,stroke-width:3px
    linkStyle 27 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 28 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 29 stroke:#177fa1,stroke-width:3px
    linkStyle 30 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-status-status-domain-api"></a>

## features/status/status-domain-api

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:4px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
    linkStyle 1 stroke:#c41c32,stroke-width:3px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-status-status-domain-impl"></a>

## features/status/status-domain-impl

Depends directly on 2 and in total on 4 modules.

```mermaid
flowchart TB
    M_features_status_status_domain_impl["status-domain-impl<br/><small>features/status</small>"]
    M_core_core_utils["core-utils<br/><small>core</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:4px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 1 stroke:#1723a1,stroke-width:1.5px
    linkStyle 2 stroke:#c4bd1c,stroke-width:3px
    linkStyle 3 stroke:#c41c32,stroke-width:3px
    linkStyle 4 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-status-status-presentation-api"></a>

## features/status/status-presentation-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_status_status_presentation_api --> M_core_core_navigation
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:4px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#177fa1,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-status-status-presentation-impl"></a>

## features/status/status-presentation-impl

Depends directly on 10 and in total on 13 modules.

```mermaid
flowchart TB
    M_features_status_status_presentation_impl["status-presentation-impl<br/><small>features/status</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    M_features_status_status_domain_api["status-domain-api<br/><small>features/status</small>"]
    M_features_status_status_presentation_api["status-presentation-api<br/><small>features/status</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_navigation["core-navigation<br/><small>core</small>"]
    M_features_status_status_presentation_impl --> M_core_core_files
    M_features_status_status_presentation_impl --> M_core_core_presentation
    M_features_status_status_presentation_impl --> M_core_core_ui_camera
    M_features_status_status_presentation_impl --> M_core_core_ui_filepicker
    M_features_status_status_presentation_impl --> M_core_core_ui_media
    M_features_status_status_presentation_impl --> M_core_core_ui_permissions
    M_features_status_status_presentation_impl --> M_core_core_ui_videoeditor
    M_features_status_status_presentation_impl --> M_core_core_ui_voicerecorder
    M_features_status_status_presentation_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_impl --> M_features_status_status_presentation_api
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_status_status_domain_api --> M_core_core_domain
    M_features_status_status_domain_api --> M_features_users_users_domain_api
    M_features_status_status_presentation_api --> M_core_core_navigation
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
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

<a id="tree-features-users-users-data"></a>

## features/users/users-data

Depends directly on 7 and in total on 8 modules.

```mermaid
flowchart TB
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_api --> M_core_core_domain
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:4px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 1 stroke:#c4841c,stroke-width:1.5px
    linkStyle 2 stroke:#5ca117,stroke-width:1.5px
    linkStyle 3 stroke:#a017a1,stroke-width:1.5px
    linkStyle 4 stroke:#c41c32,stroke-width:1.5px
    linkStyle 5 stroke:#1718a1,stroke-width:1.5px
    linkStyle 6 stroke:#1cc493,stroke-width:1.5px
    linkStyle 7 stroke:#c4bd1c,stroke-width:3px
    linkStyle 8 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-users-users-db"></a>

## features/users/users-db

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-features-users-users-di"></a>

## features/users/users-di

Depends directly on 2 and in total on 10 modules.

```mermaid
flowchart TB
    M_features_users_users_di["users-di<br/><small>features/users</small>"]
    M_features_users_users_data["users-data<br/><small>features/users</small>"]
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_core_core_database["core-database<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_features_users_users_db["users-db<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_data --> M_core_core_database
    M_features_users_users_data --> M_core_core_network_http
    M_features_users_users_data --> M_core_core_session
    M_features_users_users_data --> M_features_users_users_db
    M_features_users_users_data --> M_features_users_users_domain_api
    M_features_users_users_data --> M_howzapp_common
    M_features_users_users_data --> M_infra_infra_sync_api
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    M_infra_infra_sync_api --> M_core_core_domain
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:4px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#94c41c,stroke-width:1.5px
    linkStyle 1 stroke:#1751a1,stroke-width:1.5px
    linkStyle 2 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 3 stroke:#c4841c,stroke-width:1.5px
    linkStyle 4 stroke:#5ca117,stroke-width:1.5px
    linkStyle 5 stroke:#a017a1,stroke-width:1.5px
    linkStyle 6 stroke:#c41c32,stroke-width:1.5px
    linkStyle 7 stroke:#1718a1,stroke-width:1.5px
    linkStyle 8 stroke:#1cc493,stroke-width:1.5px
    linkStyle 9 stroke:#c41c32,stroke-width:1.5px
    linkStyle 10 stroke:#c4bd1c,stroke-width:3px
    linkStyle 11 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-users-users-domain-api"></a>

## features/users/users-domain-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:4px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-features-users-users-domain-impl"></a>

## features/users/users-domain-impl

Depends directly on 1 and in total on 2 modules.

```mermaid
flowchart TB
    M_features_users_users_domain_impl["users-domain-impl<br/><small>features/users</small>"]
    M_features_users_users_domain_api["users-domain-api<br/><small>features/users</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_features_users_users_domain_api --> M_core_core_domain
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:4px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c41c32,stroke-width:1.5px
    linkStyle 1 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-infra-infra-sync-api"></a>

## infra/infra-sync-api

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_infra_infra_sync_api --> M_core_core_domain
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:4px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-infra-infra-sync-impl"></a>

## infra/infra-sync-impl

Depends directly on 5 and in total on 7 modules.

```mermaid
flowchart TB
    M_infra_infra_sync_impl["infra-sync-impl<br/><small>infra</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_infra_infra_sync_api["infra-sync-api<br/><small>infra</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_domain["core-domain<br/><small>core</small>"]
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl --> M_infra_infra_sync_api
    M_core_core_network_websockets --> M_core_core_network_http
    M_infra_infra_sync_api --> M_core_core_domain
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:4px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#4417a1,stroke-width:1.5px
    linkStyle 1 stroke:#1cc422,stroke-width:1.5px
    linkStyle 2 stroke:#5ca117,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#1cc493,stroke-width:3px
    linkStyle 5 stroke:#c4841c,stroke-width:3px
    linkStyle 6 stroke:#c4bd1c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-base-base-network"></a>

## base/base-network

Depends directly on 7 and in total on 8 modules.

```mermaid
flowchart TB
    M_base_base_network["base-network<br/><small>base</small>"]
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    M_core_core_network_websockets --> M_core_core_network_http
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:4px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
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

<a id="tree-base-base-session"></a>

## base/base-session

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_base_base_session["base-session<br/><small>base</small>"]
    M_core_core_session["core-session<br/><small>core</small>"]
    M_base_base_session --> M_core_core_session
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:4px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5ca117,stroke-width:3px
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

<a id="tree-core-core-domain"></a>

## core/core-domain

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_domain["core-domain<br/><small>core</small>"]
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-download"></a>

## core/core-download

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_download["core-download<br/><small>core</small>"]
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-files"></a>

## core/core-files

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_files["core-files<br/><small>core</small>"]
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:4px,color:#111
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

<a id="tree-core-core-network-fileupload"></a>

## core/core-network-fileupload

Depends directly on 2 and in total on 2 modules.

```mermaid
flowchart TB
    M_core_core_network_fileupload["core-network-fileupload<br/><small>core</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_fileupload --> M_core_core_files
    M_core_core_network_fileupload --> M_core_core_network_http
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:3px
    linkStyle 1 stroke:#c4841c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-core-core-network-http"></a>

## core/core-network-http

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-network-system"></a>

## core/core-network-system

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_network_system["core-network-system<br/><small>core</small>"]
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-network-websockets"></a>

## core/core-network-websockets

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_core_network_websockets["core-network-websockets<br/><small>core</small>"]
    M_core_core_network_http["core-network-http<br/><small>core</small>"]
    M_core_core_network_websockets --> M_core_core_network_http
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:4px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    linkStyle 0 stroke:#c4841c,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-core-core-presentation"></a>

## core/core-presentation

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_presentation["core-presentation<br/><small>core</small>"]
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-qualifiers"></a>

## core/core-qualifiers

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_qualifiers["core-qualifiers<br/><small>core</small>"]
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-session"></a>

## core/core-session

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_session["core-session<br/><small>core</small>"]
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-camera"></a>

## core/core-ui-camera

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_ui_camera["core-ui-camera<br/><small>core</small>"]
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-filepicker"></a>

## core/core-ui-filepicker

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_core_ui_filepicker["core-ui-filepicker<br/><small>core</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_ui_filepicker --> M_core_core_files
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-media"></a>

## core/core-ui-media

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_ui_media["core-ui-media<br/><small>core</small>"]
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-permissions"></a>

## core/core-ui-permissions

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_core_core_ui_permissions["core-ui-permissions<br/><small>core</small>"]
    M_core_core_files["core-files<br/><small>core</small>"]
    M_core_core_ui_permissions --> M_core_core_files
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:4px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1cc45a,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-videoeditor"></a>

## core/core-ui-videoeditor

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_ui_videoeditor["core-ui-videoeditor<br/><small>core</small>"]
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-ui-voicerecorder"></a>

## core/core-ui-voicerecorder

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_ui_voicerecorder["core-ui-voicerecorder<br/><small>core</small>"]
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-core-core-utils"></a>

## core/core-utils

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_core_core_utils["core-utils<br/><small>core</small>"]
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:4px,color:#111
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

<a id="tree-howzapp-fake-server"></a>

## howzapp-fake-server

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_howzapp_fake_server["howzapp-fake-server<br/><small>howzapp-fake-server</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_howzapp_fake_server --> M_howzapp_common
    style M_howzapp_fake_server fill:#d1eefa,stroke:#1c9ec4,stroke-width:4px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#1718a1,stroke-width:1.5px
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-domain"></a>

## howzapp-new-backend/platform/platform-domain

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-messaging"></a>

## howzapp-new-backend/platform/platform-messaging

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-r2dbc"></a>

## howzapp-new-backend/platform/platform-r2dbc

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-security"></a>

## howzapp-new-backend/platform/platform-security

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-testing"></a>

## howzapp-new-backend/platform/platform-testing

Depends on no other module (a leaf).

```mermaid
flowchart TB
    M_new_backend_platform_platform_testing["platform-testing<br/><small>howzapp-new-backend/platform</small>"]
    style M_new_backend_platform_platform_testing fill:#edd6e1,stroke:#6b2a4a,stroke-width:4px,color:#111
```

[↑ Modules](#modules)

<a id="tree-new-backend-platform-platform-web"></a>

## howzapp-new-backend/platform/platform-web

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-auth-auth-service-app"></a>

## howzapp-new-backend/auth/auth-service-app

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_new_backend_auth_auth_service_app["auth-service-app<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_auth_auth_service_domain["auth-service-domain<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_auth_auth_service_controller["auth-service-controller<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_auth_auth_service_data["auth-service-data<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_controller
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_data
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_web
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_security
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_auth_auth_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_auth_auth_service_controller --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_controller --> M_howzapp_common
    M_new_backend_auth_auth_service_data --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_auth_auth_service_app fill:#efccd8,stroke:#8a0030,stroke-width:4px,color:#111
    style M_new_backend_auth_auth_service_domain fill:#f3e6cc,stroke:#8a5a00,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_controller fill:#e6ccef,stroke:#5a008a,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_data fill:#cce8ef,stroke:#00708a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 1 stroke:#5a008a,stroke-width:1.5px
    linkStyle 2 stroke:#00708a,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 6 stroke:#6b4f2a,stroke-width:3px
    linkStyle 7 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 10 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 11 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 12 stroke:#6b4f2a,stroke-width:3px
    linkStyle 13 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-auth-auth-service-controller"></a>

## howzapp-new-backend/auth/auth-service-controller

Depends directly on 2 and in total on 3 modules.

```mermaid
flowchart TB
    M_new_backend_auth_auth_service_controller["auth-service-controller<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_auth_auth_service_domain["auth-service-domain<br/><small>howzapp-new-backend/auth</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_auth_auth_service_controller --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_controller --> M_howzapp_common
    M_new_backend_auth_auth_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_auth_auth_service_controller fill:#e6ccef,stroke:#5a008a,stroke-width:4px,color:#111
    style M_new_backend_auth_auth_service_domain fill:#f3e6cc,stroke:#8a5a00,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 1 stroke:#1718a1,stroke-width:1.5px
    linkStyle 2 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-auth-auth-service-data"></a>

## howzapp-new-backend/auth/auth-service-data

Depends directly on 3 and in total on 4 modules.

```mermaid
flowchart TB
    M_new_backend_auth_auth_service_data["auth-service-data<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_auth_auth_service_domain["auth-service-domain<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_auth_auth_service_data --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_auth_auth_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_auth_auth_service_data fill:#cce8ef,stroke:#00708a,stroke-width:4px,color:#111
    style M_new_backend_auth_auth_service_domain fill:#f3e6cc,stroke:#8a5a00,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 1 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 2 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 3 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-auth-auth-service-domain"></a>

## howzapp-new-backend/auth/auth-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_auth_auth_service_domain["auth-service-domain<br/><small>howzapp-new-backend/auth</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_auth_auth_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_auth_auth_service_domain fill:#f3e6cc,stroke:#8a5a00,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-gateway-gateway-service-app"></a>

## howzapp-new-backend/gateway/gateway-service-app

Depends directly on 2 and in total on 3 modules.

```mermaid
flowchart TB
    M_new_backend_gateway_gateway_service_app["gateway-service-app<br/><small>howzapp-new-backend/gateway</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_gateway_gateway_service_app --> M_new_backend_platform_platform_web
    M_new_backend_gateway_gateway_service_app --> M_new_backend_platform_platform_security
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_gateway_gateway_service_app fill:#dbe9cc,stroke:#2f6b00,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#6b4f2a,stroke-width:3px
    linkStyle 3 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-user-user-service-app"></a>

## howzapp-new-backend/user/user-service-app

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_new_backend_user_user_service_app["user-service-app<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_user_user_service_domain["user-service-domain<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_user_user_service_controller["user-service-controller<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_user_user_service_data["user-service-data<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_controller
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_data
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_web
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_user_user_service_controller --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_controller --> M_howzapp_common
    M_new_backend_user_user_service_data --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_user_user_service_data --> M_howzapp_common
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_user_user_service_app fill:#efdccc,stroke:#8a3a00,stroke-width:4px,color:#111
    style M_new_backend_user_user_service_domain fill:#e9e9cc,stroke:#6b6b00,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_controller fill:#d4d4ef,stroke:#2a2a8a,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_data fill:#cce9e4,stroke:#006b5a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 1 stroke:#2a2a8a,stroke-width:1.5px
    linkStyle 2 stroke:#006b5a,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 6 stroke:#6b4f2a,stroke-width:3px
    linkStyle 7 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 8 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 9 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 10 stroke:#1718a1,stroke-width:1.5px
    linkStyle 11 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 12 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 13 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 14 stroke:#1718a1,stroke-width:1.5px
    linkStyle 15 stroke:#6b4f2a,stroke-width:3px
    linkStyle 16 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-user-user-service-controller"></a>

## howzapp-new-backend/user/user-service-controller

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_user_user_service_controller["user-service-controller<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_user_user_service_domain["user-service-domain<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_user_user_service_controller --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_controller --> M_howzapp_common
    M_new_backend_user_user_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_user_user_service_controller fill:#d4d4ef,stroke:#2a2a8a,stroke-width:4px,color:#111
    style M_new_backend_user_user_service_domain fill:#e9e9cc,stroke:#6b6b00,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
    linkStyle 5 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-user-user-service-data"></a>

## howzapp-new-backend/user/user-service-data

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_user_user_service_data["user-service-data<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_user_user_service_domain["user-service-domain<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_user_user_service_data --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_user_user_service_data --> M_howzapp_common
    M_new_backend_user_user_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_user_user_service_data fill:#cce9e4,stroke:#006b5a,stroke-width:4px,color:#111
    style M_new_backend_user_user_service_domain fill:#e9e9cc,stroke:#6b6b00,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 1 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 2 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-user-user-service-domain"></a>

## howzapp-new-backend/user/user-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_user_user_service_domain["user-service-domain<br/><small>howzapp-new-backend/user</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_user_user_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_user_user_service_domain fill:#e9e9cc,stroke:#6b6b00,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-conversation-conversation-service-app"></a>

## howzapp-new-backend/conversation/conversation-service-app

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_new_backend_conversation_conversation_service_app["conversation-service-app<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_conversation_conversation_service_domain["conversation-service-domain<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_conversation_conversation_service_controller["conversation-service-controller<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_conversation_conversation_service_data["conversation-service-data<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_controller
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_data
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_web
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_security
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_controller --> M_howzapp_common
    M_new_backend_conversation_conversation_service_data --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_conversation_conversation_service_data --> M_howzapp_common
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_conversation_conversation_service_app fill:#e2cfeb,stroke:#6b0f8a,stroke-width:4px,color:#111
    style M_new_backend_conversation_conversation_service_domain fill:#d8e4ec,stroke:#3a6b8a,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_controller fill:#cce9d8,stroke:#006b2f,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_data fill:#efe6cc,stroke:#8a6b00,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 1 stroke:#006b2f,stroke-width:1.5px
    linkStyle 2 stroke:#8a6b00,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 6 stroke:#6b4f2a,stroke-width:3px
    linkStyle 7 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 8 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 9 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 10 stroke:#1718a1,stroke-width:1.5px
    linkStyle 11 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 12 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 13 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 14 stroke:#1718a1,stroke-width:1.5px
    linkStyle 15 stroke:#6b4f2a,stroke-width:3px
    linkStyle 16 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-conversation-conversation-service-controller"></a>

## howzapp-new-backend/conversation/conversation-service-controller

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_conversation_conversation_service_controller["conversation-service-controller<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_conversation_conversation_service_domain["conversation-service-domain<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_controller --> M_howzapp_common
    M_new_backend_conversation_conversation_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_conversation_conversation_service_controller fill:#cce9d8,stroke:#006b2f,stroke-width:4px,color:#111
    style M_new_backend_conversation_conversation_service_domain fill:#d8e4ec,stroke:#3a6b8a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
    linkStyle 5 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-conversation-conversation-service-data"></a>

## howzapp-new-backend/conversation/conversation-service-data

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_conversation_conversation_service_data["conversation-service-data<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_conversation_conversation_service_domain["conversation-service-domain<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_conversation_conversation_service_data --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_conversation_conversation_service_data --> M_howzapp_common
    M_new_backend_conversation_conversation_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_conversation_conversation_service_data fill:#efe6cc,stroke:#8a6b00,stroke-width:4px,color:#111
    style M_new_backend_conversation_conversation_service_domain fill:#d8e4ec,stroke:#3a6b8a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 1 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 2 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-conversation-conversation-service-domain"></a>

## howzapp-new-backend/conversation/conversation-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_conversation_conversation_service_domain["conversation-service-domain<br/><small>howzapp-new-backend/conversation</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_conversation_conversation_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_conversation_conversation_service_domain fill:#d8e4ec,stroke:#3a6b8a,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-realtime-realtime-service-app"></a>

## howzapp-new-backend/realtime/realtime-service-app

Depends directly on 6 and in total on 8 modules.

```mermaid
flowchart TB
    M_new_backend_realtime_realtime_service_app["realtime-service-app<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_realtime_realtime_service_domain["realtime-service-domain<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_realtime_realtime_service_controller["realtime-service-controller<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_realtime_realtime_service_data["realtime-service-data<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_controller
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_data
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_web
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_security
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_controller --> M_howzapp_common
    M_new_backend_realtime_realtime_service_data --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_realtime_realtime_service_app fill:#ccdcef,stroke:#00478a,stroke-width:4px,color:#111
    style M_new_backend_realtime_realtime_service_domain fill:#efd4e6,stroke:#8a2a6b,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_controller fill:#e4e9cc,stroke:#5a6b00,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_data fill:#d1ebeb,stroke:#2a7a7a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 1 stroke:#5a6b00,stroke-width:1.5px
    linkStyle 2 stroke:#2a7a7a,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 6 stroke:#6b4f2a,stroke-width:3px
    linkStyle 7 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 8 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 9 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 10 stroke:#1718a1,stroke-width:1.5px
    linkStyle 11 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 12 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 13 stroke:#6b4f2a,stroke-width:3px
    linkStyle 14 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-realtime-realtime-service-controller"></a>

## howzapp-new-backend/realtime/realtime-service-controller

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_realtime_realtime_service_controller["realtime-service-controller<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_realtime_realtime_service_domain["realtime-service-domain<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_controller --> M_howzapp_common
    M_new_backend_realtime_realtime_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_realtime_realtime_service_controller fill:#e4e9cc,stroke:#5a6b00,stroke-width:4px,color:#111
    style M_new_backend_realtime_realtime_service_domain fill:#efd4e6,stroke:#8a2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
    linkStyle 5 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-realtime-realtime-service-data"></a>

## howzapp-new-backend/realtime/realtime-service-data

Depends directly on 2 and in total on 3 modules.

```mermaid
flowchart TB
    M_new_backend_realtime_realtime_service_data["realtime-service-data<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_realtime_realtime_service_domain["realtime-service-domain<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_realtime_realtime_service_data --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_realtime_realtime_service_data fill:#d1ebeb,stroke:#2a7a7a,stroke-width:4px,color:#111
    style M_new_backend_realtime_realtime_service_domain fill:#efd4e6,stroke:#8a2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 1 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 2 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-realtime-realtime-service-domain"></a>

## howzapp-new-backend/realtime/realtime-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_realtime_realtime_service_domain["realtime-service-domain<br/><small>howzapp-new-backend/realtime</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_realtime_realtime_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_realtime_realtime_service_domain fill:#efd4e6,stroke:#8a2a6b,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-media-media-service-app"></a>

## howzapp-new-backend/media/media-service-app

Depends directly on 5 and in total on 8 modules.

```mermaid
flowchart TB
    M_new_backend_media_media_service_app["media-service-app<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_media_media_service_domain["media-service-domain<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_media_media_service_controller["media-service-controller<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_media_media_service_data["media-service-data<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_controller
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_data
    M_new_backend_media_media_service_app --> M_new_backend_platform_platform_web
    M_new_backend_media_media_service_app --> M_new_backend_platform_platform_security
    M_new_backend_media_media_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_media_media_service_controller --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_media_media_service_controller --> M_howzapp_common
    M_new_backend_media_media_service_data --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_media_media_service_app fill:#dcebd1,stroke:#4a7a2a,stroke-width:4px,color:#111
    style M_new_backend_media_media_service_domain fill:#ecdfd4,stroke:#7a4a2a,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_controller fill:#efd4d4,stroke:#8a2a2a,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_data fill:#d4e0ec,stroke:#2a5a8a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 1 stroke:#8a2a2a,stroke-width:1.5px
    linkStyle 2 stroke:#2a5a8a,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#6b4f2a,stroke-width:3px
    linkStyle 6 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 7 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 8 stroke:#1718a1,stroke-width:1.5px
    linkStyle 9 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 10 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 11 stroke:#6b4f2a,stroke-width:3px
    linkStyle 12 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-media-media-service-controller"></a>

## howzapp-new-backend/media/media-service-controller

Depends directly on 3 and in total on 4 modules.

```mermaid
flowchart TB
    M_new_backend_media_media_service_controller["media-service-controller<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_media_media_service_domain["media-service-domain<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_media_media_service_controller --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_media_media_service_controller --> M_howzapp_common
    M_new_backend_media_media_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_media_media_service_controller fill:#efd4d4,stroke:#8a2a2a,stroke-width:4px,color:#111
    style M_new_backend_media_media_service_domain fill:#ecdfd4,stroke:#7a4a2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#1718a1,stroke-width:1.5px
    linkStyle 3 stroke:#6b4f2a,stroke-width:3px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-media-media-service-data"></a>

## howzapp-new-backend/media/media-service-data

Depends directly on 2 and in total on 3 modules.

```mermaid
flowchart TB
    M_new_backend_media_media_service_data["media-service-data<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_media_media_service_domain["media-service-domain<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_media_media_service_data --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_media_media_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_media_media_service_data fill:#d4e0ec,stroke:#2a5a8a,stroke-width:4px,color:#111
    style M_new_backend_media_media_service_domain fill:#ecdfd4,stroke:#7a4a2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 1 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 2 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-media-media-service-domain"></a>

## howzapp-new-backend/media/media-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_media_media_service_domain["media-service-domain<br/><small>howzapp-new-backend/media</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_media_media_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_media_media_service_domain fill:#ecdfd4,stroke:#7a4a2a,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-status-status-service-app"></a>

## howzapp-new-backend/status/status-service-app

Depends directly on 6 and in total on 9 modules.

```mermaid
flowchart TB
    M_new_backend_status_status_service_app["status-service-app<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_status_status_service_domain["status-service-domain<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_status_status_service_controller["status-service-controller<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_status_status_service_data["status-service-data<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_platform_platform_web["platform-web<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_controller
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_data
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_web
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_security
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_status_status_service_controller --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_controller --> M_howzapp_common
    M_new_backend_status_status_service_data --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_status_status_service_data --> M_howzapp_common
    M_new_backend_platform_platform_web --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_status_status_service_app fill:#efccdb,stroke:#8a003a,stroke-width:4px,color:#111
    style M_new_backend_status_status_service_domain fill:#e0d8ef,stroke:#5a3a8a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_controller fill:#d6efe0,stroke:#3a8a5a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_data fill:#efe0d6,stroke:#8a5a3a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 1 stroke:#3a8a5a,stroke-width:1.5px
    linkStyle 2 stroke:#8a5a3a,stroke-width:1.5px
    linkStyle 3 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 4 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 5 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 6 stroke:#6b4f2a,stroke-width:3px
    linkStyle 7 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 8 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 9 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 10 stroke:#1718a1,stroke-width:1.5px
    linkStyle 11 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 12 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 13 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 14 stroke:#1718a1,stroke-width:1.5px
    linkStyle 15 stroke:#6b4f2a,stroke-width:3px
    linkStyle 16 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-status-status-service-controller"></a>

## howzapp-new-backend/status/status-service-controller

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_status_status_service_controller["status-service-controller<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_status_status_service_domain["status-service-domain<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_platform_platform_security["platform-security<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_status_status_service_controller --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_controller --> M_howzapp_common
    M_new_backend_status_status_service_domain --> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_security --> M_new_backend_platform_platform_domain
    style M_new_backend_status_status_service_controller fill:#d6efe0,stroke:#3a8a5a,stroke-width:4px,color:#111
    style M_new_backend_status_status_service_domain fill:#e0d8ef,stroke:#5a3a8a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 1 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 2 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
    linkStyle 5 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-status-status-service-data"></a>

## howzapp-new-backend/status/status-service-data

Depends directly on 4 and in total on 5 modules.

```mermaid
flowchart TB
    M_new_backend_status_status_service_data["status-service-data<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_status_status_service_domain["status-service-domain<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_platform_platform_messaging["platform-messaging<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_platform_platform_r2dbc["platform-r2dbc<br/><small>howzapp-new-backend/platform</small>"]
    M_howzapp_common["howzapp-common<br/><small>howzapp-common</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_status_status_service_data --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_status_status_service_data --> M_howzapp_common
    M_new_backend_status_status_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_status_status_service_data fill:#efe0d6,stroke:#8a5a3a,stroke-width:4px,color:#111
    style M_new_backend_status_status_service_domain fill:#e0d8ef,stroke:#5a3a8a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 1 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 2 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 3 stroke:#1718a1,stroke-width:1.5px
    linkStyle 4 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)

<a id="tree-new-backend-status-status-service-domain"></a>

## howzapp-new-backend/status/status-service-domain

Depends directly on 1 and in total on 1 module.

```mermaid
flowchart TB
    M_new_backend_status_status_service_domain["status-service-domain<br/><small>howzapp-new-backend/status</small>"]
    M_new_backend_platform_platform_domain["platform-domain<br/><small>howzapp-new-backend/platform</small>"]
    M_new_backend_status_status_service_domain --> M_new_backend_platform_platform_domain
    style M_new_backend_status_status_service_domain fill:#e0d8ef,stroke:#5a3a8a,stroke-width:4px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    linkStyle 0 stroke:#6b4f2a,stroke-width:3px
```

[↑ Modules](#modules)
