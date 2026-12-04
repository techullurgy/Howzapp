package com.techullurgy.howzapp.server.platform.testing

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields

/**
 * The layering rules of the backend. Every service runs [all] over its own classes in one test:
 *
 * ```kotlin
 * class ArchitectureTest {
 *     @Test fun layering() = ArchitectureRules.check("com.techullurgy.howzapp.server.user")
 * }
 * ```
 *
 * Packages: `..domain..` (models, ports, use cases), `..controller..` (inbound adapters), `..data..` (outbound
 * adapters). controller and data depend only on domain; domain depends on no framework.
 */
object ArchitectureRules {

    private val FRAMEWORKS_FORBIDDEN_IN_DOMAIN = arrayOf(
        "org.springframework.web..",
        "org.springframework.http..",
        "org.springframework.data..",
        "org.springframework.cloud.stream..",
        "org.springframework.security..",
        "org.springframework.kafka..",
        "reactor..",
        "io.r2dbc..",
        "com.datastax..",
        "kotlinx.serialization..",
        "com.fasterxml.jackson..",
        "tools.jackson..",
    )

    val domainIsIndependent: ArchRule = noClasses().that().resideInAPackage("..domain..")
        .should().dependOnClassesThat().resideInAnyPackage("..controller..", "..data..", *FRAMEWORKS_FORBIDDEN_IN_DOMAIN)
        .because("the domain owns its ports and must not know adapters or frameworks")

    val controllerDoesNotUseData: ArchRule = noClasses().that().resideInAPackage("..controller..")
        .should().dependOnClassesThat().resideInAPackage("..data..")
        .because("controllers call use cases, never adapters")
        .allowEmptyShould(true)

    val dataDoesNotUseController: ArchRule = noClasses().that().resideInAPackage("..data..")
        .should().dependOnClassesThat().resideInAPackage("..controller..")
        .allowEmptyShould(true)

    val noJackson: ArchRule = noClasses()
        .should().dependOnClassesThat().resideInAnyPackage("com.fasterxml.jackson..", "tools.jackson..")
        .because("JSON is kotlinx.serialization only")

    val noRestTemplate: ArchRule = noClasses()
        .should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.web.client.RestTemplate")
        .orShould().dependOnClassesThat().haveFullyQualifiedName("org.springframework.boot.restclient.RestTemplateBuilder")
        .because("outbound HTTP uses @HttpExchange interfaces on WebClient")

    val noBlockingRunBlocking: ArchRule = noClasses()
        .should().callMethod("kotlinx.coroutines.BuildersKt", "runBlocking", "kotlin.coroutines.CoroutineContext", "kotlin.jvm.functions.Function2")
        .orShould().callMethod("kotlinx.coroutines.BuildersKt", "runBlocking\$default", "kotlin.coroutines.CoroutineContext", "kotlin.jvm.functions.Function2", "int", "java.lang.Object")
        .because("services are non-blocking; use suspend functions")

    val noFieldInjection: ArchRule = noFields()
        .should().beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
        .because("use constructor injection")
        .allowEmptyShould(true)

    val all: List<ArchRule> = listOf(
        domainIsIndependent,
        controllerDoesNotUseData,
        dataDoesNotUseController,
        noJackson,
        noRestTemplate,
        noBlockingRunBlocking,
        noFieldInjection,
    )

    fun check(classes: JavaClasses) = all.forEach { it.check(classes) }

    /** Imports the production classes under [basePackage] (tests excluded) and checks every rule. */
    fun check(basePackage: String) = check(productionClasses(basePackage))
}
