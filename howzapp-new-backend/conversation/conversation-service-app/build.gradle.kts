plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.conversation.ConversationServiceApplicationKt"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    implementation(libs.kotlinx.coroutines.reactor)
    implementation("org.springframework.cloud:spring-cloud-stream-binder-kafka")
    implementation(project(":conversation-service-domain"))
    implementation(project(":conversation-service-controller"))
    implementation(project(":conversation-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(project(":platform-messaging"))
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-r2dbc")
    implementation("org.postgresql:r2dbc-postgresql")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.postgresql:postgresql")
    testImplementation("io.r2dbc:r2dbc-h2")
    testImplementation("com.h2database:h2")
    testImplementation("org.springframework.cloud:spring-cloud-stream-test-binder")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}

configurations.configureEach {
    exclude(group = "at.yawk.lz4", module = "lz4-java")
}
