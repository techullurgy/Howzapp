plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.auth.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":auth-presentation-impl"))
            api(project(":auth-domain-impl"))
            api(project(":auth-data"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
