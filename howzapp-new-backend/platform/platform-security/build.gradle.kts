plugins {
    id("howzapp.spring-library")
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-webflux")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json")
    api(libs.kotlinx.coroutines.reactor)
    api(project(":platform-domain"))
    api("org.springframework.boot:spring-boot-autoconfigure")
    api("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("org.springframework.boot:spring-boot-starter-kotlinx-serialization-json-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
}
