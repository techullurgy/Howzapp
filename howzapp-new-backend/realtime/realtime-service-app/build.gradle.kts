plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.realtime.RealtimeServiceApplicationKt"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    implementation(libs.kotlinx.coroutines.reactor)
    implementation("org.springframework.cloud:spring-cloud-stream-binder-kafka")
    implementation(project(":realtime-service-domain"))
    implementation(project(":realtime-service-controller"))
    implementation(project(":realtime-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(project(":platform-messaging"))
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
    testImplementation("org.springframework.cloud:spring-cloud-stream-test-binder")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}

configurations.configureEach {
    exclude(group = "at.yawk.lz4", module = "lz4-java")
}
