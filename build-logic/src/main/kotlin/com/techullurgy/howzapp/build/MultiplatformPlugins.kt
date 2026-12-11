package com.techullurgy.howzapp.build

import androidx.room3.gradle.RoomExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.withType
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Kotlin Multiplatform library: JVM, Android library and the two iOS targets (Kotlin/Native iOS is not compiled on Linux),
 * the folder-to-source-set mapping and the default test libraries. Module dependencies are declared in the module.
 * Namespace per module: `extra["howzapp.namespace"]`.
 */
class KmpLibraryPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        // Registered before AGP applies, so it runs before AGP reads the namespace from the variant API.
        project.afterEvaluate {
            (multiplatformOf(this) as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                namespace = moduleSetting("howzapp.namespace") ?: "com.techullurgy.howzapp.${project.name.replace('-', '.')}"
            }
        }
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        project.pluginManager.apply("com.android.kotlin.multiplatform.library")

        val multiplatform = project.extensions.getByType<KotlinMultiplatformExtension>()
        multiplatform.jvm { compilerOptions { jvmTarget.set(jvmTargetOf()) } }

        (multiplatform as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            val (compileApi, compileMinor) = project.compileSdkParts()
            compileSdk {
                version = release(compileApi) {
                    if (compileMinor > 0) minorApiLevel = compileMinor
                }
            }
            minSdk = project.catalogVersion("android-min-sdk").toInt()
            compilerOptions { jvmTarget.set(jvmTargetOf()) }
            withHostTest { isIncludeAndroidResources = true }
        }

        multiplatform.apply {
            iosArm64()
            iosSimulatorArm64()
            applyDefaultHierarchyTemplate()

            sourceSets.apply {
                mapDirs("commonMain", "src")
                mapDirs("androidMain", "src@android")
                mapDirs("jvmMain", "src@jvm")
                mapDirs("iosMain", "src@ios")
                mapDirs("commonTest", "test")
                mapDirs("androidHostTest", "test@android")
                mapDirs("jvmTest", "test@jvm")
                mapDirs("iosTest", "test@ios")

                named("commonTest") { dependencies { implementation(kotlin("test")) } }
                named("androidHostTest") {
                    dependencies {
                        implementation(kotlin("test-junit"))
                        implementation(project.catalogLibrary("junit"))
                    }
                }
                named("jvmTest") {
                    dependencies {
                        implementation(kotlin("test-junit"))
                        implementation(project.catalogLibrary("junit"))
                    }
                }
            }
        }
    }

    private fun multiplatformOf(project: org.gradle.api.Project): Any = project.extensions.getByType<KotlinMultiplatformExtension>()
}

/** iOS application: a Kotlin/Native framework that the Xcode project embeds (see iosApp/module.xcodeproj). */
class IosAppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")

        val multiplatform = project.extensions.getByType<KotlinMultiplatformExtension>()
        multiplatform.apply {
            listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
                target.binaries.framework {
                    baseName = "KotlinModules"
                    isStatic = true
                }
            }
            applyDefaultHierarchyTemplate()
            sourceSets.mapDirs("iosMain", "src")
        }
    }
}

/** Compose Multiplatform compiler and resources. On a plain JVM project it also adds the desktop runtime. */
class ComposePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        project.pluginManager.apply("org.jetbrains.compose")

        val resources = (project.extensions.getByName("compose") as ExtensionAware).extensions.getByType<ResourcesExtension>()
        resources.packageOfResClass = "com.techullurgy.whatsapp.resources"
        resources.publicResClass = true

        if (!project.pluginManager.hasPlugin("org.jetbrains.kotlin.multiplatform")) {
            project.dependencies.add("implementation", project.composeDesktopForCurrentOs())
        }
    }
}

class KoinPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("io.insert-koin.compiler.plugin")
    }
}

class MokkeryPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("dev.mokkery")
    }
}

class KotlinSerializationPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
    }
}

/** Compose UI tests on JVM and Robolectric: the desktop runtime for jvmTest and the add-opens the tests need. */
class ComposeUiTestPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.tasks.withType<Test>().configureEach {
            jvmArgs(
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED",
                "--add-opens=java.base/java.text=ALL-UNNAMED",
                "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
            )
        }
        project.dependencies.add("jvmTestImplementation", project.composeDesktopForCurrentOs())
    }
}

/** Room 3 with KSP. The schema is written to the module's `schemas` folder. */
class RoomPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.google.devtools.ksp")
        project.pluginManager.apply("androidx.room3")
        project.extensions.configure<RoomExtension> { schemaDirectory(project.file("schemas").path) }

        val compiler = project.catalogLibrary("androidx-room3-compiler")
        listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach { configuration ->
            project.dependencies.add(configuration, compiler)
        }
    }
}
