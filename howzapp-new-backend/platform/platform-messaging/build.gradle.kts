plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api("org.slf4j:slf4j-api")
    api("org.springframework.boot:spring-boot-autoconfigure")
    api("org.springframework.cloud:spring-cloud-stream")
    api("org.springframework:spring-messaging")
}
