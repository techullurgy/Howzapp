plugins {
    id("howzapp.android-app")
    id("howzapp.compose")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp"
extra["howzapp.applicationId"] = "com.techullurgy.howzapp"

dependencies {
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
    implementation(project(":shared"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.android)
}
