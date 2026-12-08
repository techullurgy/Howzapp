plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.kotlin-serialization")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.presentation.api"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui.asProvider())
            api(libs.compose.preview)
            api(libs.compose.hot.reload.runtime.api)
            api(libs.androidx.lifecycle.viewmodel.compose)
            api(libs.androidx.lifecycle.runtime.compose)
            api(libs.kotlinx.serialization.json)
            api(project(":core-navigation"))
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
        }
    }
}
