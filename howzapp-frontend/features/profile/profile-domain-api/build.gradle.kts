plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.domain.api"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":users-domain-api"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
