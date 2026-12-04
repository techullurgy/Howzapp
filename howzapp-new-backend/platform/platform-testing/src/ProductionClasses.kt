package com.techullurgy.howzapp.server.platform.testing

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.core.importer.Location
import java.util.regex.Pattern

/**
 * The classes under [basePackage] on the test classpath, without test classes: ArchUnit's own option knows Gradle and
 * Maven output folders; the Kotlin Toolchain compiles tests into `…/<module>jvmTest/kotlin-output/`.
 */
fun productionClasses(basePackage: String): JavaClasses = ClassFileImporter()
    .withImportOption(ImportOption.DoNotIncludeTests())
    .withImportOption(DoNotIncludeKotlinToolchainTests)
    .importPackages(basePackage)

private object DoNotIncludeKotlinToolchainTests : ImportOption {
    private val TEST_OUTPUT = Pattern.compile(".*jvmTest/kotlin-output/.*")

    override fun includes(location: Location): Boolean = !location.matches(TEST_OUTPUT)
}
