plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.chats.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":chats-presentation-impl"))
            api(project(":chats-domain-impl"))
            api(project(":chats-data"))
            api(project(":core-download"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
