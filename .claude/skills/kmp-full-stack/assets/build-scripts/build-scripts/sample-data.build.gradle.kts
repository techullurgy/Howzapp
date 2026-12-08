plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.chats.data"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.mokkery.runtime)
            api(project(":howzapp-common"))
            api(project(":chats-domain-api"))
            api(project(":chats-db"))
            api(project(":core-database"))
            api(project(":core-network-fileupload"))
            api(project(":core-network-http"))
            api(project(":infra-sync-api"))
            api(libs.androidx.paging.common)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.io.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
