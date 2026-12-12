plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.context)
    api(libs.spring.tx)
    api(libs.slf4j.api)
    api(project(":platform-domain"))
    api(libs.kotlinx.coroutines.core)
}
