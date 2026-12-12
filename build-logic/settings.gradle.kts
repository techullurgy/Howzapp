rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        // The same catalog the whole build uses (repo root libs.versions.toml).
        create("libs") {
            from(files("../libs.versions.toml"))
        }
    }
}
