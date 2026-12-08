plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api("org.springframework:spring-tx")
    api("org.slf4j:slf4j-api")
    api(project(":platform-domain"))
    api(libs.kotlinx.coroutines.core)
}
