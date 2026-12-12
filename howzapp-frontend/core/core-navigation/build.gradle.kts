plugins {
    id("howzapp.kmp-library")
    id("howzapp.compose")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.navigation"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.navigation3.runtime)
            api(libs.compose.runtime)
        }
    }
}
