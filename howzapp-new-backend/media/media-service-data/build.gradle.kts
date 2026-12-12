plugins {
    id("howzapp.spring-library")
}

dependencies {
    api(libs.spring.context)
    api(libs.kotlinx.coroutines.reactor)
    api(libs.kotlinx.serialization.json)
    api(libs.slf4j.api)
    api(project(":media-service-domain"))
    api(project(":platform-r2dbc"))
    api(platform(libs.awssdk.bom))
    api(libs.awssdk.s3)
    testImplementation(project(":platform-testing"))
    testImplementation(libs.reactor.netty.http)
}
