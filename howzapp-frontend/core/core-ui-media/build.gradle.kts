plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.ui.media"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.mokkery.runtime)
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.ui.asProvider())
            api(libs.compose.preview)
            api(libs.androidx.lifecycle.viewmodel.compose)
            api(libs.androidx.lifecycle.runtime.compose)
            api(libs.appstate.transform.asProvider())
            api(libs.appstate.statestore)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
            api(libs.androidx.startup.runtime)
            api(libs.media3.exoplayer.asProvider())
            api(libs.media3.exoplayer.hls)
            api(libs.media3.ui.compose)
        }
        commonTest.dependencies {
            implementation(libs.turbine)
            implementation(libs.appstate.transform.testing)
        }
    }
}
