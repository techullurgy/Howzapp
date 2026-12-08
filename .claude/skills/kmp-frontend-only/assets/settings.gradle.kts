rootProject.name = "howzapp"

// One Gradle build for the whole repository: frontend (Kotlin Multiplatform + Compose), common contract,
// dev backend and the new Spring Boot backend. Convention plugins live in build-logic/.
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("libs.versions.toml"))
        }
    }
}

// The pre-rewrite backend keeps its own Gradle build for reference; it is not migrated further.
includeBuild("howzapp-backend")

// Project name = folder name, so `:chats-data` is howzapp-frontend/features/chats/chats-data.
val modules = mapOf(
    // Common (shared by the frontend and the backends)
    "howzapp-common" to "howzapp-common",

    // Dev backend (in-memory Ktor server for local runs)
    "howzapp-fake-server" to "howzapp-fake-server",

    // Frontend
    "androidApp" to "howzapp-frontend/app/androidApp",
    "desktopApp" to "howzapp-frontend/app/desktopApp",
    "iosApp" to "howzapp-frontend/app/iosApp",
    "base-network" to "howzapp-frontend/base/base-network",
    "base-session" to "howzapp-frontend/base/base-session",
    "core-database" to "howzapp-frontend/core/core-database",
    "core-domain" to "howzapp-frontend/core/core-domain",
    "core-download" to "howzapp-frontend/core/core-download",
    "core-files" to "howzapp-frontend/core/core-files",
    "core-navigation" to "howzapp-frontend/core/core-navigation",
    "core-network-fileupload" to "howzapp-frontend/core/core-network-fileupload",
    "core-network-http" to "howzapp-frontend/core/core-network-http",
    "core-network-system" to "howzapp-frontend/core/core-network-system",
    "core-network-websockets" to "howzapp-frontend/core/core-network-websockets",
    "core-presentation" to "howzapp-frontend/core/core-presentation",
    "core-qualifiers" to "howzapp-frontend/core/core-qualifiers",
    "core-session" to "howzapp-frontend/core/core-session",
    "core-ui-camera" to "howzapp-frontend/core/core-ui-camera",
    "core-ui-filepicker" to "howzapp-frontend/core/core-ui-filepicker",
    "core-ui-media" to "howzapp-frontend/core/core-ui-media",
    "core-ui-permissions" to "howzapp-frontend/core/core-ui-permissions",
    "core-ui-videoeditor" to "howzapp-frontend/core/core-ui-videoeditor",
    "core-ui-voicerecorder" to "howzapp-frontend/core/core-ui-voicerecorder",
    "core-utils" to "howzapp-frontend/core/core-utils",
    "auth-data" to "howzapp-frontend/features/auth/auth-data",
    "auth-di" to "howzapp-frontend/features/auth/auth-di",
    "auth-domain-api" to "howzapp-frontend/features/auth/auth-domain-api",
    "auth-domain-impl" to "howzapp-frontend/features/auth/auth-domain-impl",
    "auth-presentation-api" to "howzapp-frontend/features/auth/auth-presentation-api",
    "auth-presentation-impl" to "howzapp-frontend/features/auth/auth-presentation-impl",
    "chats-data" to "howzapp-frontend/features/chats/chats-data",
    "chats-db" to "howzapp-frontend/features/chats/chats-db",
    "chats-di" to "howzapp-frontend/features/chats/chats-di",
    "chats-domain-api" to "howzapp-frontend/features/chats/chats-domain-api",
    "chats-domain-impl" to "howzapp-frontend/features/chats/chats-domain-impl",
    "chats-presentation-api" to "howzapp-frontend/features/chats/chats-presentation-api",
    "chats-presentation-impl" to "howzapp-frontend/features/chats/chats-presentation-impl",
    "profile-data" to "howzapp-frontend/features/profile/profile-data",
    "profile-db" to "howzapp-frontend/features/profile/profile-db",
    "profile-di" to "howzapp-frontend/features/profile/profile-di",
    "profile-domain-api" to "howzapp-frontend/features/profile/profile-domain-api",
    "profile-domain-impl" to "howzapp-frontend/features/profile/profile-domain-impl",
    "profile-presentation-api" to "howzapp-frontend/features/profile/profile-presentation-api",
    "profile-presentation-impl" to "howzapp-frontend/features/profile/profile-presentation-impl",
    "status-data" to "howzapp-frontend/features/status/status-data",
    "status-db" to "howzapp-frontend/features/status/status-db",
    "status-di" to "howzapp-frontend/features/status/status-di",
    "status-domain-api" to "howzapp-frontend/features/status/status-domain-api",
    "status-domain-impl" to "howzapp-frontend/features/status/status-domain-impl",
    "status-presentation-api" to "howzapp-frontend/features/status/status-presentation-api",
    "status-presentation-impl" to "howzapp-frontend/features/status/status-presentation-impl",
    "users-data" to "howzapp-frontend/features/users/users-data",
    "users-db" to "howzapp-frontend/features/users/users-db",
    "users-di" to "howzapp-frontend/features/users/users-di",
    "users-domain-api" to "howzapp-frontend/features/users/users-domain-api",
    "users-domain-impl" to "howzapp-frontend/features/users/users-domain-impl",
    "infra-sync-api" to "howzapp-frontend/infra/infra-sync-api",
    "infra-sync-impl" to "howzapp-frontend/infra/infra-sync-impl",
    "root-database" to "howzapp-frontend/root/root-database",
    "root-di" to "howzapp-frontend/root/root-di",
    "root-navigation" to "howzapp-frontend/root/root-navigation",
    "shared" to "howzapp-frontend/shared",

    // New backend (Spring Boot WebFlux + coroutines)
    "platform-domain" to "howzapp-new-backend/platform/platform-domain",
    "platform-web" to "howzapp-new-backend/platform/platform-web",
    "platform-security" to "howzapp-new-backend/platform/platform-security",
    "platform-messaging" to "howzapp-new-backend/platform/platform-messaging",
    "platform-r2dbc" to "howzapp-new-backend/platform/platform-r2dbc",
    "platform-testing" to "howzapp-new-backend/platform/platform-testing",
    "auth-service-domain" to "howzapp-new-backend/auth/auth-service-domain",
    "auth-service-data" to "howzapp-new-backend/auth/auth-service-data",
    "auth-service-controller" to "howzapp-new-backend/auth/auth-service-controller",
    "auth-service-app" to "howzapp-new-backend/auth/auth-service-app",
    "gateway-service-app" to "howzapp-new-backend/gateway/gateway-service-app",
    "user-service-domain" to "howzapp-new-backend/user/user-service-domain",
    "user-service-data" to "howzapp-new-backend/user/user-service-data",
    "user-service-controller" to "howzapp-new-backend/user/user-service-controller",
    "user-service-app" to "howzapp-new-backend/user/user-service-app",
    "conversation-service-domain" to "howzapp-new-backend/conversation/conversation-service-domain",
    "conversation-service-data" to "howzapp-new-backend/conversation/conversation-service-data",
    "conversation-service-controller" to "howzapp-new-backend/conversation/conversation-service-controller",
    "conversation-service-app" to "howzapp-new-backend/conversation/conversation-service-app",
    "realtime-service-domain" to "howzapp-new-backend/realtime/realtime-service-domain",
    "realtime-service-data" to "howzapp-new-backend/realtime/realtime-service-data",
    "realtime-service-controller" to "howzapp-new-backend/realtime/realtime-service-controller",
    "realtime-service-app" to "howzapp-new-backend/realtime/realtime-service-app",
    "media-service-domain" to "howzapp-new-backend/media/media-service-domain",
    "media-service-data" to "howzapp-new-backend/media/media-service-data",
    "media-service-controller" to "howzapp-new-backend/media/media-service-controller",
    "media-service-app" to "howzapp-new-backend/media/media-service-app",
    "status-service-domain" to "howzapp-new-backend/status/status-service-domain",
    "status-service-data" to "howzapp-new-backend/status/status-service-data",
    "status-service-controller" to "howzapp-new-backend/status/status-service-controller",
    "status-service-app" to "howzapp-new-backend/status/status-service-app",
)

modules.forEach { (name, dir) ->
    include(name)
    project(":$name").projectDir = file(dir)
}
