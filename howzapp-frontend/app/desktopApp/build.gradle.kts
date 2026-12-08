plugins {
    id("howzapp.jvm-app")
    id("howzapp.compose")
}

extra["howzapp.mainClass"] = "com.techullurgy.howzapp.MainKt"

dependencies {
    implementation(project(":shared"))
    implementation(libs.compose.preview)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.logback.classic)
}
