plugins {
    id("howzapp.kmp-library")
    id("howzapp.kotlin-serialization")
    id("howzapp.room")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.status.db"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            api(libs.androidx.room3.runtime)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
