plugins {
    id("howzapp.kmp-library")
    id("howzapp.kotlin-serialization")
    id("howzapp.room")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.chats.db"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            api(project(":users-db"))
            api(libs.androidx.room3.runtime)
            api(libs.androidx.room3.paging)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
