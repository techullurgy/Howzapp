plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.status.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":status-presentation-impl"))
            api(project(":status-domain-impl"))
            api(project(":status-data"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
