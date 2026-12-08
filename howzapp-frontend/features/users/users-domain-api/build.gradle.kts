plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.users.domain.api"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core-domain"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
