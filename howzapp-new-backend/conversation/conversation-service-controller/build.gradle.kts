plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.boot.starter.webflux)
    api(libs.spring.boot.starter.validation)
    api(libs.spring.boot.starter.kotlinx.serialization.json)
    api(libs.kotlinx.coroutines.reactor)
    api(project(":conversation-service-domain"))
    api(project(":platform-security"))
    api(project(":platform-messaging"))
    api(project(":howzapp-common"))
    testImplementation(libs.spring.boot.starter.webflux.test)
    testImplementation(libs.spring.boot.starter.kotlinx.serialization.json.test)
    testImplementation(project(":platform-web"))
    testImplementation(libs.spring.boot.starter.security.oauth2.resource.server)
}
