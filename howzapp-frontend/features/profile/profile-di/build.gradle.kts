plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":profile-presentation-impl"))
            api(project(":profile-domain-impl"))
            api(project(":profile-data"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
