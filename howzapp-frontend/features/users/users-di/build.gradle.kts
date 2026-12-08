plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.users.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":users-domain-impl"))
            api(project(":users-data"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
