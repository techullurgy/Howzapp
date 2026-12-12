plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.context)
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api(libs.slf4j.api)
    api(libs.spring.boot.autoconfigure)
    api(libs.spring.cloud.stream)
    api(libs.spring.messaging)
}
