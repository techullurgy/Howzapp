plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.gateway.GatewayServiceApplicationKt"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
}
