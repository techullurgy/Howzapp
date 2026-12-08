plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api("org.slf4j:slf4j-api")
    api(project(":realtime-service-domain"))
    api(project(":platform-messaging"))
    api("org.springframework.data:spring-data-redis")
    testImplementation(project(":platform-testing"))
    testImplementation("io.lettuce:lettuce-core")
}
