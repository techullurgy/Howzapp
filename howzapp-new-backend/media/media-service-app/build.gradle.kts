plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.media.MediaServiceApplicationKt"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(project(":media-service-domain"))
    implementation(project(":media-service-controller"))
    implementation(project(":media-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-r2dbc")
    implementation("org.postgresql:r2dbc-postgresql")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.postgresql:postgresql")
    implementation(platform(libs.awssdk.bom))
    implementation("software.amazon.awssdk:s3")
    testImplementation("io.r2dbc:r2dbc-h2")
    testImplementation("com.h2database:h2")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("io.projectreactor.netty:reactor-netty-http")
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}
