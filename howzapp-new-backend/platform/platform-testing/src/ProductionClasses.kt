package com.techullurgy.howzapp.server.platform.testing

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.core.importer.Location
import java.util.regex.Pattern

/**
 * The classes under [basePackage] on the test classpath, without test classes: ArchUnit's own option covers the usual
 * Gradle and Maven test folders; the Kotlin compiler of a JVM module writes tests to `build/classes/kotlin/jvm/test/`.
 */
fun productionClasses(basePackage: String): JavaClasses = ClassFileImporter()
    .withImportOption(ImportOption.DoNotIncludeTests())
    .withImportOption(DoNotIncludeKotlinJvmTestClasses)
    .importPackages(basePackage)

private object DoNotIncludeKotlinJvmTestClasses : ImportOption {
    private val TEST_OUTPUT = Pattern.compile(".*/build/classes/kotlin/jvm/test/.*")

    override fun includes(location: Location): Boolean = !location.matches(TEST_OUTPUT)
}
