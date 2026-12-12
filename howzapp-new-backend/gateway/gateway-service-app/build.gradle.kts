plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.gateway.GatewayServiceApplicationKt"

dependencies {
    implementation(libs.spring.boot.starter.webflux)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(libs.spring.cloud.starter.gateway.server.webflux)
    implementation(libs.spring.boot.starter.security.oauth2.resource.server)
    implementation(libs.spring.boot.starter.data.redis.reactive)
    testImplementation(libs.spring.boot.starter.webflux.test)
}
