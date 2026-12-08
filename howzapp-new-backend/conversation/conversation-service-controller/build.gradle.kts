plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-webflux")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    api(libs.kotlinx.coroutines.reactor)
    api(project(":conversation-service-domain"))
    api(project(":platform-security"))
    api(project(":platform-messaging"))
    api(project(":howzapp-common"))
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json-test")
    testImplementation(project(":platform-web"))
    testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
}
