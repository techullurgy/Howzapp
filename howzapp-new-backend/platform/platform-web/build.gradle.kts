plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.boot.starter.webflux)
    api(libs.spring.boot.starter.validation)
    api(libs.spring.boot.starter.kotlinx.serialization.json)
    api(libs.kotlinx.coroutines.reactor)
    api(project(":platform-domain"))
    api(libs.spring.boot.autoconfigure)
    testImplementation(libs.spring.boot.starter.webflux.test)
    testImplementation(libs.spring.boot.starter.kotlinx.serialization.json.test)
}
