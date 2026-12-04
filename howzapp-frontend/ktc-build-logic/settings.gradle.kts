rootProject.name = "ktc-build-logic"

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        // The very same catalog the Kotlin Toolchain reads ($libs.<alias>).
        create("libs") {
            from(files("../../libs.versions.toml"))
        }
    }
}
