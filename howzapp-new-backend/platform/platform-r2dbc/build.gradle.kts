plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api("org.slf4j:slf4j-api")
    api("org.springframework:spring-r2dbc")
    api("io.r2dbc:r2dbc-spi")
}
