plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.ui.camera"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.mokkery.runtime)
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui.asProvider())
            api(libs.compose.preview)
            api(libs.appstate.transform.asProvider())
            api(libs.appstate.statestore)
            api(libs.androidx.lifecycle.runtime.compose)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
            api(libs.camerax.core)
            api(libs.camerax.camera2)
            api(libs.camerax.lifecycle)
            api(libs.camerax.video)
            api(libs.camerax.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
