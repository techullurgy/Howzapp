plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.status.domain.api"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":users-domain-api"))
            api(project(":core-domain"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
