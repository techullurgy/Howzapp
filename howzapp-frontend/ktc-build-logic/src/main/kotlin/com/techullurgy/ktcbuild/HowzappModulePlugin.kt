package com.techullurgy.ktcbuild

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.android.build.api.dsl.ApplicationExtension
import androidx.room3.gradle.RoomExtension
import com.google.devtools.ksp.gradle.KspExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.plugins.JavaApplication
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import java.io.File

/**
 * Configures a Gradle project from the Kotlin Toolchain `module.yaml` that sits next to its `build.gradle.kts`
 * (`plugins { id("howzapp.module") }`). Handles the products used in this repo: `kmp/lib`, `jvm/app`, `android/app`.
 *
 * Kotlin Toolchain folder layout -> Gradle source sets (no folders are moved):
 *
 *   src -> commonMain      src@android -> androidMain      src@jvm -> jvmMain      src@ios -> iosMain
 *   test -> commonTest     test@android -> androidHostTest test@jvm -> jvmTest     test@ios -> iosTest
 *
 * Targets: android, jvm and the two iOS targets are declared; only android and jvm are meant to be compiled here
 * (Kotlin/Native iOS targets are disabled on Linux, see `kotlin.native.ignoreDisabledTargets` in gradle.properties).
 */
class HowzappModulePlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val repoRoot = generateSequence(project.rootDir) { it.parentFile }.first { File(it, "project.yaml").isFile }
        val config = ModuleConfig.read(project.projectDir, repoRoot)
        val catalog = project.extensions.getByType<VersionCatalogsExtension>().named("libs")
        val ctx = Ctx(project, config, catalog)

        when (config.product) {
            "kmp/lib" -> ctx.configureKmpLibrary()
            "jvm/app" -> ctx.configureJvmApp()
            "android/app" -> ctx.configureAndroidApp()
            else -> error("${project.path}: product '${config.product}' is not supported by the Gradle build")
        }
        ctx.configureTests()
    }

    private class Ctx(val project: Project, val config: ModuleConfig, val catalog: VersionCatalog) {

        val jvmTarget: JvmTarget = JvmTarget.fromTarget(JavaVersion.current().majorVersion)
        val rootPackage = "com.techullurgy.howzapp"

        fun version(alias: String): String = catalog.findVersion(alias).get().requiredVersion
        fun lib(alias: String): Provider<MinimalExternalModuleDependency> = catalog.findLibrary(alias).get()

        // ---- shared plugin wiring -------------------------------------------------------------------------------

        fun applyCommonPlugins() {
            val plugins = project.pluginManager
            if (config.serialization) plugins.apply("org.jetbrains.kotlin.plugin.serialization")
            if (config.compose) {
                plugins.apply("org.jetbrains.kotlin.plugin.compose")
                plugins.apply("org.jetbrains.compose")
                val resources = (project.extensions.getByName("compose") as ExtensionAware).extensions.getByType<ResourcesExtension>()
                config.composeResourcesPackage?.let { resources.packageOfResClass = it }
                resources.publicResClass = config.composeResourcesExposed
            }
            if ("io.insert-koin.compiler.plugin" in config.compilerPluginIds) plugins.apply("io.insert-koin.compiler.plugin")
            if ("dev.mokkery" in config.compilerPluginIds) plugins.apply("dev.mokkery")
            if (config.kspProcessors.isNotEmpty()) {
                plugins.apply("com.google.devtools.ksp")
                if (config.kspProcessors.any { "room3" in it }) {
                    // Room 3 needs its Gradle plugin (it wires the processor's schema location); without it nothing is generated.
                    plugins.apply("androidx.room3")
                    val schemas = config.kspOptions["room.schemaLocation"]
                        ?.let { File(project.projectDir, it) }
                        ?: project.layout.buildDirectory.dir("schemas").get().asFile
                    project.extensions.configure<RoomExtension> { schemaDirectory(schemas.path) }
                } else {
                    project.extensions.configure<KspExtension> {
                        config.kspOptions.forEach { (key, value) ->
                            arg(key, if (value.startsWith("./")) File(project.projectDir, value).path else value)
                        }
                    }
                }
            }
        }

        // ---- dependency references ------------------------------------------------------------------------------

        /** Turns a module.yaml dependency reference into something Gradle accepts as a dependency notation. */
        fun resolve(ref: String): Any = when {
            ref.startsWith("../") || ref.startsWith("./") -> {
                val target = File(project.projectDir, ref).canonicalFile
                val module = project.rootProject.allprojects.firstOrNull { it.projectDir.canonicalFile == target }
                    ?: error("${project.path}: '$ref' is not a project of this build (is it listed in project.yaml?)")
                project.dependencies.project(mapOf("path" to module.path))
            }
            ref.startsWith("\$libs.") -> lib(ref.removePrefix("\$libs.").replace('.', '-'))
            ref.startsWith("\$kotlin.serialization.json") -> lib("kotlinx-serialization-json")
            ref.startsWith("\$compose.") -> composeDependency(ref.removePrefix("\$compose."))
            ref.startsWith("\$ktor.") -> {
                val name = ref.removePrefix("\$ktor.").split('.').joinToString("-") { it.camelToKebab() }
                "io.ktor:ktor-$name:${version("ktor")}"
            }
            else -> ref
        }

        fun composeDependency(name: String): Any = when (name) {
            "runtime" -> lib("compose-runtime")
            "foundation" -> lib("compose-foundation")
            "ui" -> lib("compose-ui")
            "material3" -> lib("compose-material3")
            "preview" -> lib("compose-preview")
            "uiTooling" -> lib("compose-ui-tooling")
            "uiTest" -> lib("compose-ui-test")
            "hotReload.runtimeApi" -> lib("compose-hot-reload-runtime-api")
            "desktop.currentOs" -> "org.jetbrains.compose.desktop:desktop-jvm-${currentOs()}:${version("compose-multiplatform")}"
            else -> error("${project.path}: unsupported \$compose.$name (add it to libs.versions.toml and HowzappModulePlugin)")
        }

        fun currentOs(): String {
            val os = System.getProperty("os.name").lowercase()
            val arm = System.getProperty("os.arch").lowercase().let { it.contains("aarch64") || it.contains("arm64") }
            val name = when {
                os.contains("win") -> "windows"
                os.contains("mac") -> "macos"
                else -> "linux"
            }
            return "$name-${if (arm) "arm64" else "x64"}"
        }

        // The Kotlin Toolchain puts the whole transitive closure on a module's compile classpath, whether or not a
        // dependency is `exported`; `api` reproduces that, so source that compiles there compiles here too.
        fun KotlinDependencyHandler.add(dep: Dep) {
            when (val notation = resolve(dep.ref)) {
                is Provider<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val provider = notation as Provider<MinimalExternalModuleDependency>
                    api(provider)
                }
                else -> api(notation)
            }
        }

        fun KotlinSourceSet.addAll(scope: String) = dependencies { config.deps(scope).forEach { add(it) } }

        // ---- kmp/lib --------------------------------------------------------------------------------------------

        fun configureKmpLibrary() {
            project.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            project.pluginManager.apply("com.android.kotlin.multiplatform.library")
            applyCommonPlugins()

            val kotlin = project.extensions.getByType<KotlinMultiplatformExtension>()
            kotlin.apply {
                jvm { compilerOptions { this.jvmTarget.set(this@Ctx.jvmTarget) } }
                // The AGP KMP library plugin registers the android target as the `android` extension of `kotlin`.
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                    namespace = config.androidNamespace ?: "$rootPackage.${project.name.replace('-', '.')}"
                    compileSdk = version("android-compile-sdk").toInt()
                    minSdk = version("android-min-sdk").toInt()
                    compilerOptions { this.jvmTarget.set(this@Ctx.jvmTarget) }
                    withHostTest { isIncludeAndroidResources = true }
                }
                // iOS targets are declared so the module description is complete; they are not compiled on Linux.
                iosArm64()
                iosSimulatorArm64()
                // Create the shared source sets (iosMain, iosTest, ...) now so they can be mapped below.
                applyDefaultHierarchyTemplate()

                // Kotlin Toolchain layout -> Gradle source sets.
                sourceSets.apply {
                    mapDirs("commonMain", "src")
                    mapDirs("androidMain", "src@android")
                    mapDirs("jvmMain", "src@jvm")
                    mapDirs("iosMain", "src@ios")
                    mapDirs("commonTest", "test")
                    mapDirs("androidHostTest", "test@android")
                    mapDirs("jvmTest", "test@jvm")
                    mapDirs("iosTest", "test@ios")

                    named("commonMain") { addAll("dependencies") }
                    named("androidMain") { addAll("dependencies@android") }
                    named("jvmMain") { addAll("dependencies@jvm") }
                    named("iosMain") { addAll("dependencies@ios") }
                    named("commonTest") {
                        addAll("test-dependencies")
                        dependencies { implementation(kotlin("test")) }
                    }
                    named("androidHostTest") {
                        addAll("test-dependencies@android")
                        dependencies {
                            implementation(kotlin("test-junit"))
                            implementation(lib("junit"))
                        }
                    }
                    named("jvmTest") {
                        addAll("test-dependencies@jvm")
                        dependencies {
                            implementation(kotlin("test-junit"))
                            implementation(lib("junit"))
                        }
                    }
                    named("iosTest") { addAll("test-dependencies@ios") }
                }
            }

            configureKsp()
        }

        fun org.gradle.api.NamedDomainObjectContainer<KotlinSourceSet>.mapDirs(sourceSet: String, dir: String) {
            findByName(sourceSet)?.let {
                it.kotlin.setSrcDirs(listOf(dir))
                it.resources.setSrcDirs(emptyList<String>())
            }
        }

        fun configureKsp() {
            if (config.kspProcessors.isEmpty()) return
            val processors = config.kspProcessors.map { lib(it.removePrefix("\$libs.").replace('.', '-')) }
            // One KSP configuration per target; the processors must be on each of them (also the iOS ones, even if not compiled).
            for (configuration in listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64")) {
                processors.forEach { project.dependencies.add(configuration, it) }
            }
        }

        // ---- jvm/app --------------------------------------------------------------------------------------------

        fun configureJvmApp() {
            project.pluginManager.apply("org.jetbrains.kotlin.jvm")
            project.pluginManager.apply("application")
            applyCommonPlugins()

            val kotlin = project.extensions.getByType<KotlinJvmProjectExtension>()
            kotlin.compilerOptions.jvmTarget.set(jvmTarget)
            val sets = project.extensions.getByType<SourceSetContainer>()
            sets.getByName("main").apply {
                java.setSrcDirs(emptyList<String>())
                kotlin.sourceSets.getByName("main").kotlin.setSrcDirs(listOf("src"))
                resources.setSrcDirs(listOf("resources"))
            }
            kotlin.sourceSets.getByName("test").kotlin.setSrcDirs(listOf("test"))
            sets.getByName("test").resources.setSrcDirs(emptyList<String>())

            config.mainClass?.let { main -> project.extensions.configure<JavaApplication> { mainClass.set(main) } }

            project.dependencies.apply {
                config.deps("dependencies").forEach { addTo("implementation", it) }
                config.deps("test-dependencies").forEach { addTo("testImplementation", it) }
                add("testImplementation", kotlin.run { "org.jetbrains.kotlin:kotlin-test-junit:${version("kotlin")}" })
                add("testImplementation", lib("junit"))
            }
        }

        fun org.gradle.api.artifacts.dsl.DependencyHandler.addTo(configuration: String, dep: Dep) {
            val target = if (dep.exported && configuration == "implementation") "api" else configuration
            // `api` only exists with java-library; applications just use implementation.
            add(if (target == "api") "implementation" else target, resolve(dep.ref))
        }

        // ---- android/app ----------------------------------------------------------------------------------------

        fun configureAndroidApp() {
            project.pluginManager.apply("com.android.application")
            applyCommonPlugins()

            project.extensions.configure<ApplicationExtension> {
                namespace = config.androidNamespace
                compileSdk = version("android-compile-sdk").toInt()
                defaultConfig {
                    applicationId = config.applicationId
                    minSdk = version("android-min-sdk").toInt()
                    targetSdk = version("android-target-sdk").toInt()
                    versionCode = 1
                    versionName = "1.0"
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.toVersion(jvmTarget.target)
                    targetCompatibility = JavaVersion.toVersion(jvmTarget.target)
                }
                sourceSets.getByName("main") {
                    manifest.srcFile("src/AndroidManifest.xml")
                    res.setSrcDirs(listOf("res"))
                    java.setSrcDirs(listOf("src"))
                }
            }

            project.dependencies.apply {
                config.deps("dependencies").forEach { addTo("implementation", it) }
            }
        }

        // ---- tests ----------------------------------------------------------------------------------------------

        fun configureTests() {
            if (config.testJvmArgs.isNotEmpty()) {
                project.tasks.withType<Test>().configureEach { jvmArgs(config.testJvmArgs) }
            }
        }
    }
}

private fun String.camelToKebab(): String = replace(Regex("([a-z0-9])([A-Z])"), "$1-$2").lowercase()
