plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.network.fileupload"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core-files"))
            api(project(":core-network-http"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
