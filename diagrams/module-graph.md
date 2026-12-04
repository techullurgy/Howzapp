# Module graph (Kotlin Toolchain)

All 95 active modules of [`project.yaml`](../project.yaml) and the 229 dependencies between them, top-down, each module
in a box for its parent folder (`howzapp-frontend/…`): `app` → `shared` → `root` → `features` (auth, chats, profile, status, users) →
`infra` / `base` → `core`, plus `howzapp-common` and `howzapp-fake-server` (the in-memory dev backend, which uses only
`howzapp-common`), and the new Spring Boot backend `howzapp-new-backend` (`platform`, the `auth`, `user` and
`conversation` services, the `gateway`).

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
    subgraph G_features["features"]
        subgraph G_features_auth["features/auth"]
            M_features_auth_auth_data["auth-data"]
            M_features_auth_auth_di["auth-di"]
            M_features_auth_auth_domain_api["auth-domain-api"]
            M_features_auth_auth_domain_impl["auth-domain-impl"]
            M_features_auth_auth_presentation_api["auth-presentation-api"]
            M_features_auth_auth_presentation_impl["auth-presentation-impl"]
            M_features_auth_auth_data ~~~ M_features_auth_auth_domain_impl
            M_features_auth_auth_di ~~~ M_features_auth_auth_presentation_api
        end
        subgraph G_features_chats["features/chats"]
            M_features_chats_chats_data["chats-data"]
            M_features_chats_chats_db["chats-db"]
            M_features_chats_chats_di["chats-di"]
            M_features_chats_chats_domain_api["chats-domain-api"]
            M_features_chats_chats_domain_impl["chats-domain-impl"]
            M_features_chats_chats_presentation_api["chats-presentation-api"]
            M_features_chats_chats_presentation_impl["chats-presentation-impl"]
            M_features_chats_chats_db ~~~ M_features_chats_chats_domain_impl
            M_features_chats_chats_di ~~~ M_features_chats_chats_presentation_api
        end
        subgraph G_features_profile["features/profile"]
            M_features_profile_profile_data["profile-data"]
            M_features_profile_profile_db["profile-db"]
            M_features_profile_profile_di["profile-di"]
            M_features_profile_profile_domain_api["profile-domain-api"]
            M_features_profile_profile_domain_impl["profile-domain-impl"]
            M_features_profile_profile_presentation_api["profile-presentation-api"]
            M_features_profile_profile_presentation_impl["profile-presentation-impl"]
            M_features_profile_profile_db ~~~ M_features_profile_profile_domain_impl
            M_features_profile_profile_di ~~~ M_features_profile_profile_presentation_api
        end
        subgraph G_features_status["features/status"]
            M_features_status_status_data["status-data"]
            M_features_status_status_db["status-db"]
            M_features_status_status_di["status-di"]
            M_features_status_status_domain_api["status-domain-api"]
            M_features_status_status_domain_impl["status-domain-impl"]
            M_features_status_status_presentation_api["status-presentation-api"]
            M_features_status_status_presentation_impl["status-presentation-impl"]
            M_features_status_status_db ~~~ M_features_status_status_domain_impl
            M_features_status_status_di ~~~ M_features_status_status_presentation_api
        end
        subgraph G_features_users["features/users"]
            M_features_users_users_data["users-data"]
            M_features_users_users_db["users-db"]
            M_features_users_users_di["users-di"]
            M_features_users_users_domain_api["users-domain-api"]
            M_features_users_users_domain_impl["users-domain-impl"]
            M_features_users_users_db ~~~ M_features_users_users_domain_impl
        end
    end
    subgraph G_infra["infra"]
        M_infra_infra_sync_api["infra-sync-api"]
        M_infra_infra_sync_impl["infra-sync-impl"]
    end
    subgraph G_base["base"]
        M_base_base_network["base-network"]
        M_base_base_session["base-session"]
    end
    subgraph G_core["core"]
        M_core_core_database["core-database"]
        M_core_core_domain["core-domain"]
        M_core_core_download["core-download"]
        M_core_core_files["core-files"]
        M_core_core_navigation["core-navigation"]
        M_core_core_network_fileupload["core-network-fileupload"]
        M_core_core_network_http["core-network-http"]
        M_core_core_network_system["core-network-system"]
        M_core_core_network_websockets["core-network-websockets"]
        M_core_core_presentation["core-presentation"]
        M_core_core_qualifiers["core-qualifiers"]
        M_core_core_session["core-session"]
        M_core_core_ui_camera["core-ui-camera"]
        M_core_core_ui_filepicker["core-ui-filepicker"]
        M_core_core_ui_media["core-ui-media"]
        M_core_core_ui_permissions["core-ui-permissions"]
        M_core_core_ui_videoeditor["core-ui-videoeditor"]
        M_core_core_ui_voicerecorder["core-ui-voicerecorder"]
        M_core_core_utils["core-utils"]
        M_core_core_database ~~~ M_core_core_files
        M_core_core_domain ~~~ M_core_core_navigation
        M_core_core_download ~~~ M_core_core_network_fileupload
        M_core_core_files ~~~ M_core_core_network_http
        M_core_core_navigation ~~~ M_core_core_network_system
        M_core_core_network_fileupload ~~~ M_core_core_network_websockets
        M_core_core_network_http ~~~ M_core_core_presentation
        M_core_core_network_system ~~~ M_core_core_qualifiers
        M_core_core_network_websockets ~~~ M_core_core_session
        M_core_core_presentation ~~~ M_core_core_ui_camera
        M_core_core_qualifiers ~~~ M_core_core_ui_filepicker
        M_core_core_session ~~~ M_core_core_ui_media
        M_core_core_ui_camera ~~~ M_core_core_ui_permissions
        M_core_core_ui_filepicker ~~~ M_core_core_ui_videoeditor
        M_core_core_ui_media ~~~ M_core_core_ui_voicerecorder
        M_core_core_ui_permissions ~~~ M_core_core_utils
    end
    subgraph G_howzapp_common["howzapp-common"]
        M_howzapp_common["howzapp-common"]
    end
    subgraph G_howzapp_fake_server["howzapp-fake-server"]
        M_howzapp_fake_server["howzapp-fake-server"]
    end
    subgraph G_new_backend["howzapp-new-backend"]
        subgraph G_new_backend_platform["howzapp-new-backend/platform"]
            M_new_backend_platform_platform_domain["platform-domain"]
            M_new_backend_platform_platform_messaging["platform-messaging"]
            M_new_backend_platform_platform_r2dbc["platform-r2dbc"]
            M_new_backend_platform_platform_security["platform-security"]
            M_new_backend_platform_platform_testing["platform-testing"]
            M_new_backend_platform_platform_web["platform-web"]
        end
        subgraph G_new_backend_auth["howzapp-new-backend/auth"]
            M_new_backend_auth_auth_service_app["auth-service-app"]
            M_new_backend_auth_auth_service_controller["auth-service-controller"]
            M_new_backend_auth_auth_service_data["auth-service-data"]
            M_new_backend_auth_auth_service_domain["auth-service-domain"]
        end
        subgraph G_new_backend_gateway["howzapp-new-backend/gateway"]
            M_new_backend_gateway_gateway_service_app["gateway-service-app"]
        end
        subgraph G_new_backend_user["howzapp-new-backend/user"]
            M_new_backend_user_user_service_app["user-service-app"]
            M_new_backend_user_user_service_controller["user-service-controller"]
            M_new_backend_user_user_service_data["user-service-data"]
            M_new_backend_user_user_service_domain["user-service-domain"]
        end
        subgraph G_new_backend_conversation["howzapp-new-backend/conversation"]
            M_new_backend_conversation_conversation_service_app["conversation-service-app"]
            M_new_backend_conversation_conversation_service_controller["conversation-service-controller"]
            M_new_backend_conversation_conversation_service_data["conversation-service-data"]
            M_new_backend_conversation_conversation_service_domain["conversation-service-domain"]
        end
        subgraph G_new_backend_realtime["howzapp-new-backend/realtime"]
            M_new_backend_realtime_realtime_service_app["realtime-service-app"]
            M_new_backend_realtime_realtime_service_controller["realtime-service-controller"]
            M_new_backend_realtime_realtime_service_data["realtime-service-data"]
            M_new_backend_realtime_realtime_service_domain["realtime-service-domain"]
        end
        subgraph G_new_backend_media["howzapp-new-backend/media"]
            M_new_backend_media_media_service_app["media-service-app"]
            M_new_backend_media_media_service_controller["media-service-controller"]
            M_new_backend_media_media_service_data["media-service-data"]
            M_new_backend_media_media_service_domain["media-service-domain"]
        end
        subgraph G_new_backend_status["howzapp-new-backend/status"]
            M_new_backend_status_status_service_app["status-service-app"]
            M_new_backend_status_status_service_controller["status-service-controller"]
            M_new_backend_status_status_service_data["status-service-data"]
            M_new_backend_status_status_service_domain["status-service-domain"]
        end
    end
    M_app_androidApp --> M_shared
    M_app_desktopApp --> M_shared
    M_app_iosApp --> M_shared
    M_base_base_network --> M_core_core_network_fileupload
    M_base_base_network --> M_core_core_network_http
    M_base_base_network --> M_core_core_network_system
    M_base_base_network --> M_core_core_network_websockets
    M_base_base_network --> M_core_core_qualifiers
    M_base_base_network --> M_core_core_session
    M_base_base_network --> M_howzapp_common
    M_base_base_session ==> M_core_core_session
    M_core_core_network_fileupload ==> M_core_core_files
    M_core_core_network_fileupload ==> M_core_core_network_http
    M_core_core_network_websockets ==> M_core_core_network_http
    M_core_core_ui_filepicker --> M_core_core_files
    M_core_core_ui_permissions --> M_core_core_files
    M_features_auth_auth_data --> M_core_core_database
    M_features_auth_auth_data --> M_core_core_network_http
    M_features_auth_auth_data --> M_core_core_qualifiers
    M_features_auth_auth_data --> M_core_core_session
    M_features_auth_auth_data --> M_features_auth_auth_domain_api
    M_features_auth_auth_data --> M_howzapp_common
    M_features_auth_auth_di --> M_features_auth_auth_data
    M_features_auth_auth_di --> M_features_auth_auth_domain_impl
    M_features_auth_auth_di --> M_features_auth_auth_presentation_impl
    M_features_auth_auth_domain_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_core_core_presentation
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_domain_api
    M_features_auth_auth_presentation_impl --> M_features_auth_auth_presentation_api
    M_features_chats_chats_data --> M_core_core_database
    M_features_chats_chats_data --> M_core_core_network_fileupload
    M_features_chats_chats_data --> M_core_core_network_http
    M_features_chats_chats_data --> M_features_chats_chats_db
    M_features_chats_chats_data ==> M_features_chats_chats_domain_api
    M_features_chats_chats_data --> M_howzapp_common
    M_features_chats_chats_data --> M_infra_infra_sync_api
    M_features_chats_chats_db --> M_features_users_users_db
    M_features_chats_chats_di --> M_core_core_download
    M_features_chats_chats_di --> M_features_chats_chats_data
    M_features_chats_chats_di --> M_features_chats_chats_domain_impl
    M_features_chats_chats_di --> M_features_chats_chats_presentation_impl
    M_features_chats_chats_domain_api ==> M_core_core_domain
    M_features_chats_chats_domain_api ==> M_features_users_users_domain_api
    M_features_chats_chats_domain_impl --> M_core_core_download
    M_features_chats_chats_domain_impl --> M_core_core_utils
    M_features_chats_chats_domain_impl --> M_features_chats_chats_domain_api
    M_features_chats_chats_presentation_api ==> M_core_core_navigation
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
    M_features_profile_profile_di --> M_features_profile_profile_data
    M_features_profile_profile_di --> M_features_profile_profile_domain_impl
    M_features_profile_profile_di --> M_features_profile_profile_presentation_impl
    M_features_profile_profile_domain_api ==> M_features_users_users_domain_api
    M_features_profile_profile_domain_impl --> M_features_profile_profile_domain_api
    M_features_profile_profile_presentation_api ==> M_core_core_navigation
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
    M_features_status_status_data ==> M_features_status_status_domain_api
    M_features_status_status_data --> M_howzapp_common
    M_features_status_status_data --> M_infra_infra_sync_api
    M_features_status_status_di --> M_features_status_status_data
    M_features_status_status_di --> M_features_status_status_domain_impl
    M_features_status_status_di --> M_features_status_status_presentation_impl
    M_features_status_status_domain_api ==> M_core_core_domain
    M_features_status_status_domain_api ==> M_features_users_users_domain_api
    M_features_status_status_domain_impl --> M_core_core_utils
    M_features_status_status_domain_impl --> M_features_status_status_domain_api
    M_features_status_status_presentation_api ==> M_core_core_navigation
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
    M_features_users_users_di --> M_features_users_users_data
    M_features_users_users_di --> M_features_users_users_domain_impl
    M_features_users_users_domain_api ==> M_core_core_domain
    M_features_users_users_domain_impl --> M_features_users_users_domain_api
    M_howzapp_fake_server --> M_howzapp_common
    M_infra_infra_sync_api ==> M_core_core_domain
    M_infra_infra_sync_impl --> M_core_core_network_system
    M_infra_infra_sync_impl --> M_core_core_network_websockets
    M_infra_infra_sync_impl --> M_core_core_session
    M_infra_infra_sync_impl --> M_howzapp_common
    M_infra_infra_sync_impl ==> M_infra_infra_sync_api
    M_root_root_database --> M_core_core_database
    M_root_root_database --> M_features_chats_chats_db
    M_root_root_database --> M_features_profile_profile_db
    M_root_root_database --> M_features_status_status_db
    M_root_root_database --> M_features_users_users_db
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
    M_shared --> M_core_core_presentation
    M_shared --> M_features_auth_auth_domain_api
    M_shared --> M_features_auth_auth_presentation_api
    M_shared --> M_features_chats_chats_presentation_api
    M_shared --> M_features_profile_profile_presentation_api
    M_shared --> M_features_status_status_presentation_api
    M_shared --> M_root_root_di
    M_shared --> M_root_root_navigation
    %% Module colours: border = module colour, fill = a light tint of it
    M_new_backend_platform_platform_security ==> M_new_backend_platform_platform_domain
    M_new_backend_platform_platform_web ==> M_new_backend_platform_platform_domain
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_controller
    M_new_backend_auth_auth_service_app --> M_new_backend_auth_auth_service_data
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_web
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_security
    M_new_backend_auth_auth_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_auth_auth_service_controller --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_controller --> M_howzapp_common
    M_new_backend_auth_auth_service_data --> M_new_backend_auth_auth_service_domain
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_auth_auth_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_auth_auth_service_domain ==> M_new_backend_platform_platform_domain
    M_new_backend_gateway_gateway_service_app --> M_new_backend_platform_platform_web
    M_new_backend_gateway_gateway_service_app --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_controller
    M_new_backend_user_user_service_app --> M_new_backend_user_user_service_data
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_web
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_controller --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_user_user_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_controller --> M_howzapp_common
    M_new_backend_user_user_service_data --> M_new_backend_user_user_service_domain
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_user_user_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_user_user_service_data --> M_howzapp_common
    M_new_backend_user_user_service_domain ==> M_new_backend_platform_platform_domain
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_controller
    M_new_backend_conversation_conversation_service_app --> M_new_backend_conversation_conversation_service_data
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_web
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_security
    M_new_backend_conversation_conversation_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_conversation_conversation_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_controller --> M_howzapp_common
    M_new_backend_conversation_conversation_service_data --> M_new_backend_conversation_conversation_service_domain
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_conversation_conversation_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_conversation_conversation_service_data --> M_howzapp_common
    M_new_backend_conversation_conversation_service_domain ==> M_new_backend_platform_platform_domain
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_controller
    M_new_backend_realtime_realtime_service_app --> M_new_backend_realtime_realtime_service_data
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_web
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_security
    M_new_backend_realtime_realtime_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_realtime_realtime_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_controller --> M_howzapp_common
    M_new_backend_realtime_realtime_service_data --> M_new_backend_realtime_realtime_service_domain
    M_new_backend_realtime_realtime_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_realtime_realtime_service_domain ==> M_new_backend_platform_platform_domain
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_controller
    M_new_backend_media_media_service_app --> M_new_backend_media_media_service_data
    M_new_backend_media_media_service_app --> M_new_backend_platform_platform_web
    M_new_backend_media_media_service_app --> M_new_backend_platform_platform_security
    M_new_backend_media_media_service_controller --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_media_media_service_controller --> M_howzapp_common
    M_new_backend_media_media_service_data --> M_new_backend_media_media_service_domain
    M_new_backend_media_media_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_media_media_service_domain ==> M_new_backend_platform_platform_domain
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_controller
    M_new_backend_status_status_service_app --> M_new_backend_status_status_service_data
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_web
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_security
    M_new_backend_status_status_service_app --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_controller --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_security
    M_new_backend_status_status_service_controller --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_controller --> M_howzapp_common
    M_new_backend_status_status_service_data --> M_new_backend_status_status_service_domain
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_messaging
    M_new_backend_status_status_service_data --> M_new_backend_platform_platform_r2dbc
    M_new_backend_status_status_service_data --> M_howzapp_common
    M_new_backend_status_status_service_domain ==> M_new_backend_platform_platform_domain
    style M_app_androidApp fill:#fad1d1,stroke:#a11717,stroke-width:2px,color:#111
    style M_app_desktopApp fill:#d1ddfa,stroke:#1c4dc4,stroke-width:2px,color:#111
    style M_app_iosApp fill:#e9fad1,stroke:#67a117,stroke-width:2px,color:#111
    style M_shared fill:#fad1f5,stroke:#c41caf,stroke-width:2px,color:#111
    style M_root_root_database fill:#d1faf3,stroke:#17a18a,stroke-width:2px,color:#111
    style M_root_root_di fill:#fae7d1,stroke:#c4771c,stroke-width:2px,color:#111
    style M_root_root_navigation fill:#dbd1fa,stroke:#3917a1,stroke-width:2px,color:#111
    style M_features_auth_auth_data fill:#ddfad1,stroke:#4dc41b,stroke-width:2px,color:#111
    style M_features_auth_auth_di fill:#fad1e9,stroke:#a11667,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_api fill:#d1f5fa,stroke:#1bafc4,stroke-width:2px,color:#111
    style M_features_auth_auth_domain_impl fill:#faf3d1,stroke:#a18a16,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_api fill:#e7d1fa,stroke:#771bc4,stroke-width:2px,color:#111
    style M_features_auth_auth_presentation_impl fill:#d1fadb,stroke:#16a139,stroke-width:2px,color:#111
    style M_features_chats_chats_data fill:#d1ebfa,stroke:#1c85c4,stroke-width:2px,color:#111
    style M_features_chats_chats_db fill:#d3fad1,stroke:#23c41c,stroke-width:2px,color:#111
    style M_features_chats_chats_di fill:#fad1df,stroke:#a11745,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_api fill:#f7fad1,stroke:#95a117,stroke-width:2px,color:#111
    style M_features_chats_chats_domain_impl fill:#f1d1fa,stroke:#a11cc4,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_api fill:#d1fae5,stroke:#17a15c,stroke-width:2px,color:#111
    style M_features_chats_chats_presentation_impl fill:#fadad1,stroke:#c43f1c,stroke-width:2px,color:#111
    style M_features_profile_profile_data fill:#d1faf1,stroke:#1bc4a1,stroke-width:2px,color:#111
    style M_features_profile_profile_db fill:#fae5d1,stroke:#a15c16,stroke-width:2px,color:#111
    style M_features_profile_profile_di fill:#d9d1fa,stroke:#3f1bc4,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_api fill:#fad1d3,stroke:#c41b23,stroke-width:2px,color:#111
    style M_features_profile_profile_domain_impl fill:#d1dffa,stroke:#1645a1,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_api fill:#ebfad1,stroke:#85c41b,stroke-width:2px,color:#111
    style M_features_profile_profile_presentation_impl fill:#fad1f6,stroke:#a11695,stroke-width:2px,color:#111
    style M_features_status_status_data fill:#faf0d1,stroke:#a17e17,stroke-width:2px,color:#111
    style M_features_status_status_db fill:#e4d1fa,stroke:#691cc4,stroke-width:2px,color:#111
    style M_features_status_status_di fill:#d1fad8,stroke:#17a12e,stroke-width:2px,color:#111
    style M_features_status_status_domain_api fill:#d1d5fa,stroke:#1723a1,stroke-width:2px,color:#111
    style M_features_status_status_domain_impl fill:#e0fad1,stroke:#5bc41c,stroke-width:2px,color:#111
    style M_features_status_status_presentation_api fill:#fad1ec,stroke:#a11773,stroke-width:2px,color:#111
    style M_features_status_status_presentation_impl fill:#d1f8fa,stroke:#1cbec4,stroke-width:2px,color:#111
    style M_features_users_users_data fill:#eefad1,stroke:#94c41c,stroke-width:2px,color:#111
    style M_features_users_users_db fill:#fad1fa,stroke:#a017a1,stroke-width:2px,color:#111
    style M_features_users_users_di fill:#d4fad1,stroke:#22a116,stroke-width:2px,color:#111
    style M_features_users_users_domain_api fill:#fad1d6,stroke:#c41c32,stroke-width:2px,color:#111
    style M_features_users_users_domain_impl fill:#d1e2fa,stroke:#1751a1,stroke-width:2px,color:#111
    style M_infra_infra_sync_api fill:#d1faee,stroke:#1cc493,stroke-width:2px,color:#111
    style M_infra_infra_sync_impl fill:#fae2d1,stroke:#a15017,stroke-width:2px,color:#111
    style M_base_base_network fill:#d8fad1,stroke:#2ea117,stroke-width:2px,color:#111
    style M_base_base_session fill:#d6d1fa,stroke:#301cc4,stroke-width:2px,color:#111
    style M_core_core_database fill:#fad1e4,stroke:#c41c6a,stroke-width:2px,color:#111
    style M_core_core_domain fill:#faf8d1,stroke:#c4bd1c,stroke-width:2px,color:#111
    style M_core_core_download fill:#ecd1fa,stroke:#7217a1,stroke-width:2px,color:#111
    style M_core_core_files fill:#d1fae0,stroke:#1cc45a,stroke-width:2px,color:#111
    style M_core_core_navigation fill:#d1f0fa,stroke:#177fa1,stroke-width:2px,color:#111
    style M_core_core_network_fileupload fill:#d1faf6,stroke:#17a194,stroke-width:2px,color:#111
    style M_core_core_network_http fill:#faead1,stroke:#c4841c,stroke-width:2px,color:#111
    style M_core_core_network_system fill:#ded1fa,stroke:#4417a1,stroke-width:2px,color:#111
    style M_core_core_network_websockets fill:#d1fad3,stroke:#1cc422,stroke-width:2px,color:#111
    style M_core_core_presentation fill:#fad4d1,stroke:#a12217,stroke-width:2px,color:#111
    style M_core_core_qualifiers fill:#d1dafa,stroke:#1c40c4,stroke-width:2px,color:#111
    style M_core_core_session fill:#e6fad1,stroke:#5ca117,stroke-width:2px,color:#111
    style M_core_core_ui_camera fill:#fad1dc,stroke:#a1173a,stroke-width:2px,color:#111
    style M_core_core_ui_filepicker fill:#d1e7fa,stroke:#1c78c4,stroke-width:2px,color:#111
    style M_core_core_ui_media fill:#f3fad1,stroke:#8aa117,stroke-width:2px,color:#111
    style M_core_core_ui_permissions fill:#f5d1fa,stroke:#ae1cc4,stroke-width:2px,color:#111
    style M_core_core_ui_videoeditor fill:#d1fae9,stroke:#17a166,stroke-width:2px,color:#111
    style M_core_core_ui_voicerecorder fill:#faddd1,stroke:#c44c1c,stroke-width:2px,color:#111
    style M_core_core_utils fill:#fad1f2,stroke:#c41ca2,stroke-width:2px,color:#111
    style M_howzapp_common fill:#d1d1fa,stroke:#1718a1,stroke-width:2px,color:#111
    style M_howzapp_fake_server fill:#d1eefa,stroke:#1c9ec4,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_domain fill:#ede4d6,stroke:#6b4f2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_messaging fill:#d6ede4,stroke:#2a6b4f,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_r2dbc fill:#e1edd6,stroke:#4a6b2a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_security fill:#e4d6ed,stroke:#4f2a6b,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_testing fill:#edd6e1,stroke:#6b2a4a,stroke-width:2px,color:#111
    style M_new_backend_platform_platform_web fill:#d6e1ed,stroke:#2a4a6b,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_app fill:#efccd8,stroke:#8a0030,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_controller fill:#e6ccef,stroke:#5a008a,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_data fill:#cce8ef,stroke:#00708a,stroke-width:2px,color:#111
    style M_new_backend_auth_auth_service_domain fill:#f3e6cc,stroke:#8a5a00,stroke-width:2px,color:#111
    style M_new_backend_gateway_gateway_service_app fill:#dbe9cc,stroke:#2f6b00,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_app fill:#efdccc,stroke:#8a3a00,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_controller fill:#d4d4ef,stroke:#2a2a8a,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_data fill:#cce9e4,stroke:#006b5a,stroke-width:2px,color:#111
    style M_new_backend_user_user_service_domain fill:#e9e9cc,stroke:#6b6b00,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_app fill:#e2cfeb,stroke:#6b0f8a,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_controller fill:#cce9d8,stroke:#006b2f,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_data fill:#efe6cc,stroke:#8a6b00,stroke-width:2px,color:#111
    style M_new_backend_conversation_conversation_service_domain fill:#d8e4ec,stroke:#3a6b8a,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_app fill:#ccdcef,stroke:#00478a,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_controller fill:#e4e9cc,stroke:#5a6b00,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_data fill:#d1ebeb,stroke:#2a7a7a,stroke-width:2px,color:#111
    style M_new_backend_realtime_realtime_service_domain fill:#efd4e6,stroke:#8a2a6b,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_app fill:#dcebd1,stroke:#4a7a2a,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_controller fill:#efd4d4,stroke:#8a2a2a,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_data fill:#d4e0ec,stroke:#2a5a8a,stroke-width:2px,color:#111
    style M_new_backend_media_media_service_domain fill:#ecdfd4,stroke:#7a4a2a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_app fill:#efccdb,stroke:#8a003a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_controller fill:#d6efe0,stroke:#3a8a5a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_data fill:#efe0d6,stroke:#8a5a3a,stroke-width:2px,color:#111
    style M_new_backend_status_status_service_domain fill:#e0d8ef,stroke:#5a3a8a,stroke-width:2px,color:#111
    %% Each arrow takes the colour of the module it points to (its destination)
    linkStyle 25 stroke:#c41caf,stroke-width:1.5px
    linkStyle 26 stroke:#c41caf,stroke-width:1.5px
    linkStyle 27 stroke:#c41caf,stroke-width:1.5px
    linkStyle 28 stroke:#17a194,stroke-width:1.5px
    linkStyle 29 stroke:#c4841c,stroke-width:1.5px
    linkStyle 30 stroke:#4417a1,stroke-width:1.5px
    linkStyle 31 stroke:#1cc422,stroke-width:1.5px
    linkStyle 32 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 33 stroke:#5ca117,stroke-width:1.5px
    linkStyle 34 stroke:#1718a1,stroke-width:1.5px
    linkStyle 35 stroke:#5ca117,stroke-width:3px
    linkStyle 36 stroke:#1cc45a,stroke-width:3px
    linkStyle 37 stroke:#c4841c,stroke-width:3px
    linkStyle 38 stroke:#c4841c,stroke-width:3px
    linkStyle 39 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 40 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 41 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 42 stroke:#c4841c,stroke-width:1.5px
    linkStyle 43 stroke:#1c40c4,stroke-width:1.5px
    linkStyle 44 stroke:#5ca117,stroke-width:1.5px
    linkStyle 45 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 46 stroke:#1718a1,stroke-width:1.5px
    linkStyle 47 stroke:#4dc41b,stroke-width:1.5px
    linkStyle 48 stroke:#a18a16,stroke-width:1.5px
    linkStyle 49 stroke:#16a139,stroke-width:1.5px
    linkStyle 50 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 51 stroke:#a12217,stroke-width:1.5px
    linkStyle 52 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 53 stroke:#771bc4,stroke-width:1.5px
    linkStyle 54 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 55 stroke:#17a194,stroke-width:1.5px
    linkStyle 56 stroke:#c4841c,stroke-width:1.5px
    linkStyle 57 stroke:#23c41c,stroke-width:1.5px
    linkStyle 58 stroke:#95a117,stroke-width:3px
    linkStyle 59 stroke:#1718a1,stroke-width:1.5px
    linkStyle 60 stroke:#1cc493,stroke-width:1.5px
    linkStyle 61 stroke:#a017a1,stroke-width:1.5px
    linkStyle 62 stroke:#7217a1,stroke-width:1.5px
    linkStyle 63 stroke:#1c85c4,stroke-width:1.5px
    linkStyle 64 stroke:#a11cc4,stroke-width:1.5px
    linkStyle 65 stroke:#c43f1c,stroke-width:1.5px
    linkStyle 66 stroke:#c4bd1c,stroke-width:3px
    linkStyle 67 stroke:#c41c32,stroke-width:3px
    linkStyle 68 stroke:#7217a1,stroke-width:1.5px
    linkStyle 69 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 70 stroke:#95a117,stroke-width:1.5px
    linkStyle 71 stroke:#177fa1,stroke-width:3px
    linkStyle 72 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 73 stroke:#a12217,stroke-width:1.5px
    linkStyle 74 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 75 stroke:#8aa117,stroke-width:1.5px
    linkStyle 76 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 77 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 78 stroke:#95a117,stroke-width:1.5px
    linkStyle 79 stroke:#17a15c,stroke-width:1.5px
    linkStyle 80 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 81 stroke:#17a194,stroke-width:1.5px
    linkStyle 82 stroke:#c4841c,stroke-width:1.5px
    linkStyle 83 stroke:#a15c16,stroke-width:1.5px
    linkStyle 84 stroke:#c41b23,stroke-width:1.5px
    linkStyle 85 stroke:#1718a1,stroke-width:1.5px
    linkStyle 86 stroke:#1bc4a1,stroke-width:1.5px
    linkStyle 87 stroke:#1645a1,stroke-width:1.5px
    linkStyle 88 stroke:#a11695,stroke-width:1.5px
    linkStyle 89 stroke:#c41c32,stroke-width:3px
    linkStyle 90 stroke:#c41b23,stroke-width:1.5px
    linkStyle 91 stroke:#177fa1,stroke-width:3px
    linkStyle 92 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 93 stroke:#a12217,stroke-width:1.5px
    linkStyle 94 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 95 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 96 stroke:#c41b23,stroke-width:1.5px
    linkStyle 97 stroke:#85c41b,stroke-width:1.5px
    linkStyle 98 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 99 stroke:#17a194,stroke-width:1.5px
    linkStyle 100 stroke:#c4841c,stroke-width:1.5px
    linkStyle 101 stroke:#691cc4,stroke-width:1.5px
    linkStyle 102 stroke:#1723a1,stroke-width:3px
    linkStyle 103 stroke:#1718a1,stroke-width:1.5px
    linkStyle 104 stroke:#1cc493,stroke-width:1.5px
    linkStyle 105 stroke:#a17e17,stroke-width:1.5px
    linkStyle 106 stroke:#5bc41c,stroke-width:1.5px
    linkStyle 107 stroke:#1cbec4,stroke-width:1.5px
    linkStyle 108 stroke:#c4bd1c,stroke-width:3px
    linkStyle 109 stroke:#c41c32,stroke-width:3px
    linkStyle 110 stroke:#c41ca2,stroke-width:1.5px
    linkStyle 111 stroke:#1723a1,stroke-width:1.5px
    linkStyle 112 stroke:#177fa1,stroke-width:3px
    linkStyle 113 stroke:#1cc45a,stroke-width:1.5px
    linkStyle 114 stroke:#a12217,stroke-width:1.5px
    linkStyle 115 stroke:#a1173a,stroke-width:1.5px
    linkStyle 116 stroke:#1c78c4,stroke-width:1.5px
    linkStyle 117 stroke:#8aa117,stroke-width:1.5px
    linkStyle 118 stroke:#ae1cc4,stroke-width:1.5px
    linkStyle 119 stroke:#17a166,stroke-width:1.5px
    linkStyle 120 stroke:#c44c1c,stroke-width:1.5px
    linkStyle 121 stroke:#1723a1,stroke-width:1.5px
    linkStyle 122 stroke:#a11773,stroke-width:1.5px
    linkStyle 123 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 124 stroke:#c4841c,stroke-width:1.5px
    linkStyle 125 stroke:#5ca117,stroke-width:1.5px
    linkStyle 126 stroke:#a017a1,stroke-width:1.5px
    linkStyle 127 stroke:#c41c32,stroke-width:1.5px
    linkStyle 128 stroke:#1718a1,stroke-width:1.5px
    linkStyle 129 stroke:#1cc493,stroke-width:1.5px
    linkStyle 130 stroke:#94c41c,stroke-width:1.5px
    linkStyle 131 stroke:#1751a1,stroke-width:1.5px
    linkStyle 132 stroke:#c4bd1c,stroke-width:3px
    linkStyle 133 stroke:#c41c32,stroke-width:1.5px
    linkStyle 134 stroke:#1718a1,stroke-width:1.5px
    linkStyle 135 stroke:#c4bd1c,stroke-width:3px
    linkStyle 136 stroke:#4417a1,stroke-width:1.5px
    linkStyle 137 stroke:#1cc422,stroke-width:1.5px
    linkStyle 138 stroke:#5ca117,stroke-width:1.5px
    linkStyle 139 stroke:#1718a1,stroke-width:1.5px
    linkStyle 140 stroke:#1cc493,stroke-width:3px
    linkStyle 141 stroke:#c41c6a,stroke-width:1.5px
    linkStyle 142 stroke:#23c41c,stroke-width:1.5px
    linkStyle 143 stroke:#a15c16,stroke-width:1.5px
    linkStyle 144 stroke:#691cc4,stroke-width:1.5px
    linkStyle 145 stroke:#a017a1,stroke-width:1.5px
    linkStyle 146 stroke:#2ea117,stroke-width:1.5px
    linkStyle 147 stroke:#301cc4,stroke-width:1.5px
    linkStyle 148 stroke:#a11667,stroke-width:1.5px
    linkStyle 149 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 150 stroke:#a11745,stroke-width:1.5px
    linkStyle 151 stroke:#95a117,stroke-width:1.5px
    linkStyle 152 stroke:#3f1bc4,stroke-width:1.5px
    linkStyle 153 stroke:#17a12e,stroke-width:1.5px
    linkStyle 154 stroke:#1723a1,stroke-width:1.5px
    linkStyle 155 stroke:#22a116,stroke-width:1.5px
    linkStyle 156 stroke:#c41c32,stroke-width:1.5px
    linkStyle 157 stroke:#a15017,stroke-width:1.5px
    linkStyle 158 stroke:#17a18a,stroke-width:1.5px
    linkStyle 159 stroke:#177fa1,stroke-width:1.5px
    linkStyle 160 stroke:#a12217,stroke-width:1.5px
    linkStyle 161 stroke:#a12217,stroke-width:1.5px
    linkStyle 162 stroke:#1bafc4,stroke-width:1.5px
    linkStyle 163 stroke:#771bc4,stroke-width:1.5px
    linkStyle 164 stroke:#17a15c,stroke-width:1.5px
    linkStyle 165 stroke:#85c41b,stroke-width:1.5px
    linkStyle 166 stroke:#a11773,stroke-width:1.5px
    linkStyle 167 stroke:#c4771c,stroke-width:1.5px
    linkStyle 168 stroke:#3917a1,stroke-width:1.5px
    linkStyle 169 stroke:#6b4f2a,stroke-width:3px
    linkStyle 170 stroke:#6b4f2a,stroke-width:3px
    linkStyle 171 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 172 stroke:#5a008a,stroke-width:1.5px
    linkStyle 173 stroke:#00708a,stroke-width:1.5px
    linkStyle 174 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 175 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 176 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 177 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 178 stroke:#1718a1,stroke-width:1.5px
    linkStyle 179 stroke:#8a5a00,stroke-width:1.5px
    linkStyle 180 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 181 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 182 stroke:#6b4f2a,stroke-width:3px
    linkStyle 183 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 184 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 185 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 186 stroke:#2a2a8a,stroke-width:1.5px
    linkStyle 187 stroke:#006b5a,stroke-width:1.5px
    linkStyle 188 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 189 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 190 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 191 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 192 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 193 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 194 stroke:#1718a1,stroke-width:1.5px
    linkStyle 195 stroke:#6b6b00,stroke-width:1.5px
    linkStyle 196 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 197 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 198 stroke:#1718a1,stroke-width:1.5px
    linkStyle 199 stroke:#6b4f2a,stroke-width:3px
    linkStyle 200 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 201 stroke:#006b2f,stroke-width:1.5px
    linkStyle 202 stroke:#8a6b00,stroke-width:1.5px
    linkStyle 203 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 204 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 205 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 206 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 207 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 208 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 209 stroke:#1718a1,stroke-width:1.5px
    linkStyle 210 stroke:#3a6b8a,stroke-width:1.5px
    linkStyle 211 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 212 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 213 stroke:#1718a1,stroke-width:1.5px
    linkStyle 214 stroke:#6b4f2a,stroke-width:3px
    linkStyle 215 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 216 stroke:#5a6b00,stroke-width:1.5px
    linkStyle 217 stroke:#2a7a7a,stroke-width:1.5px
    linkStyle 218 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 219 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 220 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 221 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 222 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 223 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 224 stroke:#1718a1,stroke-width:1.5px
    linkStyle 225 stroke:#8a2a6b,stroke-width:1.5px
    linkStyle 226 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 227 stroke:#6b4f2a,stroke-width:3px
    linkStyle 228 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 229 stroke:#8a2a2a,stroke-width:1.5px
    linkStyle 230 stroke:#2a5a8a,stroke-width:1.5px
    linkStyle 231 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 232 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 233 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 234 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 235 stroke:#1718a1,stroke-width:1.5px
    linkStyle 236 stroke:#7a4a2a,stroke-width:1.5px
    linkStyle 237 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 238 stroke:#6b4f2a,stroke-width:3px
    linkStyle 239 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 240 stroke:#3a8a5a,stroke-width:1.5px
    linkStyle 241 stroke:#8a5a3a,stroke-width:1.5px
    linkStyle 242 stroke:#2a4a6b,stroke-width:1.5px
    linkStyle 243 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 244 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 245 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 246 stroke:#4f2a6b,stroke-width:1.5px
    linkStyle 247 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 248 stroke:#1718a1,stroke-width:1.5px
    linkStyle 249 stroke:#5a3a8a,stroke-width:1.5px
    linkStyle 250 stroke:#2a6b4f,stroke-width:1.5px
    linkStyle 251 stroke:#4a6b2a,stroke-width:1.5px
    linkStyle 252 stroke:#1718a1,stroke-width:1.5px
    linkStyle 253 stroke:#6b4f2a,stroke-width:3px
```
