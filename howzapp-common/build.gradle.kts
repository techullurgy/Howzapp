plugins {
    id("howzapp.kmp-library")
    id("howzapp.kotlin-serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
        }
    }
}
