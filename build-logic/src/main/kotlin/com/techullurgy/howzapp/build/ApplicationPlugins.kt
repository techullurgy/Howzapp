package com.techullurgy.howzapp.build

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaApplication
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * Android application. Settings per module: `extra["howzapp.namespace"]`, `extra["howzapp.applicationId"]`.
 * Sources: `src` (Kotlin), `res`, `src/AndroidManifest.xml`.
 */
class AndroidAppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        // Registered before AGP applies, so it runs before AGP reads the namespace from the variant API.
        project.afterEvaluate {
            extensions.configure<ApplicationExtension> {
                namespace = moduleSetting("howzapp.namespace")
                defaultConfig.applicationId = moduleSetting("howzapp.applicationId")
            }
        }
        project.pluginManager.apply("com.android.application")
        val jvm = jvmTargetOf()

        project.extensions.configure<ApplicationExtension> {
            val (compileApi, compileMinor) = project.compileSdkParts()
            compileSdk {
                version = release(compileApi) {
                    if (compileMinor > 0) minorApiLevel = compileMinor
                }
            }
            defaultConfig {
                minSdk = project.catalogVersion("android-min-sdk").toInt()
                targetSdk = project.catalogVersion("android-target-sdk").toInt()
                versionCode = 1
                versionName = "1.0"
            }
            compileOptions {
                sourceCompatibility = JavaVersion.toVersion(jvm.target)
                targetCompatibility = JavaVersion.toVersion(jvm.target)
            }
            sourceSets.getByName("main") {
                manifest.srcFile("src/AndroidManifest.xml")
                res.directories.apply { clear(); add("res") }
                java.directories.apply { clear(); add("src") }
            }
        }
    }
}

/**
 * Plain JVM application. Sources: `src` (Kotlin), `resources`; tests: `test`.
 * The main class is set per module with `extra["howzapp.mainClass"]`.
 */
class JvmAppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("application")
        project.configureJvmApp(withApplicationPlugin = true)
    }
}

/**
 * Desktop (Compose) application: the Compose Gradle plugin brings its own `run` task and packaging, which clash with the
 * plain `application` plugin, so this variant leaves `application` out.
 */
class JvmDesktopAppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.configureJvmApp(withApplicationPlugin = false)
    }
}

private fun Project.configureJvmApp(withApplicationPlugin: Boolean) {
    val project = this
    project.pluginManager.apply("org.jetbrains.kotlin.jvm")

    val kotlin = project.extensions.getByType<KotlinJvmProjectExtension>()
    kotlin.compilerOptions.jvmTarget.set(jvmTargetOf())

    val javaSets = project.extensions.getByType<SourceSetContainer>()
    javaSets.getByName("main").java.setSrcDirs(emptyList<String>())
    javaSets.getByName("main").resources.setSrcDirs(listOf("resources"))
    kotlin.sourceSets.getByName("main").kotlin.setSrcDirs(listOf("src"))
    javaSets.getByName("test").java.setSrcDirs(emptyList<String>())
    javaSets.getByName("test").resources.setSrcDirs(emptyList<String>())
    kotlin.sourceSets.getByName("test").kotlin.setSrcDirs(listOf("test"))

    if (withApplicationPlugin) {
        project.afterEvaluate {
            moduleSetting("howzapp.mainClass")?.let { mainClass ->
                extensions.configure<JavaApplication> { this.mainClass.set(mainClass) }
            }
        }
    }

    project.dependencies.add("testImplementation", "org.jetbrains.kotlin:kotlin-test-junit:${project.catalogVersion("kotlin")}")
    project.dependencies.add("testImplementation", project.catalogLibrary("junit"))
}
