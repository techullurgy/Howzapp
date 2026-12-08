// Gradle build for the Kotlin Toolchain project (project.yaml / module.yaml stay the source of truth).
//  - project.yaml lists the modules; every module gets a Gradle project named after its folder.
//  - Each module's build.gradle.kts applies `howzapp.module` (ktc-build-logic), which reads module.yaml.
//  - libs.versions.toml at the repo root is the one version catalog for both tools.
// Compile with explicit tasks (compileKotlinJvm, compileAndroidMain, ...). iOS targets are declared but not compiled on Linux.
rootProject.name = "howzapp-frontend"

pluginManagement {
    includeBuild("ktc-build-logic")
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
            from(files("../libs.versions.toml"))
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

val repoRoot = settings.settingsDir.parentFile

// Active modules of project.yaml (commented-out entries are skipped, as are iOS-only apps, which have no Gradle project).
val moduleDirs: List<File> = File(repoRoot, "project.yaml").readLines()
    .map { it.trim() }
    .filter { it.startsWith("- ") && !it.startsWith("#") }
    .map { it.removePrefix("- ").substringBefore('#').trim() }
    .filter { path ->
        val moduleYaml = File(repoRoot, "$path/module.yaml")
        moduleYaml.isFile && moduleYaml.readLines().none { it.trim() == "product: ios/app" }
    }
    .map { File(repoRoot, it) }

for (dir in moduleDirs) {
    include(":${dir.name}")
    project(":${dir.name}").projectDir = dir
}
