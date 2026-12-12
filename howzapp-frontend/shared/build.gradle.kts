plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.shared"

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
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":core-presentation"))
            api(project(":root-di"))
            api(project(":root-navigation"))
            api(project(":chats-presentation-api"))
            api(project(":status-presentation-api"))
            api(project(":auth-domain-api"))
            api(project(":auth-presentation-api"))
            api(project(":profile-presentation-api"))
            api(libs.koin.compose.asProvider())
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
        }
    }
}
