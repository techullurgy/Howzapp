plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.archunit.junit5)
    api(libs.spring.r2dbc)
    api(libs.r2dbc.h2)
    api(libs.kotlinx.coroutines.reactor)
    testImplementation(project(":platform-domain"))
    testImplementation(project(":platform-web"))
    testImplementation(project(":platform-messaging"))
    testImplementation(libs.spring.web)
}
