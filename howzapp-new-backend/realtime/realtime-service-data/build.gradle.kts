plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.context)
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api(libs.slf4j.api)
    api(project(":realtime-service-domain"))
    api(project(":platform-messaging"))
    api(libs.spring.data.redis)
    testImplementation(project(":platform-testing"))
    testImplementation(libs.lettuce.core)
}
