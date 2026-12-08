plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.context)
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api(libs.slf4j.api)
    api(project(":auth-service-domain"))
    api(project(":platform-messaging"))
    api(project(":platform-r2dbc"))
    api(libs.spring.security.oauth2.jose)
    testImplementation(project(":platform-testing"))
}
