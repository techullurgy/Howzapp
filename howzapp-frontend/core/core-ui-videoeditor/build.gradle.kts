plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.ui.videoeditor"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui.asProvider())
            api(libs.compose.preview)
            api(libs.appstate.transform.asProvider())
            api(libs.appstate.statestore)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
            api(libs.media3.transformer)
            api(libs.media3.effect)
            api(libs.media3.inspector.asProvider())
            api(libs.media3.inspector.frame)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
