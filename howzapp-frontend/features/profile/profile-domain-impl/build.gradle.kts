plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.profile.domain.impl"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.mokkery.runtime)
            api(project(":profile-domain-api"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
