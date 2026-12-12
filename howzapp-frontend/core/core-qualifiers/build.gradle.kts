plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.qualifiers"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
        }
    }
}
