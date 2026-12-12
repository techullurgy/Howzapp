plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.infra.sync.impl"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.mokkery.runtime)
            api(project(":howzapp-common"))
            api(project(":infra-sync-api"))
            api(project(":core-session"))
            api(project(":core-network-system"))
            api(project(":core-network-websockets"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
