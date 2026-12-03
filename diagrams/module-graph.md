# Module graph (Kotlin Toolchain)

All 63 active modules of [`project.yaml`](../project.yaml) and the 141 dependencies between them, top-down, each module
in a box for its parent folder (`howzapp-frontend/…`): `app` → `shared` → `root` → `feature` (auth, chats, profile, status, users) →
`infra` / `base` → `core` (top-level modules, `core/network`, `core/ui`), plus `howzapp-common`.

- **Colours:** every module has its own colour (border; the fill is a light tint of it). Every arrow has the colour of
  the module it points to, so all arrows into a module share its colour.
- `A --> B`: module A depends on module B (a relative-path entry in A's `module.yaml` `dependencies:`).
- `A ==> B` (thick): the same with `exported`, so B is also visible to everything that depends on A.
- Library dependencies (`$libs.*`, `$compose.*`) and the commented-out `howzapp-backend/*` modules are not shown.
  Boxes with many modules are laid out in rows of three (invisible layout links, not dependencies).
- The drawing is wide; zoom in to follow an arrow. Update it when modules or their dependencies change — `linkStyle`
  numbers count every link in order (the invisible ones first), so renumber them when links are added or removed.

```mermaid
%%{init: {"flowchart": {"nodeSpacing": 14, "rankSpacing": 60, "curve": "basis"}}}%%
flowchart TB
    subgraph G_app["app"]
        M_app_androidApp["androidApp"]
        M_app_desktopApp["desktopApp"]
        M_app_iosApp["iosApp"]
    end
    subgraph G_shared["shared"]
        M_shared["shared"]
    end
    subgraph G_root["root"]
        M_root_root_database["root-database"]
        M_root_root_di["root-di"]
        M_root_root_navigation["root-navigation"]
    end
    subgraph G_feature["feature"]
        subgraph G_feature_auth["feature/auth"]
            M_feature_auth_auth_data["auth-data"]
            M_feature_auth_auth_di["auth-di"]
            M_feature_auth_domain_auth_domain_api["auth-domain-api"]
            M_feature_auth_domain_auth_domain_impl["auth-domain-impl"]
            M_feature_auth_presentation_auth_presentation_api["auth-presentation-api"]
            M_feature_auth_presentation_auth_presentation_impl["auth-presentation-impl"]
            M_feature_auth_auth_data ~~~ M_feature_auth_domain_auth_domain_impl
            M_feature_auth_auth_di ~~~ M_feature_auth_presentation_auth_presentation_api
        end
        subgraph G_feature_chats["feature/chats"]
            M_feature_chats_chats_db["chats-db"]
            M_feature_chats_chats_di["chats-di"]
            M_feature_chats_data["data"]
            M_feature_chats_domain_chats_domain_api["chats-domain-api"]
            M_feature_chats_domain_chats_domain_impl["chats-domain-impl"]
            M_feature_chats_presentation_chats_presentation_api["chats-presentation-api"]
            M_feature_chats_presentation_chats_presentation_impl["chats-presentation-impl"]
            M_feature_chats_chats_db ~~~ M_feature_chats_domain_chats_domain_api
            M_feature_chats_data ~~~ M_feature_chats_presentation_chats_presentation_api
        end
        subgraph G_feature_profile["feature/profile"]
            M_feature_profile_domain_profile_domain_api["profile-domain-api"]
            M_feature_profile_domain_profile_domain_impl["profile-domain-impl"]
            M_feature_profile_presentation_profile_presentation_api["profile-presentation-api"]
            M_feature_profile_presentation_profile_presentation_impl["profile-presentation-impl"]
            M_feature_profile_profile_data["profile-data"]
            M_feature_profile_profile_db["profile-db"]
            M_feature_profile_profile_di["profile-di"]
            M_feature_profile_domain_profile_domain_impl ~~~ M_feature_profile_profile_data
            M_feature_profile_presentation_profile_presentation_api ~~~ M_feature_profile_profile_db
        end
        subgraph G_feature_status["feature/status"]
            M_feature_status_domain_status_domain_api["status-domain-api"]
            M_feature_status_domain_status_domain_impl["status-domain-impl"]
            M_feature_status_presentation_status_presentation_api["status-presentation-api"]
            M_feature_status_presentation_status_presentation_impl["status-presentation-impl"]
            M_feature_status_status_data["status-data"]
            M_feature_status_status_db["status-db"]
            M_feature_status_status_di["status-di"]
            M_feature_status_domain_status_domain_impl ~~~ M_feature_status_status_data
            M_feature_status_presentation_status_presentation_api ~~~ M_feature_status_status_db
        end
        subgraph G_feature_users["feature/users"]
            M_feature_users_domain_users_domain_api["users-domain-api"]
            M_feature_users_domain_users_domain_impl["users-domain-impl"]
            M_feature_users_users_data["users-data"]
            M_feature_users_users_db["users-db"]
            M_feature_users_users_di["users-di"]
            M_feature_users_domain_users_domain_api ~~~ M_feature_users_users_db
        end
    end
    subgraph G_infra["infra"]
        subgraph G_infra_sync["infra/sync"]
            M_infra_sync_sync_api["sync-api"]
            M_infra_sync_sync_impl["sync-impl"]
        end
    end
    subgraph G_base["base"]
        M_base_base_session["base-session"]
        M_base_network["network"]
    end
    subgraph G_core["core"]
        M_core_core_database["core-database"]
        M_core_core_navigation["core-navigation"]
        M_core_domain["domain"]
        M_core_download["download"]
        M_core_files["files"]
        M_core_presentation["presentation"]
        M_core_qualifiers["qualifiers"]
        M_core_session["session"]
        M_core_utils["utils"]
        M_core_core_database ~~~ M_core_download
        M_core_core_navigation ~~~ M_core_files
        M_core_domain ~~~ M_core_presentation
        M_core_download ~~~ M_core_qualifiers
        M_core_files ~~~ M_core_session
        M_core_presentation ~~~ M_core_utils
        subgraph G_core_network["core/network"]
            M_core_network_fileupload["fileupload"]
            M_core_network_http["http"]
            M_core_network_system["system"]
            M_core_network_websockets["websockets"]
            M_core_network_fileupload ~~~ M_core_network_websockets
        end
        subgraph G_core_ui["core/ui"]
            M_core_ui_camera["camera"]
            M_core_ui_filepicker["filepicker"]
            M_core_ui_media["media"]
            M_core_ui_permissions["permissions"]
            M_core_ui_videoeditor["videoeditor"]
            M_core_ui_voicerecorder["voicerecorder"]
            M_core_ui_camera ~~~ M_core_ui_permissions
            M_core_ui_filepicker ~~~ M_core_ui_videoeditor
            M_core_ui_media ~~~ M_core_ui_voicerecorder
        end
    end
    subgraph G_howzapp_common["howzapp-common"]
        M_howzapp_common["howzapp-common"]
    end
    M_app_androidApp --> M_shared
    M_app_desktopApp --> M_shared
    M_app_iosApp --> M_shared
    M_base_base_session ==> M_core_session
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
    M_core_ui_filepicker --> M_core_files
    M_core_ui_permissions --> M_core_files
    M_feature_auth_auth_data --> M_core_core_database
    M_feature_auth_auth_data --> M_core_network_http
    M_feature_auth_auth_data --> M_core_qualifiers
    M_feature_auth_auth_data --> M_core_session
    M_feature_auth_auth_data --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_auth_data --> M_howzapp_common
    M_feature_auth_auth_di --> M_feature_auth_auth_data
    M_feature_auth_auth_di --> M_feature_auth_domain_auth_domain_impl
    M_feature_auth_auth_di --> M_feature_auth_presentation_auth_presentation_impl
    M_feature_auth_domain_auth_domain_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_core_presentation
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_domain_auth_domain_api
    M_feature_auth_presentation_auth_presentation_impl --> M_feature_auth_presentation_auth_presentation_api
    M_feature_chats_chats_db --> M_feature_users_users_db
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
    M_feature_chats_domain_chats_domain_api ==> M_core_domain
    M_feature_chats_domain_chats_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_chats_domain_chats_domain_impl --> M_core_download
    M_feature_chats_domain_chats_domain_impl --> M_core_utils
    M_feature_chats_domain_chats_domain_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_api ==> M_core_core_navigation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_files
    M_feature_chats_presentation_chats_presentation_impl --> M_core_presentation
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_filepicker
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_media
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_permissions
    M_feature_chats_presentation_chats_presentation_impl --> M_core_ui_voicerecorder
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_domain_chats_domain_api
    M_feature_chats_presentation_chats_presentation_impl --> M_feature_chats_presentation_chats_presentation_api
    M_feature_profile_domain_profile_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_profile_domain_profile_domain_impl --> M_feature_profile_domain_profile_domain_api
    M_feature_profile_presentation_profile_presentation_api ==> M_core_core_navigation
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
    M_feature_profile_profile_di --> M_feature_profile_domain_profile_domain_impl
    M_feature_profile_profile_di --> M_feature_profile_presentation_profile_presentation_impl
    M_feature_profile_profile_di --> M_feature_profile_profile_data
    M_feature_status_domain_status_domain_api ==> M_core_domain
    M_feature_status_domain_status_domain_api ==> M_feature_users_domain_users_domain_api
    M_feature_status_domain_status_domain_impl --> M_core_utils
    M_feature_status_domain_status_domain_impl --> M_feature_status_domain_status_domain_api
    M_feature_status_presentation_status_presentation_api ==> M_core_core_navigation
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
    M_feature_status_status_di --> M_feature_status_domain_status_domain_impl
    M_feature_status_status_di --> M_feature_status_presentation_status_presentation_impl
    M_feature_status_status_di --> M_feature_status_status_data
    M_feature_users_domain_users_domain_api ==> M_core_domain
    M_feature_users_domain_users_domain_impl --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_core_core_database
    M_feature_users_users_data --> M_core_network_http
    M_feature_users_users_data --> M_core_session
    M_feature_users_users_data --> M_feature_users_domain_users_domain_api
    M_feature_users_users_data --> M_feature_users_users_db
    M_feature_users_users_data --> M_howzapp_common
    M_feature_users_users_data --> M_infra_sync_sync_api
    M_feature_users_users_di --> M_feature_users_domain_users_domain_impl
    M_feature_users_users_di --> M_feature_users_users_data
    M_infra_sync_sync_api ==> M_core_domain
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
    M_shared --> M_feature_auth_domain_auth_domain_api
    M_shared --> M_feature_auth_presentation_auth_presentation_api
    M_shared --> M_feature_chats_presentation_chats_presentation_api
    M_shared --> M_feature_profile_presentation_profile_presentation_api
    M_shared --> M_feature_status_presentation_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    %% Module colours: border = module colour, fill = a light tint of it
    style M_app_androidApp fill:#fad1d1,stroke:#a11717,stroke-width:2px,color:#111
    style M_app_desktopApp fill:#d1ddfa,stroke:#1c4dc4,stroke-width:2px,color:#111
    style M_app_iosApp fill:#e9fad1,stroke:#67a117,stroke-width:2px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_feature_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_feature_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_feature_auth_domain_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_feature_auth_presentation_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_feature_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_feature_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_feature_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_feature_chats_domain_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_feature_chats_presentation_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_feature_profile_domain_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_feature_profile_presentation_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_feature_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_feature_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_feature_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_feature_status_domain_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_feature_status_presentation_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_feature_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_feature_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_feature_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_feature_users_domain_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_feature_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_feature_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_feature_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_infra_sync_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_infra_sync_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    %% Each arrow takes the colour of the module it points to (its destination)
    linkStyle 19 stroke:#c41caf,stroke-width:1.5px
    linkStyle 20 stroke:#c41caf,stroke-width:1.5px
    linkStyle 21 stroke:#c41caf,stroke-width:1.5px
    linkStyle 22 stroke:#5ca117,stroke-width:3px
    linkStyle 23 stroke:#17a194,stroke-width:1.5px
    linkStyle 24 stroke:#c4841c,stroke-width:1.5px
    linkStyle 25 stroke:#4417a1,stroke-width:1.5px
    linkStyle 26 stroke:#1cc422,stroke-width:1.5px
    linkStyle 27 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 28 stroke:#5ca117,stroke-width:1.5px
    linkStyle 29 stroke:#1718a1,stroke-width:1.5px
    linkStyle 30 stroke:#1cc45a,stroke-width:3px
    linkStyle 31 stroke:#c4841c,stroke-width:3px
    linkStyle 32 stroke:#c4841c,stroke-width:3px
    linkStyle 33 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 34 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 35 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 36 stroke:#c4841c,stroke-width:1.5px
    linkStyle 37 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 38 stroke:#5ca117,stroke-width:1.5px
    linkStyle 39 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 40 stroke:#1718a1,stroke-width:1.5px
    linkStyle 41 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 42 stroke:#a18a16,stroke-width:1.5px
    linkStyle 43 stroke:#16a139,stroke-width:1.5px
    linkStyle 44 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 45 stroke:#a12217,stroke-width:1.5px
    linkStyle 46 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 47 stroke:#771bc4,stroke-width:1.5px
    linkStyle 48 stroke:#a017a1,stroke-width:1.5px
    linkStyle 49 stroke:#7217a1,stroke-width:1.5px
    linkStyle 50 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 51 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 52 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 53 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 54 stroke:#17a194,stroke-width:1.5px
    linkStyle 55 stroke:#c4841c,stroke-width:1.5px
    linkStyle 56 stroke:#23c41c,stroke-width:1.5px
    linkStyle 57 stroke:#95a117,stroke-width:3px
    linkStyle 58 stroke:#1718a1,stroke-width:1.5px
    linkStyle 59 stroke:#1cc493,stroke-width:1.5px
    linkStyle 60 stroke:#c4bd1c,stroke-width:3px
    linkStyle 61 stroke:#c41c32,stroke-width:3px
    linkStyle 62 stroke:#7217a1,stroke-width:1.5px
    linkStyle 63 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 64 stroke:#95a117,stroke-width:1.5px
    linkStyle 65 stroke:#177fa1,stroke-width:3px
    linkStyle 66 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 67 stroke:#a12217,stroke-width:1.5px
    linkStyle 68 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 69 stroke:#8aa117,stroke-width:1.5px
    linkStyle 70 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 71 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 72 stroke:#95a117,stroke-width:1.5px
    linkStyle 73 stroke:#17a15c,stroke-width:1.5px
    linkStyle 74 stroke:#c41c32,stroke-width:3px
    linkStyle 75 stroke:#c41b23,stroke-width:1.5px
    linkStyle 76 stroke:#177fa1,stroke-width:3px
    linkStyle 77 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 78 stroke:#a12217,stroke-width:1.5px
    linkStyle 79 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 80 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 81 stroke:#c41b23,stroke-width:1.5px
    linkStyle 82 stroke:#85c41b,stroke-width:1.5px
    linkStyle 83 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 84 stroke:#17a194,stroke-width:1.5px
    linkStyle 85 stroke:#c4841c,stroke-width:1.5px
    linkStyle 86 stroke:#c41b23,stroke-width:1.5px
    linkStyle 87 stroke:#a15c16,stroke-width:1.5px
    linkStyle 88 stroke:#1718a1,stroke-width:1.5px
    linkStyle 89 stroke:#1645a1,stroke-width:1.5px
    linkStyle 90 stroke:#a11695,stroke-width:1.5px
    linkStyle 91 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 92 stroke:#c4bd1c,stroke-width:3px
    linkStyle 93 stroke:#c41c32,stroke-width:3px
    linkStyle 94 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 95 stroke:#1723a1,stroke-width:1.5px
    linkStyle 96 stroke:#177fa1,stroke-width:3px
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
    linkStyle 114 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 115 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 116 stroke:#a17e17,stroke-width:1.5px
    linkStyle 117 stroke:#c4bd1c,stroke-width:3px
    linkStyle 118 stroke:#c41c32,stroke-width:1.5px
    linkStyle 119 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 120 stroke:#c4841c,stroke-width:1.5px
    linkStyle 121 stroke:#5ca117,stroke-width:1.5px
    linkStyle 122 stroke:#c41c32,stroke-width:1.5px
    linkStyle 123 stroke:#a017a1,stroke-width:1.5px
    linkStyle 124 stroke:#1718a1,stroke-width:1.5px
    linkStyle 125 stroke:#1cc493,stroke-width:1.5px
    linkStyle 126 stroke:#1751a1,stroke-width:1.5px
    linkStyle 127 stroke:#94c41c,stroke-width:1.5px
    linkStyle 128 stroke:#c4bd1c,stroke-width:3px
    linkStyle 129 stroke:#4417a1,stroke-width:1.5px
    linkStyle 130 stroke:#1cc422,stroke-width:1.5px
    linkStyle 131 stroke:#5ca117,stroke-width:1.5px
    linkStyle 132 stroke:#1718a1,stroke-width:1.5px
    linkStyle 133 stroke:#1cc493,stroke-width:3px
    linkStyle 134 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 135 stroke:#23c41c,stroke-width:1.5px
    linkStyle 136 stroke:#a15c16,stroke-width:1.5px
    linkStyle 137 stroke:#691cc4,stroke-width:1.5px
    linkStyle 138 stroke:#a017a1,stroke-width:1.5px
    linkStyle 139 stroke:#301cc4,stroke-width:1.5px
    linkStyle 140 stroke:#2ea117,stroke-width:1.5px
    linkStyle 141 stroke:#a11667,stroke-width:1.5px
    linkStyle 142 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 143 stroke:#a11745,stroke-width:1.5px
    linkStyle 144 stroke:#95a117,stroke-width:1.5px
    linkStyle 145 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 146 stroke:#1723a1,stroke-width:1.5px
    linkStyle 147 stroke:#17a12e,stroke-width:1.5px
    linkStyle 148 stroke:#c41c32,stroke-width:1.5px
    linkStyle 149 stroke:#22a116,stroke-width:1.5px
    linkStyle 150 stroke:#a15017,stroke-width:1.5px
    linkStyle 151 stroke:#17a18a,stroke-width:1.5px
    linkStyle 152 stroke:#177fa1,stroke-width:1.5px
    linkStyle 153 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 154 stroke:#771bc4,stroke-width:1.5px
    linkStyle 155 stroke:#17a15c,stroke-width:1.5px
    linkStyle 156 stroke:#85c41b,stroke-width:1.5px
    linkStyle 157 stroke:#a11773,stroke-width:1.5px
    linkStyle 158 stroke:#c4771c,stroke-width:1.5px
    linkStyle 159 stroke:#3917a1,stroke-width:1.5px
```
