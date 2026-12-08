plugins {
    id("howzapp.spring-app")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.server.conversation.ConversationServiceApplicationKt"

dependencies {
    implementation(libs.spring.boot.starter.webflux)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.reactor)
    implementation(libs.spring.cloud.stream.binder.kafka)
    implementation(project(":conversation-service-domain"))
    implementation(project(":conversation-service-controller"))
    implementation(project(":conversation-service-data"))
    implementation(project(":platform-web"))
    implementation(project(":platform-security"))
    implementation(project(":platform-messaging"))
    implementation(libs.spring.boot.starter.security.oauth2.resource.server)
    implementation(libs.spring.boot.starter.r2dbc)
    implementation(libs.r2dbc.postgresql)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.postgresql)
    testImplementation(libs.r2dbc.h2)
    testImplementation(libs.h2)
    testImplementation(libs.spring.cloud.stream.test.binder)
    testImplementation(libs.spring.boot.starter.webflux.test)
    testImplementation(project(":platform-testing"))
    testImplementation(project(":howzapp-common"))
}

configurations.configureEach {
    exclude(group = "at.yawk.lz4", module = "lz4-java")
}
