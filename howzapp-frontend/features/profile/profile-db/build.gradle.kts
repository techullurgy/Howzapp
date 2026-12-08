plugins {
    id("howzapp.kmp-library")
    id("howzapp.room")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.db"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.room3.runtime)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
