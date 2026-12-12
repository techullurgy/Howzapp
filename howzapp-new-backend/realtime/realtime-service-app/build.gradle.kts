plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.realtime.RealtimeServiceApplicationKt"

dependencies {
    implementation(libs.spring.boot.starter.webflux)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(libs.spring.cloud.stream.binder.kafka)
    implementation(project(":realtime-service-domain"))
    implementation(project(":realtime-service-controller"))
    implementation(project(":realtime-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(project(":platform-messaging"))
    implementation(libs.spring.boot.starter.security.oauth2.resource.server)
    implementation(libs.spring.boot.starter.data.redis.reactive)
    testImplementation(libs.spring.cloud.stream.test.binder)
    testImplementation(libs.spring.boot.starter.webflux.test)
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}

configurations.configureEach {
    exclude(group = "at.yawk.lz4", module = "lz4-java")
}
