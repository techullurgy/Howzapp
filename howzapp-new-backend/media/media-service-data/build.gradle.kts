plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework:spring-context")
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api("org.slf4j:slf4j-api")
    api(project(":media-service-domain"))
    api(project(":platform-r2dbc"))
    api(platform(libs.awssdk.bom))
    api("software.amazon.awssdk:s3")
    testImplementation(project(":platform-testing"))
    testImplementation("io.projectreactor.netty:reactor-netty-http")
}
