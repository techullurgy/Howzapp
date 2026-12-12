plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.media.MediaServiceApplicationKt"

dependencies {
    implementation(libs.spring.boot.starter.webflux)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(project(":media-service-domain"))
    implementation(project(":media-service-controller"))
    implementation(project(":media-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(libs.spring.boot.starter.security.oauth2.resource.server)
    implementation(libs.spring.boot.starter.r2dbc)
    implementation(libs.r2dbc.postgresql)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.postgresql)
    implementation(platform(libs.awssdk.bom))
    implementation(libs.awssdk.s3)
    testImplementation(libs.r2dbc.h2)
    testImplementation(libs.h2)
    testImplementation(libs.spring.boot.starter.webflux.test)
    testImplementation(libs.reactor.netty.http)
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}
