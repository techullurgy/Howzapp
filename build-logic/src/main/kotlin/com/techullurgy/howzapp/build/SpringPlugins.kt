package com.techullurgy.howzapp.build

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * Spring Boot (WebFlux + Kotlin coroutines) library: Kotlin/JVM with the Spring all-open preset, kotlinx.serialization,
 * `-parameters` for name-based binding, JUnit 5 tests, and the Spring Boot and Spring Cloud BOMs.
 * Versions come from the BOMs, so dependencies are declared without versions.
 */
class SpringLibraryPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("java-library")
        project.pluginManager.apply("org.jetbrains.kotlin.jvm")
        // all-open for Spring proxies (@Configuration, @Component, @Transactional, ...); also adds -Xjsr305=strict.
        project.pluginManager.apply("org.jetbrains.kotlin.plugin.spring")
        project.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        project.extensions.getByType<KotlinJvmProjectExtension>().compilerOptions {
            javaParameters.set(true)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
        project.tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-parameters") }
        project.tasks.withType<Test>().configureEach { useJUnitPlatform() }

        val bootBom = "org.springframework.boot:spring-boot-dependencies:${project.catalogVersion("spring-boot")}"
        val cloudBom = project.catalogLibrary("spring-cloud-bom")
        listOf("api", "implementation", "testImplementation").forEach { configuration ->
            project.dependencies.add(configuration, project.dependencies.platform(bootBom))
            project.dependencies.add(configuration, project.dependencies.platform(cloudBom))
        }

        project.dependencies.add("api", project.catalogLibrary("kotlin-reflect"))
        project.dependencies.add("api", project.catalogLibrary("kotlinx-coroutines-core"))

        project.dependencies.add("testImplementation", "org.springframework.boot:spring-boot-starter-test")
        project.dependencies.add("testImplementation", project.catalogLibrary("kotlinx-coroutines-test"))
        project.dependencies.add("testImplementation", project.catalogLibrary("mockk"))
    }
}

/** Spring Boot application (bootJar / bootRun) on top of [SpringLibraryPlugin]. */
class SpringAppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        SpringLibraryPlugin().apply(project)
        project.pluginManager.apply("org.springframework.boot")
    }
}
