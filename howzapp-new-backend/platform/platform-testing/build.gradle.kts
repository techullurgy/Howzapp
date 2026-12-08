plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.archunit.junit5)
    api("org.springframework:spring-r2dbc")
    api("io.r2dbc:r2dbc-h2")
    api(libs.kotlinx.coroutines.reactor)
    testImplementation(project(":platform-domain"))
    testImplementation(project(":platform-web"))
    testImplementation(project(":platform-messaging"))
    testImplementation("org.springframework:spring-web")
}
