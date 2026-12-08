plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.presentation"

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
            api(libs.compose.material3)
            api(libs.coil.compose)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
        }
    }
}
