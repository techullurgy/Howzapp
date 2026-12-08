plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.mokkery")
    id("howzapp.kotlin-serialization")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.base.network"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.mokkery.runtime)
            api(project(":howzapp-common"))
            api(project(":core-qualifiers"))
            api(project(":core-session"))
            api(project(":core-network-http"))
            api(project(":core-network-websockets"))
            api(project(":core-network-fileupload"))
            api(project(":core-network-system"))
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.coroutines.core)
            api("io.ktor:ktor-client-core:${libs.versions.ktor.get()}")
            api("io.ktor:ktor-client-cio:${libs.versions.ktor.get()}")
            api("io.ktor:ktor-client-websockets:${libs.versions.ktor.get()}")
            api("io.ktor:ktor-client-auth:${libs.versions.ktor.get()}")
            api("io.ktor:ktor-client-content-negotiation:${libs.versions.ktor.get()}")
            api("io.ktor:ktor-serialization-kotlinx-json:${libs.versions.ktor.get()}")
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation("io.ktor:ktor-client-mock:${libs.versions.ktor.get()}")
        }
    }
}
