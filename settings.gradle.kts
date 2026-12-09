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

// Project name = folder name, so `:chats-data` is howzapp-frontend/features/chats/chats-data.
// Modules are grouped so a local settings file can load only part of the repo (see "Module selection" below).

// Common (shared by the frontend and the backends): always included
val commonModules = mapOf(
    "howzapp-common" to "howzapp-common",
)

val frontendModules = mapOf(
    // Dev backend (in-memory Ktor server for local runs of the app)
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
)

// New backend (Spring Boot WebFlux + coroutines)
val backendModules = mapOf(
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

val allModules = commonModules + frontendModules + backendModules

// ---------------------------------------------------------------------------------------------------------------------
// Module selection
//
// A gitignored settings.local.properties or settings.local.yaml at the repo root (see settings.local.properties.example)
// can narrow the build:
//   1. `modules` (non-empty list)   -> only those modules plus every module they depend on (read from their
//                                      build.gradle.kts: `project(":name")` and typesafe `projects.camelName`).
//   2. `frontend` / `backend` flags -> howzapp-common plus the enabled groups. Each flag can be overridden with
//                                      -Phowzapp.frontend=… / -Phowzapp.backend=… (CLI or gradle.properties); unset = true.
//   3. nothing                      -> every module (CI and fresh clones).
// ---------------------------------------------------------------------------------------------------------------------

class LocalSettings(val fileName: String, val modules: List<String>, val frontend: Boolean?, val backend: Boolean?)

fun readRootFile(name: String): String? =
    providers.fileContents(layout.rootDirectory.file(name)).asText.orNull

fun parseFlag(fileName: String, key: String, value: String): Boolean =
    value.trim().removeSurrounding("\"").removeSurrounding("'").lowercase().toBooleanStrictOrNull()
        ?: error("$fileName: `$key` must be true or false, was `$value`")

fun splitModuleList(value: String): List<String> =
    value.split(',', ' ', '\t').map { it.trim().removeSurrounding("\"").removeSurrounding("'") }.filter { it.isNotEmpty() }

fun parseLocalProperties(fileName: String, text: String): LocalSettings {
    val props = java.util.Properties().apply { load(java.io.StringReader(text)) }
    val unknown = props.stringPropertyNames() - setOf("modules", "frontend", "backend")
    require(unknown.isEmpty()) { "$fileName: unknown keys $unknown (allowed: modules, frontend, backend)" }
    return LocalSettings(
        fileName = fileName,
        modules = props.getProperty("modules")?.let(::splitModuleList).orEmpty(),
        frontend = props.getProperty("frontend")?.let { parseFlag(fileName, "frontend", it) },
        backend = props.getProperty("backend")?.let { parseFlag(fileName, "backend", it) },
    )
}

// A deliberately tiny YAML subset: `key: value`, `modules:` followed by `- name` items, or `modules: [a, b]`.
fun parseLocalYaml(fileName: String, text: String): LocalSettings {
    val modules = mutableListOf<String>()
    var frontend: Boolean? = null
    var backend: Boolean? = null
    var inModulesList = false
    text.lines().forEachIndexed { index, raw ->
        val line = raw.substringBefore('#').trim()
        if (line.isEmpty()) return@forEachIndexed
        fun fail(reason: String): Nothing = error("$fileName:${index + 1}: $reason: `${raw.trim()}`")
        if (line == "-" || line.startsWith("- ")) {
            if (!inModulesList) fail("list item outside `modules:`")
            modules += splitModuleList(line.removePrefix("-")).ifEmpty { fail("empty list item") }
            return@forEachIndexed
        }
        inModulesList = false
        if (':' !in line) fail("expected `key: value`")
        val key = line.substringBefore(':').trim()
        val value = line.substringAfter(':').trim()
        when (key) {
            "modules" -> when {
                value.isEmpty() -> inModulesList = true
                value.startsWith("[") && value.endsWith("]") -> modules += splitModuleList(value.removeSurrounding("[", "]"))
                else -> fail("`modules` must be a list")
            }
            "frontend" -> frontend = parseFlag(fileName, key, value)
            "backend" -> backend = parseFlag(fileName, key, value)
            else -> fail("unknown key `$key` (allowed: modules, frontend, backend)")
        }
    }
    return LocalSettings(fileName, modules, frontend, backend)
}

fun readLocalSettings(): LocalSettings? {
    val properties = readRootFile("settings.local.properties")
    val yaml = readRootFile("settings.local.yaml")
    require(properties == null || yaml == null) {
        "Both settings.local.properties and settings.local.yaml exist: keep only one"
    }
    return when {
        properties != null -> parseLocalProperties("settings.local.properties", properties)
        yaml != null -> parseLocalYaml("settings.local.yaml", yaml)
        else -> null
    }
}

// Typesafe project accessor name, as Gradle generates it: `chats-data` -> `chatsData`.
fun accessorName(module: String): String =
    module.split('-', '_').filter { it.isNotEmpty() }
        .mapIndexed { i, part -> if (i == 0) part else part.replaceFirstChar { it.uppercaseChar() } }
        .joinToString("")

val moduleByAccessor = allModules.keys.associateBy(::accessorName)
val projectPathRef = Regex("""project\(\s*"\s*:([^"]+?)\s*"\s*\)""")
val projectAccessorRef = Regex("""\bprojects\.([A-Za-z][A-Za-z0-9]*)""")

fun projectDependencies(module: String): Set<String> {
    val script = readRootFile("${allModules.getValue(module)}/build.gradle.kts") ?: return emptySet()
    val byPath = projectPathRef.findAll(script).map { it.groupValues[1] }.onEach { dep ->
        require(dep in allModules) { "$module depends on :$dep, which is not registered in settings.gradle.kts" }
    }
    val byAccessor = projectAccessorRef.findAll(script).mapNotNull { moduleByAccessor[it.groupValues[1]] }
    return (byPath + byAccessor).toSet()
}

fun withDependencies(requested: List<String>, fileName: String): Set<String> {
    val unknown = requested.filter { it !in allModules }
    require(unknown.isEmpty()) {
        unknown.joinToString(separator = "\n", prefix = "$fileName: unknown modules:\n") { name ->
            val prefix = name.substringBefore('-')
            val similar = allModules.keys.filter { it.startsWith(prefix) }
            "  $name" + if (similar.isEmpty()) "" else " (did you mean one of: ${similar.joinToString()})"
        }
    }
    val selected = linkedSetOf<String>()
    val queue = ArrayDeque(requested)
    while (queue.isNotEmpty()) {
        val module = queue.removeFirst()
        if (selected.add(module)) queue += projectDependencies(module) - selected
    }
    return selected
}

val localSettings = readLocalSettings()
fun flag(key: String, fromFile: Boolean?): Boolean =
    providers.gradleProperty("howzapp.$key").orNull?.let { parseFlag("-Phowzapp.$key", key, it) } ?: fromFile ?: true

val (selectionMode, selectedNames) = when {
    localSettings != null && localSettings.modules.isNotEmpty() ->
        "${localSettings.fileName} modules" to withDependencies(localSettings.modules, localSettings.fileName)

    else -> {
        val frontend = flag("frontend", localSettings?.frontend)
        val backend = flag("backend", localSettings?.backend)
        require(frontend || backend) { "Both frontend and backend are disabled: enable at least one" }
        val groups = listOfNotNull("frontend".takeIf { frontend }, "backend".takeIf { backend })
        "flags (${groups.joinToString(" + ")})" to buildSet {
            addAll(commonModules.keys)
            if (frontend) addAll(frontendModules.keys)
            if (backend) addAll(backendModules.keys)
        }
    }
}

if (selectedNames.size < allModules.size) {
    logger.lifecycle("Howzapp settings: $selectionMode -> ${selectedNames.size} of ${allModules.size} modules")
}

allModules.filterKeys { it in selectedNames }.forEach { (name, dir) ->
    include(name)
    project(":$name").projectDir = file(dir)
}
