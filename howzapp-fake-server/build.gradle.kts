plugins {
    id("howzapp.jvm-app")
    id("howzapp.kotlin-serialization")
}

apply(plugin = "com.gradleup.shadow")
extra["howzapp.mainClass"] = "com.techullurgy.howzapp.fakeserver.MainKt"

// `./gradlew :howzapp-fake-server:shadowJar` -> build/libs/howzapp-fake-server-all.jar, runnable with `java -jar` (CI release asset).
tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    archiveBaseName.set("howzapp-fake-server")
    archiveClassifier.set("all")
    mergeServiceFiles()
    manifest { attributes["Main-Class"] = "com.techullurgy.howzapp.fakeserver.MainKt" }
}

dependencies {
    implementation(project(":howzapp-common"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.logback.classic)
    implementation("io.ktor:ktor-server-core:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-netty:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-websockets:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-content-negotiation:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-status-pages:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-partial-content:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-auto-head-response:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-call-logging:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-serialization-kotlinx-json:${libs.versions.ktor.get()}")
    testImplementation("io.ktor:ktor-server-test-host:${libs.versions.ktor.get()}")
    testImplementation("io.ktor:ktor-client-content-negotiation:${libs.versions.ktor.get()}")
    testImplementation("io.ktor:ktor-client-websockets:${libs.versions.ktor.get()}")
    testImplementation(libs.kotlinx.coroutines.test)
}
