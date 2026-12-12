plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.koin")
    id("howzapp.kotlin-serialization")
    id("howzapp.compose-uitest")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.root.navigation"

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
            api(project(":core-navigation"))
            api(project(":core-presentation"))
            api(libs.kotlinx.serialization.json)
            api(libs.jetbrains.navigation3.asProvider())
            api(libs.androidx.savedstate.compose)
            api(libs.kotlinx.coroutines.core)
            api(libs.koin.compose.asProvider())
            api(libs.koin.compose.navigation3)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
        }
        commonTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.assertk)
        }
        androidHostTest.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
        }
    }
}
