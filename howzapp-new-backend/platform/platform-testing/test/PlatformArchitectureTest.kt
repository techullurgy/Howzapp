package com.techullurgy.howzapp.server.platform.testing

import com.tngtech.archunit.core.importer.ClassFileImporter
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PlatformArchitectureTest {

    @Test
    fun `the platform modules follow the rules`() {
        ArchitectureRules.check("com.techullurgy.howzapp.server.platform")
    }

    @Test
    fun `a domain class using a web framework type is caught`() {
        val classes = ClassFileImporter().importClasses(
            archfixture.domain.LeakyDomainService::class.java,
        )

        assertThrows<AssertionError> { ArchitectureRules.domainIsIndependent.check(classes) }
    }
}
