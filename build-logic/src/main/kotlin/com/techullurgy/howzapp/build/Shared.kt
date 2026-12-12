package com.techullurgy.howzapp.build

import org.gradle.api.JavaVersion
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

/** The shared version catalog `libs` (repo root libs.versions.toml). */
internal val Project.versionCatalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.catalogVersion(alias: String): String =
    versionCatalog.findVersion(alias).get().requiredVersion

/** `android-compile-sdk` as (API level, minor API level): "37.1" -> (37, 1), "37" -> (37, 0). */
internal fun Project.compileSdkParts(): Pair<Int, Int> {
    val parts = catalogVersion("android-compile-sdk").split(".")
    return parts[0].toInt() to (parts.getOrNull(1)?.toInt() ?: 0)
}

internal fun Project.catalogLibrary(alias: String): Provider<MinimalExternalModuleDependency> =
    versionCatalog.findLibrary(alias).get()

/** JVM target of every module: the JDK that runs Gradle. */
internal fun jvmTargetOf(): JvmTarget = JvmTarget.fromTarget(JavaVersion.current().majorVersion)

/**
 * Per-module settings are set in the module's build script as extra properties, e.g.
 * `extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.database"`.
 */
internal fun Project.moduleSetting(key: String): String? = findProperty(key)?.toString()

/** Compose Desktop's runtime artifact for the OS this build runs on. */
internal fun Project.composeDesktopForCurrentOs(): String {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    val name = when {
        os.contains("win") -> "windows"
        os.contains("mac") -> "macos"
        else -> "linux"
    }
    val cpu = if (arch.contains("aarch64") || arch.contains("arm64")) "arm64" else "x64"
    return "org.jetbrains.compose.desktop:desktop-jvm-$name-$cpu:${catalogVersion("compose-multiplatform")}"
}

/**
 * Folder layout -> Kotlin source set. Folders keep their names and are not moved:
 *
 *   src -> commonMain      src@android -> androidMain    src@jvm -> jvmMain    src@ios -> iosMain
 *   test -> commonTest     test@android -> androidHostTest  test@jvm -> jvmTest   test@ios -> iosTest
 */
internal fun NamedDomainObjectContainer<KotlinSourceSet>.mapDirs(sourceSet: String, dir: String) {
    findByName(sourceSet)?.let {
        it.kotlin.setSrcDirs(listOf(dir))
        it.resources.setSrcDirs(emptyList<String>())
    }
}
