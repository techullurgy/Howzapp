plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
    id("howzapp.koin")
    id("howzapp.mokkery")
    id("howzapp.compose-uitest")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.presentation.impl"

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
            api(libs.mokkery.runtime)
            api(project(":core-presentation"))
            api(project(":core-ui-filepicker"))
            api(project(":core-files"))
            api(project(":profile-presentation-api"))
            api(project(":profile-domain-api"))
            api(project(":auth-domain-api"))
            api(libs.compose.material3)
            api(libs.kotlinx.coroutines.core)
            api(libs.koin.compose.asProvider())
            api(libs.koin.compose.viewmodel)
            api(libs.koin.compose.navigation3)
        }
        androidMain.dependencies {
            api(libs.compose.ui.tooling)
        }
        commonTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidHostTest.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
        }
    }
}
