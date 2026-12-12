plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.mokkery")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.feature.users.data"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.mokkery.runtime)
            api(project(":howzapp-common"))
            api(project(":users-domain-api"))
            api(project(":users-db"))
            api(project(":core-database"))
            api(project(":core-session"))
            api(project(":core-network-http"))
            api(project(":infra-sync-api"))
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
