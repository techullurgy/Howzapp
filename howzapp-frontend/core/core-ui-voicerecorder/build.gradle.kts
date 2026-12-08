plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.ui.voicerecorder"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.ui.asProvider())
            api(libs.appstate.transform.asProvider())
            api(libs.appstate.statestore)
            api(libs.androidx.lifecycle.runtime.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
