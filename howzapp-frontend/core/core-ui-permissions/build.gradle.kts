plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.ui.permissions"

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
            api(project(":core-files"))
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
            api(libs.androidx.activity.compose)
            api(libs.androidx.core.ktx)
        }
    }
}
