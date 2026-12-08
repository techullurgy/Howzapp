plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.chats.domain.api"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":users-domain-api"))
            api(project(":core-domain"))
            api(libs.androidx.paging.common)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
