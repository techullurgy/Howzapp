plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api("org.slf4j:slf4j-api")
    api(project(":conversation-service-domain"))
    api(project(":platform-messaging"))
    api(project(":platform-r2dbc"))
    api(project(":howzapp-common"))
    testImplementation(project(":platform-testing"))
}
